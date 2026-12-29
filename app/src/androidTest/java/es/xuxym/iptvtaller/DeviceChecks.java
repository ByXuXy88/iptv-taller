package es.xuxym.iptvtaller;
import android.app.*;import android.content.*;import android.net.Uri;import android.os.*;
import java.io.*;import java.util.*;import java.util.concurrent.*;import org.json.*;

/** Optional owner-signed test companion; never packaged in the delivered application. */
public final class DeviceChecks extends Instrumentation {
 Bundle options;MainActivity activity;
 @Override public void onCreate(Bundle args){options=args==null?new Bundle():args;start();}
 static void require(boolean good,String message){if(!good)throw new AssertionError(message);}
 @Override public void onStart(){Bundle out=new Bundle();String profile=null;Context ctx=getTargetContext();SharedPreferences prefs=ctx.getSharedPreferences("taller",0);
  if("snapshot".equals(options.getString("mode"))){snapshot(out);return;}
  try{
   profile=prefs.getString("profile","{}");String oldProject=prefs.getString("lastProject","");String oldGroups=prefs.getString("groups","[]");
   activity=(MainActivity)startActivitySync(new Intent(ctx,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
   activity.executor.submit(()->{}).get(15,TimeUnit.SECONDS);waitForIdleSync();
   String mode=options.getString("mode","file");
   if(mode.equals("file")){
    File input=new File(ctx.getExternalFilesDir(null),"device-input.m3u");require(input.isFile(),"Missing owner-provided test input");
    runOnMainSync(()->activity.startPreparation(input));await(180000);
    require(activity.report!=null&&activity.lastDir!=null,"No completed report");require(!prefs.getString("lastProject","").equals(oldProject),"Previous report returned instead of a new result");
    JSONObject summary=activity.report.getJSONObject("summary");out.putString("summary",summary.toString());
    for(String name:new String[]{"lista-preparada.m3u","lista-directos.m3u","favoritos-futbol.m3u","lista-original.m3u","informe.json","mi-perfil.json"}){
     File source=new File(activity.lastDir,name);require(source.isFile(),"Missing output "+name);File target=new File(ctx.getExternalFilesDir(null),"verified-"+name);Streaming.copy(new FileInputStream(source),target,Streaming.MAX_INPUT);
    }
    require(Streaming.hash(input).equals(Streaming.hash(new File(activity.lastDir,"lista-original.m3u"))),"Original differs");
    Uri uri=ResultProvider.resultUri(activity.lastDir.getParentFile().getName(),"lista-preparada.m3u");try(InputStream in=ctx.getContentResolver().openInputStream(uri)){require(in!=null&&in.read()=='#',"Export provider unreadable");}
    out.putString("project",activity.lastDir.getParentFile().getName());
   }else if(mode.equals("document")||mode.equals("blocked")){
    java.lang.reflect.Method method=MainActivity.class.getDeclaredMethod("loadM3u",Uri.class);method.setAccessible(true);
    Uri uri=mode.equals("document")?Uri.fromFile(new File(ctx.getExternalFilesDir(null),"device-input.m3u")):Uri.parse("content://es.xuxym.iptvtaller.test.waiting/wait");
    if(mode.equals("blocked")){
     for(int attempt=0;attempt<3;attempt++){
      runOnMainSync(()->{try{method.invoke(activity,uri);}catch(Exception e){throw new IllegalStateException(e);}});
      Thread.sleep(500);runOnMainSync(()->activity.cancelJob());await(3000);require(prefs.getString("lastProject","").equals(oldProject),"Blocked document replaced result");Thread.sleep(300);
     }
     File recovery=File.createTempFile("recovery-",".m3u",ctx.getCacheDir());
     try{
      try(OutputStream stream=new FileOutputStream(recovery)){stream.write("#EXTM3U\n#EXTINF:-1,Recovery fixture\nhttps://media.invalid/live\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));}
      Uri normal=Uri.fromFile(recovery);
      runOnMainSync(()->{try{method.invoke(activity,normal);}catch(Exception e){throw new IllegalStateException(e);}});await(5000);
      final String[] label={""};runOnMainSync(()->label[0]=activity.inputLabel.getText().toString());require(label[0].startsWith("M3U cargada"),"Document workers remained blocked after cancellation");
     }finally{recovery.delete();}
     out.putBoolean("repeatedPipeCancellationRecovered",true);
    }
    else {runOnMainSync(()->{try{method.invoke(activity,uri);}catch(Exception e){throw new IllegalStateException(e);}});await(60000);final String[] label={""};runOnMainSync(()->label[0]=activity.inputLabel.getText().toString());require(label[0].startsWith("M3U cargada"),"Document did not load");}
   }else if(mode.equals("url")){
    runOnMainSync(()->{activity.link.setText("https://raw.githubusercontent.com/ByXuXy88/iptv-taller/codex/iptv-taller-streaming/test/fixtures/url-playlist.txt");activity.prepare.performClick();});await(180000);
    require(!prefs.getString("lastProject","").equals(oldProject),"URL preparation did not publish a result");out.putString("summary",activity.report.getJSONObject("summary").toString());
    prefs.edit().putString("lastProject",oldProject).putString("groups",oldGroups).commit();
   }else if(mode.equals("cancel")){
    File input=new File(ctx.getExternalFilesDir(null),"device-input.m3u");runOnMainSync(()->{activity.startPreparation(input);activity.cancelJob();});await(30000);
    require(prefs.getString("lastProject","").equals(oldProject),"Cancellation replaced previous result");
   }else if(mode.equals("failure")){
    runOnMainSync(()->{activity.link.setText("https://wrong.host.badssl.com/");activity.prepare.performClick();});await(180000);
    require(prefs.getString("lastProject","").equals(oldProject),"Failure replaced previous result");
    final String[] message={""};runOnMainSync(()->message[0]=activity.statusText.getText().toString());require(message[0].contains("certificado"),"TLS failure not explained");out.putBoolean("certificateErrorShown",true);
   }else throw new AssertionError("Unknown test mode");
   out.putString("stream","DeviceChecks OK ("+mode+")\n");prefs.edit().putString("profile",profile).commit();finish(Activity.RESULT_OK,out);
  }catch(Throwable failure){
   StringBuilder trace=new StringBuilder();for(Map.Entry<Thread,StackTraceElement[]> entry:Thread.getAllStackTraces().entrySet())if(entry.getKey().getName().startsWith("pool-")){trace.append(entry.getKey().getState()).append('\n');for(StackTraceElement line:entry.getValue())trace.append(line.getClassName()).append('.').append(line.getMethodName()).append(':').append(line.getLineNumber()).append('\n');}
   out.putString("stream","DeviceChecks FAILED: "+failure.getClass().getSimpleName()+"\n"+trace);if(profile!=null)prefs.edit().putString("profile",profile).commit();finish(Activity.RESULT_CANCELED,out);
  }finally{if(profile!=null)prefs.edit().putString("profile",profile).commit();}
 }
 void await(long timeout)throws Exception{long start=System.currentTimeMillis();while(true){final boolean[] busy={false};runOnMainSync(()->busy[0]=activity.busy);if(!busy[0])return;if(System.currentTimeMillis()-start>timeout)throw new TimeoutException();Thread.sleep(250);}}
 void snapshot(Bundle out){try{
  UiAutomation automation=getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES);android.accessibilityservice.AccessibilityServiceInfo info=automation.getServiceInfo();info.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;automation.setServiceInfo(info);
  android.view.accessibility.AccessibilityNodeInfo root=null;
  for(android.view.accessibility.AccessibilityWindowInfo window:automation.getWindows()){android.view.accessibility.AccessibilityNodeInfo candidate=window.getRoot();if(candidate==null)continue;String candidatePackage=String.valueOf(candidate.getPackageName());if(candidatePackage.equals("es.xuxym.iptvtaller")||candidatePackage.equals("com.pecana.iptvextremepro")||candidatePackage.endsWith("documentsui")||candidatePackage.equals("android")){root=candidate;break;}}
  require(root!=null,"No allowed application window");String pkg=String.valueOf(root.getPackageName());
  require(pkg.equals("es.xuxym.iptvtaller")||pkg.equals("com.pecana.iptvextremepro")||pkg.endsWith("documentsui")||pkg.equals("android"),"Owner is using another app");
  JSONArray rows=new JSONArray();ArrayDeque<android.view.accessibility.AccessibilityNodeInfo> queue=new ArrayDeque<>();queue.add(root);int visited=0;
  while(!queue.isEmpty()&&visited++<800){android.view.accessibility.AccessibilityNodeInfo n=queue.remove();android.graphics.Rect rect=new android.graphics.Rect();n.getBoundsInScreen(rect);String text=n.getText()==null?"":n.getText().toString();String desc=n.getContentDescription()==null?"":n.getContentDescription().toString();
   if(n.isVisibleToUser()&&(!text.isEmpty()||!desc.isEmpty())){JSONObject row=new JSONObject();row.put("text",Reports.safe(text));row.put("description",Reports.safe(desc));row.put("bounds",rect.toShortString());row.put("checked",n.isChecked());rows.put(row);}
   for(int i=0;i<n.getChildCount();i++){android.view.accessibility.AccessibilityNodeInfo child=n.getChild(i);if(child!=null)queue.add(child);}
  }
  out.putString("snapshot",rows.toString());finish(Activity.RESULT_OK,out);
 }catch(Throwable failure){out.putString("stream","No allowed fresh UI snapshot: "+failure.getClass().getSimpleName());finish(Activity.RESULT_CANCELED,out);}}
}
