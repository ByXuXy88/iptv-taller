package es.xuxym.iptvtaller;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLPeerUnverifiedException;

final class Network {
 interface Progress { void show(int percent, String text); }

 private static final long GUIDE_MAX_BYTES=64L*1024*1024;
 private static final long TOTAL_GUIDE_METADATA=32L*1024*1024;
 private static final long CACHE_AGE_MS=86400000L;
 private static final int HEADER_GUIDE_LIMIT=8;
 private static final int PROJECT_GUIDE_MAX_BYTES=16*1024;
 private static final String PROJECT_GUIDE_FILE=".guia-xtream";
 private static final Network PRODUCTION=new Network(false, TimeUnit.MINUTES.toMillis(3));
 private static final Progress NO_PROGRESS=(percent,text)->{};
 private static final Executor DOWNLOADS=new ThreadPoolExecutor(0,4,30,TimeUnit.SECONDS,
  new SynchronousQueue<>(),task->{
   Thread worker=new Thread(task,"IPTV Taller descarga");
   worker.setDaemon(true);
   return worker;
  });
 private final boolean allowLoopback;
 private final long totalTimeoutMs;

 private Network(boolean allowLoopback,long totalTimeoutMs){
  this.allowLoopback=allowLoopback;
  this.totalTimeoutMs=totalTimeoutMs;
 }

 static boolean forbidden(InetAddress address){
  if(address.isAnyLocalAddress()||address.isLoopbackAddress()||address.isLinkLocalAddress()||
     address.isSiteLocalAddress()||address.isMulticastAddress())return true;
  byte[] bytes=address.getAddress();
  if(bytes.length==16)return (bytes[0]&0xfe)==0xfc;
  int first=bytes[0]&255,second=bytes[1]&255;
  return first==0||first>=224||first==100&&second>=64&&second<=127||first==169&&second==254;
 }

 static URL validate(String raw)throws IOException{
  return PRODUCTION.validateAddress(raw);
 }

 private URL validateAddress(String raw)throws IOException{
  URL url;
  try{url=new URL(raw);}
  catch(MalformedURLException e){throw new DownloadException("La dirección no es válida.");}
  if(!url.getProtocol().equals("http")&&!url.getProtocol().equals("https"))
   throw new DownloadException("Solo se admiten direcciones HTTP o HTTPS.");
  if(url.getHost().isEmpty())throw new DownloadException("La dirección no indica un servidor.");
  InetAddress[] addresses;
  try{addresses=InetAddress.getAllByName(url.getHost());}
  catch(UnknownHostException e){throw new DownloadException("No se encuentra el servidor.");}
  if(addresses.length==0)throw new DownloadException("No se encuentra el servidor.");
  for(InetAddress address:addresses)
   if(forbidden(address)&&!(allowLoopback&&address.isLoopbackAddress()))
    throw new DownloadException("La dirección apunta a una red local o reservada.");
  return url;
 }

 static void download(String raw,File dest,long max)throws IOException{
  download(raw,dest,max,NO_PROGRESS);
 }

 static void download(String raw,File dest,long max,Progress progress)throws IOException{
  PRODUCTION.downloadFile(raw,dest,max,progress);
 }

 private void downloadFile(String raw,File dest,long max,Progress progress)throws IOException{
  checkInterrupted();
  if(max<0)throw new DownloadException("El límite de descarga no es válido.");
  long deadline=System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(totalTimeoutMs);
  Path target=dest.toPath().toAbsolutePath();
  Path temporary=Files.createTempFile(target.getParent(),"descarga-",".tmp");
  AtomicBoolean cancelled=new AtomicBoolean();
  FutureTask<Void> transfer=new FutureTask<>(()->{
   try{
    copyResponse(raw,temporary,max,progress,deadline);
    return null;
   }finally{
    if(cancelled.get())deleteTemporary(temporary);
   }
  });
  try{
   DOWNLOADS.execute(transfer);
   transfer.get(remainingMillis(deadline),TimeUnit.MILLISECONDS);
   checkInterrupted();
   remainingMillis(deadline);
   publish(temporary,target);
   progress.show(100,"Descarga completada");
  }catch(InterruptedException e){
   Thread.currentThread().interrupt();
   throw cancelled();
  }catch(TimeoutException e){
   throw totalTimeout();
  }catch(RejectedExecutionException e){
   throw new DownloadException("Hay demasiadas descargas en curso.");
  }catch(ExecutionException e){
   checkInterrupted();
   Throwable cause=e.getCause();
   if(cause instanceof IOException)throw (IOException)cause;
   if(cause instanceof Error)throw (Error)cause;
   throw new DownloadException("No se pudo completar la descarga.");
  }finally{
   cancelled.set(true);
   transfer.cancel(true);
   deleteTemporary(temporary);
  }
 }

