package app.sidekick.guide;
import android.media.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import org.json.JSONObject;

final class LocalSpeech extends ModelFile {
 private static native long open(String path);
 private static native void cancelDecode(long handle);
 private static native void freeEngine(long handle);
 private static native boolean voiced(long handle,short[] frame);
 private static native byte[] decode(long handle,short[] pcm,String terms,int threads,int minContext);
 volatile String hints="";
 private long retryAfter; // Accessed only by the serial session executor.
 private final ExecutorService sessions=Executors.newSingleThreadExecutor();
 final Witness witness;
 LocalSpeech(Main a){
  super(a,"speech.bin","speech.part",574041195L,
   "394221709cd5ad1f40c46e6031ca61bce88931e6e088c188294c6d5a55ffa7e2",
   "https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-large-v3-turbo-q5_0.bin");
  witness=new Witness(a);
 }
 void progress(int p){activity.js("speechProgress("+p+")");}
 void close(){closed=true;witness.stop();sessions.shutdown();}
 boolean live(int id){return !closed&&activity.visible&&activity.session==id;}
 void post(int id,String js){activity.runOnUiThread(()->{if(live(id))activity.js(js);});}
 void start(int id){sessions.execute(()->{
  if(!live(id))return;
  long handle=0;
  try{
   System.loadLibrary("voice");
   handle=open(file.getAbsolutePath());
   if(handle==0)throw new IllegalStateException();
   if(live(id))capture(id,handle);
  }catch(Exception|LinkageError e){
   activity.runOnUiThread(()->{if(live(id)){activity.stop();activity.status("error");}});
  }finally{if(handle!=0)freeEngine(handle);}
 });}
 void capture(int id,long handle)throws Exception{
  int channel=AudioFormat.CHANNEL_IN_MONO, format=AudioFormat.ENCODING_PCM_16BIT;
  int buffer=AudioRecord.getMinBufferSize(16000,channel,format);
  AudioRecord mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,channel,format,Math.max(buffer*2,16000));
  Utterance.Pending queue=new Utterance.Pending();
  Second verifier=null;
  boolean unavailable=false;
  Thread reader=new Thread(()->{
   Utterance gate=new Utterance();
   short[] frame=new short[320];
   try{
    int offset=0;
    while(live(id)&&!Thread.currentThread().isInterrupted()){
     int n=mic.read(frame,offset,frame.length-offset);
     if(n<=0)break;
     offset+=n;
     if(offset<frame.length)continue;
     offset=0;
     gate.center(frame);
     short[] clip=gate.add(frame,voiced(handle,gate.detectionFrame(frame)),Utterance.allowNamePause(hints));
     if(clip!=null)queue.offer(clip,gate.endedAt(android.os.SystemClock.elapsedRealtime()));
    }
   }catch(IllegalStateException ignored){ /* Session loop handles a stopped reader. */ }
   finally{cancelDecode(handle);}
  },"voice-capture");
  try{
   mic.startRecording();
   reader.start();
   post(id,"voice('on')");
   while(live(id)){
    Utterance.Clip clip=queue.poll();
    if(!reader.isAlive())throw new IllegalStateException();
    if(clip==null||!live(id))continue;
    queue.awaitUpdate();
    if(!live(id))break;
    int heat=activity.brain.heat();
    if(heat>=3){post(id,"speechBusy('기기 냉각 중')");continue;}
    post(id,"speechBusy('받아쓰는 중')");
    boolean[] repeated={false};
    String prompt=clip.prompt(hints);
    String other="";
    if(verifier!=null&&(!witness.active()||heat>=2)){
     verifier.close();verifier=null;
    }
    if(heat==0&&hints.isEmpty()&&!unavailable&&witness.active()&&clip.pcm.length<=80000){
     try{
      if(verifier==null)verifier=witness.open();
      if(verifier!=null)other=verifier.hear(clip.pcm);
     }catch(RuntimeException|LinkageError e){unavailable=true;}
     if(!live(id))break;
    }
    final String heard=other;
    String text=Utterance.recognize(Cross.prompt(prompt,heard),terms->{
     byte[] bytes=decode(handle,Cross.input(clip,prompt,terms,heat,heard),terms,heat>=2?1:3,Cross.context(clip,terms,heat,heard));
     if(bytes==null)throw new IllegalStateException();
     String result=new String(bytes,StandardCharsets.UTF_8).trim();
     repeated[0]|=Utterance.broken(result);
     return hints.isEmpty()?Cross.supportedCycle(result,heard):result;
    },()->{
     if(clip.age(android.os.SystemClock.elapsedRealtime())>8000||!live(id)||!queue.idle()||activity.brain.heat()>=2||
        android.os.SystemClock.elapsedRealtime()<retryAfter)return false;
     retryAfter=android.os.SystemClock.elapsedRealtime()+60000;
     post(id,"speechBusy('이름 힌트 없이 다시 듣는 중')");
     return true;
    });
    // Share the retry cooldown. Skip extra work on slow or warm devices.
    boolean missing=clip.missingIntro(prompt,text);
    if(!repeated[0]&&(missing||clip.ambiguousStart(prompt,text))&&live(id)&&queue.idle()&&
       activity.brain.heat()==0&&android.os.SystemClock.elapsedRealtime()>=retryAfter&&
       clip.age(android.os.SystemClock.elapsedRealtime())<3500){
     retryAfter=android.os.SystemClock.elapsedRealtime()+60000;
     post(id,"speechBusy('게임명 다시 듣는 중')");
     byte[] retry=missing?decode(handle,clip.pcm,"",3,512):
       decode(handle,clip.slower(),prompt,3,clip.minContext(prompt,0));
     if(!live(id))break;
     if(retry!=null){
      String second=new String(retry,StandardCharsets.UTF_8).trim();
      text=missing?Utterance.Clip.recoveredIntro(second):Utterance.agreeOnTitle(text,second);
     }
    }
    if(verifier!=null&&!unavailable&&live(id)&&activity.brain.heat()==0){
     final Second witnessEngine=verifier;
     final String raw=text;
     try{text=Cross.select(raw,heard,()->witnessEngine.alternate(clip.pcm,Cross.fusedLead(raw,heard)));}
     catch(RuntimeException|LinkageError e){unavailable=true;}
    }
    if(live(id)&&queue.idle()&&!unavailable&&hints.isEmpty()&&witness.active()&&!heard.isEmpty()){
     if(verifier!=null&&Cross.mixedCount(text)){
      try{
       String checked=verifier.amount(text,heard,clip.pcm,
          ()->live(id)&&queue.idle()&&activity.brain.heat()==0&&hints.isEmpty());
       if(!checked.equals(text))text=activity.brain.verifyUnit(text,checked,heard);
      }catch(RuntimeException|LinkageError e){unavailable=true;}
     }
     if(!unavailable&&verifier!=null&&heat==0&&clip.pcm.length<=64000){
      final Second engine=verifier;
      try{
       text=activity.brain.titleCheck(text,heard,rate->
         live(id)&&queue.idle()&&hints.isEmpty()?engine.titleView(clip.pcm,rate):"");
      }catch(RuntimeException|LinkageError e){unavailable=true;}
     }
     text=activity.brain.restore(text,heard);
    }
    long age=clip.age(android.os.SystemClock.elapsedRealtime());
    if(repeated[0]&&text.isEmpty()){
     post(id,"speechBusy('듣는 중');toast('받아쓰기가 깨지거나 반복돼 질문을 인식하지 못했어요')");
     continue;
    }
    String code="speechBusy('듣는 중');transcribed("+JSONObject.quote(text)+","+age+")";
    Runnable done=queue.beginUpdate();
    activity.runOnUiThread(()->{
     if(live(id)&&!activity.isDestroyed())activity.web.evaluateJavascript(code,ignored->done.run());
     else done.run();
    });
   }
  }finally{
   reader.interrupt();
   try{if(mic.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING)mic.stop();}
   finally{reader.join();mic.release();if(verifier!=null)verifier.close();}
  }
 }
}
