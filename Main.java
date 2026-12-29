package app.sidekick.guide;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.net.Uri;
import java.io.*;
import java.net.*;
import java.util.zip.*;
import org.json.*;
import org.vosk.*;
import org.vosk.android.*;

public class Main extends Activity {
 WebView web; Brain brain;
 volatile boolean visible,loading;
 boolean wanted;
 Model model;
 Recognizer rec;
 SpeechService speech;
 volatile int session;
 LocalSpeech local;
 volatile boolean high=true;
 public void onCreate(Bundle b){
  super.onCreate(b);brain=new Brain(this);local=new LocalSpeech(this);
  getWindow().setStatusBarColor(0xff0a0e13);getWindow().setNavigationBarColor(0xff0a0e13);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  web=new WebView(this);
  web.setBackgroundColor(0xff0b1016);
  web.getSettings().setJavaScriptEnabled(true);
  web.getSettings().setAllowFileAccess(false);
  web.getSettings().setAllowContentAccess(false);
  web.getSettings().setDomStorageEnabled(true);
  web.setWebViewClient(new WebViewClient(){
    public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest req){
     String url=req.getUrl().toString();
     if(url.startsWith("file:///android_asset/"))return null;
     if(Web.safe(url)&&"GET".equals(req.getMethod())){
      try{
       Web.Blob img=Web.load(url,true);
       android.graphics.BitmapFactory.Options opt=new android.graphics.BitmapFactory.Options();
       opt.inJustDecodeBounds=true;
       android.graphics.BitmapFactory.decodeByteArray(img.bytes,0,img.bytes.length,opt);
       if(opt.outWidth>0&&opt.outHeight>0&&(long)opt.outWidth*opt.outHeight<12000000)
        return new WebResourceResponse(img.mime,null,new ByteArrayInputStream(img.bytes));
      }catch(Exception ignored){}
     }
     return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
    }
    public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
  });
  web.addJavascriptInterface(new Bridge(),"Device");
  setContentView(web);
  web.loadUrl("file:///android_asset/index.html");
 }
 public void onResume(){super.onResume();visible=true;}
 public void onPause(){visible=false;stop();super.onPause();}
 public void onDestroy(){local.close();brain.close();pool.shutdownNow();if(model!=null)model.close();web.destroy();super.onDestroy();}
 public void onBackPressed(){js("back()");}
 void js(String code){runOnUiThread(()->{if(!isDestroyed())web.evaluateJavascript(code,null);});}
 void status(String s){js("window.voice&&voice("+JSONObject.quote(s)+")");}
 void stop(){
  session++;wanted=false;brain.stop();
  if(speech!=null){speech.cancel();speech.shutdown();speech=null;}
  if(rec!=null){rec.close();rec=null;}
  status("off");
 }
 void unpack(File dir)throws Exception{
  File ok=new File(dir,"ready");if(ok.exists())return;
  try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(getAssets().open("ko.zip")))){
   byte[] buf=new byte[65536]; ZipEntry e;
   while((e=z.getNextEntry())!=null){
    if(e.isDirectory())continue;
    File f=new File(dir,e.getName().substring(e.getName().indexOf('/')+1));
    if(!f.getCanonicalPath().startsWith(dir.getCanonicalPath()+"/"))throw new IOException();
    f.getParentFile().mkdirs();
    try(FileOutputStream o=new FileOutputStream(f)){int n;while((n=z.read(buf))>0)o.write(buf,0,n);}
   }
  }
  ok.createNewFile();
 }
 void listen(){
  if(!visible)return;
  wanted=true;status("loading");
  if(high&&local.ready()){local.start(++session);return;}
  if(model==null){
   if(loading)return;loading=true;
   new Thread(()->{
    try{
     File dir=new File(getFilesDir(),"ko22");unpack(dir);
     Model m=new Model(dir.getAbsolutePath());
     runOnUiThread(()->{loading=false;if(isDestroyed()){m.close();return;}model=m;if(wanted)listen();});
    }catch(Exception|LinkageError e){runOnUiThread(()->{loading=false;stop();status("error");});}
   }).start();return;
  }
  try{
   final int id=++session;
   rec=new Recognizer(model,16000f);
   speech=new SpeechService(rec,16000f);
   if(!speech.startListening(new RecognitionListener(){
    void result(String json,boolean done){
     if(id!=session)return;
     try{String text=new JSONObject(json).optString(done?"text":"partial");
      js("heard("+JSONObject.quote(text)+","+done+")");}catch(Exception ignored){}
    }
    public void onPartialResult(String s){result(s,false);}
    public void onResult(String s){result(s,true);}
    public void onFinalResult(String s){result(s,true);}
    public void onTimeout(){if(id==session)stop();}
    public void onError(Exception e){if(id==session){stop();status("error");}}
   }))throw new IOException();
   status("on");
  }catch(Exception|LinkageError e){stop();status("error");}
 }
 public void onRequestPermissionsResult(int n,String[] p,int[] r){
  if(r.length>0&&r[0]==0)web.postDelayed(()->{if(visible)listen();},300);else status("denied");
 }
 final java.util.concurrent.ExecutorService pool=java.util.concurrent.Executors.newFixedThreadPool(2);
 java.util.concurrent.Future<?> pending;
 public class Bridge{
  @JavascriptInterface public boolean hasBuffy(){return brain.hasHead();}
  @JavascriptInterface public void setBuffy(boolean active){brain.useHead=active;}
  @JavascriptInterface public boolean bundled(){return brain.bundled();}
  @JavascriptInterface public boolean ready(){return brain.ready();}
  @JavascriptInterface public void install(){brain.install();}
  @JavascriptInterface public void think(int id,String p,int n){if(p.length()<=5000)brain.think(id,p,n);}
  @JavascriptInterface public int heat(){return brain.heat();}
  @JavascriptInterface public void interrupt(){brain.stop();}
  @JavascriptInterface public void open(String url){
   Uri u=Uri.parse(url);
   if(!"https".equals(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null)return;
   runOnUiThread(()->{try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){js("toast('브라우저를 확인해 주세요')");}});
  }
  private volatile boolean artworkEnabled;
  @JavascriptInterface public void artwork(boolean on){artworkEnabled=on;}
  @JavascriptInterface public void lookup(int seq,String game,String q,String subject,String id){
   if(pending!=null)pending.cancel(true);
   pending=pool.submit(()->{
    try{
     Research.Page page=Research.query(game,q,subject,id);
     if(page==null||page.rows.isEmpty())throw new IOException();
     JSONObject out=page.result();
     js("receive("+seq+","+out.toString()+")");
     if(seq>0&&visible&&brain.heat()<2)try{
      JSONObject extra=Followup.details(page,game,subject);
      if(extra!=null&&!Thread.currentThread().isInterrupted())js("addDetail("+seq+","+extra.toString()+")");
     }catch(Exception ignored){}
     if(seq>0&&visible&&artworkEnabled&&brain.heat()<2&&!Thread.currentThread().isInterrupted()){
      JSONObject art=Followup.cover(page,game);
      if(art!=null&&visible&&artworkEnabled&&!Thread.currentThread().isInterrupted())js("addCover("+seq+","+art.toString()+")");
     }
    }catch(Exception|LinkageError e){js("receive("+seq+",null)");}
   });
  }
  @JavascriptInterface public boolean senseReady(){return local.witness.installed();}
  @JavascriptInterface public boolean senseActive(){return local.witness.active();}
  @JavascriptInterface public void setSense(boolean enabled){local.witness.enable(enabled);}
  @JavascriptInterface public void installSense(){local.witness.install();}
  @JavascriptInterface public boolean speechReady(){return local.ready();}
  @JavascriptInterface public void installSpeech(){local.install();}
  @JavascriptInterface public void speechMode(boolean enabled,String words){
   high=enabled;
   local.hints=words!=null&&words.length()<=160?words:"";
  }
  @JavascriptInterface public void mic(){runOnUiThread(()->{
   if(wanted){stop();return;}
   if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0)requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},1);
   else listen();
  });}
  @JavascriptInterface public void exit(){runOnUiThread(()->finish());}
  @JavascriptInterface public void search(String q){runOnUiThread(()->{
   try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+Uri.encode(q))));}
   catch(Exception e){js("toast('웹 브라우저를 확인해 주세요')");}
  });}
  @JavascriptInterface public void news(int game,String name,String id){
   pool.submit(()->{
    try{
     String app=Research.store(name,id).id;
     if(!app.matches("[0-9]{1,10}"))throw new IOException();
     String url="https://api.steampowered.com/ISteamNews/GetNewsForApp/v2/?count=4&maxlength=320&feeds=steam_community_announcements&appid="+app;
     JSONArray items=new JSONObject(Web.json(url)).getJSONObject("appnews").getJSONArray("newsitems");
     js("newsResult("+game+","+items.toString()+")");
    }catch(Exception e){js("newsResult("+game+",[])");}
   });
  }
  @JavascriptInterface public void dim(boolean low){runOnUiThread(()->{
    WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=low?0.06f:-1f;getWindow().setAttributes(p);
  });}
 }
}
