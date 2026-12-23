package app.sidekick.guide;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import android.os.*;
import org.json.JSONObject;
class Brain{
 static final long SIZE=1107409472L;
 static final String SHA="b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897";
 static final String URI="https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/resolve/d7f544eead698dbd1f15126ef60b45a1e1933222/Qwen3-1.7B-Q4_K_M.gguf";
 static native byte[] infer(String file,byte[] prompt,int limit,int threads);
 static native void cancel();
 static native void release();
 static final Object downloadLock=new Object();
 final Main activity;
 final File file,part;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 volatile boolean loaded,downloading,closed;
 volatile Future<?> job;
 Brain(Main a){
  activity=a;file=new File(a.getFilesDir(),"qwen3-17.gguf");part=new File(a.getFilesDir(),"qwen3.part");
 }
 boolean bundled(){
  try(android.content.res.AssetFileDescriptor fd=activity.getAssets().openFd("q.gguf")){return fd.getLength()==SIZE;}
  catch(IOException e){return false;}
 }
 boolean ready(){return file.length()==SIZE;}
 void progress(int p){activity.js("downloadState("+p+")");}
 void install(){
  if(ready()){progress(101);return;}
  if(downloading)return;
  downloading=true;
  new Thread(()->{
   synchronized(downloadLock){
    try{
     if(ready()){progress(101);return;}
     long have=part.length();
     if(part.getParentFile().getUsableSpace()<SIZE-have+320000000L){progress(-2);return;}
     byte[] buf=new byte[131072];
     if(have<SIZE&&bundled()){
      try(InputStream in=activity.getAssets().open("q.gguf");FileOutputStream out=new FileOutputStream(part)){
       int n,last=-1;have=0;
       while((n=in.read(buf))>0){
        if(closed)return;
        out.write(buf,0,n);have+=n;
        int pct=(int)(have*100/SIZE);if(last!=pct){progress(pct);last=pct;}
       }
      }
     }else if(have<SIZE){
      HttpURLConnection c=(HttpURLConnection)new URL(URI).openConnection();
      c.setConnectTimeout(18000);c.setReadTimeout(40000);c.setRequestProperty("Accept-Encoding","identity");
      if(have>0)c.setRequestProperty("Range","bytes="+have+"-");
      int status=c.getResponseCode();
      if(status==200)have=0;
      else if(status!=206||!String.valueOf(c.getHeaderField("Content-Range")).startsWith("bytes "+have+"-"))throw new IOException();
      try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(part,have>0)){
       int n,last=-1;
       while((n=in.read(buf))>0){
        if(closed)return;
        have+=n;if(have>SIZE)throw new IOException();
        out.write(buf,0,n);
        int pct=(int)(have*100/SIZE);if(pct!=last){progress(pct);last=pct;}
       }
      }finally{c.disconnect();}
     }
     if(part.length()!=SIZE)throw new IOException();
     MessageDigest digest=MessageDigest.getInstance("SHA-256");
     try(InputStream in=new FileInputStream(part)){int n;while((n=in.read(buf))>0)digest.update(buf,0,n);}
     StringBuilder hex=new StringBuilder();
     for(byte b:digest.digest())hex.append(Integer.toHexString((b&255)+256).substring(1));
     if(!SHA.equals(hex.toString())){part.delete();throw new IOException();}
     if(!part.renameTo(file))throw new IOException();
     progress(101);
    }catch(Exception e){progress(-1);}finally{downloading=false;}
   }
  },"model-download").start();
 }
 void stop(){
  if(job!=null)job.cancel(true);
  if(loaded)cancel();
 }
 void close(){closed=true;stop();worker.submit(()->{if(loaded)release();});worker.shutdown();}
 int heat(){return Build.VERSION.SDK_INT>=29?activity.getSystemService(PowerManager.class).getCurrentThermalStatus():0;}
 void think(int id,String prompt,int limit){
  stop();
  job=worker.submit(()->{
   String result="";
   try{
    if(ready()&&activity.visible&&heat()<3){
     System.loadLibrary("brain");loaded=true;
     if(Thread.currentThread().isInterrupted())return;
     byte[] bytes=infer(file.getAbsolutePath(),prompt.getBytes(StandardCharsets.UTF_8),Math.min(92,limit),heat()>=2?1:3);
     if(bytes!=null)result=new String(bytes,StandardCharsets.UTF_8).trim();
    }
   }catch(Exception|LinkageError e){result="";}
   if(!Thread.currentThread().isInterrupted())activity.js("inferred("+id+","+JSONObject.quote(result)+")");
  });
 }
}
