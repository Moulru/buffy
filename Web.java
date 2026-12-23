package app.sidekick.guide;

import okhttp3.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

final class Web {
 static boolean publicAddress(InetAddress a){
  if(a.isAnyLocalAddress()||a.isLoopbackAddress()||a.isLinkLocalAddress()||a.isSiteLocalAddress()||a.isMulticastAddress())return false;
  byte[] b=a.getAddress();int x=b[0]&255,y=b[1]&255;
  if(b.length==16)return (x&224)==32&&!(x==32&&y==2);
  return x>0&&x<224&&!(x==100&&y>=64&&y<128)&&!(x==198&&(y==18||y==19))&&!(x==192&&y==0);
 }
 static boolean safe(String url){
  if(url==null||url.length()>2000||url.contains("\\"))return false;
  HttpUrl u=HttpUrl.parse(url);
  return u!=null&&u.isHttps()&&u.port()==443&&u.username().isEmpty()&&u.password().isEmpty()
    &&u.host().matches("[a-z0-9.-]+\\.[a-z]{2,}")&&!u.host().endsWith(".local");
 }
 static final OkHttpClient client=new OkHttpClient.Builder()
   .dns(host->{List<InetAddress> resolved=Dns.SYSTEM.lookup(host);for(InetAddress ip:resolved)if(host.contains(".")&&!publicAddress(ip))throw new UnknownHostException();return resolved;})
   .connectTimeout(4,TimeUnit.SECONDS).readTimeout(5,TimeUnit.SECONDS).callTimeout(7,TimeUnit.SECONDS)
   .followRedirects(false).retryOnConnectionFailure(false).build();
 static class Blob{
  final String url,mime;final byte[] bytes;
  Blob(String u,String m,byte[] b){url=u;mime=m;bytes=b;}
 }
 static Blob load(String url,boolean image)throws Exception{
  for(int n=0;n<4;n++){
   if(Thread.currentThread().isInterrupted()||!safe(url))throw new IOException();
   Request req=new Request.Builder().url(url).header("User-Agent","Buffy/0.31 Android game assistant").build();
   try(Response r=client.newCall(req).execute()){
    if(r.isRedirect()){
     HttpUrl dest=req.url().resolve(r.header("Location",""));if(dest==null)throw new IOException();
     url=dest.toString();continue;
    }
    if(r.code()!=200||r.body()==null)throw new IOException();
    String m=r.header("Content-Type","").toLowerCase(Locale.ROOT).split(";")[0].trim();
    if(image?!m.matches("image/(png|jpeg|webp|avif)"):!(m.startsWith("text/")||m.contains("json")||m.contains("html")))throw new IOException();
    int limit=image?3500000:2600000;
    if(r.body().contentLength()>limit)throw new IOException();
    InputStream in=r.body().byteStream();ByteArrayOutputStream out=new ByteArrayOutputStream();
    byte[] buf=new byte[16384];int k;
    while((k=in.read(buf))!=-1){if(out.size()+k>limit||Thread.currentThread().isInterrupted())throw new IOException();out.write(buf,0,k);}
    return new Blob(url,m,out.toByteArray());
   }
  }
  throw new IOException();
 }
 static String json(String url)throws Exception{return new String(load(url,false).bytes,"UTF-8");}
 static Document doc(String url)throws Exception{
  Blob b=load(url,false);return Jsoup.parse(new ByteArrayInputStream(b.bytes),null,b.url);
 }
 static String host(String url){HttpUrl parsed=HttpUrl.parse(url);return parsed==null?"":parsed.host();}
 static String enc(String q)throws Exception{return URLEncoder.encode(q,"UTF-8");}
}
