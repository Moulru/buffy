package app.sidekick.guide;
public class VoiceFrames {
 public static void main(String[] args)throws Exception{
  Utterance.Pending pending=new Utterance.Pending();
  short[] start={1},question={2},noise={3};
  pending.offer(noise,100);
  pending.offer(start,2000);
  pending.offer(question,6500);
  if(pending.poll()!=start||pending.poll()!=question)throw new AssertionError();
  pending.offer(noise,7000);
  pending.offer(question,16000);
  if(pending.poll()!=question)throw new AssertionError();
  Utterance gate=new Utterance();
  short[] frame=new short[320];
  for(int i=0;i<1000;i++)if(gate.add(frame,false)!=null)throw new AssertionError();
  for(int i=0;i<5;i++)gate.add(frame,true);
  for(int i=0;i<30;i++)if(gate.add(frame,false)!=null)throw new AssertionError();
  for(int i=0;i<25;i++)gate.add(frame,false);
  frame[0]=7;
  for(int i=0;i<20;i++)gate.add(frame,true);
  frame[0]=0;
  for(int i=0;i<29;i++)if(gate.add(frame,false)!=null)throw new AssertionError();
  short[] clip=gate.add(frame,false);
  if(clip.length!=61*320||clip[11*320]!=7)throw new AssertionError();
  for(int i=0;i<499;i++)if(gate.add(frame,true)!=null)throw new AssertionError();
  if(gate.add(frame,true).length!=160000)throw new AssertionError();
  System.out.println("Speech frame boundaries OK");
 }
}
