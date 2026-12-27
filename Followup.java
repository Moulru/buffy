package app.sidekick.guide;
import java.util.*;
import java.util.regex.*;
import org.json.*;
import org.jsoup.nodes.*;
import static app.sidekick.guide.Visuals.norm;

// Follow-up guides use source links. Cover discovery sends only the game title.
final class Followup {
 static String weaponIndex(Document d){
  for(Element a:d.select("a[href]")){
   if(!norm(a.text()).matches("무기(목록|정보|일람|도감)?"))continue;
   String url=a.absUrl("href");
   if(Web.safe(url)&&Web.host(url).equals(Web.host(d.location())))return url;
  }
  return "";
 }
 static JSONObject weapon(Document d,String element)throws Exception{
  String type=d.select("a[aria-selected=true]").first()==null?"":d.selectFirst("a[aria-selected=true]").text();
  if(type.isEmpty())type=d.select("h1").text().replaceFirst("\\s*(목록|일람)$","");
  if(type.length()>12||type.isEmpty())return null;
  Pattern value=Pattern.compile("^"+Pattern.quote(element)+"\\s*([1-9]\\d{0,4})$");
  JSONObject best=null;int power=0,attack=-1;
  for(Element t:d.select("table")){
   Element h=t.selectFirst("thead tr");if(h==null)continue;
   List<String> cols=new ArrayList<>();
   for(Element e:h.children())cols.add(norm(e.text()).replace("무기이름","무기명").replace("공격력","공격"));
   int n=cols.indexOf("무기명"),a=cols.indexOf("공격"),v=cols.indexOf("속성");
   if(n<0||a<0||v<0)continue;
   for(Element r:t.select("tbody tr")){
    if(r.childrenSize()!=cols.size())continue;
    Matcher m=value.matcher(r.child(v).text());String raw=r.child(a).text();
    if(!m.matches()||!raw.matches("[0-9]{1,5}"))continue;
    Element link=r.child(n).selectFirst("a");
    String name=(link==null?r.child(n):link).text();
    if(name.isEmpty()||name.length()>24)continue;
    int el=Integer.parseInt(m.group(1)),atk=Integer.parseInt(raw);
    if(el<power||el==power&&atk<=attack)continue;
    power=el;attack=atk;
    best=new JSONObject().put("type",type).put("name",name).put("power",power).put("attack",attack).put("url",d.location());
   }
  }
  return best;
 }
 static JSONObject farms(Document d,JSONArray required,String topic)throws Exception{
  if(!norm(d.title()).contains(norm(topic)))return null;
  Map<String,String> names=new HashMap<>();
  for(int i=0;i<required.length();i++){
   String name=required.getJSONArray(i).getString(0);names.put(norm(name),name);
  }
  for(Element t:d.select("table")){
   Element h=t.selectFirst("tr");if(h==null||h.childrenSize()>10)continue;
   int item=-1,source=-1,width=h.childrenSize();
   for(int i=0;i<width;i++){
    String label=norm(h.child(i).text());
    if(label.matches("재료|소재|아이템명?|재료명|이름"))item=i;
    if(label.matches("획득처|수급처|드[롭랍]처|파밍장소|획득방법|입수처"))source=i;
   }
   if(item<0||source<0)continue;
   JSONObject out=new JSONObject();int carry=0;String origin="";
   for(Element row:t.select("tr")){
    if(row==h)continue;
    boolean merged=carry>0;
    if(row.childrenSize()!=width-(merged?1:0)){carry=0;continue;}
    if(merged)carry--;
    else{
     Element cell=row.child(source).clone();String span=cell.attr("rowspan");
     if(span.matches("[1-9]\\d?"))carry=Integer.parseInt(span)-1;
     cell.select("br").before(" | ");
     String[] parts=cell.text().split("\\s*\\|\\s*");
     origin=parts[0];
     if(parts.length>1&&origin.length()+parts[1].length()<=19)origin+=" · "+parts[1];
    }
    String name=names.get(norm(row.child(item-(merged&&source<item?1:0)).text()));
    if(name!=null&&origin.length()<=26&&origin.matches(".*[가-힣].*")&&!out.has(name))out.put(name,origin);
   }
   // Distinct exact material matches protect against similarly named characters.
   if(out.length()>=Math.max(2,(required.length()+1)/2))return new JSONObject().put("farms",out).put("url",d.location());
  }
  return null;
 }
 static JSONObject capacity(Document d,String game,JSONObject g)throws Exception{
  String name=g.optString("catalogName");
  if(name.isEmpty()||!Research.belongs(d,game)||Evidence.sequel(d.title(),game)||!Evidence.exactTitle(d.title(),name))return null;
  for(Element table:d.select("table")){
   Map<String,String> fields=new HashMap<>();
   for(Element th:table.select("th")){
    Element cell=th.nextElementSibling();
    if(cell==null||!cell.tagName().equals("td"))continue;
    String key=norm(th.text());
    if(fields.put(key,cell.text())!=null)return null;
   }
   if(!name.equalsIgnoreCase(fields.get("이름"))||!g.getString("ammoSize").equalsIgnoreCase(fields.get("탄약"))||!fields.containsKey("장탄수"))continue;
   Matcher capacity=Pattern.compile("일반 *:? *([1-9][0-9]{0,2}) *대용량 *:? *([1-9][0-9]{0,2})").matcher(fields.get("장탄수"));
   if(capacity.matches()&&Integer.parseInt(capacity.group(1))<Integer.parseInt(capacity.group(2)))
    return new JSONObject().put("url",d.location()).put("capacity",capacity.group(1)+"발 → "+capacity.group(2)+"발");
  }
  return null;
 }
 static JSONObject foodArt(Document d,String topic,JSONObject guide)throws Exception{
  String alias=guide.optString("foodAlias"),summary=d.select("meta[property=og:description]").attr("content");
  if(alias.isEmpty()||Evidence.sequel(summary,alias)||!norm(summary).contains(norm(alias))||!norm(summary).contains(norm(topic)))return null;
  JSONArray primary=guide.getJSONArray("metrics").getJSONArray(0);
  if(!Pattern.compile(Pattern.quote(primary.getString(0))+" *:? *"+Pattern.quote(primary.getString(1))+"(?![0-9.]|%)").matcher(summary).find())return null;
  String image=d.select("meta[property=og:image]").attr("content");
  for(Element img:d.select("img[src][alt]"))
   if(norm(img.attr("alt")).equals(norm(topic))&&Visuals.usable(image)&&img.absUrl("src").equals(image))
    return new JSONObject().put("url",d.location()).put("foodImage",image);
  return null;
 }
 // Match the game segment in two localized versions of the same page.
 static String alternateTitle(Document d,String game){
  if(!norm(d.title()).contains(norm(game)))return "";
  try{
   String local=d.select("link[rel=alternate][hreflang=ko]").attr("abs:href");
   String en=d.select("link[rel=alternate][hreflang=en]").attr("abs:href");
   if(!Web.safe(local)||!Web.safe(en)||!Web.host(local).equals(Web.host(en))||!Web.host(en).equals(Web.host(d.location())))return "";
   String[] path=new java.net.URI(local).getPath().split("/"),other=new java.net.URI(en).getPath().split("/");
   if(path.length!=other.length||path.length<4||!path[1].equals("ko")||!other[1].equals("en")||!norm(path[2]).equals(norm(game)))return "";
   String alias=other[2].replace('-',' ').replace('_',' ');
   if(alias.matches("[A-Za-z0-9 ]{3,50}")&&alias.replaceAll("[^0-9]","").equals(game.replaceAll("[^0-9]","")))return alias;
  }catch(Exception ignored){}
  return "";
 }
 static void findArtwork(Research.Page p,Document d,String game){
  if(norm(game).length()<2)return;
  p.artTitle=alternateTitle(d,game);
  for(Element a:d.select("a[title][href]")){
   if(!norm(a.attr("title")).equals(norm(game)))continue;
   String url=a.absUrl("href");
   if(!url.equals(p.url)&&Web.safe(url)&&Web.host(url).equals(p.label)&&!url.contains("#")){
    p.artworkPage=url;return;
   }
  }
 }
 static JSONObject artwork(Document d,String game,String host)throws JSONException{
  if(!Web.host(d.location()).equals(host)||!norm(d.title().split(" [-|–] ")[0]).equals(norm(game)))return null;
  // Prefer the wide cover immediately above publisher metadata to a social icon.
  String image=d.select("meta[property=og:image]").attr("abs:content");
  for(Element row:d.select("tr")){
   if(row.childrenSize()<2||!norm(row.child(0).text()).matches("개발|개발사|developer|developers"))continue;
   Element before=row.previousElementSibling();
   if(before==null||before.childrenSize()!=1||before.select("img[src]").size()!=1)continue;
   Element img=before.selectFirst("img[src]");
   if(!img.attr("width").equals("100%")||!Visuals.usable(img.absUrl("src")))continue;
   if(norm(img.attr("alt")).matches(".*(아이콘|로고|icon|logo).*"))continue;
   if(img.attr("style").contains("pixelated")&&Visuals.usable(image))break;
   image=img.absUrl("src");break;
  }
  if(!Visuals.usable(image))return null;
  return new JSONObject().put("cover",image).put("url",d.location()).put("game",game);
 }
 // A subtitle needs agreement between a homepage and a separate listing.
 static String expandedTitle(Document hits,String game){
  Element top=hits.selectFirst(".result:not(.result--ad) a.result__a");
  if(top==null)return "";
  Matcher m=Pattern.compile("^[『〈「《]?([^:：]{2,36})[:：] *([가-힣a-zA-Z ]{2,32})[』〉」》] *공식 *홈페이지").matcher(top.text());
  if(!m.find()||!norm(m.group(1)).equals(norm(game)))return "";
  String full=norm(game+m.group(2));
  for(Element a:hits.select(".result:not(.result--ad) a.result__a")){
   if(!norm(a.text().split(" [-|–] ")[0]).equals(full))continue;
   try{
    String url=Research.destination(a),home=Research.destination(top);
    if(Web.safe(home)&&Web.safe(url)&&!Web.host(home).equals(Web.host(url))&&!Web.host(url).contains("wiki"))return full;
   }catch(Exception ignored){}
  }
  return "";
 }
 // The local title must lead the source metadata. Never send keywords to search.
 static Element localizedHome(Document hits,String game,String keywords)throws Exception{
  if(keywords.isEmpty()||keywords.length()>2000)return null;
  String[] tokens=keywords.split(",");
  if(tokens.length==0||!norm(tokens[0]).equals(norm(game)))return null;
  Element first=hits.selectFirst(".result:not(.result--ad) a.result__a");
  if(first==null||!first.text().matches("[a-zA-Z0-9 ]{5,50}"))return null;
  String title=norm(first.text()),url=Research.destination(first);
  if(!Web.safe(url)||!Web.host(url).matches("(www\\.)?"+Pattern.quote(title)+"\\.[a-z]{2,8}"))return null;
  if(!title.replaceAll("\\D","").equals(game.replaceAll("\\D","")))return null;
  for(String token:tokens)if(norm(token).equals(title))return first;
  return null;
 }
 // Only the leading organic hit can supply a homepage. A localized title
 // needs a second site's exact heading and the original name in its snippet.
 static Element homeHit(Document hits,String game)throws Exception{
  Element first=hits.selectFirst(".result:not(.result--ad) a.result__a");
  if(first==null||!Web.safe(Research.destination(first)))return null;
  String title=first.text().split(" [-|–] ")[0],key=norm(game);
  String host=Web.host(Research.destination(first));
  if(title.matches("(?i)[a-z0-9]{2,16}: .+")&&norm(title.split(": ",2)[1]).equals(key)&&
     host.split("[.]")[0].equals(norm(title.split(": ",2)[0])))return first;
  if(!title.endsWith(" 홈"))return null;
  String alias=norm(title.substring(0,title.length()-2));
  if(alias.equals(key))return first;
  String[] words=game.split(" ",2);
  if(words.length<2||norm(words[1]).length()<2||!alias.endsWith(norm(words[1])))return null;
  for(Element item:hits.select(".result:not(.result--ad)")){
   Element link=item.selectFirst("a.result__a");
   if(link==null||!norm(link.text().split(" [-|–] ")[0]).equals(alias))continue;
   String other=Web.host(Research.destination(link));
   if(other.contains("wiki")&&!other.equals(host)&&norm(item.select(".result__snippet").text()).contains(key))return first;
  }
  return null;
 }
 private static volatile CoverEntry lastCover;
 static final class CoverEntry {
  final String game;
  final JSONObject data;
  final long until;
  CoverEntry(String game,JSONObject data){
   this.game=game;this.data=data;until=System.nanoTime()+(data==null?120L:1800L)*1000000000L;
  }
 }
 // A matching store listing can supply art when a wiki cover is unavailable.
 static JSONObject storeArt(Document d,String game)throws JSONException{
  String url=d.location();
  if(!url.startsWith("https://play.google.com/store/apps/details?")||!Web.safe(url)
    ||(url.toLowerCase(java.util.Locale.ROOT).contains("mobile")&&!norm(game).matches(".*(모바일|mobile).*"))
    ||!norm(d.select("h1").text()).equals(norm(game))
    ||!norm(d.title().split(" [-–] ")[0]).equals(norm(game)))return null;
  for(Element image:d.select("img[alt][src]")){
   if(!image.attr("alt").matches("(?i)(스크린샷|screenshot) +1/[0-9]+"))continue;
   String src=image.absUrl("src");
   if(Web.host(src).equals("play-lh.googleusercontent.com")&&Visuals.usable(src))
    return new JSONObject().put("cover",src).put("url",url).put("game",game);
  }
  return null;
 }
 // A bilingual store title can identify the leading wiki result without a second search.
 static String localizedWikiTitle(Document hits,String game){
  Element first=hits.selectFirst(".result:not(.result--ad) a.result__a");
  if(first==null)return "";
  String name=first.text().split(" [-|–] ")[0];
  if(!name.matches("[a-zA-Z0-9 ':.-]{4,52}")||!name.replaceAll("[^0-9]","").equals(game.replaceAll("[^0-9]","")))return "";
  try{
   String wiki=Research.destination(first);
   if(!Web.safe(wiki)||!Web.host(wiki).contains("wiki"))return "";
   for(Element a:hits.select(".result:not(.result--ad) a.result__a")){
    String url=Research.destination(a);
    if(!url.startsWith("https://play.google.com/store/apps/details?id=")||!Web.safe(url))continue;
    String listing=a.text().split(" [-–] ")[0];
    if(listing.endsWith(")")&&listing.indexOf('(')>0&&
       norm(listing.substring(0,listing.indexOf('('))).equals(norm(name))&&
       norm(listing.substring(listing.indexOf('('))).equals(norm(game)))return norm(name);
   }
  }catch(Exception ignored){}
  return "";
 }
 static JSONObject cover(Research.Page p,String game){
  if(p.facts.guide!=null&&p.facts.guide.has("edition"))game=p.facts.guide.optString("edition");
  if(game.length()>60||norm(game).length()<2||Thread.currentThread().isInterrupted())return null;
  CoverEntry known=lastCover;
  if(known!=null&&known.game.equals(game)&&System.nanoTime()<known.until)return known.data;
  JSONObject result=null;
  try{
   if(!p.artworkPage.isEmpty())result=artwork(Web.doc(p.artworkPage),game,p.label);
  }catch(Exception ignored){}
  if(result==null&&!Thread.currentThread().isInterrupted())try{
   Document hits=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(game));
   String expanded=expandedTitle(hits,game);
   if(expanded.isEmpty())expanded=localizedWikiTitle(hits,game);
   for(Element link:hits.select("a.result__a")){
    String title=link.text().split(" [-|–] ")[0];
    if(!norm(title).equals(norm(game))&&(expanded.isEmpty()||!norm(title).equals(expanded))&&(p.artTitle.isEmpty()||!norm(title).equals(norm(p.artTitle))))continue;
    String url=Research.destination(link),host=Web.host(url);
    if(!Web.safe(url)||!host.contains("wiki")||url.equals(p.artworkPage))continue;
    try{result=artwork(Web.doc(url),title,host);}catch(Exception ignored){}
    if(result!=null)result.put("game",game);
    break;
   }
   if(result==null&&!Thread.currentThread().isInterrupted()){
    Element home=homeHit(hits,game);
    if(home==null)home=localizedHome(hits,game,p.coverKeywords);
    if(home!=null)try{
     String url=Research.destination(home);
     Document site=Web.doc(url);
     String title=home.text().split(" [-|–] ")[0];
     if(norm(site.select("meta[property=og:title]").attr("content").split(" [-|–] ")[0]).equals(norm(title)))
      result=artwork(site,title,Web.host(url));
     if(result!=null)result.put("game",game);
    }catch(Exception ignored){}
   }
   if(result==null&&!Thread.currentThread().isInterrupted()){
    for(Element a:hits.select(".result:not(.result--ad) a.result__a")){
     String url=Research.destination(a);
     if(!url.startsWith("https://play.google.com/store/apps/details?")||!Web.safe(url)||
        !norm(a.text().split(" [-–] ")[0]).equals(norm(game)))continue;
     try{result=storeArt(Web.doc(url),game);}catch(Exception ignored){}
     break;
    }
   }
  }catch(Exception ignored){}
  if(!Thread.currentThread().isInterrupted())lastCover=new CoverEntry(game,result);
  return result;
 }
 static JSONObject details(Research.Page p,String game,String topic)throws Exception{
  JSONObject g=p.facts.guide;
  if(g==null||Thread.currentThread().isInterrupted())return null;
  if(g.has("foodAlias")&&!p.catalogs.isEmpty())return foodArt(Web.doc(p.catalogs.get(0)),topic,g);
  if(g.has("levelRange")&&!p.catalogs.isEmpty()){
   Document d=Web.doc(p.catalogs.get(0));
   if(!Research.belongs(d,game)||Evidence.sequel(d.title(),game))return null;
   for(Element title:d.select("h1,h2")){
    if(!norm(title.text()).equals(norm(topic)))continue;
    String text=d.text();
    if(text.contains("참가 조건")&&text.contains("레벨 "+g.getString("levelRange")+" ※ 레벨 상한을 초과할 경우 자동으로 레벨이 조율"))
     return new JSONObject().put("url",d.location()).put("synced",true);
   }
   return null;
  }
  if(g.has("ammoSize")&&!p.catalogs.isEmpty())return capacity(Web.doc(p.catalogs.get(0)),game,g);
  if(g.has("gearInfo")&&!p.catalogs.isEmpty()&&!norm(g.optString("location")).isEmpty()){
   Document d=Web.doc(p.catalogs.get(0));
   if(!norm(d.title()).startsWith(norm(topic))||!norm(d.select("h1,h2").text()).contains(norm(game))||Evidence.sequel(d.select("h1,h2").text(),game))return null;
   for(Element img:d.select("img[alt][src]")){
    String alt=norm(img.attr("alt")),url=img.absUrl("src");
    if(alt.startsWith(norm(topic)+"location")&&alt.endsWith(norm(g.optString("location")))&&Visuals.usable(url))
     return new JSONObject().put("url",d.location()).put("map",url);
   }
   return null;
  }
  if(g.has("habitat")){
   for(String url:p.catalogs.subList(0,Math.min(p.catalogs.size(),2))){
    if(Thread.currentThread().isInterrupted())break;
    try{
     Document d=Web.doc(url);
     if(!Research.belongs(d,game)||!norm(d.title()).startsWith(norm(topic)))continue;
     for(Element img:d.select("img[alt][src]")){
      String image=img.absUrl("src");
      if(!norm(img.attr("alt")).equals(norm(topic))||!Visuals.usable(image))continue;
      JSONObject info=new JSONObject().put("url",d.location()).put("portrait",image);
      for(Element price:d.select("span:matchesOwn(^ *판매가)")){
       String v=price.text().replace("판매가","").trim();
       if(v.matches("[0-9,]{1,10}")){info.put("sale",v);break;}
      }
      return info;
     }
    }catch(Exception ignored){}
   }
  }
  if(g.has("supplies")){
   int count=0;
   for(String url:p.materialPages){
    if(Thread.currentThread().isInterrupted()||count>=2)break;
    if(url.equals(p.url)||!Web.safe(url))continue;
    count++;
    try{
     Document d=Web.doc(url);
     JSONObject found=farms(d,g.getJSONArray("supplies"),topic);
     if(found!=null)return found;
    }catch(Exception ignored){}
   }
  }
  if(!g.has("chart")||p.weaponIndex.isEmpty()||g.getJSONArray("best").length()!=1)return null;
  String element=g.getJSONArray("best").getString(0);
  Document index=Web.doc(p.weaponIndex);
  if(!p.label.equals(Web.host(index.location()))||!Research.belongs(index,game))return null;
  JSONArray choices=new JSONArray();Set<String> types=new HashSet<>();
  JSONObject first=weapon(index,element);
  if(first!=null){choices.put(first);types.add(first.getString("type"));}
  int reads=0;
  for(Element a:index.select("a[aria-selected=false][href]")){
   if(Thread.currentThread().isInterrupted()||reads>=2||choices.length()>=3)break;
   String url=a.absUrl("href");
   if(!Web.safe(url)||!p.label.equals(Web.host(url))||!url.split("[?]")[0].equals(index.location().split("[?]")[0]))continue;
   reads++;
   try{
    Document doc=Web.doc(url);
    if(!Research.belongs(doc,game)||!p.label.equals(Web.host(doc.location())))continue;
    JSONObject w=weapon(doc,element);
    if(w!=null&&types.add(w.getString("type")))choices.put(w);
   }catch(Exception ignored){}
  }
  return choices.length()==0?null:new JSONObject().put("weapons",choices).put("element",element).put("url",index.location());
 }
}
