package es.xuxym.iptvtaller;
import android.content.*;import android.database.Cursor;import android.net.Uri;import android.os.*;import java.io.*;
/** Test APK only: a synthetic pipe, never a path into user storage. */
public final class WaitingFixtureProvider extends ContentProvider {
 public boolean onCreate(){return true;}
 public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  if(!"r".equals(mode)||!"/wait".equals(uri.getPath()))throw new FileNotFoundException();
  try{ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();new Thread(()->{try{Thread.sleep(10000);pipe[1].close();}catch(Exception ignored){}},"Fixture pipe").start();return pipe[0];}catch(IOException e){throw new FileNotFoundException();}
 }
 public String getType(Uri uri){return "audio/x-mpegurl";}public Cursor query(Uri u,String[] p,String s,String[] a,String o){return null;}public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
