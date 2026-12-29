package es.xuxym.iptvtaller;
import android.util.JsonReader;import android.util.JsonWriter;import android.util.JsonToken;
import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.file.Files;import java.util.*;import org.json.*;

/** Metadata reports are streamed; the UI only loads a bounded preview. */
final class Reports {
 static final List<String> FILES=Arrays.asList("lista-preparada.m3u","lista-original.m3u","lista-directos.m3u","favoritos-futbol.m3u","guia.xml","informe.html","informe.json","mi-perfil.json","LEEME.txt");
 static String safe(String value){return value==null?"":value.replaceAll("(?i)https?://[^\\s<>\"']+","[enlace omitido]");}
 static void field(JsonWriter out,String key,String value)throws IOException{out.name(key).value(safe(value));}
 static void strings(JsonWriter out,String key,Collection<String> values)throws IOException{out.name(key).beginArray();for(String v:values)out.value(safe(v));out.endArray();}
 interface RemovalVisitor{void accept(String name,String group,String reason)throws Exception;}
 static void removals(Core.Result r,RemovalVisitor visitor)throws Exception{
  for(Core.Removed a:r.removed){Streaming.check();visitor.accept(a.record.name,a.record.group,a.reason);}
  if(r.removedVodFile!=null&&r.removedVodFile.isFile())try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(r.removedVodFile)))){while(true){Streaming.check();String name;try{name=in.readUTF();}catch(EOFException end){break;}visitor.accept(name,in.readUTF(),in.readUTF());}}
 }
 static void write(Core.Result r,Core.Config config,List<Core.Guide> guides,List<String> sources,File dir)throws Exception{
  try(JsonWriter out=new JsonWriter(Streaming.writer(new File(dir,"informe.json")))){
   out.beginObject();out.name("summary").beginObject();out.name("live").value(r.live);out.name("vod").value(r.vod);out.name("movies").value(r.movies);out.name("series").value(r.series);out.name("guide").value(r.guide);out.name("generic").value(r.generic);out.name("pending").value(r.pending);out.name("removed").value(r.removedCount);out.name("changed").value(r.changed);out.name("logosAdded").value(r.logosAdded);out.name("logosMissing").value(r.logosMissing);out.name("favorites").value(r.favorites.size());out.endObject();
   field(out,"date",java.time.Instant.now().toString());field(out,"inputSha256",r.inputSha);field(out,"outputSha256",r.outputSha);out.name("playbackLinksPreserved").value(true);out.name("vodPreserved").value(true);strings(out,"sources",sources);strings(out,"warnings",r.warnings);
   out.name("rows").beginArray();for(Core.Row row:r.rows)if(row.original.kind.equals("live")){Streaming.check();out.beginObject();field(out,"name",row.name);field(out,"originalName",row.original.name);field(out,"group",row.group);field(out,"tvgId",row.id);field(out,"state",row.state);field(out,"reason",row.reason);field(out,"source",row.source);field(out,"current",row.current);out.name("hasLogo").value(Core.http(row.logo));strings(out,"changes",row.changes);out.endObject();}out.endArray();
   out.name("removed").beginArray();removals(r,(name,group,reason)->{out.beginObject();field(out,"name",name);field(out,"group",group);field(out,"reason",reason);out.endObject();});out.endArray();out.endObject();
  }
  try(Writer out=Streaming.writer(new File(dir,"informe.html"))){out.write("<!doctype html><html lang=\"es\"><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>Tu lista · IPTV Taller</title><style>body{font:15px system-ui;margin:30px auto;padding:16px;max-width:1000px;color:#17332f}table{border-collapse:collapse;width:100%}td,th{padding:10px;text-align:left;border-bottom:1px solid #ddd}</style><h1>Tu lista preparada</h1><p>"+r.live+" canales · "+r.movies+" películas · "+r.series+" episodios de series · "+r.favorites.size()+" favoritos de fútbol</p><p>"+r.guide+" canales con guía detallada · "+r.generic+" con avisos genéricos · "+r.pending+" pendientes.</p><p>Enlaces y opciones de reproducción verificados. El XML adicional es una instantánea de hasta tres días.</p><table><tr><th>Canal</th><th>Grupo</th><th>Guía</th><th>Fuente</th></tr>");
   for(Core.Row row:r.rows){Streaming.check();out.write("<tr><td>"+Core.xml(safe(row.name))+"</td><td>"+Core.xml(safe(row.group))+"</td><td>"+Core.xml(state(row.state))+"</td><td>"+Core.xml(safe(row.source))+"</td></tr>");}
   out.write("</table><h2>Retirados</h2><table>");removals(r,(name,group,reason)->out.write("<tr><td>"+Core.xml(safe(name))+"</td><td>"+Core.xml(safe(reason))+"</td></tr>"));out.write("</table><p>Fuentes: "+Core.xml(safe(String.join(" / ",sources)))+"</p></html>");
  }
  save(new File(dir,"mi-perfil.json"),ConfigStore.write(config,true));
  save(new File(dir,"LEEME.txt"),"IPTV Taller Android\n\nlista-preparada.m3u: catálogo completo permitido por tu perfil.\nlista-directos.m3u: solo canales en directo para reproductores con menos memoria.\nlista-original.m3u: copia íntegra.\nfavoritos-futbol.m3u: lista independiente; no son favoritos nativos de IPTV Extreme.\nguia.xml: instantánea de hasta tres días.\ninforme.html / informe.json: cambios y pendientes, escritos incrementalmente.\nmi-perfil.json: reglas reutilizables; fuentes personalizadas sin URL ni activación al exportar.\n\nGuardar M3U y abrir IPTV Extreme Pro: Listas → Añadir lista → Fichero o enlace a la lista. Conserva las listas anteriores. Si el reproductor no puede importar el catálogo completo, usa lista-directos.m3u.\n\nEl portal oficial https://www.iptvextreme.eu/ usa Añadir lista, la MAC que muestra el dispositivo de destino, nombre y URL de la M3U preparada. El usuario confirma el envío. Subir una copia de seguridad completa es otra función. No existe una URL preparada hasta alojar el resultado en un servidor privado compatible y verificar que el destino puede descargarlo. La URL del proveedor corresponde al original.\n\nLas M3U y la copia original contienen enlaces privados. Los informes omiten URLs.\n");
  try(JsonWriter out=new JsonWriter(Streaming.writer(new File(dir,"catalogo.json")))){out.beginArray();for(Core.Guide g:guides)for(Core.Channel ch:g.ids.values())if(!ch.duplicate&&ch.events>0&&Core.allowed(g,ch)){Streaming.check();out.beginObject();field(out,"source",g.source.id);field(out,"id",ch.id);field(out,"name",ch.names.isEmpty()?ch.id:ch.names.get(0));out.endObject();}out.endArray();}
  if(r.removedVodFile!=null)Files.deleteIfExists(r.removedVodFile.toPath());
 }
 static String state(String s){return s.equals("guide")?"Guía detallada":s.equals("generic")?"Programación genérica":"Pendiente";}
 static void save(File f,String s)throws IOException{try(Writer out=Streaming.writer(f)){out.write(s);}}
 static Object value(JsonReader in,int depth)throws Exception{
  if(depth>12)throw new IOException("El informe guardado no es válido.");
  JsonToken token=in.peek();if(token==JsonToken.BEGIN_OBJECT){JSONObject o=new JSONObject();in.beginObject();while(in.hasNext()){String k=in.nextName();o.put(k,value(in,depth+1));}in.endObject();return o;}
  if(token==JsonToken.BEGIN_ARRAY){JSONArray a=new JSONArray();in.beginArray();while(in.hasNext()){if(a.length()<5000)a.put(value(in,depth+1));else in.skipValue();}in.endArray();return a;}
  if(token==JsonToken.BOOLEAN)return in.nextBoolean();if(token==JsonToken.NULL){in.nextNull();return JSONObject.NULL;}if(token==JsonToken.NUMBER)return in.nextLong();String s=in.nextString();return s.length()>16384?s.substring(0,16384):s;
 }
 static JSONObject load(File f)throws Exception{
  try(JsonReader in=new JsonReader(new InputStreamReader(new FileInputStream(f),StandardCharsets.UTF_8))){JSONObject o=new JSONObject();in.beginObject();while(in.hasNext()){String key=in.nextName();if(key.equals("removed")){JSONArray removed=new JSONArray();in.beginArray();while(in.hasNext()){if(removed.length()<500)removed.put(value(in,1));else in.skipValue();}in.endArray();o.put(key,removed);}else o.put(key,value(in,1));}in.endObject();return o;}
 }
 static JSONArray loadCatalog(File f,int limit)throws Exception{try(JsonReader in=new JsonReader(new InputStreamReader(new FileInputStream(f),StandardCharsets.UTF_8))){JSONArray out=new JSONArray();in.beginArray();while(in.hasNext()&&out.length()<limit)out.put(value(in,1));return out;}}
}
