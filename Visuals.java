package app.sidekick.guide;
import java.util.*;
import org.jsoup.nodes.*;

final class Visuals {
 static String norm(String value){return java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","");}
 static class Picture {
  String url,caption,source,kind;
  int relevance;
  Picture(String url,String caption,String source,String kind,int relevance){
   this.url=url;this.caption=caption;this.source=source;this.kind=kind;this.relevance=relevance;
  }
  String[] data(){return new String[]{url,caption,source,kind};}
 }
 static boolean usable(String url){return usable(url,false);}
 static boolean usable(String url,boolean pairedPortrait){
  String lower=url.toLowerCase(Locale.ROOT);
  if(pairedPortrait)lower=lower.replace("avataricon","charactericon");
  return Web.safe(url)&&!lower.matches(".*(/default[.]|favicon|navbox|placeholder|question.mark|blank\\.|avatar|logo|tracker|banner.ad|\\.svg|\\.gif|spacer|pixel\\.|social.share).*");
 }
 static void extract(Research.Page p,Document d,String topic,String q,boolean exact){
  String key=norm(topic);
  if(key.length()<2)return;
  boolean place=Research.place(q),gear=Research.gear(q);
  boolean focused=exact||norm(d.select("h1").text()).contains(key);
  String heading="";
  for(Element img:d.select("meta[property=og:image],meta[name=twitter:image],h2,h3,h4,body img[alt],article img,main img,.mw-parser-output img,.infobox img,.subSectionDesc img,.guide img")){
   if(img.tagName().startsWith("h")){heading=img.text();continue;}
   boolean meta=img.tagName().equals("meta");
   String url=img.absUrl(meta?"content":"src");
   if(!meta&&img.hasAttr("data-src"))url=img.absUrl("data-src");
   if(!usable(url)||url.contains("_blur"))continue;
   String alt=img.attr("alt").trim();
   String file=url.split("[?#]")[0];file=file.substring(file.lastIndexOf('/')+1);
   try{file=java.net.URLDecoder.decode(file,"UTF-8");}catch(Exception ignored){}
   String words=norm(alt+" "+file+" "+img.attr("title"));
   Element box=img.closest("figure,tr,.pi-image,li,.gallerybox");
   String caption=box==null?"":box.select("figcaption,.gallerytext,th").text();
   boolean match=words.contains(key),near=norm(caption+" "+heading).contains(key);
   boolean bound=match||near||focused;
   if(!bound)continue;
   String info=words+norm(caption);
   boolean map=place&&(info.matches(".*(map|habitat|spawn|location|서식|분포|지도|위치).*")||
    (norm(heading).matches(".*(지도|서식지|locationmap|spawnmap|habitat).*")&&img.closest("figure")!=null));
   boolean kit=gear&&(info+norm(heading)).matches(".*(equipment|loadout|weapon|armor|relic|gear|build|장비|세팅|편성|유물|무기).*");
   if(!map&&!kit&&!match&&!(meta&&exact)&&!near)continue;
   int width=0;try{width=Integer.parseInt(img.attr("width"));}catch(Exception ignored){}
   if(width>0&&width<(kit?24:40))continue;
   boolean portrait=match&&!map&&(norm(alt).equals(key)||words.matches(".*(portrait|character|캐릭터|초상|일러스트).*")||(!kit&&alt.length()<36));
   if(!portrait&&!map&&!kit&&!meta)continue;
   if(kit&&!portrait&&(!match&&(!focused||alt.isEmpty())||meta))continue;
   String kind=map?"서식지·위치 지도":portrait?"대상 이미지":kit?"장비 구성":"문서 이미지";
   int rank=(portrait&&norm(alt).matches(".*(캐릭터|일러스트|portrait).*")?34:0)
    +(kit&&match&&Research.gear(alt)?60:0)+(map?140:portrait?115:kit?95:15)+(match?18:0)+(near?10:0)+(width>140?8:0);
   String name=alt.isEmpty()||alt.length()>75?(caption.isEmpty()?d.title():caption):alt;
   p.photo(new Picture(url,name,d.location(),kind,rank));
  }
 }
}
