package app.sidekick.guide;
import java.util.Arrays;

// 20 ms frames. Retain quiet onsets and enough trailing audio for final consonants.
final class Utterance {
 // A short introduction and its follow-up can arrive while a prior decode runs.
 static final class Pending {
  private final java.util.ArrayDeque<short[]> audio=new java.util.ArrayDeque<>(2);
  private long latest;
  synchronized void offer(short[] clip,long now){
   if(now-latest>8000)audio.clear();
   if(audio.size()==2)audio.removeFirst();
   audio.addLast(clip);
   latest=now;
   notifyAll();
  }
  synchronized boolean idle(){return audio.isEmpty();}
  synchronized short[] poll()throws InterruptedException{
   if(audio.isEmpty())wait(200);
   return audio.pollFirst();
  }
 }
 // Some biased decodes loop on a syllable. Never retry ordinary recognition errors.
 private static final java.util.regex.Pattern loop=java.util.regex.Pattern.compile("([가-힣])\\1{6,}|([가-힣]{2,4})\\2{3,}");
 static boolean repeats(String text){
  return text.length()<=256&&loop.matcher(text.replace(" ","")).find();
 }
 interface Decoder { String read(String terms); }
 static String recognize(String terms,Decoder decoder,java.util.function.BooleanSupplier mayRetry){
  String text=decoder.read(terms);
  if(!repeats(text))return text;
  if(!terms.isEmpty()&&mayRetry.getAsBoolean()){
   text=decoder.read("");
   if(!repeats(text))return text;
  }
  return "";
 }
 private static final int FRAME=320, PRE=11;
 private final short[] pcm=new short[FRAME*500];
 private int frames,voice,quiet;
 short[] add(short[] frame,boolean speech){
  if(!speech && voice==0 && frames==PRE){
   System.arraycopy(pcm,FRAME,pcm,0,(PRE-1)*FRAME);
   frames--;
  }
  System.arraycopy(frame,0,pcm,frames++*FRAME,FRAME);
  if(speech){voice++;quiet=0;}
  else if(voice>0)quiet++;
  if(quiet<30 && frames*FRAME<pcm.length)return null;
  short[] result=voice>=16?Arrays.copyOf(pcm,frames*FRAME):null;
  frames=voice=quiet=0;
  return result;
 }
}
