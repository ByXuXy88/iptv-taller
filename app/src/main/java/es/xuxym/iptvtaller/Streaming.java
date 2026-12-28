package es.xuxym.iptvtaller;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/** File-backed playlist pipeline. Only live records participate in sorting/matching. */
public final class Streaming {
 public static final long MAX_INPUT=100L*1024*1024;
 static final int MAX_RECORD=1024*1024,MAX_LIVE=25000;
 static void check()throws InterruptedIOException{if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Preparación cancelada.");}
 static void update(Core.Progress p,int value,String text)throws IOException{check();if(p!=null)p.show(value,text);}

 /** Retains original line endings, including a final line without a newline. */
 public static final class Entries implements Closeable {
  private final Reader in;private String lookahead;private int pushed=-1,index;public final String prefix;
  public Entries(File file)throws IOException {this(file,false);}
  Entries(File file,boolean allowEmpty)throws IOException {
   if(file.length()>MAX_INPUT)throw new IOException("La lista supera el límite de 100 MiB.");
   in=new BufferedReader(new InputStreamReader(new FileInputStream(file),StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)),65536);
   StringBuilder head=new StringBuilder();
   try {String line;while((line=line())!=null){if(line.startsWith("#EXTINF:")){lookahead=line;break;}head.append(line);if(head.length()>MAX_RECORD)throw new IOException("La cabecera M3U supera el límite permitido.");}
    prefix=head.toString();if(!prefix.matches("(?s)^\\uFEFF?#EXTM3U(?:\\s.*|$)"))throw new IOException("El archivo no empieza por una cabecera M3U.");
    if(lookahead==null&&!allowEmpty)throw new IOException("La lista no contiene canales EXTINF.");
   }catch(IOException|RuntimeException e){in.close();throw e;}
  }
  private int character()throws IOException{if(pushed>=0){int c=pushed;pushed=-1;return c;}return in.read();}
  private String line()throws IOException{check();StringBuilder b=new StringBuilder();int ch;while((ch=character())>=0){b.append((char)ch);if(b.length()>MAX_RECORD)throw new IOException("Una línea de la lista supera el límite permitido.");if(ch=='\n')break;if(ch=='\r'){int next=character();if(next=='\n')b.append('\n');else pushed=next;break;}}return b.length()==0?null:b.toString();}
  public Core.Record next()throws IOException{
   check();if(lookahead==null)return null;StringBuilder block=new StringBuilder(lookahead);lookahead=null;String line;
   while((line=line())!=null){if(line.startsWith("#EXTINF:")){lookahead=line;break;}block.append(line);if(block.length()>MAX_RECORD)throw new IOException("Un registro de la lista supera el límite permitido.");}
   return Core.record(block.toString(),index++);
  }
  @Override public void close()throws IOException{in.close();}
 }
 public static String hash(File f)throws IOException{try(InputStream in=new BufferedInputStream(new FileInputStream(f))){MessageDigest md=digest();byte[] b=new byte[65536];int n;while((n=in.read(b))>=0){check();md.update(b,0,n);}return hex(md.digest());}}
 static MessageDigest digest(){try{return MessageDigest.getInstance("SHA-256");}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
 static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format(Locale.ROOT,"%02x",v&255));return s.toString();}
 static void fingerprint(MessageDigest d,String text){byte[] b=text.getBytes(StandardCharsets.UTF_8);d.update(new byte[]{(byte)(b.length>>>24),(byte)(b.length>>>16),(byte)(b.length>>>8),(byte)b.length});d.update(b);}
 public static Core.Playlist read(File file,Core.Progress progress)throws IOException{
  Core.Playlist p=new Core.Playlist();p.inputFile=file;
  try(Entries entries=new Entries(file)){p.prefix=entries.prefix;Core.Record r;while((r=entries.next())!=null){if(p.eol==null)p.eol=r.eol;p.inputRecords++;if(r.kind.equals("live")){if(p.records.size()>=MAX_LIVE)throw new IOException("La lista supera el límite de 25.000 directos para ordenar en este dispositivo.");p.records.add(r);}if(p.inputRecords%2048==0)update(progress,8,"Leyendo la lista · "+p.inputRecords+" entradas");}}
  p.sha=hash(file);update(progress,10,"Original guardado · "+p.inputRecords+" entradas");return p;
 }
 static Writer writer(File file)throws IOException{return new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file),StandardCharsets.UTF_8),65536);}
 public static void copy(InputStream in,File target,long max)throws IOException{
  try(InputStream source=in;OutputStream out=new BufferedOutputStream(new FileOutputStream(target))){byte[] b=new byte[65536];long size=0;int n;while((n=source.read(b))!=-1){check();size+=n;if(size>max)throw new IOException("El archivo supera el límite permitido.");out.write(b,0,n);}}
  catch(IOException e){target.delete();throw e;}
 }
 static String vodRemoval(Core.Record r,Core.Config c){if(!c.includeVod)return "Catálogo bajo demanda excluido";if(c.excludedNames.contains(Core.key(r.name)))return "Exclusión de tu perfil";return "";}
 static void block(Writer w,String value,String eol)throws IOException{w.write(value);if(!value.endsWith("\n")&&!value.endsWith("\r"))w.write(eol);}
 static List<String> sources(Core.Result r,Core.Config c){Set<String> used=new HashSet<>(),urls=new LinkedHashSet<>();for(Core.Channel ch:r.bindings.values()){used.add(ch.source);if(Core.http(ch.sourceUrl))urls.add(ch.sourceUrl);}for(Core.Source s:c.sources)if(s.enabled&&used.contains(s.id)&&Core.http(s.url))urls.add(s.url);return new ArrayList<>(urls);}
 public static void write(Core.Playlist p,Core.Result r,Core.Config c,File dir,Core.Progress progress)throws Exception{
  if(p.inputFile==null)throw new IOException("Falta la copia original de la lista.");
  if(dir.exists()||!dir.mkdirs())throw new IOException("No se pudo crear un resultado nuevo.");
  copy(new FileInputStream(p.inputFile),new File(dir,"lista-original.m3u"),MAX_INPUT);
  List<String> urls=sources(r,c);String header=Core.epgHeader(p.prefix,urls);
  MessageDigest expectedVod=digest();long keptVod=0;int removedVod=0;r.vod=0;r.movies=0;r.series=0;
  r.removedVodFile=new File(dir,".retirados-vod.tmp");
  try(Writer complete=writer(new File(dir,"lista-preparada.m3u"));Writer live=writer(new File(dir,"lista-directos.m3u"));DataOutputStream removed=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(r.removedVodFile)))){
   complete.write(header);live.write(header);
   boolean separator=false;
   for(Core.Row row:r.rows){check();String rendered=Core.render(row);if(separator)complete.write(p.eol);complete.write(rendered);separator=!rendered.endsWith("\n")&&!rendered.endsWith("\r");block(live,rendered,p.eol);}
   try(Entries entries=new Entries(p.inputFile)){Core.Record record;long count=0;while((record=entries.next())!=null){if(++count%2048==0)update(progress,78+(int)(count*8/Math.max(1,p.inputRecords)),"Escribiendo catálogo · "+count+" / "+p.inputRecords);if(record.kind.equals("live"))continue;String why=vodRemoval(record,c);if(!why.isEmpty()){removed.writeUTF(small(record.name));removed.writeUTF(small(record.group));removed.writeUTF(why);removedVod++;continue;}
     if(separator)complete.write(p.eol);complete.write(record.raw);separator=!record.raw.endsWith("\n")&&!record.raw.endsWith("\r");fingerprint(expectedVod,record.raw);keptVod++;r.vod++;if(record.kind.equals("series"))r.series++;else r.movies++;
   }}}
  r.removedCount=r.removed.size()+removedVod;
  try(Writer favorites=writer(new File(dir,"favoritos-futbol.m3u"))){favorites.write(Core.epgHeader("#EXTM3U"+p.eol,urls));for(Core.Favorite f:r.favorites){check();Core.Row row=new Core.Row(f.row.original);row.id=f.row.id;row.logo=f.row.logo;row.group="Favoritos fútbol";row.name=f.name;block(favorites,Core.render(row),p.eol);}}
  update(progress,88,"Verificando enlaces y opciones de reproducción…");
  verify(new File(dir,"lista-preparada.m3u"),r,expectedVod.digest(),keptVod,progress);
  verify(new File(dir,"lista-directos.m3u"),r,digest().digest(),0,progress);
  r.outputSha=hash(new File(dir,"lista-preparada.m3u"));
  writeGuide(r,new File(dir,"guia.xml"));update(progress,94,"Guardando informes y pendientes…");
 }
 static String small(String s){return s.length()>8000?s.substring(0,8000):s;}
 static void verify(File file,Core.Result r,byte[] expectedVod,long expectedCount,Core.Progress progress)throws IOException{
  MessageDigest actual=digest();int live=0;long vod=0;
  try(Entries entries=new Entries(file,true)){Core.Record record;while((record=entries.next())!=null){check();if(live<r.rows.size()){
    Core.Record before=r.rows.get(live++).original;if(!record.url.equals(before.url)||!Core.normalizedTail(record).equals(Core.normalizedTail(before)))throw new IOException("La verificación detectó un cambio en un enlace u opción.");
   }else{fingerprint(actual,record.raw);vod++;}
   if((live+vod)%2048==0)update(progress,90,"Verificando salida · "+(live+vod)+" entradas");
  }}
  if(live!=r.rows.size()||vod!=expectedCount||!Arrays.equals(expectedVod,actual.digest()))throw new IOException("La verificación detectó un cambio en el catálogo o en el número de entradas.");
 }
 static void writeGuide(Core.Result r,File file)throws IOException{
  try(Writer out=writer(file)){out.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<tv generator-info-name=\"IPTV Taller Android\">\n");Map<File,Set<String>> wanted=new LinkedHashMap<>();
   for(Core.Channel ch:r.bindings.values()){check();out.write(ch.xml+'\n');if(ch.programmeFile!=null)wanted.computeIfAbsent(ch.programmeFile,k->new HashSet<>()).add(ch.id);else for(String event:ch.programmes)out.write(event+'\n');}
   for(Map.Entry<File,Set<String>> group:wanted.entrySet())try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(group.getKey())))){
    while(true){check();String id;try{id=in.readUTF();}catch(EOFException end){break;}int size=in.readInt();if(size<0||size>MAX_RECORD)throw new IOException("La copia temporal de la guía no es válida.");byte[] b=new byte[size];in.readFully(b);if(group.getValue().contains(id)){out.write(new String(b,StandardCharsets.UTF_8));out.write('\n');}}
   }
   out.write("</tv>\n");
  }
 }
 public static void deleteAttempt(File dir)throws IOException{
  if(dir==null||!dir.exists())return;
  File[] children=dir.listFiles();if(children!=null)for(File f:children){if(Files.isSymbolicLink(f.toPath()))Files.delete(f.toPath());else if(f.isDirectory())deleteAttempt(f);else Files.deleteIfExists(f.toPath());}
  Files.deleteIfExists(dir.toPath());
 }
 private Streaming(){}
}
