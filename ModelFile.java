package app.sidekick.guide;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
abstract class ModelFile {
 static final Object downloadLock=new Object();
 final Main activity;
 final File file,part;
 final long SIZE;
 final String SHA,URI;
 volatile boolean downloading,closed;
 ModelFile(Main a,String target,String partial,long size,String hash,String url){
  activity=a;file=new File(a.getFilesDir(),target);part=new File(a.getFilesDir(),partial);
  SIZE=size;SHA=hash;URI=url;
 }
 boolean bundled(){return false;}
 abstract void progress(int p);
 boolean ready(){return file.length()==SIZE;}
 void install(){
  if(ready()){progress(101);return;}
  if(downloading)return;
  downloading=true;
  new Thread(()->{
   synchronized(downloadLock){
    try{
     if(ready()){progress(101);return;}
     long have=part.length();
     if(part.getParentFile().getUsableSpace()<SIZE-have+320000000L){progress(-2);return;}
     byte[] buf=new byte[131072];
     if(have<SIZE&&bundled()){
      try(InputStream in=activity.getAssets().open("q.gguf");FileOutputStream out=new FileOutputStream(part)){
       int n,last=-1;have=0;
       while((n=in.read(buf))>0){
        if(closed)return;
        out.write(buf,0,n);have+=n;
        int pct=(int)(have*100/SIZE);if(last!=pct){progress(pct);last=pct;}
       }
      }
     }else if(have<SIZE){
      HttpURLConnection c=(HttpURLConnection)new URL(URI).openConnection();
      c.setConnectTimeout(18000);c.setReadTimeout(40000);c.setRequestProperty("Accept-Encoding","identity");
      if(have>0)c.setRequestProperty("Range","bytes="+have+"-");
      int status=c.getResponseCode();
      if(status==200)have=0;
      else if(status!=206||!String.valueOf(c.getHeaderField("Content-Range")).startsWith("bytes "+have+"-"))throw new IOException();
      try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(part,have>0)){
       int n,last=-1;
       while((n=in.read(buf))>0){
        if(closed)return;
        have+=n;if(have>SIZE)throw new IOException();
        out.write(buf,0,n);
        int pct=(int)(have*100/SIZE);if(pct!=last){progress(pct);last=pct;}
       }
      }finally{c.disconnect();}
     }
     if(part.length()!=SIZE)throw new IOException();
     MessageDigest digest=MessageDigest.getInstance("SHA-256");
     try(InputStream in=new FileInputStream(part)){int n;while((n=in.read(buf))>0)digest.update(buf,0,n);}
     StringBuilder hex=new StringBuilder();
     for(byte b:digest.digest())hex.append(Integer.toHexString((b&255)+256).substring(1));
     if(!SHA.equals(hex.toString())){part.delete();throw new IOException();}
     if(!part.renameTo(file))throw new IOException();
     progress(101);
    }catch(Exception e){progress(-1);}finally{downloading=false;}
   }
  },"model-download").start();
 }
}
