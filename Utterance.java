package app.sidekick.guide;
import java.util.Arrays;

// 20 ms frames. Retain quiet onsets and enough trailing audio for final consonants.
final class Utterance {
 // Short, context-free speech often introduces a title. Give Whisper a domain,
 // without sending audio off device or supplying any particular game name.
 private static final String DOMAIN="게임 이름, 캐릭터 이름, 장비, 스킬, 공략.";
 private static final String QUESTION="어떤 게임 하고 있어? 게임 이름이 뭐야?";
 static boolean generic(String terms){return DOMAIN.equals(terms)||QUESTION.equals(terms);}
 private static final String TOPICS=", 아이템 이름, 장비, 스킬, 보스, 룬, 골드, 공략.";
 static final class Clip {
  final short[] pcm;
  final long ended;
  Clip(short[] pcm,long ended){this.pcm=pcm;this.ended=ended;}
  String prompt(String hints){
   // A lone title hint can bias a follow-up away from game vocabulary.
   if(!hints.isEmpty()&&!hints.contains(",")&&pcm.length>=3*16000&&pcm.length<=4*16000)
    return hints+TOPICS;
   if(!hints.isEmpty()||pcm.length>4*16000)return hints;
   // A short, unhinted command can also be an item request.
   // Avoid implying that every three-second clip answers a title question.
   return pcm.length>=56000?QUESTION:DOMAIN;
  }
  // Give short introductions a quiet lead-in and a longer encoder window.
  // Keep follow-ups, warm devices and the original retry PCM unchanged.
  private boolean shortIntro(String terms,int heat){
   return heat==0&&DOMAIN.equals(terms)&&pcm.length>=2*16000&&pcm.length<3*16000;
  }
  // Extra acoustic context for unfamiliar titles and complete questions.
  // Keep the small window for brief hinted names and under thermal load.
  int minContext(String terms,int heat){
   if(heat!=0)return 320;
   if(shortIntro(terms,heat))return 768;
   // Limit padding for short, unhinted introductions. Long sentences keep the larger window.
   if(DOMAIN.equals(terms)&&pcm.length>=2*16000&&pcm.length<56000)return 512;
   if((DOMAIN.equals(terms)||QUESTION.equals(terms))&&pcm.length<=4*16000)return 640;
   // A game and character hint can accompany a short complete request.
   if(terms.contains(", ")&&pcm.length>=120*320)return 512;
   return pcm.length>=3*16000?512:320;
  }
  // Empty output on voiced audio can be prompt suppression. Only rescue introductions.
  boolean missingIntro(String prompt,String text){
   return text.isEmpty()&&pcm.length>=2*16000&&(DOMAIN.equals(prompt)||QUESTION.equals(prompt));
  }
  static String recoveredIntro(String text){
   String s=singleSentence(text);
   return !broken(s)&&s.matches("(?:(?:나|오늘은?|지금|요즘) )?[가-힣A-Za-z0-9 ]{2,32} (?:켰어|하고 있어|하는 중이야)[.?!]?")?s:"";
  }
  // A short object before a second noun phrase is ambiguous in a game introduction.
  boolean ambiguousStart(String terms,String text){
   return DOMAIN.equals(terms)&&pcm.length<3*16000&&
    text.matches("[가-힣]{1,3}[을를] [가-힣A-Za-z0-9 ]{3,30} (?:켰어|하고 있어|하는 중이야)[.?!]?");
  }
  short[] input(String terms,int heat){
   if(!shortIntro(terms,heat))return pcm;
   int lead=15*FRAME; // 300 ms at 16 kHz
   short[] padded=new short[pcm.length+lead];
   System.arraycopy(pcm,0,padded,lead,pcm.length);
   return padded;
  }
  short[] slower(){
   short[] out=new short[pcm.length*10/9];
   for(int i=0;i<out.length;i++){
    int k=i*9/10,r=i*9%10;
    out[i]=(short)((pcm[k]*(10-r)+pcm[Math.min(k+1,pcm.length-1)]*r)/10);
   }
   return out;
  }
  long age(long now){return Math.max(0,now-ended);}
 }
 // A short introduction and its follow-up can arrive while a prior decode runs.
 static final class Pending {
  private final java.util.ArrayDeque<Clip> audio=new java.util.ArrayDeque<>(2);
  private long latest;
  // Decoder owns this reference. Each WebView completion signals only its own turn.
  private java.util.concurrent.CountDownLatch update;
  Runnable beginUpdate(){
   update=new java.util.concurrent.CountDownLatch(1);
   return update::countDown;
  }
  boolean awaitUpdate() throws InterruptedException{
   java.util.concurrent.CountDownLatch current=update;
   update=null;
   return current==null||current.await(120,java.util.concurrent.TimeUnit.MILLISECONDS);
  }
  synchronized void offer(short[] clip,long now){
   if(now-latest>8000)audio.clear();
   if(audio.size()==2)audio.removeFirst();
   audio.addLast(new Clip(clip,now));
   latest=now;
   notifyAll();
  }
  synchronized boolean idle(){return audio.isEmpty();}
  synchronized Clip poll()throws InterruptedException{
   if(audio.isEmpty())wait(200);
   return audio.pollFirst();
  }
 }
 // Some biased decodes loop on a syllable. Never retry ordinary recognition errors.
 private static final java.util.regex.Pattern loop=java.util.regex.Pattern.compile("([가-힣])\\1{6,}|([가-힣]{2,4})\\2{3,}");
 static boolean repeats(String text){
  if(text.length()>512)return true;
  String compact=text.replaceAll("[^가-힣A-Za-z0-9]","");
  if(loop.matcher(compact).find())return true;
  // A decoder can repeat a whole sentence, then stop halfway through the next copy.
  // Require three consecutive copies covering at least half of the clip.
  int n=compact.length();
  for(int size=Math.max(5,(n+5)/6);size<=n/3;size++)
   for(int start=0;start+3*size<=n;start++)
    if(compact.regionMatches(start,compact,start+size,2*size))return true;
  return false;
 }
 interface Decoder { String read(String terms); }
 // Some decoders return the same complete sentence twice in one short clip.
 // Keep an exact copy only, without guessing missing words or joining fragments.
 static String singleSentence(String text){
  int n=text.length();
  if(n>=21&&n<=512&&n%2==1&&text.charAt(n/2)==' '&&".?!。？！".indexOf(text.charAt(n-1))>=0&&
     text.regionMatches(0,text,n/2+1,n/2))return text.substring(0,n/2);
  return text;
 }
 // Accept only a natural lead-in from the second decode, never a different title.
 static String agreeOnTitle(String first,String second){
  if(second.matches("(?:오늘|지금|요즘|나|오늘은) .+")&&first.contains(" ")&&
     first.substring(first.indexOf(' ')).equals(second.substring(second.indexOf(' '))))return second;
  return first;
 }
 static boolean broken(String text){return text.indexOf('\uFFFD')>=0||repeats(text);}
 // Compare prompt echoes independently of decoder punctuation and spacing.
 private static String speechKey(String text){
  return text.replaceAll("[^가-힣A-Za-z0-9]","").toLowerCase(java.util.Locale.ROOT);
 }
 // Korean ㅎ deletion and liaison make the adjective sound like a resource.
 // Require a named subject and an explicit cost question. Never rewrite the name.
 static String costSpeech(String text){
  if(!text.contains("많아"))return text;
  return text.replaceFirst("^([가-힣A-Za-z0-9'-]{2,20}(?: +[가-힣A-Za-z0-9'-]{1,16}){0,2}) +많아 +(?=(?:몇 *(?:개 *)?(?:들어|드니|필요해)|얼마 *들어)[?!.]*$)","$1 마나 ");
 }
 static String recognize(String terms,Decoder decoder,java.util.function.BooleanSupplier mayRetry){
  String text=singleSentence(decoder.read(terms));
  if(!terms.isEmpty()){
   String compact=speechKey(text);
   if(QUESTION.equals(terms)&&(compact.contains("어떤게임하고있어")||compact.contains("게임이름이뭐야")))return "";
   if(DOMAIN.equals(terms)&&compact.contains(speechKey(DOMAIN)))return "";
   if(terms.endsWith(TOPICS)&&compact.contains(speechKey(TOPICS)))return "";
   // A literal list of hints is not evidence of a request. Preserve single names.
   if(terms.contains(",")&&compact.equals(speechKey(terms)))return "";
  }
  if(!broken(text))return costSpeech(text);
  if(!terms.isEmpty()&&mayRetry.getAsBoolean()){
   text=singleSentence(decoder.read(""));
   if(!broken(text))return costSpeech(text);
  }
  return "";
 }
 private static final int FRAME=320, PRE=11;
 // A persistent microphone offset can mask quiet speech in the noise gate.
 // Only subtract a bias confirmed across three consecutive 20 ms frames.
 private int previousMean,stableFrames;
 void center(short[] frame){
  int total=0;
  for(short sample:frame)total+=sample;
  int mean=total/FRAME;
  stableFrames=Math.abs(mean-previousMean)<=24?Math.min(3,stableFrames+1):1;
  previousMean=mean;
  if(stableFrames<3||Math.abs(mean)<96)return;
  for(int i=0;i<FRAME;i++)
   frame[i]=(short)Math.max(Short.MIN_VALUE,Math.min(Short.MAX_VALUE,frame[i]-mean));
 }
 // Lift quiet onsets for VAD only. Keep decoder PCM and noise measurements unchanged.
 private final short[] detection=new short[FRAME];
 short[] detectionFrame(short[] frame){
  int peak=0;
  for(short s:frame)peak=Math.max(peak,Math.abs((int)s));
  if(peak<64||peak>=1024)return frame;
  int gain=Math.min(4,2048/peak);
  for(int i=0;i<FRAME;i++)detection[i]=(short)(frame[i]*gain);
  return detection;
 }
 private final short[] pcm=new short[FRAME*500];
 private int frames,voice,quiet,tailMs;
 // The VAD can stay open on a quiet, steady noise floor. Compare only
 // voiced frames so the end silence cannot masquerade as a volume change.
 private int minLevel=Integer.MAX_VALUE,maxLevel;
 // Ignore VAD hangover on silent frames when measuring sustained fan-like noise.
 private int measured;
 private long sum,squares;
 // Bound squared sums for 500 frames. Require two seconds for louder stationary noise.
 private static final int FLOOR_LIMIT=1024*FRAME;
 private boolean steadyNoise(){
  if(maxLevel<=FLOOR_LIMIT&&measured>=(maxLevel<=160*FRAME?50:100)&&measured*5>=voice*4&&
     squares*measured*100<=sum*sum*101)return true;
  return voice>=30&&minLevel>0&&maxLevel<=96*FRAME&&maxLevel*2<=minLevel*3;
 }
 long endedAt(long now){return now-tailMs;}
 // A list can contain both a game and a character spoken with a short pause.
 static boolean allowNamePause(String hints){
  return hints.isEmpty()||hints.indexOf(", ")>0;
 }
 short[] add(short[] frame,boolean speech){return add(frame,speech,false);}
 short[] add(short[] frame,boolean speech,boolean allowPause){
  if(!speech && voice==0 && frames==PRE){
   System.arraycopy(pcm,FRAME,pcm,0,(PRE-1)*FRAME);
   frames--;
  }
  System.arraycopy(frame,0,pcm,frames++*FRAME,FRAME);
  if(speech){
   voice++;quiet=0;
   if(maxLevel<=FLOOR_LIMIT){
    int level=0;
    for(short sample:frame)level+=Math.abs((int)sample);
    if(level>0){measured++;sum+=level;squares+=(long)level*level;}
    minLevel=Math.min(minLevel,level);
    maxLevel=Math.max(maxLevel,level);
   }
  }
  else if(voice>0)quiet++;
  // A short name may be followed by a pause before the request.
  // Wait a little longer but keep the original decoder tail for standalone names.
  int silence=allowPause&&voice>=16&&voice<=84?44:30;
  if(quiet<silence && frames*FRAME<pcm.length)return null;
  int retained=frames-Math.max(0,quiet-30);
  short[] result=voice>=16&&!steadyNoise()?Arrays.copyOf(pcm,retained*FRAME):null;
  tailMs=quiet*20;
  sum=squares=0;measured=0;
  frames=voice=quiet=maxLevel=0;minLevel=Integer.MAX_VALUE;
  return result;
 }
}
