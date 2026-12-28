package app.sidekick.guide;
public class VoiceFrames {
 public static void main(String[] args)throws Exception{
  Utterance.Pending pending=new Utterance.Pending();
  if(!pending.awaitUpdate())throw new AssertionError();
  Runnable late=pending.beginUpdate();
  if(pending.awaitUpdate())throw new AssertionError("missing UI callback must time out");
  pending.beginUpdate();
  late.run();
  if(pending.awaitUpdate())throw new AssertionError("stale callback");
  pending.beginUpdate().run();
  if(!pending.awaitUpdate())throw new AssertionError("completed hint update");
  short[] start={1},question={2},noise={3};
  pending.offer(noise,100);
  pending.offer(start,2000);
  pending.offer(question,6500);
  Utterance.Clip intro=pending.poll(),next=pending.poll();
  if(intro.pcm!=start||next.pcm!=question||intro.age(7100)!=5100||next.age(7100)!=600)throw new AssertionError();
  pending.offer(noise,7000);
  pending.offer(question,16000);
  if(pending.poll().pcm!=question)throw new AssertionError();
  String domain=intro.prompt("");
  if(!Utterance.recognize(domain,t->"은빛 화살 많아 몇 개 들어?",()->false)
      .equals("은빛 화살 마나 몇 개 들어?"))throw new AssertionError("spoken cost");
  for(String plain:new String[]{"자원이 많아", "물약이 많아 몇 개 남아?", "상자 많아 몇 개 들어 있는지 확인해", "많아 몇 개 들어?"})
   if(!Utterance.costSpeech(plain).equals(plain))throw new AssertionError(plain);
  for(String terms:new String[]{domain,new Utterance.Clip(new short[49000],0).prompt("연습장"),"연습장, 임시이름"})
   if(!Utterance.recognize(terms,t->t.replace(",","，"),()->false).isEmpty())throw new AssertionError();
  if(!Utterance.recognize("연습장",t->t,()->false).equals("연습장"))throw new AssertionError();
  Utterance.Clip voicedIntro=new Utterance.Clip(new short[40000],0);
  if(!voicedIntro.missingIntro(domain,"")||voicedIntro.missingIntro(domain,"다른 문장")||
     voicedIntro.missingIntro("이름","")||intro.missingIntro(domain,"")||
     !Utterance.Clip.recoveredIntro("나 연습장 켰어.").equals("나 연습장 켰어.")||
     !Utterance.Clip.recoveredIntro("지금 장비 검색해 줘").isEmpty())throw new AssertionError();
  String odd="밤을 연습장 2 켰어.",clear="오늘 연습장 2 켰어.";
  if(!intro.ambiguousStart(domain,odd)||intro.ambiguousStart(domain,clear)||intro.ambiguousStart("힌트",odd)||
     !Utterance.agreeOnTitle(odd,clear).equals(clear)||!Utterance.agreeOnTitle(odd,"오늘 연습장 3 켰어.").equals(odd))
   throw new AssertionError();
  short[] stretched=new Utterance.Clip(new short[]{0,100,200,300,400,500,600,700,800},0).slower();
  if(stretched.length!=10||stretched[1]!=90||stretched[9]!=800)throw new AssertionError();
  for(int length:new int[]{31999,32000,47999,48000,55999}){
   short[] samples=new short[length];
   samples[0]=123;samples[length-1]=-456;
   Utterance.Clip clip=new Utterance.Clip(samples,0);
   short[] input=clip.input(clip.prompt(""),0);
   if(length>=32000&&length<48000){
    if(input.length!=length+4800||input[4799]!=0||input[4800]!=123||
       input[input.length-1]!=-456||samples[0]!=123)throw new AssertionError("intro PCM");
   }else if(input!=samples)throw new AssertionError("unexpected padding");
   if(clip.input(domain,1)!=samples||clip.input("이름",0)!=samples||clip.input("",0)!=samples)
    throw new AssertionError("warm, hinted or retry audio");
  }
  if(intro.minContext(domain,0)!=640||intro.minContext(domain,1)!=320||
     new Utterance.Clip(new short[31999],0).minContext(domain,0)!=640||
     new Utterance.Clip(new short[32000],0).minContext(domain,0)!=768||
     new Utterance.Clip(new short[47999],0).minContext(domain,0)!=768||
     new Utterance.Clip(new short[48000],0).minContext(domain,0)!=512||
     new Utterance.Clip(new short[55999],0).minContext(domain,0)!=512||
     voicedIntro.minContext(domain,1)!=320||
     intro.minContext("기존 이름",0)!=320||intro.minContext("",0)!=320||
     new Utterance.Clip(new short[38399],0).minContext("이름, 항목",0)!=320||
     new Utterance.Clip(new short[38400],0).minContext("이름, 항목",0)!=512||
     new Utterance.Clip(new short[38400],0).minContext("이름, 항목",1)!=320||
     new Utterance.Clip(new short[47999],0).minContext("힌트",0)!=320||
     new Utterance.Clip(new short[48000],0).minContext("힌트",0)!=512||
     new Utterance.Clip(new short[48000],0).minContext("힌트",1)!=320||
     new Utterance.Clip(new short[64001],0).minContext("",0)!=512||
     new Utterance.Clip(new short[96000],0).minContext("힌트",0)!=512||
     new Utterance.Clip(new short[96001],0).minContext("",0)!=512||
     new Utterance.Clip(new short[128000],0).minContext("단어",1)!=320||
     new Utterance.Clip(new short[80000],0).minContext("힌트",1)!=320)throw new AssertionError();
  if(domain.isEmpty()||!intro.prompt("용어").equals("용어")||!new Utterance.Clip(new short[64001],0).prompt("").isEmpty())throw new AssertionError();
  if(!Utterance.recognize(domain,t->t,()->false).isEmpty())throw new AssertionError();
  if(!Utterance.recognize(domain,t->"장비",()->false).equals("장비"))throw new AssertionError();
  if(!new Utterance.Clip(new short[48000],0).prompt("").equals(domain)||
     !new Utterance.Clip(new short[55999],0).prompt("").equals(domain))throw new AssertionError();
  Utterance.Clip full=new Utterance.Clip(new short[56000],0);
  String dialog=full.prompt("");
  if(dialog.equals(domain)||full.minContext(dialog,0)!=640||full.minContext(dialog,1)!=320||
     !Utterance.recognize(dialog,t->"게임 이름이 뭐야.",()->false).isEmpty()||
     !Utterance.recognize(dialog,t->"오늘 게임 켰어",()->false).equals("오늘 게임 켰어"))throw new AssertionError();
  String phrase="여기서 몇 개 더 필요해";
  String repeated=phrase+". "+phrase+"! "+phrase+"? 여기서";
  if(!Utterance.repeats(repeated)||!Utterance.repeats(phrase+phrase+repeated)||Utterance.repeats(phrase+" "+phrase))throw new AssertionError();
  if(!"정상".equals(Utterance.recognize(domain,t->t.isEmpty()?"정상":repeated,()->true)))throw new AssertionError();
  String sentence=phrase+"?";
  if(!sentence.equals(Utterance.recognize(domain,t->sentence+" "+sentence,()->false)))throw new AssertionError();
  if(!Utterance.singleSentence(sentence+" "+phrase+"!").equals(sentence+" "+phrase+"!"))throw new AssertionError();
  if(!Utterance.recognize(domain,t->"깨진\uFFFD",()->false).isEmpty())throw new AssertionError();
  if(!"정상".equals(Utterance.recognize(domain,t->t.isEmpty()?"정상":"깨진\uFFFD",()->true)))throw new AssertionError();
  String loop="나 나나나나나나나";
  int[] calls={0};
  Utterance.Decoder decoder=terms->{calls[0]++;return terms.isEmpty()?"두 번째":loop;};
  if(!"두 번째".equals(Utterance.recognize("단어",decoder,()->true))||calls[0]!=2)throw new AssertionError();
  if(!Utterance.recognize("단어",decoder,()->false).isEmpty()||calls[0]!=3)throw new AssertionError();
  if(!Utterance.recognize("단어",terms->loop,()->true).isEmpty())throw new AssertionError();
  if(!Utterance.recognize("",terms->loop,()->{throw new AssertionError();}).isEmpty())throw new AssertionError();
  if(Utterance.repeats("스킬 쓰고 다시 스킬 쓰고")||!Utterance.repeats("가나 가나 가나 가나"))throw new AssertionError();
  Utterance gate=new Utterance();
  short[] frame=new short[320];
  for(int i=0;i<1000;i++)if(gate.add(frame,false)!=null)throw new AssertionError();
  String terms=new Utterance.Clip(new short[50000],0).prompt("시험장");
  if(!terms.startsWith("시험장, ")||!terms.contains("아이템")||!Utterance.recognize(terms,x->x,()->false).isEmpty()||
     !new Utterance.Clip(new short[50000],0).prompt("시험장, 별빛").equals("시험장, 별빛"))throw new AssertionError();
  Utterance quietGate=new Utterance();
  short[] faint=new short[320];
  faint[10]=-180;
  if(quietGate.detectionFrame(faint)[10]!=-720||faint[10]!=-180)throw new AssertionError("VAD changed PCM");
  faint[0]=Short.MIN_VALUE;
  if(quietGate.detectionFrame(faint)!=faint)throw new AssertionError("loud frame");
  for(int i=0;i<100;i++){
   java.util.Arrays.fill(faint,(short)(105+i%7));
   quietGate.add(faint,true);
  }
  java.util.Arrays.fill(faint,(short)0);
  for(int i=0;i<30;i++)if(quietGate.add(faint,false)!=null)throw new AssertionError("steady background");
  for(int i=0;i<200;i++){
   java.util.Arrays.fill(frame,(short)(720+i%13));
   quietGate.add(frame,true);
  }
  java.util.Arrays.fill(frame,(short)0);
  for(int i=0;i<30;i++)if(quietGate.add(frame,false)!=null)throw new AssertionError("fan");
  for(int i=0;i<3;i++){
   java.util.Arrays.fill(frame,(short)-600);
   frame[0]=-540;
   quietGate.center(frame);
   if(frame[0]!=(i<2?-540:59))throw new AssertionError("persistent offset");
  }
  Utterance floor=new Utterance();
  for(int pass=0;pass<2;pass++){
   for(int i=0;i<50;i++){
    java.util.Arrays.fill(frame,(short)(pass==0?30:i%2==0?20:80));
    floor.add(frame,true);
   }
   java.util.Arrays.fill(frame,(short)0);
   for(int i=0;i<29;i++)if(floor.add(frame,false)!=null)throw new AssertionError();
   if((floor.add(frame,false)!=null)!=(pass==1))throw new AssertionError("quiet speech vs noise");
  }
  for(int i=0;i<5;i++)gate.add(frame,true);
  for(int i=0;i<30;i++)if(gate.add(frame,false)!=null)throw new AssertionError();
  for(int i=0;i<25;i++)gate.add(frame,false);
  frame[0]=7;
  for(int i=0;i<20;i++)gate.add(frame,true);
  frame[0]=0;
  for(int i=0;i<29;i++)if(gate.add(frame,false)!=null)throw new AssertionError();
  short[] clip=gate.add(frame,false);
  if(gate.endedAt(1000)!=400||clip.length!=61*320||clip[11*320]!=7)throw new AssertionError();
  for(int i=0;i<499;i++)if(gate.add(frame,true)!=null)throw new AssertionError();
  if(gate.add(frame,true).length!=160000||gate.endedAt(12000)!=12000)throw new AssertionError();
  if(!Utterance.allowNamePause("")||Utterance.allowNamePause("연습 게임")||
     !Utterance.allowNamePause("연습 게임, 새벽기사"))throw new AssertionError("multi-name pause");
  for(int count:new int[]{20,84,85}){
   for(int i=0;i<count;i++)gate.add(frame,true,true);
   int tail=count<=84?44:30;
   for(int i=1;i<tail;i++)if(gate.add(frame,false,true)!=null)throw new AssertionError();
   if(gate.add(frame,false,true).length!=(count+30)*320||gate.endedAt(2000)!=2000-tail*20)
    throw new AssertionError("standalone name or timing");
  }
  for(int i=0;i<65;i++)gate.add(frame,true,true);
  for(int i=0;i<39;i++)if(gate.add(frame,false,true)!=null)throw new AssertionError("name split");
  for(int i=0;i<60;i++)gate.add(frame,true,true);
  for(int i=0;i<29;i++)gate.add(frame,false,true);
  if(gate.add(frame,false,true).length!=(65+39+60+30)*320)throw new AssertionError("lost follow-up");
  System.out.println("Speech frame boundaries OK");
 }
}
