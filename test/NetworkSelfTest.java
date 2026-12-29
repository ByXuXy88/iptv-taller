package es.xuxym.iptvtaller;

import com.sun.net.httpserver.*;
import java.io.*;
import java.lang.reflect.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.security.KeyStore;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.*;

public final class NetworkSelfTest {
 private static final char[] TEST_PASSWORD="fixture-only".toCharArray();
 private static final Network LOCAL=network(6000);
 private static final byte[] PAYLOAD=new byte[270123];
 private static final String VALID_GUIDE="<tv><channel id=\"fixture\"><display-name>Fixture</display-name></channel></tv>";

 static{
  new Random(31).nextBytes(PAYLOAD);
 }

 public static void main(String[] args)throws Exception{
  Path work=Files.createTempDirectory("iptv-network-test-");
  InetSocketAddress local=new InetSocketAddress("127.0.0.1",0);
  HttpServer server=HttpServer.create(local,0);
  ExecutorService handlers=Executors.newCachedThreadPool();
  server.setExecutor(handlers);
  server.createContext("/fixed",exchange->reply(exchange,200,PAYLOAD,PAYLOAD.length));
  server.createContext("/chunked",exchange->reply(exchange,200,PAYLOAD,0));
  server.createContext("/partial",exchange->reply(exchange,206,new byte[]{'x'},1));
  server.createContext("/truncated",exchange->reply(exchange,200,new byte[2],512));
  server.createContext("/invalid-guide",exchange->reply(exchange,200,new byte[]{'x'},1));
  server.createContext("/header-guide",exchange->xmlGuide(exchange,200));
  server.createContext("/missing",exchange->reply(exchange,503,new byte[0],-1));
  server.createContext("/slow",NetworkSelfTest::slow);
  server.createContext("/panel/xmltv.php",NetworkSelfTest::xtream);
  server.start();
  try{
   String base="http://127.0.0.1:"+server.getAddress().getPort();
   downloads(work,base);
   timeAndCancellation(work,base);
   guideCache(work,base);
   projectGuide(work);
   cleanOrphanedGuides(work);
   tlsMismatch(work,local);
   System.out.println("NetworkSelfTest OK");
  }finally{
   server.stop(0);
   handlers.shutdownNow();
   try(java.util.stream.Stream<Path> paths=Files.walk(work)){
    for(Path path:paths.sorted(Comparator.reverseOrder()).toArray(Path[]::new))Files.deleteIfExists(path);
   }
  }
 }

 private static void downloads(Path work,String base)throws Exception{
  File target=work.resolve("download.m3u").toFile();
  IOException blocked=expect(IOException.class,()->Network.download(base+"/fixed",target,PAYLOAD.length));
  check(blocked.getMessage().contains("red local"),"production validation should reject loopback");
  noTemporaryFiles(work);
  List<Integer> percentages=Collections.synchronizedList(new ArrayList<>());
  download(LOCAL,base+"/fixed",target,PAYLOAD.length,(percent,text)->percentages.add(percent));
  check(Arrays.equals(PAYLOAD,Files.readAllBytes(target.toPath())),"fixed-size payload differs");
  check(percentages.get(0)==0&&percentages.get(percentages.size()-1)==100,"missing progress boundaries");
  download(LOCAL,base+"/chunked",target,PAYLOAD.length,(p,t)->{});
  check(Arrays.equals(PAYLOAD,Files.readAllBytes(target.toPath())),"chunked payload differs");
  IOException tooBig=expect(IOException.class,()->download(LOCAL,base+"/chunked",target,PAYLOAD.length-1,(p,t)->{}));
  check(tooBig.getMessage().contains("tamaño"),"chunked body did not enforce real size");
  expect(IOException.class,()->download(LOCAL,base+"/fixed",target,PAYLOAD.length-1,(p,t)->{}));
  expect(IOException.class,()->download(LOCAL,base+"/partial",target,PAYLOAD.length,(p,t)->{}));
  expect(IOException.class,()->download(LOCAL,base+"/truncated",target,PAYLOAD.length,(p,t)->{}));
  check(Arrays.equals(PAYLOAD,Files.readAllBytes(target.toPath())),"failed transfer replaced destination");
  noTemporaryFiles(work);
 }

