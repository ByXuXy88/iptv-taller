package es.xuxym.iptvtaller;
import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.*;

public final class GuideSelfTest {
 static void require(boolean good,String text){if(!good)throw new AssertionError(text);}
 public static void main(String[] args)throws Exception{
  File dir=Files.createTempDirectory("taller-guide-tests-").toFile();File feed=new File(dir,"guide.xml");Core.Source source=new Core.Source("fixture","Fixture","https://example.invalid/guide.xml");long now=java.time.Instant.parse("2026-11-12T20:00:00Z").toEpochMilli();
  StringBuilder names=new StringBuilder("<tv><channel id=\"fixture\">");for(int i=0;i<48;i++)names.append("<display-name>Alias ").append(i).append("</display-name>");names.append("</channel>");
  String begin="<programme channel=\"fixture\" start=\"20261112190000 +0000\" stop=\"20261112210000 +0000\"><title>Boletín</title><desc>";String end="</desc></programme>";
  Files.writeString(feed.toPath(),names+begin+"Prueba"+end+"</tv>");Core.Guide guide=Core.readGuide(feed,source,now);
  require(guide.ids.get("fixture").names.size()==48,"legitimate feed aliases lost");require(guide.ids.get("fixture").programmes.isEmpty()&&guide.programmeFile.length()>0,"programmes accumulated in memory");
  Core.Playlist input=Core.parse(("#EXTM3U\n#EXTINF:-1 tvg-id=\"ext\",Alias 47\nhttps://example.invalid/live/demo/1.ts\n").getBytes(StandardCharsets.UTF_8));Core.Config config=new Core.Config();Core.Result result=Core.analyze(input,config,List.of(guide));require(result.guide==1,"last alias no longer matches");File out=new File(dir,"legacy");Core.write(input,result,config,out);require(Files.readString(new File(out,"guia.xml").toPath()).contains("<programme"),"legacy export lost spooled programmes");require(Files.readString(new File(out,"lista-preparada.m3u").toPath()).contains(source.url),"used guide URL missing");Core.cleanupGuides(List.of(guide));
  int room=Streaming.MAX_RECORD-(begin+end).getBytes(StandardCharsets.UTF_8).length;String payload="😀".repeat(room/4)+"x".repeat(room%4);Files.writeString(feed.toPath(),names+begin+payload+end+"</tv>");guide=Core.readGuide(feed,source,now);try(DataInputStream binary=new DataInputStream(new FileInputStream(guide.programmeFile))){require(binary.readUTF().equals("fixture")&&binary.readInt()==Streaming.MAX_RECORD,"UTF-8 byte limit does not match spool reader");}Core.cleanupGuides(List.of(guide));
  Files.writeString(feed.toPath(),names+begin+payload+"x"+end+"</tv>");boolean rejected=false;try{Core.readGuide(feed,source,now);}catch(IOException expected){rejected=true;}require(rejected,"oversize UTF-8 event accepted");
  try(Writer writer=Streaming.writer(feed)){writer.write("<tv>");String longName="n".repeat(1024);for(int i=0;i<8000;i++)writer.write("<channel id=\"channel"+i+"\"><display-name>"+longName+i+"</display-name></channel>");writer.write("</tv>");}
  rejected=false;try{Core.readGuide(feed,source,now);}catch(Core.GuideLimitException expected){rejected=true;}require(rejected,"metadata budget not enforced");
  require(Arrays.stream(Objects.requireNonNull(dir.listFiles())).noneMatch(f->f.getName().startsWith("taller-programmes-")),"failed guide left a spool");
  Streaming.deleteAttempt(dir);System.out.println("GuideSelfTest OK");
 }
}
