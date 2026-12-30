package app.sidekick.guide;
import com.k2fsa.sherpa.onnx.*;
final class Second implements AutoCloseable {
 private final OfflineRecognizer engine;
 Second(String modelPath,String tokens){
  OfflineSenseVoiceModelConfig sense=OfflineSenseVoiceModelConfig.builder()
    .setModel(modelPath).setLanguage("ko").setInverseTextNormalization(false).build();
  OfflineModelConfig model=OfflineModelConfig.builder()
    .setSenseVoice(sense).setDebug(false).setNumThreads(1).setTokens(tokens).build();
  engine=new OfflineRecognizer(OfflineRecognizerConfig.builder().setOfflineModelConfig(model).build());
 }
 String hear(short[] pcm){
  float[] input=new float[pcm.length];
  for(int i=0;i<pcm.length;i++)input[i]=pcm[i]/32768f;
  OfflineStream s=engine.createStream();
  try{
   s.acceptWaveform(input,16000);
   engine.decode(s);
   return engine.getResult(s).getText().trim();
  }finally{s.release();}
 }
 String alternate(short[] pcm,boolean fusedLead){
  // Slower speech for joined syllables. Keep the original pitch shift for other checks.
  int step=fusedLead?19:11,scale=fusedLead?20:10;
  return hear(shift(pcm,step,scale));
 }
 private static short[] shift(short[] pcm,int step,int scale){
  short[] shifted=new short[pcm.length*scale/step];
  for(int i=0;i<shifted.length;i++){
   int j=i*step/scale,r=i*step%scale;
   shifted[i]=(short)((pcm[j]*(scale-r)+pcm[Math.min(j+1,pcm.length-1)]*r)/scale);
  }
  return shifted;
 }
 public void close(){engine.release();}
 // Recheck conflicting day and item counters. Never touch well-formed
 // quantities or use a language model to supply any digits.
 String amount(String raw,String witness,short[] pcm,java.util.function.BooleanSupplier ready){
  if(pcm.length>64000||!Cross.mixedCount(raw)||!ready.getAsBoolean())return raw;
  short[] trimmed=trim(pcm);
  if(trimmed==pcm)return raw;
  String first=hear(shift(trimmed,105,100));
  if(!ready.getAsBoolean())return raw;
  String second=hear(shift(trimmed,110,100));
  return Cross.confirmCount(raw,witness,first,second);
 }
 private static short[] trim(short[] pcm){
  int start=0,end=pcm.length;
  while(start<end&&Math.abs(pcm[start])<100)start++;
  while(end>start&&Math.abs(pcm[end-1])<100)end--;
  if(end-start<16000)return pcm;
  return java.util.Arrays.copyOfRange(pcm,Math.max(0,start/320*320-960),Math.min(end+1280,pcm.length));
 }
 String titleView(short[] pcm,int rate){
  short[] trimmed=trim(pcm);
  return trimmed==pcm?"":hear(shift(trimmed,rate,100));
 }
}