 private void copyResponse(String raw,Path temporary,long max,Progress progress,long deadline)throws IOException{
  String next=raw;
  try{
   for(int step=0;step<6;step++){
    checkInterrupted();
    remainingMillis(deadline);
    URL url=validateAddress(next);
    HttpURLConnection connection=(HttpURLConnection)url.openConnection();
    try{
     connection.setConnectTimeout(Math.min(20000,remainingMillis(deadline)));
     connection.setReadTimeout(Math.min(25000,remainingMillis(deadline)));
     connection.setInstanceFollowRedirects(false);
     connection.setRequestProperty("User-Agent","IPTV-Taller-Android/1.0");
     connection.setRequestProperty("Accept-Encoding","identity");
     String auth=url.getUserInfo();
     if(auth!=null){
      String decoded=URLDecoder.decode(auth.replace("+","%2B"),"UTF-8");
      connection.setRequestProperty("Authorization","Basic "+
        Base64.getEncoder().encodeToString(decoded.getBytes(StandardCharsets.UTF_8)));
     }
     int code=connection.getResponseCode();
     if(code==301||code==302||code==303||code==307||code==308){
      String location=connection.getHeaderField("Location");
      if(location==null)throw new DownloadException("El servidor redirige sin destino.");
      next=new URL(url,location).toString();
      continue;
     }
     if(code<200||code>=300)throw new DownloadException("El servidor respondió con HTTP "+code+".");
     if(code==206)throw new DownloadException("El servidor devolvió una descarga parcial.");
     long length=connection.getContentLengthLong();
     if(length>max)throw sizeLimit();
     progress.show(0,"Descargando…");
     try(InputStream in=connection.getInputStream();
         OutputStream out=Files.newOutputStream(temporary,StandardOpenOption.WRITE,
                                                StandardOpenOption.TRUNCATE_EXISTING)){
      byte[] buffer=new byte[65536];
      long size=0,lastUpdate=System.nanoTime();
      while(true){
       checkInterrupted();
       remainingMillis(deadline);
       int count=in.read(buffer);
       if(count<0)break;
       if(count>max-size)throw sizeLimit();
       out.write(buffer,0,count);
       size+=count;
       long now=System.nanoTime();
       if(now-lastUpdate>=TimeUnit.MILLISECONDS.toNanos(150)){
        progress.show(length>0?Math.min(99,(int)(100.0*size/length)):0,
                      "Descargando… "+size/1024+" KiB");
        lastUpdate=now;
       }
      }
      if(length>=0&&size!=length)throw new DownloadException("La descarga quedó incompleta.");
     }
     return;
    }finally{
     connection.disconnect();
    }
   }
   throw new DownloadException("El servidor redirige demasiadas veces.");
  }catch(SSLPeerUnverifiedException|SSLHandshakeException e){
   throw new DownloadException("No se pudo verificar el certificado HTTPS del servidor.");
  }catch(SocketTimeoutException e){
   throw new DownloadException("El servidor tardó demasiado en responder.");
  }catch(DownloadException e){
   throw e;
  }catch(InterruptedIOException e){
   throw cancelled();
  }catch(IOException|IllegalArgumentException|SecurityException e){
   throw new DownloadException("No se pudo descargar el archivo del servidor.");
  }
 }