 private static void timeAndCancellation(Path work,String base)throws Exception{
  File target=work.resolve("slow.m3u").toFile();
  long start=System.nanoTime();
  IOException timeout=expect(IOException.class,()->download(network(350),base+"/slow",target,100000,(p,t)->{}));
  check(timeout.getMessage().contains("tiempo máximo"),"slow stream did not hit total timeout");
  check(System.nanoTime()-start<TimeUnit.SECONDS.toNanos(2),"slow stream exceeded total timeout");
  check(!target.exists(),"timeout published a partial file");

  CountDownLatch reading=new CountDownLatch(1);
  AtomicReference<Throwable> failure=new AtomicReference<>();
  Thread caller=background(()->{
   try{download(LOCAL,base+"/slow",target,100000,(p,t)->reading.countDown());}
   catch(Throwable error){failure.set(error);}
  });
  check(reading.await(5,TimeUnit.SECONDS),"download did not reach streaming");
  caller.interrupt();
  caller.join(2000);
  check(!caller.isAlive()&&failure.get() instanceof InterruptedIOException,"download did not propagate cancellation");
  check(!target.exists(),"cancelled download published a partial file");
  noTemporaryFiles(work);
 }

 private static void guideCache(Path work,String base)throws Exception{
  File cache=Files.createDirectory(work.resolve("cache")).toFile();
  Core.Config config=new Core.Config();
  config.sources.clear();
  Core.Source missing=new Core.Source("missing","Servidor caído",base+"/missing");
  Core.Source invalid=new Core.Source("invalid","XML incorrecto",base+"/invalid-guide");
  Core.Source corrupt=new Core.Source("corrupt","Caché dañada",base+"/missing");
  config.sources.add(missing);
  config.sources.add(invalid);
  config.sources.add(corrupt);
  Path first=staleGuide(cache,missing);
  Path second=staleGuide(cache,invalid);
  Files.writeString(staleGuide(cache,corrupt),"x");
  String headerUrl=base+"/header-guide";
  Core.Playlist playlist=playlist("#EXTM3U url-tvg=\""+headerUrl+"\" x-tvg-url=\""+base+"/missing,"+headerUrl+"\"");
  List<String> statuses=new ArrayList<>();
  String derived=Network.xtreamGuide(base+"/panel/get.php?username=u%2B1&password=p%26q&type=m3u_plus&output=ts");
  List<Core.Guide> guides=guides(config,playlist,derived,
                                cache,(p,t)->{},statuses);
  try{
   check(guides.size()==4,"expected two cached guides, one header guide and one derived XMLTV guide");
   check(config.sources.equals(Arrays.asList(missing,invalid,corrupt)),"source discovery changed stored configuration");
   check(guides.get(0).source.url.equals(headerUrl)&&guides.get(0).ids.containsKey("fixture"),
         "header guide did not come from fixture");
   check(guides.get(1).ids.containsKey("fixture"),"derived guide did not come from fixture");
   check(statuses.stream().filter(s->s.contains("Se usó la copia local")).count()==2,"missing fallback reports");
   check(statuses.stream().anyMatch(s->s.contains("La copia local no es una guía XMLTV válida")),
         "missing invalid cache report");
   check(statuses.stream().noneMatch(s->s.contains("p%26q")||s.contains(base)),"status exposed a source URL");
   check(Files.readString(first).equals(VALID_GUIDE)&&Files.readString(second).equals(VALID_GUIDE),"failed update replaced stable cache");
  }finally{Core.cleanupGuides(guides);}
  noTemporaryFiles(cache.toPath());

  Core.Source repairedFresh=new Core.Source("fresh-repair","Copia reciente dañada",base+"/header-guide");
  Path freshPath=staleGuide(cache,repairedFresh);Files.writeString(freshPath,"x");Files.setLastModifiedTime(freshPath,FileTime.fromMillis(System.currentTimeMillis()));
  config.sources.clear();config.sources.add(repairedFresh);
  List<Core.Guide> repaired=guides(config,playlist("#EXTM3U"),"",cache,(p,t)->{},new ArrayList<>());
  try{check(repaired.size()==1&&repaired.get(0).ids.containsKey("fixture")&&Files.readString(freshPath).equals(VALID_GUIDE),"fresh corrupt cache was not renewed");}finally{Core.cleanupGuides(repaired);}

  config.sources.clear();
  Core.Source stalled=new Core.Source("slow","Guía lenta",base+"/slow");
  config.sources.add(missing);
  config.sources.add(stalled);
  Path saved=staleGuide(cache,stalled);
  CountDownLatch reading=new CountDownLatch(1);
  AtomicReference<Throwable> failure=new AtomicReference<>();
  List<String> cancelledStatuses=new ArrayList<>();
  Thread caller=background(()->{
   try{
    Core.cleanupGuides(guides(config,playlist("#EXTM3U"),"",cache,
     (p,text)->{if(text.startsWith("Descargando"))reading.countDown();},cancelledStatuses));
   }catch(Throwable error){failure.set(error);}
  });
  check(reading.await(5,TimeUnit.SECONDS),"guide did not start refreshing");
  caller.interrupt();
  caller.join(2000);
  check(!caller.isAlive()&&failure.get() instanceof InterruptedIOException,"guide used cache instead of propagating cancellation");
  check(cancelledStatuses.size()==1&&cancelledStatuses.get(0).contains(missing.name)&&
        Files.readString(saved).equals(VALID_GUIDE),"cancellation changed guide cache or status");
  noTemporaryFiles(cache.toPath());
 }

