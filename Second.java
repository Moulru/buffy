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
 String alternate(short[] pcm){
  // Slightly raise pitch. Use only to veto an unsupported boundary.
  short[] fast=new short[pcm.length*10/11];
  for(int i=0;i<fast.length;i++){
   int j=i*11/10,r=i*11%10;
   fast[i]=(short)((pcm[j]*(10-r)+pcm[Math.min(j+1,pcm.length-1)]*r)/10);
  }
  return hear(fast);
 }
 public void close(){engine.release();}
}
