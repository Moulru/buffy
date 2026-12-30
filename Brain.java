package app.sidekick.guide;
import java.io.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;
import android.os.*;
import org.json.JSONObject;
class Brain extends ModelFile{
 static final long LENGTH=1107409472L;
 static final String HASH="b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897";
 static final String URL="https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/resolve/d7f544eead698dbd1f15126ef60b45a1e1933222/Qwen3-1.7B-Q4_K_M.gguf";
 static native byte[] infer(String file,byte[] prompt,int limit,int threads);
 static native void cancel();
 static native void release();
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 volatile boolean loaded;
 volatile Future<?> job;
 Brain(Main a){super(a,"qwen3-17.gguf","qwen3.part",LENGTH,HASH,URL);}
 volatile boolean useHead;
 private byte[] head;
 boolean hasHead(){
  try(android.content.res.AssetFileDescriptor fd=activity.getAssets().openFd("buffy-head.bin")){
   return fd.getLength()==46208;
  }catch(IOException e){return false;}
 }
 private double score(String name,boolean closedLabel){
  if(!useHead||closed||!activity.visible||heat()!=0||!ready()||job!=null&&!job.isDone())return Double.NaN;
  try{
   if(head==null){
    byte[] bytes=new byte[46208];
    try(DataInputStream in=new DataInputStream(activity.getAssets().open("buffy-head.bin"))){in.readFully(bytes);}
    head=bytes;
   }
   System.loadLibrary("brain");loaded=true;
   if(closed)return Double.NaN;
   return BuffyModel.score(file.getAbsolutePath(),head,name,closedLabel);
  }catch(IOException|LinkageError|RuntimeException e){return Double.NaN;}
 }
 String titleCheck(String raw,String heard,java.util.function.IntFunction<String> view){
  if(!useHead||heat()!=0||closed)return raw;
  String result=BuffyModel.titleCheck(raw,heard,view,this::score);
  return useHead&&heat()==0&&!closed?result:raw;
 }
 String verifyUnit(String raw,String checked,String heard){
  if(!useHead||closed||heat()!=0)return raw;
  return BuffyModel.verifyUnit(raw,checked,heard,this::score);
 }
 String restore(String text,String witness){
  if(!useHead||witness.isEmpty())return text;
  String result=BuffyModel.repair(text,witness,this::score);
  return useHead&&!closed&&heat()==0?result:text;
 }
 boolean bundled(){
  try(android.content.res.AssetFileDescriptor fd=activity.getAssets().openFd("q.gguf")){return fd.getLength()==SIZE;}
  catch(IOException e){return false;}
 }
 void progress(int p){activity.js("downloadState("+p+")");}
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
