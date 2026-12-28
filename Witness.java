package app.sidekick.guide;

import com.k2fsa.sherpa.onnx.LibraryLoader;

// Optional offline second opinion. Both files go through ModelFile's SHA-256 check.
final class Witness extends ModelFile {
 private static final String ROOT="https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17/resolve/2365baeacb507f821a0c8120fcee3d484dba7a07/";
 private final ModelFile tokens;
 private volatile boolean enabled;
 Witness(Main activity){
  super(activity,"sense.onnx","sense.part",239233841L,
   "c71f0ce00bec95b07744e116345e33d8cbbe08cef896382cf907bf4b51a2cd51",ROOT+"model.int8.onnx");
  enabled=activity.getPreferences(0).getBoolean("sense",true);
  tokens=new ModelFile(activity,"sense.tokens","tokens.part",315894L,
   "f449eb28dc567533d7fa59be34e2abca8784f771850c78a47fb731a31429a1dc",ROOT+"tokens.txt"){
   void progress(int p){
    if(p==101&&!Witness.this.closed)Witness.super.install();
    else if(p<0)Witness.this.progress(p);
   }
  };
 }
 void install(){tokens.install();}
 void progress(int p){if(!closed)activity.js("senseProgress("+p+")");}
 void stop(){closed=true;tokens.closed=true;}
 boolean installed(){return ready()&&tokens.ready();}
 boolean active(){return enabled&&installed();}
 void enable(boolean value){
  enabled=value;
  activity.getPreferences(0).edit().putBoolean("sense",value).apply();
 }
 Second open(){
  if(!installed()||closed)return null;
  System.loadLibrary("sherpa-onnx-jni");
  LibraryLoader.setAutoLoadEnabled(false);
  return new Second(file.getAbsolutePath(),tokens.file.getAbsolutePath());
 }
}
