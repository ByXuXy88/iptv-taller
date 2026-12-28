package es.xuxym.iptvtaller;
import android.content.*;import android.database.*;import android.net.Uri;import android.os.*;import android.provider.OpenableColumns;import java.io.*;import java.util.*;
public final class ResultProvider extends ContentProvider {
 static final String AUTHORITY="es.xuxym.iptvtaller.files";
 static final String M3U_TYPE="audio/x-mpegurl";
 static Uri resultUri(String project,String name){return new Uri.Builder().scheme("content")
   .authority(AUTHORITY).appendPath("result").appendPath(project).appendPath(name).build();}
 @Override public boolean onCreate(){return true;}
 private File file(Uri uri)throws FileNotFoundException{List<String> parts=uri.getPathSegments();if(parts.size()!=3||!parts.get(0).equals("result")||!parts.get(1).matches("[a-f0-9-]{36}")||!Reports.FILES.contains(parts.get(2))&&!parts.get(2).equals("resultado.zip"))throw new FileNotFoundException();File f=new File(getContext().getFilesDir(),"proyectos/"+parts.get(1)+"/resultado/"+parts.get(2));if(!f.isFile())throw new FileNotFoundException();return f;}
 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{if(!mode.equals("r"))throw new FileNotFoundException("Solo lectura");return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.MODE_READ_ONLY);}
 @Override public String getType(Uri uri){String name=uri.getLastPathSegment();return name==null?"application/octet-stream":mimeType(name);}
 static String mimeType(String name){return name.endsWith(".m3u")?M3U_TYPE:name.endsWith(".zip")?"application/zip":name.endsWith(".html")?"text/html":name.endsWith(".xml")?"application/xml":name.endsWith(".json")?"application/json":"text/plain";}
 @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String order){try{File f=file(uri);String[] cols=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;MatrixCursor c=new MatrixCursor(cols);Object[] row=new Object[cols.length];for(int i=0;i<cols.length;i++)row[i]=cols[i].equals(OpenableColumns.DISPLAY_NAME)?f.getName():cols[i].equals(OpenableColumns.SIZE)?f.length():null;c.addRow(row);return c;}catch(Exception e){return null;}}
 @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}@Override public int update(Uri u,ContentValues v,String s,String[]a){throw new UnsupportedOperationException();}@Override public int delete(Uri u,String s,String[]a){throw new UnsupportedOperationException();}
}