 private static void projectGuide(Path work)throws Exception{
  Path first=Files.createDirectory(work.resolve("first-project"));
  Path second=Files.createDirectory(work.resolve("reapplied-project"));
  Path external=Files.createDirectory(work.resolve("imported-project"));
  Path newer=Files.createDirectory(work.resolve("renewed-project"));
  Path origin=first.resolve("origen.m3u");
  Files.writeString(origin,"#EXTM3U\n#EXTINF:-1,Unrelated fixture name\nhttps://media.invalid/live\n");
  String address="https://guide.invalid/panel/get.php?username=u%2B1&password=p%26q&type=m3u_plus";
  String expected="https://guide.invalid/panel/xmltv.php?username=u%2B1&password=p%26q";
  String saved=Network.projectGuide(address,null,null,first.toFile());
  String restored=Network.projectGuide("",origin.toFile(),first.toFile(),second.toFile());
  check(expected.equals(saved)&&saved.equals(restored),"reapplying lost the derived guide");
  check(saved.equals(Files.readString(first.resolve(".guia-xtream")))&&
        saved.equals(Files.readString(second.resolve(".guia-xtream"))),"projects did not persist only the guide URL");
  check(Network.projectGuide("",work.resolve("external.m3u").toFile(),first.toFile(),external.toFile()).isEmpty()&&
        !Files.exists(external.resolve(".guia-xtream")),"external file inherited a previous guide");
  String renewed=Network.projectGuide(address.replace("guide.invalid","other.invalid"),origin.toFile(),
                                      first.toFile(),newer.toFile());
  check(renewed.equals(expected.replace("guide.invalid","other.invalid")),"new URL inherited a previous guide");

  Core.Config config=new Core.Config();
  config.sources.clear();
  config.downloadGuides=false;
  Core.Playlist parsed=Streaming.read(origin.toFile(),null);
  Core.Source source=Network.guideSources(config,parsed,saved).get(0);
  check(source.id.equals(Network.guideSources(config,parsed,restored).get(0).id)&&config.sources.isEmpty(),
        "guide identity changed or was added to the stored configuration");
  config.epgOverrides.put(Core.key("Unrelated fixture name"),new Core.Assignment(source.id,"fixture"));
  File cache=Files.createDirectory(work.resolve("project-guide-cache")).toFile();
  staleGuide(cache,source);
  List<Core.Guide> guides=guides(config,parsed,restored,cache,(p,t)->{},new ArrayList<>());
  try{
   Core.Result result=Core.analyze(parsed,config,guides);
   check(result.rows.size()==1&&result.rows.get(0).id.equals("fixture"),"reapplied guide lost the manual assignment");
   Path resultDir=second.resolve("resultado");
   Streaming.write(parsed,result,config,resultDir.toFile(),null);
   check(!Files.exists(resultDir.resolve(".guia-xtream"))&&Files.mismatch(origin,resultDir.resolve("lista-original.m3u"))==-1,
         "project metadata entered the export directory or changed the original");
  }finally{Core.cleanupGuides(guides);}

  Path metadata=first.resolve(".guia-xtream");
  Files.writeString(metadata,expected+"x".repeat(16*1024));
  check(Network.projectGuide("",origin.toFile(),first.toFile(),external.toFile()).isEmpty(),"oversized metadata was read");
  Files.writeString(metadata,"file:///not-a-guide/xmltv.php?username=u&password=p");
  check(Network.projectGuide("",origin.toFile(),first.toFile(),external.toFile()).isEmpty(),"invalid metadata was restored");
 }

