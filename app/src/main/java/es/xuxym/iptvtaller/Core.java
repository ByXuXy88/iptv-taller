package es.xuxym.iptvtaller;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.*;
import java.nio.file.*;
import java.security.*;
import java.text.Normalizer;
import java.time.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;
import javax.xml.parsers.*;
import org.xml.sax.*;
import org.xml.sax.ext.DefaultHandler2;

/** Motor sin dependencias Android: también se comprueba en una JVM normal. */
public final class Core {
 public interface Progress { void show(int percent,String text); }
 public static class Source { public String id,name,url; public boolean enabled=true; public Source(String i,String n,String u){id=i;name=n;url=u;} }
 public static class Assignment { public String source,id; public Assignment(String s,String i){source=s;id=i;} }
 public static class Config {
  public boolean removeLoops=true,removeExactDuplicates=true,organize=true,mergeGeneral=true,uniqueNames=true,repairEpg=true,completeLogos=true,includeVod=true,favorites=true,downloadGuides=true;
  public int maxAlternatives=2,maxAuxiliary=3;
  public Set<String> excludedGroups=new LinkedHashSet<>(),excludedNames=new HashSet<>(),loops=new HashSet<>();
  public Map<String,String> aliases=new LinkedHashMap<>(),logos=new HashMap<>(),logoOverrides=new HashMap<>();
  public Map<String,Assignment> reviewed=new HashMap<>(),epgOverrides=new HashMap<>();
  public List<String> preferred=new ArrayList<>(); public List<Source> sources=new ArrayList<>();
  public Config(){Presets.apply(this);}
 }
 public static class Record {
  public int index; public String raw,header,eol,name,group,url,tvgId,tvgName,logo,kind;
 }
 public static class Playlist { public String prefix,eol,sha; public byte[] bytes; public File inputFile; public long inputRecords; public List<Record> records=new ArrayList<>(); }
 public static class Channel {
  public String id,logo="",xml="",current="",source,sourceUrl="";public File programmeFile;public List<String> names=new ArrayList<>(),programmes=new ArrayList<>();public int events,realEvents;public boolean duplicate;
 }
 public static class Guide { public Source source; public File programmeFile; public long memoryWeight; public Map<String,Channel> ids=new LinkedHashMap<>();public Map<String,Set<Channel>> names=new HashMap<>();public Guide(Source s){source=s;} }
 public static class Row {
  public Record original;public String name,group,id,logo,state="pending",reason="",source="",current="";public List<String> changes=new ArrayList<>();
  public Row(Record r){original=r;name=r.name;group=r.group;id=r.tvgId;logo=r.logo;if(!r.kind.equals("live"))state="vod";}
 }
 public static class Removed {public Record record;public String reason;Removed(Record r,String s){record=r;reason=s;}}
 public static class Favorite {public Row row;public String name;Favorite(Row r,String n){row=r;name=n;}}
 public static class Result {
  public List<Row> rows=new ArrayList<>();public List<Removed> removed=new ArrayList<>();public List<Favorite> favorites=new ArrayList<>();public Map<String,Channel> bindings=new LinkedHashMap<>();public List<String>warnings=new ArrayList<>();
  public int live,vod,movies,series,removedCount,guide,generic,pending,changed,logosAdded,logosMissing;public File removedVodFile;public String inputSha,outputSha;
 }
 static final java.util.concurrent.ConcurrentHashMap<String,Pattern> PATTERNS=new java.util.concurrent.ConcurrentHashMap<>();
 static Pattern pattern(String regex,int flags){return PATTERNS.computeIfAbsent(flags+"|"+regex,k->Pattern.compile(regex,flags));}
 static Pattern pattern(String regex){return pattern(regex,0);}
 static final Pattern LINES=pattern("\\r\\n|\\n|\\r");
 static final Pattern START=pattern("^#EXTINF:",Pattern.MULTILINE);
 static final Pattern QUALITY=pattern("(FULL\\s*HD|FHD|4K|UHD|HD|SD)\\s*\\+?(?:\\s+[12])?$",Pattern.CASE_INSENSITIVE);
 public static String key(String s){return pattern("[^a-z0-9+]").matcher(pattern("\\p{M}").matcher(Normalizer.normalize(s==null?"":s,Normalizer.Form.NFKD)).replaceAll("").toLowerCase(Locale.ROOT)).replaceAll("");}
 public static String sha(byte[] bytes){try{byte[] d=MessageDigest.getInstance("SHA-256").digest(bytes);StringBuilder s=new StringBuilder();for(byte b:d)s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();}catch(Exception e){throw new IllegalStateException(e);}}
 public static String sha(String text){return sha(text.getBytes(StandardCharsets.UTF_8));}
 public static int comma(String s){char quote=0;for(int i=0;i<s.length();i++){char ch=s.charAt(i);if(quote!=0&&ch==quote)quote=0;else if(quote==0&&(ch=='\''||ch=='"'))quote=ch;else if(quote==0&&ch==',')return i;}return -1;}
 public static String attr(String s,String key){Matcher m=pattern("(?:^|\\s)"+Pattern.quote(key)+"\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')",Pattern.CASE_INSENSITIVE).matcher(s);return m.find()?(m.group(1)!=null?m.group(1):m.group(2)):"";}
 static boolean re(String s,String regex){return pattern(regex,Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(s).find();}
 static String replace(String s,String regex,String replacement){return pattern(regex,Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(s).replaceAll(replacement);}
 public static Playlist parse(byte[] bytes)throws IOException{
  String text;try{text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();}catch(CharacterCodingException e){throw new IOException("La lista debe estar guardada en UTF-8.");}
  if(!text.matches("(?s)^\\uFEFF?#EXTM3U(?:\\s.*|$)"))throw new IOException("El archivo no empieza por una cabecera M3U.");
  Playlist p=new Playlist();p.bytes=bytes;p.sha=sha(bytes);List<Integer> starts=new ArrayList<>();Matcher m=START.matcher(text);while(m.find())starts.add(m.start());if(starts.isEmpty())throw new IOException("La lista no contiene canales EXTINF.");p.prefix=text.substring(0,starts.get(0));
  for(int i=0;i<starts.size();i++)p.records.add(record(text.substring(starts.get(i),i+1<starts.size()?starts.get(i+1):text.length()),i));
  p.eol=p.records.get(0).eol;return p;
 }
 public static Record record(String raw,int index)throws IOException{Record r=new Record();r.index=index;r.raw=raw;Matcher eol=pattern("\\r\\n|\\n|\\r").matcher(r.raw);r.eol=eol.find()?eol.group():"\n";String[] lines=LINES.split(r.raw,-1);r.header=lines[0];int split=comma(r.header);if(split<0)throw new IOException("Un registro EXTINF no tiene separador de nombre.");r.name=r.header.substring(split+1).trim();List<String> links=new ArrayList<>();for(int k=1;k<lines.length;k++)if(!lines[k].trim().isEmpty()&&!lines[k].trim().startsWith("#"))links.add(lines[k]);if(links.size()!=1)throw new IOException("Un registro tiene cero o varios enlaces de reproducción.");r.url=links.get(0);String h=r.header.substring(0,split);r.group=attr(h,"group-title");if(r.group.isEmpty()){Matcher g=pattern("^#EXTGRP:([^\\r\\n]*)",Pattern.MULTILINE).matcher(r.raw);r.group=g.find()?g.group(1).trim():"Sin grupo";}r.tvgId=attr(h,"tvg-id");r.tvgName=attr(h,"tvg-name");r.logo=attr(h,"tvg-logo");boolean series=re(r.url,"(?:^|/)(?:series|serieses)(?:/|\\?)")||re(r.name,"\\bS\\d{1,2}\\s*E\\d{1,3}\\b")&&re(r.group,"(?:^SRS[- ]|\\bVOD\\b|SERIES A LA CARTA)");boolean vod=series||re(r.url,"(?:^|/)(?:movie|movies|vod)(?:/|\\?)|\\.(?:mp4|mkv|avi)(?:[?|]|$)")||re(r.group,"^(?:PLC[- ]|SRS[- ]|VOD\\b)");r.kind=series?"series":vod?"vod":"live";return r;}
 public static String quality(String name){Matcher m=QUALITY.matcher(name);if(!m.find())return "Sin especificar";String q=m.group(1).toUpperCase(Locale.ROOT);return q.contains("4K")||q.equals("UHD")?"4K":q.contains("FULL")||q.equals("FHD")?"Full HD":q;}
 public static String family(String name){String n=replace(name,"\\s*\\(SOLO EVENTOS\\)","").replaceFirst("^#","");n=QUALITY.matcher(n).replaceFirst("").trim();n=key(n).replaceFirst("^m\\+?l?campeon(?:es)?(?=\\d|$)","m+ligadecampeones").replaceFirst("^mlcampeones","m+ligadecampeones");switch(n){case "m+laligatv":case "laligatvporm+":case "m+laligatv+":return "m+laliga";case "natgeo":return "nationalgeographic";case "natgeowild":return "nationalgeographicwild";case "discovery":return "discoverychannel";case "historia":return "canalhistoria";case "fox":return "starchannel";case "clantve":return "clan";case "24horas":return "canal24horas";case "vamos":return "m+vamos";default:return n;}}
 public static Set<String> labels(String s){String v=replace(s.trim(),"^\\[ES\\]\\s*|^ES\\s*[|:]\\s*","");Set<String> out=new LinkedHashSet<>();out.add(key(v));out.add(key(replace(v,"\\s*(?:FULL HD|FHD|HD|SD|HEVC|H265|H\\.265)\\s*\\+?(?:\\s+[12])?$","").trim()));String expanded=replace(v,"^M[.+ ]*L?CAMPEON(?:ES)?\\s*","M+ Liga de Campeones ");if(!expanded.equals(v)){out.add(key(expanded));out.add(key(replace(expanded,"\\s*(?:FULL HD|FHD|HD|SD)\\s*\\+?(?:\\s+[12])?$","").trim()));}if(re(v,"\\s4K(?:\\s+[12])?$"))out.add(key(replace(v,"4K(?:\\s+[12])?$","UHD")));out.remove("");return out;}
 static boolean allowed(Guide g,Channel c){if(g.source.id.equals("open-colombia"))return c.id.equals("NTN24.co");if(g.source.id.equals("samsung-es"))return c.id.matches("ES[A-Z0-9]+");if(g.source.id.equals("doblem"))return !re(c.id,"^(?:FR|PT|DE|UK|US|IT)\\s*[|·:]");return true;}
 public static Long time(String value){try{Matcher m=pattern("^(\\d{4})(\\d{2})(\\d{2})(\\d{2})(\\d{2})(\\d{2})?(?:\\s*([+-])(\\d{2})(\\d{2})|\\s*Z)?$").matcher(value);if(!m.matches())return null;int seconds=(m.group(6)==null?0:Integer.parseInt(m.group(6)));int offset=m.group(7)==null?0:(Integer.parseInt(m.group(8))*60+Integer.parseInt(m.group(9)))*60*(m.group(7).equals("-")?-1:1);return LocalDateTime.of(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)),Integer.parseInt(m.group(4)),Integer.parseInt(m.group(5)),seconds).toInstant(ZoneOffset.ofTotalSeconds(offset)).toEpochMilli();}catch(Exception e){return null;}}
 public static String xml(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");}
 static final long GUIDE_METADATA_LIMIT=12L*1024*1024;
 private static final int CHANNEL_FRAGMENT_BYTES=64*1024;
 private static final int MAX_CHANNEL_ID=1024,MAX_DISPLAY_NAME=2048,MAX_TITLE=4096,MAX_ICON=8192;

 static final class GuideLimitException extends IOException {
  GuideLimitException(String message){super(message);}
 }

 public static Guide readGuide(File file,Source source,long now)throws Exception{
  return readGuide(file,source,now,GUIDE_METADATA_LIMIT);
 }

 static Guide readGuide(File file,Source source,long now,long availableMetadata)throws Exception{
  Streaming.check();
  Guide guide=new Guide(source);
  long limit=Math.min(GUIDE_METADATA_LIMIT,availableMetadata);
  reserveMetadata(guide,limit,1024);
  guide.programmeFile=File.createTempFile("taller-programmes-", ".bin", file.getParentFile());
  boolean ready=false;
  try{
   try(DataOutputStream programmeOut=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(guide.programmeFile)))){
    SAXParserFactory factory=SAXParserFactory.newInstance();
    factory.setNamespaceAware(false);
    factory.setValidating(false);
    for(String feature:new String[]{"http://xml.org/sax/features/external-general-entities","http://xml.org/sax/features/external-parameter-entities"})
     try{factory.setFeature(feature,false);}catch(Exception ignored){}
    XMLReader reader=factory.newSAXParser().getXMLReader();
    GuideReader handler=new GuideReader(guide,limit,now,programmeOut);
    reader.setContentHandler(handler);
    reader.setErrorHandler(handler);
    reader.setEntityResolver(handler);
    reader.setProperty("http://xml.org/sax/properties/lexical-handler",handler);
    try(InputStream in=unzipped(file);InputStream bounded=new LimitedStream(in,160L*1024*1024);
        Reader decoded=new InputStreamReader(bounded,StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT));
        Reader guarded=new EntityGuard(decoded)){
     reader.parse(new InputSource(guarded));
    }catch(SAXException e){
     if(e.getCause() instanceof IOException)throw (IOException)e.getCause();
     throw e;
    }
    indexGuide(guide,limit);
   }
   Streaming.check();
   ready=true;
   return guide;
  }finally{
   if(!ready)guide.programmeFile.delete();
  }
 }

 private static void reserveMetadata(Guide guide,long limit,long bytes)throws GuideLimitException{
  if(bytes>limit-guide.memoryWeight){
   String reason=limit<GUIDE_METADATA_LIMIT?"La guía supera el espacio restante para metadatos EPG.":
                 "Los metadatos de la guía superan el límite por fuente.";
   throw new GuideLimitException(reason);
  }
  guide.memoryWeight+=bytes;
 }

 private static long stringWeight(int chars){return chars==0?0:48L+2L*chars;}

 private static void indexGuide(Guide guide,long limit)throws IOException{
  String source=guide.source.id;
  for(Channel channel:guide.ids.values()){
   Streaming.check();
   if(channel.duplicate||!allowed(guide,channel))continue;
   List<String> names=new ArrayList<>(channel.names);
   names.add(channel.id);
   for(String name:names){
    indexLabels(guide,limit,channel,name);
    if(source.equals("open-epg")&&name.toLowerCase(Locale.ROOT).endsWith(".es")||
       source.equals("tdtchannels")&&name.toLowerCase(Locale.ROOT).endsWith(".tv"))
     indexLabels(guide,limit,channel,name.substring(0,name.length()-3));
   }
  }
 }

 private static void indexLabels(Guide guide,long limit,Channel channel,String name)throws GuideLimitException{
  for(String label:labels(name)){
   Set<Channel> channels=guide.names.get(label);
   if(channels==null){
    reserveMetadata(guide,limit,320+stringWeight(label.length()));
    channels=new LinkedHashSet<>();
    guide.names.put(label,channels);
   }
   if(!channels.contains(channel)){
    reserveMetadata(guide,limit,96);
    channels.add(channel);
   }
  }
 }

 private static final class GuideReader extends DefaultHandler2 {
  private final Guide guide;
  private final long limit,now;
  private final DataOutputStream programmeOut;
  private final Set<String> xmlNames=new HashSet<>();
  private int depth;
  private boolean channel;
  private String id,start,stop,title,logo;
  private String capture="";
  private StringBuilder text;
  private XmlFragment fragment;
  private List<String> names;

  GuideReader(Guide guide,long limit,long now,DataOutputStream programmeOut){
   this.guide=guide;
   this.limit=limit;
   this.now=now;
   this.programmeOut=programmeOut;
  }

  @Override public void startDTD(String name,String publicId,String systemId)throws SAXException{
   if(!name.equals("tv"))throw new SAXException("DTD no admitida.");
  }
  @Override public InputSource resolveEntity(String publicId,String systemId){return new InputSource(new StringReader(""));}
  @Override public InputSource resolveEntity(String name,String publicId,String baseUri,String systemId){return new InputSource(new StringReader(""));}
  @Override public InputSource getExternalSubset(String name,String baseUri){return new InputSource(new StringReader(""));}
  @Override public void skippedEntity(String name)throws SAXException{throw new SAXException("Entidad no admitida.");}
  @Override public void error(SAXParseException e)throws SAXException{throw e;}
  @Override public void fatalError(SAXParseException e)throws SAXException{throw e;}

  @Override public void startElement(String uri,String local,String tag,Attributes attrs)throws SAXException{
   try{
    Streaming.check();
    depth++;
    if(depth>64||tag.length()>128||attrs.getLength()>64)
     throw new GuideLimitException("La estructura de la guía supera el límite permitido.");
    countXmlName(tag);
    for(int i=0;i<attrs.getLength();i++)countXmlName(attrs.getQName(i));
    if(depth==1&&!tag.equals("tv"))throw new SAXException("No es una guía XMLTV.");
    if(depth==2&&(tag.equals("channel")||tag.equals("programme"))){
     channel=tag.equals("channel");
     fragment=new XmlFragment(channel?CHANNEL_FRAGMENT_BYTES:Streaming.MAX_RECORD);
     names=channel?new ArrayList<>():Collections.emptyList();
     logo=title="";
     id=field(attrs.getValue(channel?"id":"channel"),MAX_CHANNEL_ID);
     start=field(attrs.getValue("start"),64);
     stop=field(attrs.getValue("stop"),64);
    }
    if(fragment!=null){
     fragment.append("<");
     fragment.append(tag);
     for(int i=0;i<attrs.getLength();i++){
      fragment.append(" ");
      fragment.append(attrs.getQName(i));
      fragment.append("=\"");
      fragment.escaped(attrs.getValue(i));
      fragment.append("\"");
     }
     fragment.append(">");
     if(depth==3&&((channel&&tag.equals("display-name"))||(!channel&&tag.equals("title")&&title.isEmpty()))){
      if(channel&&names.size()>=2048)throw new GuideLimitException("Un canal tiene demasiados nombres.");
      capture=tag;
      text=new StringBuilder();
     }
     if(depth==3&&channel&&tag.equals("icon")&&logo.isEmpty()){
      String icon=field(attrs.getValue("src"),MAX_ICON);
      if(icon!=null)logo=icon;
     }
    }
   }catch(IOException e){throw new SAXException(e);}
  }

  @Override public void characters(char[] chars,int offset,int length)throws SAXException{
   try{
    if(fragment!=null)fragment.escaped(CharBuffer.wrap(chars,offset,length));
    if(text!=null){
     if(length>(channel?MAX_DISPLAY_NAME:MAX_TITLE)-text.length())
      throw new GuideLimitException("Un nombre o título de la guía supera el límite permitido.");
     text.append(chars,offset,length);
    }
   }catch(IOException e){throw new SAXException(e);}
  }

  @Override public void endElement(String uri,String local,String tag)throws SAXException{
   try{
    if(fragment!=null){
     fragment.append("</");
     fragment.append(tag);
     fragment.append(">");
    }
    if(depth==3&&capture.equals(tag)){
     String value=text.toString().trim();
     if(channel)names.add(value);
     else title=value;
     capture="";
     text=null;
    }
    if(depth==2&&fragment!=null){
     if(channel)saveChannel();
     else saveProgramme();
     fragment=null;
     names=null;
     id=start=stop=title=logo=null;
    }
    depth--;
   }catch(IOException e){throw new SAXException(e);}
  }

  private void countXmlName(String name)throws GuideLimitException{
   if(name.length()>128||(xmlNames.add(name)&&xmlNames.size()>1024))
    throw new GuideLimitException("La guía contiene demasiados nombres XML distintos o demasiado largos.");
  }

  private void saveChannel()throws IOException{
   if(id==null||id.isEmpty())return;
   Channel existing=guide.ids.get(id);
   if(existing!=null){
    existing.duplicate=true;
    return;
   }
   if(guide.ids.size()>=20000)throw new GuideLimitException("La guía contiene demasiados canales.");
   // Include channel objects, map nodes, list backing storage and UTF-16 strings.
   long weight=384+stringWeight(id.length())+stringWeight(logo.length())+stringWeight(fragment.length());
   for(String name:names)weight+=16+stringWeight(name.length());
   reserveMetadata(guide,limit,weight);
   Channel saved=new Channel();
   saved.programmeFile=guide.programmeFile;
   saved.id=id;
   saved.source=guide.source.id;
   saved.sourceUrl=guide.source.url==null?"":guide.source.url;
   saved.names=names;
   saved.logo=logo;
   saved.xml=fragment.toString();
   guide.ids.put(id,saved);
  }

  private void saveProgramme()throws IOException{
   Channel saved=guide.ids.get(id);
   if(saved==null||saved.duplicate)return;
   Long from=start==null?null:time(start),until=stop==null?null:time(stop);
   if(from==null||until==null||until<=from||until<=now||from>now+3L*86400000)return;
   saved.events++;
   String titleKey=key(title);
   boolean placeholder=title.isEmpty()||key(saved.id).equals(titleKey)||
     saved.names.stream().anyMatch(name->key(name).equals(titleKey))||
     re(title,"^(?:sin (?:programaci[oó]n|informaci[oó]n|emisi[oó]n|eventos|datos)|programaci[oó]n (?:no disponible|pendiente)|tba|epg no disponible)$");
   if(!placeholder)saved.realEvents++;
   if(from<=now){
    reserveMetadata(guide,limit,stringWeight(title.length())-stringWeight(saved.current.length()));
    saved.current=title;
   }
   spoolProgramme(programmeOut,id,fragment);
  }
 }

 private static String field(String value,int limit)throws GuideLimitException{
  if(value!=null&&value.length()>limit)
   throw new GuideLimitException("Un atributo de la guía supera el límite permitido.");
  return value;
 }

 private static final class XmlFragment {
  private final StringBuilder text=new StringBuilder();
  private final int limit;
  private int bytes;
  private boolean highSurrogate;

  XmlFragment(int limit){this.limit=limit;}
  int length(){return text.length();}
  @Override public String toString(){return text.toString();}

  private void append(char c)throws GuideLimitException{
   // A valid surrogate pair uses four UTF-8 bytes, including pairs split across SAX callbacks.
   int size;
   if(c<=0x7f||Character.isHighSurrogate(c))size=1;
   else if(c<=0x7ff)size=2;
   else if(Character.isLowSurrogate(c))size=highSurrogate?3:1;
   else size=3;
   if(size>limit-bytes)throw new GuideLimitException("Un fragmento XMLTV supera el límite permitido.");
   bytes+=size;
   highSurrogate=Character.isHighSurrogate(c);
   text.append(c);
  }

  void append(CharSequence value)throws GuideLimitException{
   for(int i=0;i<value.length();i++)append(value.charAt(i));
  }

  void escaped(CharSequence value)throws GuideLimitException{
   for(int i=0;i<value.length();i++){
    char c=value.charAt(i);
    switch(c){
     case '&':append("&amp;");break;
     case '<':append("&lt;");break;
     case '>':append("&gt;");break;
     case '"':append("&quot;");break;
     default:append(c);
    }
   }
  }
 }

 public static void cleanupGuides(List<Guide> guides){if(guides!=null)for(Guide g:guides)if(g.programmeFile!=null)g.programmeFile.delete();}
 private static void spoolProgramme(DataOutputStream out,String id,XmlFragment fragment)throws IOException{
  byte[] bytes=fragment.toString().getBytes(StandardCharsets.UTF_8);
  if(bytes.length>Streaming.MAX_RECORD)throw new GuideLimitException("Un fragmento XMLTV supera el límite permitido.");
  out.writeUTF(id);
  out.writeInt(bytes.length);
  out.write(bytes);
 }
 static InputStream unzipped(File file)throws IOException{
  BufferedInputStream input=new BufferedInputStream(new FileInputStream(file));
  try{
   input.mark(2);
   int first=input.read(),second=input.read();
   input.reset();
   return first==31&&second==139?new GZIPInputStream(input):input;
  }catch(IOException e){
   try{input.close();}catch(IOException close){e.addSuppressed(close);}
   throw e;
  }
 }
 static class LimitedStream extends FilterInputStream {long size,max;LimitedStream(InputStream s,long m){super(s);max=m;}void count(long n)throws IOException{size+=Math.max(0,n);if(size>max)throw new GuideLimitException("La guía descomprimida supera el límite permitido.");}@Override public int read()throws IOException{int b=super.read();if(b>=0)count(1);return b;}@Override public int read(byte[] b,int o,int n)throws IOException{int c=in.read(b,o,n);count(c);return c;}}
 static class EntityGuard extends FilterReader {
  private enum Markup { START, TAG, COMMENT, CDATA, INSTRUCTION }
  private static final String BAD="<!ENTITY";
  private int matched,markupLength;
  private char quote,previous,beforePrevious;
  private Markup markup;

  EntityGuard(Reader reader){super(reader);}

  private void scan(char c)throws IOException{
   if(c==BAD.charAt(matched))matched++;
   else matched=c=='<'?1:0;
   if(matched==BAD.length())throw new IOException("La guía declara entidades no admitidas.");
   if(markupLength==0){
    if(c=='<'){
     markupLength=1;
     markup=Markup.START;
     quote=previous=beforePrevious=0;
    }
    return;
   }
   markupLength++;
   if(markup==Markup.START){
    if(markupLength==2&&c!='!')markup=c=='?'?Markup.INSTRUCTION:Markup.TAG;
    if(markupLength==3)markup=c=='-'?Markup.COMMENT:c=='['?Markup.CDATA:Markup.TAG;
   }
   int limit=markup==Markup.CDATA?Streaming.MAX_RECORD+16:CHANNEL_FRAGMENT_BYTES;
   if(markupLength>limit)throw new GuideLimitException("Un elemento de la guía supera el límite permitido.");
   boolean end=false;
   switch(markup){
    case TAG:
     if(quote!=0){if(c==quote)quote=0;}
     else if(c=='\''||c=='"')quote=c;
     else end=c=='>';
     break;
    case COMMENT:end=c=='>'&&previous=='-'&&beforePrevious=='-';break;
    case CDATA:end=c=='>'&&previous==']'&&beforePrevious==']';break;
    case INSTRUCTION:end=c=='>'&&previous=='?';break;
    default:break;
   }
   if(end)markupLength=0;
   beforePrevious=previous;
   previous=c;
  }

  @Override public int read()throws IOException{
   Streaming.check();
   int c=in.read();
   if(c>=0)scan((char)c);
   return c;
  }

  @Override public int read(char[] chars,int offset,int length)throws IOException{
   Streaming.check();
   int count=in.read(chars,offset,length);
   for(int i=offset;i<offset+count;i++)scan(chars[i]);
   return count;
  }
 }
 static List<Channel> candidates(Guide g,String name){Set<Channel> choices=new LinkedHashSet<>();for(String k:labels(name))choices.addAll(g.names.getOrDefault(k,Collections.emptySet()));List<Channel> out=new ArrayList<>();for(Channel c:choices)if(!c.duplicate&&c.events>0)out.add(c);return out;}
 static class Match {Guide g;Channel c;String reason;Match(Guide g,Channel c,String r){this.g=g;this.c=c;reason=r;}}
 static Match explicit(Assignment a,List<Guide> guides,String reason,boolean fresh){if(a==null)return null;for(Guide g:guides)if(g.source.id.equals(a.source)){Channel c=g.ids.get(a.id);if(c!=null&&!c.duplicate&&(!fresh||c.events>0)&&allowed(g,c))return new Match(g,c,reason);}return null;}
 static Match match(Record r,Config conf,List<Guide> guides){Match found=explicit(conf.epgOverrides.get(key(r.name)),guides,"Asociación confirmada",false);if(found!=null)return found;if(!r.tvgId.isEmpty()&&!re(r.tvgId,"^(?:ext|none|na|n/a|0|undefined|null)$"))for(Guide g:guides){Channel c=g.ids.get(r.tvgId);if(c!=null&&!c.duplicate&&c.events>0&&allowed(g,c))return new Match(g,c,"Identificador vigente");}found=explicit(conf.reviewed.get(key(r.name)),guides,"Correspondencia revisada",true);if(found!=null)return found;for(Map.Entry<String,String> alias:conf.aliases.entrySet())if(!Collections.disjoint(labels(alias.getKey()),labels(r.name)))for(Guide g:guides){Channel c=g.ids.get(alias.getValue());if(c!=null&&!c.duplicate&&c.events>0&&allowed(g,c))return new Match(g,c,"Alias revisado");}for(Guide g:guides){List<Channel> choices=candidates(g,r.name);if(choices.isEmpty()&&!r.tvgName.isEmpty())choices=candidates(g,r.tvgName);if(choices.size()!=1)continue;if(g.source.id.equals("pluto-es")&&!re(r.name,"pluto"))continue;if(g.source.id.equals("samsung-es")&&!r.logo.contains(choices.get(0).id))continue;return new Match(g,choices.get(0),"Nombre único en la fuente");}return null;}
 static String loop(String name,Config c){if(re(name,"^SAGA\\s"))return "Canal dedicado a una saga";if(re(name,"^CINE\\+"))return "Bloque CINE+ de películas y actores";if(re(name,"^SERIES\\+"))return "Bloque SERIES+ de reproducción continua";return c.loops.contains(name.toUpperCase(Locale.ROOT))?"Canal dedicado a una serie o franquicia":"";}
 static final List<String> GROUPS=Arrays.asList("TDT y generalistas","Deportes","Cine","Series","Documentales","Infantil","Música","Entretenimiento","Noticias","Radio","Otros");
 public static String category(Record r,boolean merge){String n=family(r.name),g=key(r.group);if(re(g,"radio")||re(n,"^radio"))return "Radio";if(re(g,"infantil|kids|ninos")||re(n,"^(?:babytv|boing|clan|nickelodeon|dreamworks|disneych)"))return "Infantil";if(re(g,"musica|music")||re(n,"^(?:mtv|mezzo|solmusica)"))return "Música";if(re(g,"deport|sport|liga")||re(n,"laliga|campeon|dazn|eurosport|golplay|federacion|hypermotion|vamos|deportes|teledeporte|realmadridtv"))return "Deportes";if(re(g,"document|cultura")||re(n,"nationalgeographic|discovery|historia|cazaypesca|iberalia|odisea"))return "Documentales";if(re(g,"notici|news")||re(n,"canal24horas|france24|ntn24|cnn|cbsnews|negociostv"))return merge?"TDT y generalistas":"Noticias";if(re(g,"entreten"))return merge?"TDT y generalistas":"Entretenimiento";if(re(g,"series")||re(n,"starchannel|warnertv|axn|syfy|calle13|m\\+originales|m\\+series"))return "Series";if(re(g,"cine|pelicul|movie")||re(n,"m\\+(?:estrenos|comedia|drama|accion|clasicos|indie|cine)|bomcine|sundancetv|^somos$|^xtrm$"))return "Cine";if(re(g,"tdt|general|regional|autonom")||re(n,"^(?:la1|la2|antena3|cuatro|telecinco|lasexta|neox|nova|mega|atreseries|dmax|dkiss|ten|trece|bemad)$"))return "TDT y generalistas";return "Otros";}
 static int qualityOrder(String s){return Arrays.asList("Sin especificar","SD","HD","Full HD","4K").indexOf(quality(s));}
 public static Result analyze(Playlist p,Config c,List<Guide> guides)throws InterruptedIOException{
  Result result=new Result();result.inputSha=p.sha;Set<String> duplicates=new HashSet<>();List<Row> live=new ArrayList<>(),vod=new ArrayList<>();
  for(Record r:p.records){Streaming.check();String why="";if(r.kind.equals("live")&&c.excludedGroups.contains(r.group))why="Grupo excluido";else if(!r.kind.equals("live")&&!c.includeVod)why="Catálogo bajo demanda excluido";else if(c.excludedNames.contains(key(r.name)))why="Exclusión de tu perfil";else if(r.kind.equals("live")&&c.removeLoops)why=loop(r.name,c);if(why.isEmpty()&&r.kind.equals("live")&&c.removeExactDuplicates&&!duplicates.add(sha(r.raw)))why="Copia completamente idéntica";if(!why.isEmpty()){result.removed.add(new Removed(r,why));continue;}Row row=new Row(r);if(r.kind.equals("live")){if(c.organize)row.group=category(r,c.mergeGeneral);Match m=c.repairEpg||c.completeLogos?match(r,c,guides):null;if(m!=null){Channel ch=m.c;boolean conflict=result.bindings.containsKey(ch.id)&&!result.bindings.get(ch.id).source.equals(m.g.source.id);if(conflict){row.reason="El identificador pertenece a dos fuentes; revisar";result.warnings.add(row.reason);}else{row.state=ch.realEvents>0?"guide":ch.events>0?"generic":"pending";row.reason=m.reason;row.source=m.g.source.id;row.current=ch.current;if(c.repairEpg){row.id=ch.id;result.bindings.put(ch.id,ch);}if(c.completeLogos&&!http(row.logo)&&http(ch.logo))row.logo=ch.logo;}}if(c.logoOverrides.containsKey(key(r.name)))row.logo=c.logoOverrides.get(key(r.name));if(c.completeLogos&&!http(row.logo)&&c.logos.containsKey(key(r.name)))row.logo=c.logos.get(key(r.name));live.add(row);}else vod.add(row);}
  if(c.organize){Map<String,Integer> first=new HashMap<>();for(Row r:live)first.putIfAbsent(r.group+'|'+family(r.name),r.original.index);live.sort(Comparator.comparingInt((Row r)->GROUPS.contains(r.group)?GROUPS.indexOf(r.group):99).thenComparingInt(r->first.get(r.group+'|'+family(r.name))).thenComparingInt(r->qualityOrder(r.name)).thenComparingInt(r->r.original.index));}
  if(c.uniqueNames){Map<String,List<Row>> names=new LinkedHashMap<>();Set<String> used=new HashSet<>();for(Row r:live){String k=r.name.toLowerCase(Locale.ROOT);names.computeIfAbsent(k,a->new ArrayList<>()).add(r);used.add(k);}for(List<Row> rows:names.values())if(rows.size()>1)for(int i=0;i<rows.size();i++){Row r=rows.get(i);String n=r.name+' '+(i+1);while(used.contains(n.toLowerCase(Locale.ROOT)))n+=" ·";used.add(n.toLowerCase(Locale.ROOT));r.name=n;}}
  result.rows.addAll(live);result.rows.addAll(vod);result.live=live.size();result.vod=vod.size();for(Row r:result.rows){Streaming.check();if(!r.name.equals(r.original.name))r.changes.add("nombre");if(!r.group.equals(r.original.group))r.changes.add("grupo");if(!r.id.equals(r.original.tvgId))r.changes.add("EPG");if(!r.logo.equals(r.original.logo))r.changes.add("logo");if(r.original.kind.equals("live")){if(!r.changes.isEmpty())result.changed++;if(r.state.equals("guide"))result.guide++;else if(r.state.equals("generic"))result.generic++;else result.pending++;if(r.changes.contains("logo"))result.logosAdded++;if(!http(r.logo))result.logosMissing++;}}if(c.favorites)result.favorites=football(live,c);Streaming.check();return result;
 }
 static boolean http(String s){return re(s,"^https?://");}
 static class Role {String id,title;int rank;Role(String id,int rank,String title){this.id=id;this.rank=rank;this.title=title;}}
 static Role role(String name){String n=family(name);Matcher m=pattern("^m\\+laliga(?:tv)?([123])?\\+?$").matcher(n);if(m.matches()){int k=m.group(1)==null?1:Integer.parseInt(m.group(1));return new Role("liga-m-"+k,k,"M+ LaLiga"+(k==1?"":" "+k));}m=pattern("^daznlaliga([123])?\\+?$").matcher(n);if(m.matches()){int k=m.group(1)==null?1:Integer.parseInt(m.group(1));return new Role("liga-d-"+k,10+k,"DAZN LaLiga"+(k==1?"":" "+k));}m=pattern("^m\\+ligadecampeones(\\d{1,2})?\\+?$").matcher(n);if(m.matches()){int k=m.group(1)==null?1:Integer.parseInt(m.group(1));return new Role("champ-"+k,20+k,"Liga de Campeones"+(k==1?"":" "+k));}if(n.matches("(?:movistarplus\\+?|m\\+plus)"))return new Role("plus",40,"Movistar Plus+");if(n.equals("m+vamos"))return new Role("vamos",41,"Vamos");if(n.equals("la1"))return new Role("la1",42,"La 1");if(n.equals("teledeporte"))return new Role("tdp",43,"Teledeporte");if(n.equals("realmadridtv"))return new Role("rmtv",44,"Real Madrid TV");return null;}
 static String streamKey(Record r){StringBuilder s=new StringBuilder(r.url).append('\n');for(String line:r.raw.split("\\r?\\n"))if(re(line,"^#(?:EXTVLCOPT|EXTHTTP|KODIPROP):"))s.append(line).append('\n');return sha(s.toString());}
 static List<Favorite> football(List<Row> rows,Config c){Map<String,List<Row>> buckets=new LinkedHashMap<>();Map<Row,Role> roles=new HashMap<>();for(Row r:rows){Role role=role(r.name);if(role==null)continue;if((role.id.startsWith("liga-")||role.id.startsWith("champ-"))&&Integer.parseInt(role.id.substring(role.id.lastIndexOf('-')+1))>c.maxAuxiliary)continue;roles.put(r,role);buckets.computeIfAbsent(role.id+'|'+quality(r.name),k->new ArrayList<>()).add(r);}List<Favorite> out=new ArrayList<>();for(List<Row> options:buckets.values()){options.sort(Comparator.comparingInt((Row r)->{int i=c.preferred.indexOf(r.original.name.toLowerCase(Locale.ROOT));return i<0?10000:i;}).thenComparingInt(r->r.original.index));Set<String> streams=new HashSet<>();int num=0;for(Row r:options){if(!streams.add(streamKey(r.original)))continue;if(++num>c.maxAlternatives)break;Role role=roles.get(r);String q=quality(r.name);out.add(new Favorite(r,role.title+(q.equals("Sin especificar")?"":" "+q)+(options.size()>1?" "+num:"")));}}List<String> qualityOrder=Arrays.asList("HD","Full HD","4K","SD","Sin especificar");out.sort(Comparator.comparingInt((Favorite f)->roles.get(f.row).rank).thenComparingInt(f->qualityOrder.indexOf(quality(f.row.name))));return out;}
 static String setAttr(String line,String name,String value)throws IOException{if(re(value,"[\"\\r\\n\\x00-\\x1f]"))throw new IOException("Un atributo contiene caracteres no admitidos.");int split=comma(line);String first=line.substring(0,split);Pattern pattern=pattern("(^|\\s)"+Pattern.quote(name)+"\\s*=\\s*(?:\"[^\"]*\"|'[^']*')",Pattern.CASE_INSENSITIVE);Matcher m=pattern.matcher(first);if(m.find())first=m.replaceFirst(Matcher.quoteReplacement(m.group(1)+name+"=\""+value+"\""));else first+=' '+name+"=\""+value+'"';return first+line.substring(split);}
 public static String render(Row row)throws IOException{Record r=row.original;String h=r.header;if(!row.id.equals(r.tvgId))h=setAttr(h,"tvg-id",row.id);if(!row.logo.equals(r.logo))h=setAttr(h,"tvg-logo",row.logo);if(!row.group.equals(r.group))h=setAttr(h,"group-title",row.group);if(!row.name.equals(r.name)){if(re(row.name,"[\\r\\n\\x00]"))throw new IOException("Un nombre contiene caracteres no admitidos.");h=h.substring(0,comma(h)+1)+row.name;}String tail=r.raw.substring(r.header.length());if(!row.group.equals(r.group))tail=pattern("^#EXTGRP:[^\\r\\n]*",Pattern.MULTILINE).matcher(tail).replaceAll(Matcher.quoteReplacement("#EXTGRP:"+row.group));return h+tail;}
 public static String epgHeader(String prefix,List<String> urls){if(urls.isEmpty())return prefix;int e=prefix.indexOf('\n');String first=e<0?prefix:prefix.substring(0,e),tail=e<0?"\n":prefix.substring(e);String cr=first.endsWith("\r")?"\r":"";first=first.replaceAll("\\r$","");Set<String> all=new LinkedHashSet<>(urls);for(String k:new String[]{"url-tvg","x-tvg-url"})for(String url:attr(first,k).split(","))if(http(url))all.add(url);all.removeIf(u->re(u,"[\"\\r\\n]"));String list=String.join(",",all);first=replace(first,"\\s+(?:url-tvg|x-tvg-url)\\s*=\\s*(?:\"[^\"]*\"|'[^']*')","");return first+" url-tvg=\""+list+"\" x-tvg-url=\""+list+'"'+cr+tail;}
 static String normalizedTail(Record r){return r.raw.substring(r.header.length()).replaceAll("(?m)^#EXTGRP:[^\\r\\n]*","#EXTGRP:").replaceAll("\\s+$","");}
 public static void write(Playlist p,Result r,Config c,File dir)throws Exception{
  if(dir.exists())throw new IOException("El resultado ya existe y no se sobrescribirá.");if(!dir.mkdirs())throw new IOException("No se pudo crear la carpeta de resultado.");Files.write(new File(dir,"lista-original.m3u").toPath(),p.bytes);List<String> urls=Streaming.sources(r,c);
  File finalFile=new File(dir,"lista-preparada.m3u");try(Writer w=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(finalFile),StandardCharsets.UTF_8))){w.write(epgHeader(p.prefix,urls));for(int i=0;i<r.rows.size();i++){String block=render(r.rows.get(i));w.write(block);if(i<r.rows.size()-1&&!block.endsWith("\n"))w.write(p.eol);}}
  Playlist check=parse(Files.readAllBytes(finalFile.toPath()));if(check.records.size()!=r.rows.size())throw new IOException("La verificación detectó un número de canales distinto.");for(int i=0;i<r.rows.size();i++){Record before=r.rows.get(i).original,after=check.records.get(i);if(!after.url.equals(before.url)||!normalizedTail(after).equals(normalizedTail(before)))throw new IOException("La verificación detectó un cambio en un enlace u opción.");if(!before.kind.equals("live")&&!before.raw.equals(after.raw))throw new IOException("La verificación detectó un cambio bajo demanda.");}r.outputSha=check.sha;
  try(Writer w=new OutputStreamWriter(new FileOutputStream(new File(dir,"favoritos-futbol.m3u")),StandardCharsets.UTF_8)){w.write(epgHeader("#EXTM3U"+p.eol,urls));for(Favorite f:r.favorites){Row row=new Row(f.row.original);row.id=f.row.id;row.logo=f.row.logo;row.group="Favoritos fútbol";row.name=f.name;String block=render(row);w.write(block);if(!block.endsWith("\n"))w.write(p.eol);}}
  try(Writer w=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(new File(dir,"lista-directos.m3u")),StandardCharsets.UTF_8))){w.write(epgHeader(p.prefix,urls));for(Row row:r.rows)if(row.original.kind.equals("live")){String block=render(row);w.write(block);if(!block.endsWith("\n"))w.write(p.eol);}}
  Streaming.writeGuide(r,new File(dir,"guia.xml"));
 }
 public static void zip(File dir,File target,List<String> files)throws IOException{try(ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(target)))){byte[] buffer=new byte[65536];for(String name:files){File f=new File(dir,name);if(!f.isFile())continue;z.putNextEntry(new ZipEntry(name));try(InputStream in=new FileInputStream(f)){int n;while((n=in.read(buffer))!=-1)z.write(buffer,0,n);}z.closeEntry();}}}
 private Core(){}
}
