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
  short[] shifted=new short[pcm.length*scale/step];
  for(int i=0;i<shifted.length;i++){
   int j=i*step/scale,r=i*step%scale;
   shifted[i]=(short)((pcm[j]*(scale-r)+pcm[Math.min(j+1,pcm.length-1)]*r)/scale);
  }
  return hear(shifted);
 }
 public void close(){engine.release();}
}
