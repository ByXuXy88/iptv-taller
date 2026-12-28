package es.xuxym.iptvtaller;
import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.*;

public final class StreamingSelfTest {
 static void require(boolean good,String what){if(!good)throw new AssertionError(what);}
 static String entry(String name,String group,String url){return "#EXTINF:-1 tvg-id=\"ext\" group-title=\""+group+"\","+name+"\r\n#EXTVLCOPT:http-user-agent=Taller test\r\n"+url+"\r\n";}
 static Core.Result prepare(File input,Core.Config config,File output)throws Exception{Core.Playlist p=Streaming.read(input,null);Core.Result r=Core.analyze(p,config,Collections.emptyList());Streaming.write(p,r,config,output,null);return r;}
 public static void main(String[] args)throws Exception{
  File root=Files.createTempDirectory("taller-stream-tests-").toFile();Core.Config config=new Core.Config();
  String text="\uFEFF#EXTM3U catchup=\"default\"\r\n"+entry("La 1 HD","TDT","https://example.invalid/live/u/private/1.ts")+entry("La 1 HD","TDT","https://example.invalid/live/u/private/2.ts")+entry("M+ LaLiga Full HD","Deportes","https://example.invalid/live/u/private/3.ts")+entry("Film","PLC-Cine","https://example.invalid/movie/u/private/4.mp4")+entry("Serie S01E01","SRS-Series","https://example.invalid/series/u/private/5.mkv");
  File input=new File(root,"in.m3u");Files.writeString(input.toPath(),text,StandardCharsets.UTF_8);Core.Playlist legacy=Core.parse(text.getBytes(StandardCharsets.UTF_8));Core.Result old=Core.analyze(legacy,config,Collections.emptyList());File oldDir=new File(root,"legacy");Core.write(legacy,old,config,oldDir);
  Core.Playlist streamed=Streaming.read(input,null);require(streamed.records.size()==3&&streamed.inputRecords==5&&streamed.bytes==null,"retain only live entries");Core.Result result=prepare(input,config,new File(root,"stream"));
  for(String name:new String[]{"lista-preparada.m3u","lista-directos.m3u","favoritos-futbol.m3u","lista-original.m3u"})require(Arrays.equals(Files.readAllBytes(new File(oldDir,name).toPath()),Files.readAllBytes(new File(root,"stream/"+name).toPath())),"legacy equivalence "+name);
  require(result.movies==1&&result.series==1&&result.vod==2,"movie and series totals");
  File noEol=new File(root,"no-eol.m3u");String finalRaw=entry("Film","PLC-Cine","https://example.invalid/movie/private.mp4").replaceFirst("\\r\\n$","");Files.writeString(noEol.toPath(),"#EXTM3U\r\n"+finalRaw);prepare(noEol,config,new File(root,"no-eol-out"));try(Streaming.Entries reader=new Streaming.Entries(new File(root,"no-eol-out/lista-preparada.m3u"))){require(reader.next().raw.equals(finalRaw),"exact final VOD without EOL");}
  config.excludedNames.add(Core.key("Film"));Core.Result excluded=prepare(input,config,new File(root,"excluded"));require(excluded.movies==0&&excluded.series==1&&excluded.removedCount==1,"saved VOD name rules");
  config.includeVod=false;Core.Result light=prepare(input,config,new File(root,"light"));require(light.vod==0&&light.removedCount==2,"saved live-only rule");
  Thread.currentThread().interrupt();boolean cancelled=false;try{Streaming.read(input,null);}catch(InterruptedIOException expected){cancelled=true;}finally{Thread.interrupted();}require(cancelled,"cancellation checkpoint");require(new File(root,"stream/lista-preparada.m3u").isFile(),"previous result preserved");
  Files.writeString(new File(root,"empty.m3u").toPath(),"#EXTM3U\n");boolean rejected=false;try{Streaming.read(new File(root,"empty.m3u"),null);}catch(IOException expected){rejected=true;}require(rejected,"empty input rejected");
  File vodOnly=new File(root,"vod-only.m3u");Files.writeString(vodOnly.toPath(),"#EXTM3U\n"+entry("Movie","PLC-Cine","https://example.invalid/movie/a.mp4"));config.includeVod=true;require(prepare(vodOnly,config,new File(root,"vod-out")).movies==1,"empty live export supported");
  if(args.length>0&&args[0].equals("--scale")){
   File big=new File(root,"scale.m3u");int total=278192,live=3971;
   try(Writer out=Streaming.writer(big)){out.write("#EXTM3U\r\n");for(int i=0;i<total;i++)out.write(entry(i<live?"Canal "+i+" HD":"Título "+i+" S01E01",i<live?"TDT":"SRS-Series",i<live?"https://example.invalid/live/u/private/"+i+".ts":"https://example.invalid/series/username-private/password-private/"+i+".mkv?option=preserved&padding=012345678901234567890123456789012345678901234567890123456789"));}
   Core.Config scale=new Core.Config();scale.removeLoops=false;long started=System.nanoTime();Core.Result scaled=prepare(big,scale,new File(root,"scale-out"));require(scaled.live==live&&scaled.vod==total-live&&scaled.series==total-live,"full scale counts");require(scaled.rows.size()==live,"no VOD row accumulation");require(Streaming.hash(big).equals(Streaming.hash(new File(root,"scale-out/lista-original.m3u"))),"scale original digest");System.out.println("SCALE entries="+total+" bytes="+big.length()+" live="+scaled.live+" series="+scaled.series+" elapsedMs="+(System.nanoTime()-started)/1000000+" maxHeap="+Runtime.getRuntime().maxMemory());
  }
  System.out.println("StreamingSelfTest OK");Streaming.deleteAttempt(root);
 }
}