 private static void cleanOrphanedGuides(Path work)throws IOException{
  Path cache=Files.createDirectory(work.resolve("orphaned-guides"));
  List<String> orphaned=Arrays.asList("descarga-123.tmp","guia-123.tmp","taller-programmes-123.bin");
  List<String> preserved=Arrays.asList("origen-key.xml.gz","guia-local.xml","otro.tmp","taller-programmes-local.xml");
  for(String name:orphaned)Files.createFile(cache.resolve(name));
  for(String name:preserved)Files.createFile(cache.resolve(name));
  Path subdirectory=Files.createDirectory(cache.resolve("guia-folder.tmp"));
  Files.createFile(subdirectory.resolve("descarga-456.tmp"));
  Network.cleanupTemporaryGuides(cache.toFile());
  for(String name:orphaned)check(!Files.exists(cache.resolve(name)),"orphaned guide temporary file remained");
  for(String name:preserved)check(Files.isRegularFile(cache.resolve(name)),"guide cache cleanup removed a stable file");
  check(Files.isRegularFile(subdirectory.resolve("descarga-456.tmp")),"guide cache cleanup entered a subdirectory");
 }

 private static void tlsMismatch(Path work,InetSocketAddress local)throws Exception{
  Path keystore=work.resolve("fixture.p12");
  String tools=Path.of(System.getProperty("java.home"),"bin","keytool").toString();
  Process generator=new ProcessBuilder(tools,"-genkeypair","-noprompt","-alias","fixture","-keyalg","RSA",
    "-storetype","PKCS12","-keystore",keystore.toString(),"-storepass",new String(TEST_PASSWORD),
    "-dname","CN=fixture.invalid","-ext","SAN=dns:fixture.invalid","-validity","2")
    .redirectErrorStream(true).start();
  check(generator.waitFor(15,TimeUnit.SECONDS)&&generator.exitValue()==0,"could not generate TLS fixture");
  KeyStore keys=KeyStore.getInstance("PKCS12");
  try(InputStream input=Files.newInputStream(keystore)){keys.load(input,TEST_PASSWORD);}
  KeyManagerFactory managers=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
  managers.init(keys,TEST_PASSWORD);
  SSLContext serverContext=SSLContext.getInstance("TLS");
  serverContext.init(managers.getKeyManagers(),null,null);
  TrustManagerFactory trust=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
  trust.init(keys);
  SSLContext clientContext=SSLContext.getInstance("TLS");
  clientContext.init(null,trust.getTrustManagers(),null);

  HttpsServer server=HttpsServer.create(local,0);
  server.setHttpsConfigurator(new HttpsConfigurator(serverContext));
  server.createContext("/guide",exchange->reply(exchange,200,PAYLOAD,PAYLOAD.length));
  SSLSocketFactory previous=HttpsURLConnection.getDefaultSSLSocketFactory();
  server.start();
  HttpsURLConnection.setDefaultSSLSocketFactory(clientContext.getSocketFactory());
  try{
   String base="https://login:fixture-secret@127.0.0.1:"+server.getAddress().getPort();
   File target=work.resolve("tls.xml").toFile();
   IOException badHost=expect(IOException.class,()->download(LOCAL,base+"/guide?password=fixture-secret",target,
                                                               PAYLOAD.length,(p,t)->{}));
   check(badHost.getMessage().contains("certificado HTTPS")&&!badHost.getMessage().contains("fixture-secret")&&
         badHost.getCause()==null&&!target.exists(),"TLS hostname mismatch was not rejected with a safe message");
  }finally{
   HttpsURLConnection.setDefaultSSLSocketFactory(previous);
   server.stop(0);
  }
  noTemporaryFiles(work);
 }

