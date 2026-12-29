package es.xuxym.iptvtaller;

import android.app.*;import android.os.*;import android.content.*;import android.content.res.ColorStateList;import android.graphics.Typeface;import android.graphics.drawable.GradientDrawable;import android.net.Uri;import android.text.*;import android.view.*;import android.view.inputmethod.EditorInfo;import android.view.inputmethod.InputMethodManager;import android.widget.*;
import org.json.*;import java.io.*;import java.nio.ByteBuffer;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.*;import java.util.concurrent.*;

public class MainActivity extends Activity {
 static final int BG=0xff0b111b,PANEL=0xff142131,TEXT=0xffe6eef5,MUTED=0xff9cadc1,ACCENT=0xffa5efd4,LINE=0xff304256;
 final ExecutorService executor=Executors.newSingleThreadExecutor();final Handler ui=new Handler(Looper.getMainLooper());
 private static final Executor DOCUMENT_IO=new ThreadPoolExecutor(0,2,30,TimeUnit.SECONDS,new SynchronousQueue<>(),r->{Thread t=new Thread(r,"Taller archivo");t.setDaemon(true);return t;});
 static final long MAX_M3U_BYTES=100L*1024*1024;
 static final int CATALOG_LIMIT=5000;
 static final String COMPLETE_M3U="lista-preparada.m3u",LIVE_M3U="lista-directos.m3u",FAVORITES_M3U="favoritos-futbol.m3u";
 static final String IPTV_EXTREME_PRO="com.pecana.iptvextremepro";
 private static boolean guideTempsCleaned;
 Core.Config config;SharedPreferences prefs;ScrollView scroll;LinearLayout body,statusCard,resultCard,statsGrid;EditText link;TextView inputLabel,statusText,summary,sourcesText;ProgressBar progress;Button prepare,importButton,cancel;File chosenFile,lastDir,pendingExport;JSONObject report;JSONArray catalog=new JSONArray();List<String> originalGroups=new ArrayList<>();
 Job activeJob;
 boolean busy,exitAfterJob;
 @Override public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences("taller",MODE_PRIVATE);config=ConfigStore.read(prefs.getString("profile","{}"));buildUi();cleanupIncomplete();restore();}
 private void cleanupIncomplete(){executor.execute(()->{
  synchronized(MainActivity.class){
   if(!guideTempsCleaned){
    Network.cleanupTemporaryGuides(new File(getFilesDir(),"guias"));
    guideTempsCleaned=true;
   }
  }
  File[] cached=getCacheDir().listFiles();if(cached!=null)for(File file:cached)if(file.getName().startsWith("importada-")&&file.getName().endsWith(".m3u"))file.delete();
  String current=prefs.getString("lastProject","");File[] projects=new File(getFilesDir(),"proyectos").listFiles();
  if(projects!=null)for(File project:projects)if(project.isDirectory()&&!project.getName().equals(current)&&new File(project,".attempt-v1.1").exists())removeAttempt(project);
 });}
 int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(2),1);return t;}
 GradientDrawable shape(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}void gap(LinearLayout l,int h){Space s=new Space(this);l.addView(s,new LinearLayout.LayoutParams(1,dp(h)));}
 LinearLayout card(){LinearLayout c=column();c.setPadding(dp(19),dp(20),dp(19),dp(20));c.setBackground(shape(PANEL,LINE,17));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(17);body.addView(c,p);return c;}
 Button button(String title,boolean primary,Runnable action){Button b=new Button(this);b.setText(title);b.setTextSize(14);b.setAllCaps(false);b.setTextColor(primary?0xff10362b:TEXT);b.setTypeface(null,primary?Typeface.BOLD:Typeface.NORMAL);b.setBackground(shape(primary?ACCENT:0xff223448,primary?0:LINE,10));b.setMinHeight(dp(49));b.setPadding(dp(12),dp(10),dp(12),dp(10));b.setOnClickListener(v->action.run());return b;}
 void addButton(LinearLayout parent,Button b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(49));p.topMargin=dp(10);parent.addView(b,p);}
 EditText edit(String hint){EditText e=new EditText(this);e.setHint(hint);e.setTextColor(TEXT);e.setHintTextColor(MUTED);e.setTextSize(14);e.setSingleLine(true);e.setPadding(dp(13),dp(12),dp(13),dp(12));e.setBackground(shape(BG,LINE,9));e.setSelectAllOnFocus(false);return e;}
 void buildUi(){scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);body=column();body.setPadding(dp(20),dp(20),dp(20),dp(30));scroll.addView(body);setContentView(scroll);
  TextView brand=text("◈  IPTV Taller",23,ACCENT);brand.setTypeface(null,Typeface.BOLD);body.addView(brand);gap(body,6);body.addView(text("ANDROID  ·  TODO EN TU TELÉFONO",10,MUTED));gap(body,27);TextView title=text("Tu lista,\npreparada.",34,TEXT);title.setTypeface(null,Typeface.BOLD);body.addView(title);gap(body,10);body.addView(text("Pega el enlace o selecciona una M3U. Aplicamos tus reglas y conservamos el original.",15,MUTED));
  LinearLayout input=card();TextView h=text("1   Carga tu lista",18,TEXT);h.setTypeface(null,Typeface.BOLD);input.addView(h);gap(input,15);
  link=edit("Enlace M3U de tu proveedor");link.setContentDescription("Enlace M3U");
  link.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  link.setSaveEnabled(false);
  link.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
  if(Build.VERSION.SDK_INT>=30)link.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO);
  link.setImeOptions(link.getImeOptions()|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  input.addView(link,new LinearLayout.LayoutParams(-1,dp(51)));
  addButton(input,button("Pegar enlace",false,()->{
   if(busy)return;
   android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);
   ClipData clip=clipboard.getPrimaryClip();
   if(clip!=null&&clip.getItemCount()>0){
    CharSequence value=clip.getItemAt(0).getText();
    if(value!=null){link.setText(value);link.setSelection(link.length());}
   }
  }));
  prepare=button("Preparar lista  →",true,()->startPreparation(null));prepare.setContentDescription("Preparar lista");addButton(input,prepare);importButton=button("O seleccionar un archivo M3U",false,()->pick(201));addButton(input,importButton);inputLabel=text("No se sube tu lista a ningún servicio de esta herramienta.",12,MUTED);gap(input,12);input.addView(inputLabel);
  LinearLayout rules=card();rules.addView(text("2   Tus preferencias",18,TEXT));gap(rules,7);rules.addView(text("Limpieza, categorías, versiones, logos y guía. Guarda tus reglas para futuras listas.",13,MUTED));addButton(rules,button("Personalizar reglas",false,this::rulesDialog));addButton(rules,button("Fuentes EPG y perfiles",false,this::profileMenu));
  statusCard=card();statusText=text("Preparando…",14,TEXT);statusText.setContentDescription("Estado de preparación");statusCard.addView(statusText);progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setProgressTintList(ColorStateList.valueOf(ACCENT));progress.setMax(100);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(9));p.topMargin=dp(17);statusCard.addView(progress,p);cancel=button("Cancelar preparación",false,this::cancelJob);addButton(statusCard,cancel);statusCard.setVisibility(View.GONE);
  resultCard=card();TextView done=text("3   Tu lista está preparada",20,ACCENT);done.setTypeface(null,Typeface.BOLD);resultCard.addView(done);gap(resultCard,14);summary=text("",16,TEXT);summary.setContentDescription("Resumen de la lista");resultCard.addView(summary);statsGrid=column();gap(resultCard,10);resultCard.addView(statsGrid);
  addButton(resultCard,button("Guardar M3U completa",true,()->export(COMPLETE_M3U)));
  addButton(resultCard,button("Guardar directos",false,()->export(LIVE_M3U)));
  addButton(resultCard,button("Guardar favoritos",false,()->export(FAVORITES_M3U)));
  addButton(resultCard,button("Abrir IPTV Extreme Pro",false,this::openIptvExtreme));
  addButton(resultCard,button("Abrir portal oficial",false,this::openOfficialPortal));
  gap(resultCard,8);
  resultCard.addView(text("En el portal introduces la MAC del reproductor, el nombre de la lista y la URL de la M3U alojada.",12,MUTED));
  addButton(resultCard,button("URL preparada",false,this::preparedUrlInfo));
  addButton(resultCard,button("Compartir M3U",false,()->share(COMPLETE_M3U)));
  addButton(resultCard,button("Revisar canales y guías",false,this::review));
  addButton(resultCard,button("Informe y copia original",false,this::filesMenu));
  addButton(resultCard,button("Aplicar reglas a esta copia otra vez",false,()->startPreparation(new File(lastDir.getParentFile(),"origen.m3u"))));
  gap(resultCard,12);resultCard.addView(text("La M3U lleva las asociaciones y las fuentes EPG utilizadas. La detección automática depende del reproductor. Los favoritos se exportan como una lista independiente.",12,MUTED));sourcesText=text("",12,MUTED);gap(resultCard,14);resultCard.addView(sourcesText);resultCard.setVisibility(View.GONE);
  gap(body,25);Button about=button("Acerca de y privacidad",false,this::about);body.addView(about,new LinearLayout.LayoutParams(-1,dp(47)));gap(body,10);body.addView(text("IPTV Taller 1.1 · No modifica otras aplicaciones",11,MUTED));
 }
 void notifyUser(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void saveConfig(){prefs.edit().putString("profile",ConfigStore.write(config,false)).apply();}
 void pick(int code){if(busy){notifyUser("Espera a que termine la preparación.");return;}Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,code);}
 void restore(){
  String id=prefs.getString("lastProject","");
  if(!id.matches("[a-f0-9-]{36}"))return;
  File project=new File(getFilesDir(),"proyectos/"+id);
  File result=new File(project,"resultado");
  if(!new File(result,"informe.json").isFile())return;
  executor.execute(()->{
   try{
    JSONObject saved=Reports.load(new File(result,"informe.json"));
    JSONArray cat=Reports.loadCatalog(new File(result,"catalogo.json"),CATALOG_LIMIT);
    JSONArray groups=new JSONArray(prefs.getString("groups","[]"));
    ui.post(()->{
     if(isDestroyed())return;
     lastDir=result;
     chosenFile=new File(project,"origen.m3u");
     report=saved;
     catalog=cat;
     originalGroups.clear();
     for(int n=0;n<groups.length();n++)originalGroups.add(groups.optString(n));
     if(!busy)showResult(false);
     inputLabel.setText("Copia de tu última lista disponible. Puedes pegar un enlace nuevo o volver a prepararla.");
    });
   }catch(Exception ignored){}
  });
 }

 private static final class Job {
  volatile boolean cancelled;
  private Thread worker;
  private boolean finished;
  File attempt;
  String error;

  Job(String error){this.error=error;}

  synchronized void enter(){worker=Thread.currentThread();}

  synchronized boolean cancel(){
   if(finished||cancelled)return false;
   cancelled=true;
   if(worker!=null)worker.interrupt();
   return true;
  }

  synchronized boolean seal(){
   finished=true;
   worker=null;
   return !cancelled;
  }

  void check()throws InterruptedIOException{
   if(cancelled||Thread.currentThread().isInterrupted())throw new InterruptedIOException();
  }
 }

 private interface JobWork { Runnable run(Job job)throws Exception; }

 private void runJob(String initial,String error,JobWork work){
  Job job=new Job(error);
  activeJob=job;
  busy=true;
  statusCard.setVisibility(View.VISIBLE);
  resultCard.setVisibility(View.GONE);
  statusText.setText(initial);
  progress.setProgress(0);
  cancel.setEnabled(true);
  cancel.setVisibility(View.VISIBLE);
  prepare.setEnabled(false);
  importButton.setEnabled(false);
  link.setEnabled(false);
  getSystemService(InputMethodManager.class).hideSoftInputFromWindow(link.getWindowToken(),0);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  executor.execute(()->{
   job.enter();
   Runnable success=null;
   boolean keep;
   try{
    job.check();
    success=work.run(job);
    job.check();
   }catch(SizeLimitException e){
    job.error="La M3U supera el límite de 100 MiB.";
   }catch(Network.DownloadException e){
    job.error=e.getMessage()+" Reintenta con una URL válida o selecciona un archivo M3U. Tu resultado anterior sigue disponible.";
    success=null;
   }catch(DocumentTimeoutException e){
    job.error="El proveedor de archivos no respondió a tiempo. Prueba otra copia local o pega el enlace M3U. Tu último resultado sigue disponible.";
    success=null;
   }catch(Exception ignored){
    success=null;
   }finally{
    keep=job.seal()&&success!=null;
    Thread.interrupted();
    if(!keep&&job.attempt!=null)removeAttempt(job.attempt);
   }
   Runnable done=keep?success:null;
   ui.post(()->{
    if(isDestroyed()){
     if(job.attempt!=null)new Thread(()->removeAttempt(job.attempt),"IPTV Taller limpieza").start();
     return;
    }
    activeJob=null;
    busy=false;
    prepare.setEnabled(true);
    importButton.setEnabled(true);
    link.setEnabled(true);
    cancel.setVisibility(View.GONE);
    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    if(exitAfterJob){finish();return;}
    if(done!=null){
     progress.setProgress(100);
     done.run();
    }else{
     statusText.setText(job.cancelled?"Operación cancelada. Las copias guardadas se conservan.":job.error);
     showResult(false);
    }
   });
  });
 }

 private boolean isCachedImport(File file){
  return file!=null&&getCacheDir().equals(file.getParentFile());
 }

 private static void removeAttempt(File file){
  File[] children=file.listFiles();
  if(children!=null)for(File child:children)removeAttempt(child);
  file.delete();
 }

 private void updateProgress(Job job,int percent,String label){
  ui.post(()->{
   if(activeJob!=job||job.cancelled||isDestroyed())return;
   progress.setProgress(Math.max(progress.getProgress(),Math.min(99,percent)));
   statusText.setText(label);
  });
 }

 private static int stage(int start,int end,int percent){
  return start+(end-start)*Math.max(0,Math.min(100,percent))/100;
 }

 private static final class SizeLimitException extends IOException {}
 private static final class DocumentTimeoutException extends IOException {}

 private void copyDocument(Uri uri,File file,Job job)throws Exception{
  CancellationSignal signal=new CancellationSignal();java.util.concurrent.atomic.AtomicBoolean aborted=new java.util.concurrent.atomic.AtomicBoolean();
  java.util.concurrent.atomic.AtomicReference<ParcelFileDescriptor> opened=new java.util.concurrent.atomic.AtomicReference<>();
  FutureTask<Void> transfer=new FutureTask<>(()->{
   try(ParcelFileDescriptor descriptor=getContentResolver().openFileDescriptor(uri,"r",signal)){
    if(descriptor==null)throw new IOException();opened.set(descriptor);job.check();if(aborted.get())throw new InterruptedIOException();
    long length=descriptor.getStatSize();if(length>MAX_M3U_BYTES)throw new SizeLimitException();
    try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(descriptor);OutputStream out=new FileOutputStream(file)){
     byte[] buffer=new byte[65536];long size=0,last=0;int n;
     android.system.StructPollfd poll=new android.system.StructPollfd();poll.fd=descriptor.getFileDescriptor();poll.events=(short)(android.system.OsConstants.POLLIN|android.system.OsConstants.POLLERR|android.system.OsConstants.POLLHUP);
     // A document provider may return a pipe that stays open without producing data.
     // Poll in bounded intervals so cancelling does not strand a worker in read().
     while(true){job.check();if(aborted.get())throw new InterruptedIOException();if(android.system.Os.poll(new android.system.StructPollfd[]{poll},250)==0)continue;job.check();if(aborted.get())throw new InterruptedIOException();n=in.read(buffer);if(n<0)break;job.check();if(aborted.get())throw new InterruptedIOException();size+=n;if(size>MAX_M3U_BYTES)throw new SizeLimitException();out.write(buffer,0,n);
      if(size-last>=512*1024){last=size;updateProgress(job,length>0?(int)(size*39/length):10,"Copiando M3U · "+size/(1024*1024)+" MiB");}
     }
     if(length>=0&&length!=size)throw new IOException();
    }
   }finally{opened.set(null);if(aborted.get())file.delete();}
   return null;
  });
  boolean complete=false;long deadline=SystemClock.elapsedRealtime()+180000;
  try{
   DOCUMENT_IO.execute(transfer);
   while(true){job.check();try{transfer.get(250,TimeUnit.MILLISECONDS);complete=true;return;}catch(TimeoutException e){if(SystemClock.elapsedRealtime()>=deadline)throw new DocumentTimeoutException();}}
  }catch(InterruptedException e){Thread.currentThread().interrupt();throw new InterruptedIOException();}
   catch(ExecutionException e){Throwable cause=e.getCause();if(cause instanceof Exception)throw (Exception)cause;throw new IOException();}
  finally{if(!complete){aborted.set(true);transfer.cancel(true);Thread closer=new Thread(()->{ParcelFileDescriptor active=opened.getAndSet(null);if(active!=null)try{active.close();}catch(IOException ignored){}signal.cancel();},"Taller cancelar archivo");closer.setDaemon(true);closer.start();file.delete();}}
 }

 private static void copy(InputStream input,OutputStream output,long limit,Job job)throws IOException{
  byte[] buffer=new byte[65536];
  long total=0;
  int count;
  while((count=input.read(buffer))!=-1){
   if(job!=null)job.check();
   total+=count;
   if(total>limit)throw new SizeLimitException();
   output.write(buffer,0,count);
  }
 }

 private static List<String> groups(Core.Playlist playlist,Job job)throws InterruptedIOException{
  Set<String> names=new LinkedHashSet<>();
  for(Core.Record record:playlist.records){
   job.check();
   names.add(record.group);
  }
  return new ArrayList<>(names);
 }

 private void discardImport(File file){
  if(isCachedImport(file))executor.execute(file::delete);
 }

 void startPreparation(File forced){
  if(busy)return;
  String address=forced!=null?"":link.getText().toString().trim();
  File selected=forced!=null?forced:chosenFile;
  File previousProject=lastDir==null?null:lastDir.getParentFile();
  if(address.isEmpty()&&selected==null){notifyUser("Pega un enlace o selecciona una M3U.");return;}
  if(!address.isEmpty()&&!Core.http(address)){notifyUser("Introduce un enlace M3U HTTP o HTTPS.");return;}
  Core.Config selectedConfig=ConfigStore.read(ConfigStore.write(config,false));
  saveConfig();
  if(!address.isEmpty())link.setText("");
  runJob(address.isEmpty()?"Copiando la M3U…":"Descargando la M3U…",
    "No se pudo guardar una copia privada de la M3U.",job->{
   File project=new File(getFilesDir(),"proyectos/"+UUID.randomUUID());
   if(!project.mkdirs())throw new IOException();
   job.attempt=project;
   if(!new File(project,".attempt-v1.1").createNewFile())throw new IOException();
   File input=new File(project,"origen.m3u");
   if(!address.isEmpty()){
    job.error="No se pudo descargar la M3U. Revisa el enlace, la conexión y el límite de 100 MiB.";
    Network.download(address,input,MAX_M3U_BYTES,(n,label)->updateProgress(job,stage(0,16,n),label));
   }else{
    try(InputStream in=new FileInputStream(selected);OutputStream out=new FileOutputStream(input)){
     copy(in,out,MAX_M3U_BYTES,job);
    }
   }
   job.check();
   job.error="No se pudo leer la M3U. Comprueba el formato UTF-8 y el contenido del archivo.";
   updateProgress(job,17,"Leyendo la M3U…");
   Core.Playlist parsed=Streaming.read(input,(n,label)->updateProgress(job,stage(17,30,n*10),label));
   List<String> names=groups(parsed,job);
   List<String> statuses=new ArrayList<>();
   List<Core.Guide> guides=Collections.emptyList();
   File resultDir=new File(project,"resultado");
   JSONObject ready;
   JSONArray cat;
   try{
    job.error="No se pudieron procesar las guías ni organizar los canales.";
    updateProgress(job,31,"Copia guardada · "+parsed.inputRecords+" entradas. Buscando guías…");
    String derivedGuide=Network.projectGuide(address,selected,previousProject,project);
    guides=Network.guides(selectedConfig,parsed,derivedGuide,new File(getFilesDir(),"guias"),
      (n,label)->updateProgress(job,stage(31,62,(n-12)*100/43),"Descargando y leyendo las guías…"),statuses);
    job.check();
    updateProgress(job,63,"Organizando los canales y asociando las guías…");
    Core.Result result=Core.analyze(parsed,selectedConfig,guides);
    job.check();
    job.error="No se pudo guardar y verificar el resultado.";
    updateProgress(job,70,"Escribiendo y verificando las listas y la guía…");
    try{
     Streaming.write(parsed,result,selectedConfig,resultDir,(n,label)->updateProgress(job,n,label));
    }catch(IOException e){
     if(new File(resultDir,COMPLETE_M3U).length()>MAX_M3U_BYTES||new File(resultDir,LIVE_M3U).length()>MAX_M3U_BYTES)
      job.error="La M3U de salida supera el límite de 100 MiB. Tu último resultado sigue disponible.";
     throw e;
    }
    job.check();
    updateProgress(job,95,"Guardando el informe y el catálogo…");
    Reports.write(result,selectedConfig,guides,statuses,resultDir);
    ready=Reports.load(new File(resultDir,"informe.json"));
    cat=Reports.loadCatalog(new File(resultDir,"catalogo.json"),CATALOG_LIMIT);
   }finally{
    Core.cleanupGuides(guides);
   }
   return ()->{
    discardImport(chosenFile);
    lastDir=resultDir;
    chosenFile=input;
    report=ready;
    catalog=cat;
    originalGroups=names;
    boolean saved=prefs.edit().putString("lastProject",project.getName()).putString("groups",new JSONArray(names).toString()).commit();
    if(saved)new File(project,".attempt-v1.1").delete();
    inputLabel.setText("Original guardado en la app. Puedes exportar la copia cuando quieras.");
    statusText.setText("Lista preparada · enlaces y catálogo verificados");
    showResult(true);
   };
  });
 }

 void cancelJob(){
  if(activeJob==null||!activeJob.cancel())return;
  cancel.setEnabled(false);
  statusText.setText("Cancelando y limpiando los archivos temporales…");
 }
 void showResult(boolean move){
  if(report==null)return;
  JSONObject s=report.optJSONObject("summary");
  if(s==null)return;
  Locale locale=Locale.getDefault();
  String counts=String.format(locale,"%,d canales · %,d bajo demanda",s.optInt("live"),s.optInt("vod"));
  if(s.has("movies")&&s.has("series"))counts+=String.format(locale,"\n%,d películas · %,d entradas de series",s.optInt("movies"),s.optInt("series"));
  summary.setText(counts+String.format(locale,"\n%,d favoritos de fútbol · %,d logos completados",s.optInt("favorites"),s.optInt("logosAdded")));
  statsGrid.removeAllViews();
  LinearLayout first=new LinearLayout(this),second=new LinearLayout(this);
  addStat(first,s.optInt("live"),"canales conservados",ACCENT,()->review(0));
  addStat(first,s.optInt("guide"),"con guía detallada",ACCENT,()->review(1));
  addStat(second,s.optInt("pending")+s.optInt("generic"),"guías para revisar",0xffedcf94,()->review(4));
  addStat(second,s.optInt("removedCount",s.optInt("removed")),"entradas retiradas",TEXT,this::removedDialog);
  statsGrid.addView(first);
  gap(statsGrid,8);
  statsGrid.addView(second);
  JSONArray sources=report.optJSONArray("sources");
  List<String> lines=new ArrayList<>();
  if(sources!=null)for(int n=0;n<sources.length();n++)lines.add(sources.optString(n));
  sourcesText.setText(String.join("\n",lines));
  resultCard.setVisibility(View.VISIBLE);
  if(move)scroll.post(()->scroll.smoothScrollTo(0,resultCard.getTop()));
 }
 void addStat(LinearLayout row,int value,String label,int color,Runnable action){LinearLayout c=column();c.setPadding(dp(12),dp(14),dp(10),dp(14));c.setBackground(shape(0xff1b2c3e,0,10));TextView number=text(String.format(Locale.getDefault(),"%,d",value),26,color);number.setTypeface(null,Typeface.BOLD);c.addView(number);c.addView(text(label,11,MUTED));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(dp(3),0,dp(3),0);row.addView(c,p);c.setOnClickListener(v->action.run());c.setContentDescription(value+" "+label);}
 void removedDialog(){
  if(report==null)return;
  JSONArray rows=report.optJSONArray("removed");
  int shown=rows==null?0:Math.min(rows.length(),250);
  JSONObject counts=report.optJSONObject("summary");
  int total=counts==null?shown:counts.optInt("removedCount",counts.optInt("removed",shown));
  StringBuilder details=new StringBuilder();
  if(total>shown)details.append("Se muestran ").append(shown).append(" de ").append(total).append(" entradas retiradas.\n\n");
  for(int n=0;n<shown;n++){
   JSONObject row=rows.optJSONObject(n);
   if(row!=null)details.append(row.optString("name")).append(" · ").append(row.optString("reason")).append("\n\n");
  }
  new AlertDialog.Builder(this).setTitle("Entradas retiradas")
    .setMessage(details.length()==0?"No se ha retirado ninguna entrada.":details.toString())
    .setPositiveButton("Cerrar",null).show();
 }

 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  File exportFile=request==202?pendingExport:null;
  if(request==202)pendingExport=null;
  if(result!=RESULT_OK||data==null||data.getData()==null)return;
  Uri uri=data.getData();
  if(request==201&&!busy)loadM3u(uri);
  else if(request==202)saveExport(exportFile,uri);
  else if(request==203&&!busy)loadProfile(uri);
 }

 private void loadM3u(Uri uri){
  runJob("Copiando el archivo M3U…","No se pudo leer el archivo seleccionado.",job->{
   File file=File.createTempFile("importada-",".m3u",getCacheDir());
   job.attempt=file;
   copyDocument(uri,file,job);
   job.check();
   job.error="No se pudo leer la M3U. Comprueba el formato UTF-8 y el contenido del archivo.";
   updateProgress(job,40,"Leyendo la M3U…");
   Core.Playlist parsed=Streaming.read(file,(n,label)->updateProgress(job,stage(40,99,n*10),label));
   List<String> names=groups(parsed,job);
   long entries=parsed.inputRecords;
   return ()->{
    discardImport(chosenFile);
    chosenFile=file;
    originalGroups=names;
    inputLabel.setText("M3U cargada · "+entries+" entradas. Pulsa Preparar lista.");
    statusCard.setVisibility(View.GONE);
    showResult(false);
    notifyUser("Lista cargada. Puedes elegir los grupos antes de prepararla.");
   };
  });
 }

 private void loadProfile(Uri uri){
  executor.execute(()->{
   try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
    if(in==null)throw new IOException();
    copy(in,out,1024*1024,null);
    String json=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(out.toByteArray())).toString();
    new JSONObject(json);
    Core.Config loaded=ConfigStore.read(json);
    ui.post(()->{
     if(isDestroyed())return;
     config=loaded;
     saveConfig();
     notifyUser("Perfil importado. Se aplicará en la próxima preparación.");
    });
   }catch(Exception e){ui.post(()->notifyUser("No se pudo leer el perfil. Comprueba su formato."));}
  });
 }

 private void saveExport(File file,Uri uri){
  executor.execute(()->{
   try{
    if(file==null||!file.isFile())throw new IOException();
    try(InputStream in=new FileInputStream(file);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
     if(out==null)throw new IOException();
     copy(in,out,Long.MAX_VALUE,null);
    }
    ui.post(()->notifyUser("Archivo guardado."));
   }catch(Exception e){ui.post(()->notifyUser("No se pudo guardar el archivo. La copia de la app sigue disponible."));}
  });
 }

 void export(String name){
  if(lastDir==null||busy){notifyUser("Prepara una lista primero.");return;}
  File directory=lastDir;
  File file=new File(directory,name);
  if(name.equals("resultado.zip")){
   statusCard.setVisibility(View.VISIBLE);
   statusText.setText("Preparando paquete privado…");
   executor.execute(()->{
    try{
     Core.zip(directory,file,Reports.FILES);
     ui.post(()->{if(!isDestroyed())savePicker(file);});
    }catch(Exception e){ui.post(()->notifyUser("No se pudo crear el paquete."));}
   });
  }else savePicker(file);
 }

 void savePicker(File file){
  if(!file.isFile()){notifyUser("El archivo no está disponible.");return;}
  pendingExport=file;
  Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);
  intent.addCategory(Intent.CATEGORY_OPENABLE);
  intent.setType(ResultProvider.mimeType(file.getName()));
  intent.putExtra(Intent.EXTRA_TITLE,file.getName());
  startActivityForResult(intent,202);
 }

 private Uri resultUri(String name){
  return ResultProvider.resultUri(lastDir.getParentFile().getName(),name);
 }

 private Intent m3uIntent(String action,String mime,Uri uri){
  Intent intent=new Intent(action);
  if(Intent.ACTION_VIEW.equals(action))intent.setDataAndType(uri,mime);
  else intent.setType(mime).putExtra(Intent.EXTRA_STREAM,uri);
  intent.setClipData(ClipData.newRawUri("M3U preparada",uri));
  intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  return intent;
 }

 void share(String name){
  if(lastDir==null||busy)return;
  Intent intent=m3uIntent(Intent.ACTION_SEND,ResultProvider.M3U_TYPE,resultUri(name));
  startActivity(Intent.createChooser(intent,"Compartir tu M3U privada"));
 }

 private void openIptvExtreme(){
  if(lastDir==null||busy)return;
  // The installed player resolves ACTION_VIEW but only opens its current list.
  // A matching intent filter is not evidence that an M3U was imported.
  Intent launch=getPackageManager().getLaunchIntentForPackage(IPTV_EXTREME_PRO);
  AlertDialog.Builder instructions=new AlertDialog.Builder(this).setTitle("Importar en IPTV Extreme Pro")
    .setMessage("Guarda la M3U completa o la ligera de directos. En IPTV Extreme Pro, abre Listas → Añadir lista → Fichero o enlace a la lista y selecciona el archivo guardado con un nombre nuevo. Conserva tu lista anterior hasta comprobarla. Esta versión del reproductor no importa directamente el archivo compartido.")
    .setNeutralButton("Guardar M3U",(d,n)->export(COMPLETE_M3U))
    .setNegativeButton("Cerrar",null);
  if(launch!=null)instructions.setPositiveButton("Abrir aplicación",(d,n)->{
   try{startActivity(launch);}catch(ActivityNotFoundException|SecurityException e){notifyUser("No se pudo abrir IPTV Extreme Pro.");}
  });
  instructions.show();
 }

 private void openOfficialPortal(){
  Intent intent=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.iptvextreme.eu/"));
  try{startActivity(intent);}catch(ActivityNotFoundException e){notifyUser("No hay un navegador disponible para abrir el portal.");}
 }

 private void preparedUrlInfo(){
  new AlertDialog.Builder(this).setTitle("URL preparada")
    .setMessage("Para usar un enlace, guarda la M3U completa y alójala en un servidor HTTPS privado. El reproductor debe poder acceder con un método compatible y descargar la M3U completa desde esa dirección.")
    .setPositiveButton("Guardar M3U",(d,n)->export(COMPLETE_M3U))
    .setNegativeButton("Cerrar",null).show();
 }

 void filesMenu(){
  String[] titles={"Copia original M3U","Informe completo HTML","Guía XMLTV (instantánea)","Perfil reutilizable","Paquete con todos los archivos"};
  String[] names={"lista-original.m3u","informe.html","guia.xml","mi-perfil.json","resultado.zip"};
  new AlertDialog.Builder(this).setTitle("Guardar archivos").setItems(titles,(d,n)->{
   if(names[n].equals("resultado.zip"))new AlertDialog.Builder(this)
     .setMessage("El paquete incluye la lista original y sus enlaces privados. Guárdalo para ti.")
     .setPositiveButton("Guardar paquete",(x,y)->export(names[n])).setNegativeButton("Cancelar",null).show();
   else export(names[n]);
  }).setNegativeButton("Cerrar",null).show();
 }
 void rulesDialog(){if(busy){notifyUser("Espera a que termine la preparación.");return;}String[] titles={"Retirar series y películas en bucle reconocidas","Quitar copias completamente idénticas","Organizar categorías y versiones de calidad","Unir generalistas, noticias y entretenimiento","Distinguir nombres de señales repetidas","Reparar asociaciones EPG fiables","Completar logos ausentes","Conservar el catálogo bajo demanda","Preparar favoritos de fútbol","Actualizar guías al preparar (caché de 24 h)"};LinearLayout form=column();form.setPadding(dp(15),0,dp(15),0);List<CheckBox> checks=new ArrayList<>();for(int n=0;n<titles.length;n++){CheckBox cb=new CheckBox(this);cb.setText(titles[n]);cb.setTextSize(14);try{cb.setChecked(Core.Config.class.getField(ConfigStore.KEYS[n]).getBoolean(config));}catch(Exception ignored){}checks.add(cb);form.addView(cb);}form.addView(text("Señales por calidad (1–4)",13,MUTED));EditText alternatives=edit("");alternatives.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);alternatives.setText(""+config.maxAlternatives);form.addView(alternatives);form.addView(text("Canales auxiliares de fútbol (1–13)",13,MUTED));EditText auxiliary=edit("");auxiliary.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);auxiliary.setText(""+config.maxAuxiliary);form.addView(auxiliary);addButton(form,button("Elegir grupos de la lista",false,this::groupsDialog));form.addView(text("Excluir nombres exactos, uno por línea",13,MUTED));EditText excluded=edit("");excluded.setSingleLine(false);excluded.setMinLines(2);excluded.setText(String.join("\n",config.excludedNames));form.addView(excluded);ScrollView sv=new ScrollView(this);sv.addView(form);new AlertDialog.Builder(this).setTitle("Tus reglas").setView(sv).setPositiveButton("Guardar",(d,n)->{for(int k=0;k<checks.size();k++)try{Core.Config.class.getField(ConfigStore.KEYS[k]).setBoolean(config,checks.get(k).isChecked());}catch(Exception ignored){}try{config.maxAlternatives=Math.max(1,Math.min(4,Integer.parseInt(alternatives.getText().toString())));config.maxAuxiliary=Math.max(1,Math.min(13,Integer.parseInt(auxiliary.getText().toString())));}catch(Exception ignored){}config.excludedNames.clear();for(String value:excluded.getText().toString().split("\n"))if(!value.trim().isEmpty())config.excludedNames.add(Core.key(value));saveConfig();notifyUser("Reglas guardadas.");}).setNegativeButton("Cancelar",null).show();}
 void groupsDialog(){if(originalGroups.isEmpty()){notifyUser("Carga una M3U o prepara una lista para ver sus grupos.");return;}String[] names=originalGroups.toArray(new String[0]);boolean[] selected=new boolean[names.length];for(int n=0;n<names.length;n++)selected[n]=!config.excludedGroups.contains(names[n]);new AlertDialog.Builder(this).setTitle("Grupos que quieres conservar").setMultiChoiceItems(names,selected,(d,n,on)->selected[n]=on).setPositiveButton("Guardar",(d,n)->{for(int k=0;k<names.length;k++)if(selected[k])config.excludedGroups.remove(names[k]);else config.excludedGroups.add(names[k]);saveConfig();}).setNegativeButton("Cancelar",null).show();}
 void profileMenu(){if(busy)return;String[] options={"Editar fuentes EPG","Importar perfil JSON","Guardar perfil actual","Privacidad y funcionamiento"};new AlertDialog.Builder(this).setTitle("Guía y perfil").setItems(options,(d,n)->{if(n==0)sourcesDialog();else if(n==1)pick(203);else if(n==2){if(lastDir==null){notifyUser("Prepara una lista para exportar su perfil.");return;}try{Reports.save(new File(lastDir,"mi-perfil.json"),ConfigStore.write(config,true));export("mi-perfil.json");}catch(Exception e){notifyUser("No se pudo guardar el perfil.");}}else about();}).setNegativeButton("Cerrar",null).show();}
 void sourcesDialog(){LinearLayout form=column();form.setPadding(dp(14),0,dp(14),0);form.addView(text("Las fuentes se prueban en este orden. Puedes cambiar sus direcciones sin actualizar la app.",13,MUTED));List<CheckBox> checks=new ArrayList<>();List<EditText> fields=new ArrayList<>();for(Core.Source source:config.sources){CheckBox cb=new CheckBox(this);cb.setText(source.name);cb.setChecked(source.enabled);checks.add(cb);form.addView(cb);EditText e=edit("https://…");e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);e.setText(source.url);fields.add(e);form.addView(e);gap(form,10);}form.addView(text("Añadir otra fuente XMLTV (opcional)",13,MUTED));EditText added=edit("https://…");added.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);form.addView(added);ScrollView sv=new ScrollView(this);sv.addView(form);new AlertDialog.Builder(this).setTitle("Fuentes EPG").setView(sv).setPositiveButton("Guardar",(d,n)->{for(int k=0;k<checks.size();k++){config.sources.get(k).enabled=checks.get(k).isChecked();config.sources.get(k).url=fields.get(k).getText().toString().trim();}String url=added.getText().toString().trim();if(Core.http(url)&&config.sources.size()<16)config.sources.add(new Core.Source("custom-"+System.currentTimeMillis(),"Fuente personalizada",url));saveConfig();}).setNegativeButton("Cancelar",null).show();}
 void review(){review(0);}
 void review(int initialFilter){if(report==null)return;JSONArray array=report.optJSONArray("rows");if(array==null)return;List<JSONObject> all=new ArrayList<>();for(int n=0;n<array.length();n++){JSONObject row=array.optJSONObject(n);if(row!=null)all.add(row);}LinearLayout layout=column();layout.setPadding(dp(16),0,dp(16),0);EditText search=edit("Buscar un canal…");search.setContentDescription("Buscar canal");layout.addView(search);Spinner filter=new Spinner(this);String[] states={"Todos","Guía detallada","Programación genérica","Pendientes","Sin guía detallada"};filter.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,states));filter.setSelection(initialFilter);layout.addView(filter);ListView list=new ListView(this);layout.addView(list,new LinearLayout.LayoutParams(-1,dp(360)));List<JSONObject> shown=new ArrayList<>();BaseAdapter adapter=new BaseAdapter(){public int getCount(){return shown.size();}public Object getItem(int i){return shown.get(i);}public long getItemId(int i){return i;}public View getView(int i,View old,android.view.ViewGroup parent){JSONObject r=shown.get(i);LinearLayout l=column();l.setPadding(0,dp(12),0,dp(12));TextView name=text(r.optString("name"),15,TEXT);name.setTypeface(null,Typeface.BOLD);l.addView(name);l.addView(text(r.optString("group")+" · "+Reports.state(r.optString("state")),12,r.optString("state").equals("guide")?ACCENT:0xffedcf94));return l;}};list.setAdapter(adapter);Runnable apply=()->{shown.clear();String q=Core.key(search.getText().toString());int state=filter.getSelectedItemPosition();for(JSONObject row:all)if((q.isEmpty()||Core.key(row.optString("name")+row.optString("tvgId")).contains(q))&&(state==0||state==4&&!row.optString("state").equals("guide")||row.optString("state").equals(state==1?"guide":state==2?"generic":"pending")))shown.add(row);adapter.notifyDataSetChanged();};search.addTextChangedListener(watcher(apply));filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?>a,View v,int n,long id){apply.run();}public void onNothingSelected(AdapterView<?>a){}});list.setOnItemClickListener((a,v,n,id)->detail(shown.get(n)));apply.run();new AlertDialog.Builder(this).setTitle(all.size()+" canales analizados").setView(layout).setNegativeButton("Cerrar",null).show();}
 TextWatcher watcher(Runnable r){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){r.run();}public void afterTextChanged(Editable e){}};}
 void detail(JSONObject row){String body="Original: "+row.optString("originalName")+"\nGrupo: "+row.optString("group")+"\nEPG: "+row.optString("tvgId")+"\nFuente: "+row.optString("source")+"\nEstado: "+Reports.state(row.optString("state"))+"\n\nAhora: "+(row.optString("current").isEmpty()?"Sin emisión actual en la fuente":row.optString("current"))+"\n\n"+row.optString("reason")+"\nCambios: "+row.optJSONArray("changes");new AlertDialog.Builder(this).setTitle(row.optString("name")).setMessage(body).setPositiveButton("Asociar guía",(d,n)->associate(row)).setNeutralButton("Logo manual",(d,n)->manualLogo(row)).setNegativeButton("Cerrar",null).show();}
 void associate(JSONObject row){LinearLayout form=column();form.setPadding(dp(15),0,dp(15),0);form.addView(text("Elige únicamente la guía de la misma señal. La asociación se guarda para próximas listas.",13,MUTED));EditText search=edit("Buscar en las guías descargadas");form.addView(search);ListView list=new ListView(this);form.addView(list,new LinearLayout.LayoutParams(-1,dp(320)));List<JSONObject> choices=new ArrayList<>();ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>());list.setAdapter(adapter);Runnable apply=()->{choices.clear();adapter.clear();String q=Core.key(search.getText().toString());for(int i=0;i<catalog.length()&&choices.size()<100;i++){JSONObject c=catalog.optJSONObject(i);if(c!=null&&(q.isEmpty()||Core.key(c.optString("name")+c.optString("id")).contains(q))){choices.add(c);adapter.add(c.optString("name")+" · "+c.optString("source")+"\n"+c.optString("id"));}}};search.addTextChangedListener(watcher(apply));search.setText(row.optString("originalName"));AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Confirmar una guía").setView(form).setNegativeButton("Cancelar",null).create();list.setOnItemClickListener((a,v,n,id)->{JSONObject chosen=choices.get(n);config.epgOverrides.put(Core.key(row.optString("originalName")),new Core.Assignment(chosen.optString("source"),chosen.optString("id")));saveConfig();dialog.dismiss();notifyUser("Asociación guardada. Vuelve a aplicar las reglas a esta copia.");});apply.run();dialog.show();}
 void manualLogo(JSONObject row){EditText e=edit("Dirección HTTPS del logo");new AlertDialog.Builder(this).setTitle("Logo de "+row.optString("name")).setView(e).setPositiveButton("Guardar",(d,n)->{String url=e.getText().toString().trim();if(!url.startsWith("https://")){notifyUser("Introduce una dirección HTTPS.");return;}config.logoOverrides.put(Core.key(row.optString("originalName")),url);saveConfig();notifyUser("Logo guardado para la próxima preparación.");}).setNegativeButton("Cancelar",null).show();}
 void about(){new AlertDialog.Builder(this).setTitle("IPTV Taller · Android 1.1").setMessage("Procesa tus listas en el teléfono. Solo contacta con el enlace de lista y las fuentes de guía que se hayan configurado. No reproduce ni comprueba los enlaces de vídeo.\n\nLa M3U puede incluir logos y referencias a guías, pero la programación procede de XMLTV y puede faltar. No se inventan eventos. El XML exportado es una copia de hasta tres días.\n\nMantén la app abierta al preparar. Se conserva un proyecto con su original tras cada preparación correcta. Sus enlaces pueden contener tus credenciales: guarda las copias en privado. Los enlaces HTTP no están cifrados.\n\nImporta la M3U en IPTV Extreme cuando renueves la lista. Los favoritos de fútbol se guardan en una M3U independiente.\n\nDesarrollada para reutilizar tus reglas. Fuentes opcionales: EPG Spain, DobleM, Matt Huisman, TDTChannels y Open EPG. Logos revisados de picons_dobleM y otras fuentes públicas.").setNeutralButton("Créditos",(d,n)->credits()).setPositiveButton("Entendido",null).show();}
 void credits(){TextView t=text("IPTV Taller Android\n\nApp desarrollada para reutilizar las reglas de tu lista.\n\nProyectos consultados como referencias funcionales; no se ha incorporado código ni recursos visuales suyos:\n\nDispatcharr · colaboradores del proyecto\nhttps://github.com/Dispatcharr/Dispatcharr\n\nm3u-editor · m3ue y colaboradores\nhttps://github.com/m3ue/m3u-editor\n\nIPTVMaster · Macstered y colaboradores\nhttps://github.com/Macstered/IPTVMaster\n\nFuentes XMLTV: EPG Spain, davidmuma/EPG_dobleM, Matt Huisman, TDTChannels y Open EPG.\n\nReferencias de logos: picons_dobleM y fuentes públicas acreditadas en el archivo creditos-logos.json de esta distribución. Las imágenes pertenecen a sus titulares.",14,TEXT);t.setPadding(dp(22),dp(10),dp(22),dp(20));t.setTextIsSelectable(true);android.text.util.Linkify.addLinks(t,android.text.util.Linkify.WEB_URLS);t.setLinkTextColor(ACCENT);t.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());ScrollView s=new ScrollView(this);s.addView(t);new AlertDialog.Builder(this).setTitle("Créditos").setView(s).setPositiveButton("Cerrar",null).show();}
 @Override public void onBackPressed(){
  if(busy)new AlertDialog.Builder(this).setMessage("Hay una operación en curso. Mantén la app abierta para terminarla.")
    .setPositiveButton("Seguir",null).setNegativeButton("Cancelar y salir",(d,n)->{
     if(activeJob!=null&&(activeJob.cancelled||activeJob.cancel())){
      exitAfterJob=true;
      cancel.setEnabled(false);
      statusText.setText("Cancelando y limpiando los archivos temporales…");
     }
    }).show();
  else super.onBackPressed();
 }
 @Override protected void onDestroy(){
  if(activeJob!=null)activeJob.cancel();
  discardImport(chosenFile);
  executor.shutdown();
  super.onDestroy();
 }
}