 private static void publish(Path temporary,Path target)throws IOException{
  try{Files.move(temporary,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
  catch(AtomicMoveNotSupportedException e){Files.move(temporary,target,StandardCopyOption.REPLACE_EXISTING);}
 }

 private static void deleteTemporary(Path path){
  try{Files.deleteIfExists(path);}
  catch(IOException ignored){}
 }

 private static int remainingMillis(long deadline)throws DownloadException{
  long nanos=deadline-System.nanoTime();
  if(nanos<=0)throw totalTimeout();
  return (int)Math.min(Integer.MAX_VALUE,Math.max(1,TimeUnit.NANOSECONDS.toMillis(nanos)));
 }

 private static DownloadException totalTimeout(){return new DownloadException("La descarga superó el tiempo máximo.");}
 private static DownloadException sizeLimit(){return new DownloadException("La descarga supera el tamaño permitido.");}
 private static InterruptedIOException cancelled(){return new InterruptedIOException("Operación cancelada.");}

 private static void checkInterrupted()throws InterruptedIOException{
  if(Thread.currentThread().isInterrupted())throw cancelled();
 }

 private static void rethrowCancellation(Exception error)throws InterruptedIOException{
  for(Throwable cause=error;cause!=null;cause=cause.getCause()){
   if(cause instanceof InterruptedException){
    Thread.currentThread().interrupt();
    throw cancelled();
   }
   if(cause instanceof InterruptedIOException&&!(cause instanceof SocketTimeoutException))
    throw (InterruptedIOException)cause;
  }
  checkInterrupted();
 }

 static final class DownloadException extends IOException {
  DownloadException(String message){super(message);}
 }

 static List<Core.Guide> guides(Core.Config conf,Core.Playlist playlist,File cache,
                                Progress progress,List<String> statuses)throws Exception{
  return guides(conf,playlist,"",cache,progress,statuses);
 }

 static List<Core.Guide> guides(Core.Config conf,Core.Playlist playlist,String derivedGuide,
                                File cache,Progress progress,List<String> statuses)throws Exception{
  return PRODUCTION.collectGuides(conf,playlist,derivedGuide,cache,progress,statuses);
 }

 private List<Core.Guide> collectGuides(Core.Config conf,Core.Playlist playlist,String derivedGuide,
                                       File cache,Progress progress,List<String> statuses)throws Exception{
  checkInterrupted();
  Files.createDirectories(cache.toPath());
  List<Core.Source> sources=guideSources(conf,playlist,derivedGuide);
  List<Core.Guide> guides=new ArrayList<>();
  long memoryWeight=0;
  boolean complete=false;
  try{
   int enabled=sources.size(),index=0;
   for(Core.Source source:sources){
    checkInterrupted();
    int from=12+index*43/enabled;
    int to=12+(++index)*43/enabled;
    String label=source.name+" ("+index+"/"+enabled+")";
    progress.show(from,"Comprobando "+label);
    File file=new File(cache,source.id+'-'+Core.sha(source.url).substring(0,16)+".xml.gz");
    boolean fresh=file.isFile()&&System.currentTimeMillis()-file.lastModified()<CACHE_AGE_MS;
    long availableMetadata=TOTAL_GUIDE_METADATA-memoryWeight;
    Core.Guide guide=null;
    String warning="";
    if(fresh){
     try{guide=Core.readGuide(file,source,System.currentTimeMillis(),availableMetadata);}
     catch(Exception e){rethrowCancellation(e);fresh=false;warning="La copia reciente no era válida; se intentó renovarla.";}
    }
    if(conf.downloadGuides&&!fresh){
     try{
      guide=refreshGuide(source,file,availableMetadata,
                         (percent,text)->progress.show(from+(to-from)*percent/100,text+" · "+label));
      warning="";
     }catch(Exception e){
      rethrowCancellation(e);
      warning=e instanceof DownloadException||e instanceof Core.GuideLimitException?
              e.getMessage():"No se pudo actualizar la guía.";
     }
    }
    if(guide==null&&file.isFile()){
     checkInterrupted();
     try{
      guide=Core.readGuide(file,source,System.currentTimeMillis(),availableMetadata);
      if(!warning.isEmpty())warning+=" Se usó la copia local.";
     }
     catch(Exception e){
      rethrowCancellation(e);
      String cacheError=e instanceof Core.GuideLimitException?e.getMessage():"La copia local no es una guía XMLTV válida.";
      if(!warning.equals(cacheError))warning+=(warning.isEmpty()?"":" ")+cacheError;
     }
    }
    if(guide!=null){
     memoryWeight+=guide.memoryWeight;
     guides.add(guide);
     checkInterrupted();
     long current=guide.ids.values().stream().filter(channel->channel.events>0).count();
     statuses.add(source.name+": "+(current>0?"disponible ("+current+" canales)":"sin eventos vigentes")+
                  (warning.isEmpty()?"":". "+warning));
    }else{
     checkInterrupted();
     statuses.add(source.name+": no disponible. "+(warning.isEmpty()?"No hay una copia descargada.":warning));
    }
   }
   checkInterrupted();
   complete=true;
   return guides;
  }finally{
   if(!complete)Core.cleanupGuides(guides);
  }
 }

 private Core.Guide refreshGuide(Core.Source source,File file,long availableMetadata,Progress progress)throws Exception{
  Path temporary=Files.createTempFile(file.toPath().getParent(),"guia-",".tmp");
  Core.Guide guide=null;
  boolean published=false;
  try{
   downloadFile(source.url,temporary.toFile(),GUIDE_MAX_BYTES,progress);
   checkInterrupted();
   guide=Core.readGuide(temporary.toFile(),source,System.currentTimeMillis(),availableMetadata);
   checkInterrupted();
   publish(temporary,file.toPath());
   published=true;
   return guide;
  }finally{
   if(!published&&guide!=null)Core.cleanupGuides(Collections.singletonList(guide));
   deleteTemporary(temporary);
  }
 }

 static void cleanupTemporaryGuides(File directory){
  File[] files=directory.listFiles();
  if(files==null)return;
  for(File file:files){
   String name=file.getName();
   boolean temporary=name.endsWith(".tmp")&&(name.startsWith("descarga-")||name.startsWith("guia-"))
                     ||name.endsWith(".bin")&&name.startsWith("taller-programmes-");
   if(temporary&&Files.isRegularFile(file.toPath(),LinkOption.NOFOLLOW_LINKS))deleteTemporary(file.toPath());
  }
 }

 static String projectGuide(String address,File selected,File previousProject,File project)throws IOException{
  String guide="";
  if(!address.isEmpty())guide=xtreamGuide(address);
  else if(previousProject!=null&&new File(previousProject,"origen.m3u").equals(selected))
   guide=readProjectGuide(previousProject);
  byte[] bytes=guide.getBytes(StandardCharsets.UTF_8);
  if(bytes.length==0||bytes.length>PROJECT_GUIDE_MAX_BYTES||!isXtreamGuide(guide))return "";
  Files.write(new File(project,PROJECT_GUIDE_FILE).toPath(),bytes,StandardOpenOption.CREATE_NEW);
  return guide;
 }

 private static String readProjectGuide(File project){
  File metadata=new File(project,PROJECT_GUIDE_FILE);
  long size=metadata.length();
  if(size==0||size>PROJECT_GUIDE_MAX_BYTES||!metadata.isFile())return "";
  try(DataInputStream input=new DataInputStream(new FileInputStream(metadata))){
   byte[] bytes=new byte[(int)size];
   input.readFully(bytes);
   return input.read()==-1?new String(bytes,StandardCharsets.UTF_8):"";
  }catch(IOException ignored){return "";}
 }

 private static boolean isXtreamGuide(String raw){
  if(!Core.http(raw)||raw.chars().anyMatch(Character::isISOControl))return false;
  try{
   URL url=new URL(raw);
   return !url.getHost().isEmpty()&&url.getPath().endsWith("/xmltv.php")&&url.getQuery()!=null;
  }catch(MalformedURLException e){return false;}
 }

 static List<Core.Source> guideSources(Core.Config conf,Core.Playlist playlist,String derivedGuide){
  Set<String> known=new HashSet<>();
  List<Core.Source> sources=new ArrayList<>();
  for(Core.Source source:conf.sources)if(source.enabled)known.add(source.url);
  String header=playlist.prefix.split("\\r\\n|\\r|\\n",2)[0];
  for(String attr:new String[]{"url-tvg","x-tvg-url"})
   for(String candidate:Core.attr(header,attr).split(","))
    addOrigin(sources,known,candidate.trim(),HEADER_GUIDE_LIMIT);
  addOrigin(sources,known,derivedGuide,HEADER_GUIDE_LIMIT+1);
  for(Core.Source source:conf.sources)if(source.enabled)sources.add(source);
  return sources;
 }

 private static void addOrigin(List<Core.Source> sources,Set<String> known,String url,int limit){
  if(sources.size()<limit&&Core.http(url)&&known.add(url))
   sources.add(new Core.Source("origen-"+Core.sha(url).substring(0,12),"Guía de la lista "+(sources.size()+1),url));
 }

 static String xtreamGuide(String raw){
  if(raw==null||!Core.http(raw))return "";
  try{
   URL url=new URL(raw);
   String path=url.getPath();
   if(!path.substring(path.lastIndexOf('/')+1).equalsIgnoreCase("get.php")||url.getQuery()==null)return "";
   String username="",password="";
   for(String part:url.getQuery().split("&")){
    int separator=part.indexOf('=');
    if(separator<0||separator==part.length()-1)continue;
    String key=URLDecoder.decode(part.substring(0,separator),"UTF-8");
    if(key.equalsIgnoreCase("username")&&username.isEmpty())username=part.substring(separator+1);
    if(key.equalsIgnoreCase("password")&&password.isEmpty())password=part.substring(separator+1);
   }
   if(username.isEmpty()||password.isEmpty())return "";
   return new URL(url,"xmltv.php?username="+username+"&password="+password).toString();
  }catch(IOException|IllegalArgumentException e){return "";}
 }
}