 private static Core.Playlist playlist(String header){
  Core.Playlist result=new Core.Playlist();
  result.prefix=header+"\r\n";
  return result;
 }

 private static Path staleGuide(File cache,Core.Source source)throws IOException{
  Path path=cache.toPath().resolve(source.id+'-'+Core.sha(source.url).substring(0,16)+".xml.gz");
  Files.writeString(path,VALID_GUIDE);
  Files.setLastModifiedTime(path,FileTime.fromMillis(1000));
  return path;
 }

 private static void xtream(HttpExchange exchange)throws IOException{
  boolean matches="username=u%2B1&password=p%26q".equals(exchange.getRequestURI().getRawQuery());
  xmlGuide(exchange,matches?200:400);
 }

 private static void xmlGuide(HttpExchange exchange,int code)throws IOException{
  byte[] body=VALID_GUIDE.getBytes(StandardCharsets.UTF_8);
  reply(exchange,code,body,body.length);
 }

 private static void reply(HttpExchange exchange,int code,byte[] body,long responseLength)throws IOException{
  try(HttpExchange request=exchange){
   request.sendResponseHeaders(code,responseLength);
   if(responseLength>=0)request.getResponseBody().write(body);
  }
 }

 private static void slow(HttpExchange exchange)throws IOException{
  try(HttpExchange request=exchange){
   request.sendResponseHeaders(200,0);
   OutputStream out=request.getResponseBody();
   for(int i=0;i<50;i++){
    out.write('x');
    out.flush();
    try{Thread.sleep(60);}
    catch(InterruptedException e){Thread.currentThread().interrupt();return;}
   }
  }
 }

 private static void noTemporaryFiles(Path dir)throws Exception{
  long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);
  do{
   try(java.util.stream.Stream<Path> paths=Files.list(dir)){
    if(paths.noneMatch(p->p.getFileName().toString().endsWith(".tmp")||
                         p.getFileName().toString().startsWith("taller-programmes-")))return;
   }
   Thread.sleep(25);
  }while(System.nanoTime()<deadline);
  throw new AssertionError("download temporary files remained");
 }

 private static Thread background(Runnable task){
  Thread thread=new Thread(task);
  thread.setDaemon(true);
  thread.start();
  return thread;
 }

 private static Network network(long timeout){
  try{
   Constructor<Network> ctor=Network.class.getDeclaredConstructor(boolean.class,long.class);
   ctor.setAccessible(true);
   return ctor.newInstance(true,timeout);
  }catch(ReflectiveOperationException e){throw new AssertionError(e);}
 }

 private static void download(Network network,String url,File file,long max,Network.Progress progress)throws Exception{
  invoke(network,"downloadFile",new Class<?>[]{String.class,File.class,long.class,Network.Progress.class},url,file,max,progress);
 }

 @SuppressWarnings("unchecked")
 private static List<Core.Guide> guides(Core.Config config,Core.Playlist playlist,String derivedGuide,File cache,
                                         Network.Progress progress,List<String> statuses)throws Exception{
  return (List<Core.Guide>)invoke(LOCAL,"collectGuides",new Class<?>[]{Core.Config.class,Core.Playlist.class,
   String.class,File.class,Network.Progress.class,List.class},config,playlist,derivedGuide,cache,progress,statuses);
 }

 private static Object invoke(Network network,String method,Class<?>[] signature,Object... args)throws Exception{
  Method entry=Network.class.getDeclaredMethod(method,signature);
  entry.setAccessible(true);
  try{return entry.invoke(network,args);}
  catch(InvocationTargetException e){
   Throwable cause=e.getCause();
   if(cause instanceof Exception)throw (Exception)cause;
   throw (Error)cause;
  }
 }

 private interface Action { void run()throws Exception; }
 private static <T extends Exception> T expect(Class<T> expected,Action action)throws Exception{
  try{action.run();}
  catch(Exception e){
   if(expected.isInstance(e))return expected.cast(e);
   throw e;
  }
  throw new AssertionError("expected "+expected.getSimpleName());
 }

 private static void check(boolean condition,String message){
  if(!condition)throw new AssertionError(message);
 }
}
