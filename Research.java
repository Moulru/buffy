package app.sidekick.guide;
import java.util.regex.Pattern;

import org.jsoup.nodes.*;
import org.jsoup.select.Elements;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;
import java.net.URLDecoder;
import static app.sidekick.guide.Visuals.norm;

class Research {
 static final ExecutorService network=Executors.newFixedThreadPool(4);
 static final ExecutorService readers=Executors.newFixedThreadPool(3);
 static final Map<String,Store> stores=new ConcurrentHashMap<>();
 static class Store {
  String id="",title="",description="",image="",url="";
 }
 static Store store(String game,String id){
  String k=norm(game)+"#"+id;
  if(stores.containsKey(k))return stores.get(k);
  Store s=new Store();
  try{
   if(id.matches("[0-9]{1,10}"))s.id=id;
   else {
    JSONArray items=new JSONObject(Web.json("https://store.steampowered.com/api/storesearch/?l=koreana&cc=KR&term="+Web.enc(game))).getJSONArray("items");
    for(int i=0;i<items.length();i++){
     JSONObject item=items.getJSONObject(i);
     if(!norm(item.optString("name")).equals(norm(game)))continue;
     s.id=String.valueOf(item.getLong("id"));s.title=item.optString("name");s.image=item.optString("tiny_image");break;
    }
   }
   if(s.id.isEmpty())return s;
   s.url="https://store.steampowered.com/app/"+s.id+"/";
   JSONObject data=new JSONObject(Web.json("https://store.steampowered.com/api/appdetails?appids="+s.id+"&l=english")).getJSONObject(s.id).getJSONObject("data");
   s.description=org.jsoup.Jsoup.parse(data.optString("short_description")).text();
   s.title=data.optString("name",s.title);s.image=data.optString("header_image",s.image);
  }catch(Exception ignored){}
  if(!s.id.isEmpty()&&stores.size()<60)stores.put(k,s);
  return s;
 }
 static class Page {
  String label,url,context="",note="";
  String coverKeywords="",artworkPage="",artTitle="",weaponIndex="";
  String itemDescription="";
  List<String> catalogs=new ArrayList<>();
  List<String> materialPages=new ArrayList<>();
  List<String[]> rows=new ArrayList<>();
  List<Visuals.Picture> photos=new ArrayList<>();
  final Evidence facts=new Evidence();
  int score;
  JSONArray table=new JSONArray();
  Page(String u){url=u;label=Web.host(u);}
  void add(String name,String value,String link){
   name=name.trim();value=value.trim();
   if(name.isEmpty()||value.isEmpty()||rows.size()>=18||!Web.safe(link))return;
   String v=value.length()>410?value.substring(0,407)+"…":value;
   for(String[] r:rows)if(r[1].equals(v))return;
   rows.add(new String[]{name.substring(0,Math.min(100,name.length())),v,link});
  }
  void photo(Visuals.Picture pic){
   if(!Visuals.usable(pic.url)||!Web.safe(pic.source))return;
   for(Visuals.Picture old:photos)if(old.url.equals(pic.url)&&old.relevance>=pic.relevance)return;
   photos.removeIf(old->old.url.equals(pic.url));
   photos.add(pic);photos.sort((a,b)->b.relevance-a.relevance);
   if(photos.size()>10)photos.remove(10);
  }
  JSONObject result()throws Exception{
   JSONArray rs=new JSONArray(),ps=new JSONArray();
   for(String[] row:rows)rs.put(new JSONArray(Arrays.asList(row)));
   for(Visuals.Picture ph:photos)ps.put(new JSONArray(Arrays.asList(ph.data())));
   Set<String> sources=new HashSet<>();
   for(String[] r:rows)sources.add(Web.host(r[2]));
   return new JSONObject().put("rows",rs).put("photos",ps).put("label",label).put("url",url)
     .put("note",note).put("domains",sources.size()).put("context",context).put("table",table).put("facts",facts.json());
  }
 }
 static boolean belongs(Document d,String game){
  String slug=norm(game);
  if(slug.length()<2)return false;
  return norm(d.title()).contains(slug)||norm(d.select("meta[property=og:site_name]").attr("content")).contains(slug)
    ||Arrays.stream(Web.host(d.location()).split("\\.")).anyMatch(x->norm(x).equals(slug));
 }
 static boolean place(String q){return norm(q).matches(".*(위치|어디|서식|지도|장소|채집|출현|location|habitat|spawn|map).*");}
 static boolean sequence(String q){return norm(q).matches(".*(스킬|특성|능력).*(순서|선마|우선순위).*");}
 static boolean gear(String q){return norm(q).matches(".*(장비|세팅|빌드|편성|무기|추천[가-힣]{2,8}$|gear|equipment|build|loadout).*");}
 static int relevance(String text,String q){
  int count=0;String line=norm(text);
  if(place(q)&&line.matches(".*(location|found|habitat|spawn|where|appears|위치|서식|출현|분포).*"))count+=5;
  if(gear(q)&&line.matches(".*(build|loadout|equip|weapon|armor|gear|장비|세팅|편성|무기).*"))count+=5;
  if(q.matches(".*(제작|재료|만들).*")&&line.matches(".*(craft|recipe|ingredient|material).*"))count+=5;
  if(q.matches(".*(드롭|드랍|보상).*")&&line.matches(".*(drop|loot|reward|%).*"))count+=5;
  for(String w:q.split("\\s+"))if(norm(w).length()>1&&line.contains(norm(w)))count++;
  return count;
 }
 static String weaponLink(Document index,String topic){
  String target="";
  for(Element a:index.select("a[href]")){
   String url=a.absUrl("href");
   if(!Web.safe(url)||!Web.host(url).equals(Web.host(index.location())))continue;
   if(!norm(a.text()).equals(norm(topic))&&!norm(a.select("img[alt]").attr("alt")).equals(norm(topic)))continue;
   if(!target.isEmpty()&&!target.equals(url))return "";
   target=url;
  }
  return target;
 }
 static void readUnit(Page p,Document d,String game,String topic,Map<String,String> labels)throws JSONException{
    p.facts.productionGuide(d,game,topic,labels);
    if(p.facts.guide==null&&!p.facts.resourcePage.isEmpty())try{
     Document related=Web.doc(p.facts.resourcePage);
     if(Web.host(related.location()).equals(p.label)){
      Map<String,String> glossary=Evidence.resourceLabels(related);
      if(glossary!=null&&glossary.containsValue("가스")){
       Map<String,String> combined=new HashMap<>(labels);
       for(String term:glossary.keySet()){
        if(labels.containsKey(term)&&!labels.get(term).equals(glossary.get(term)))return;
        combined.put(term,glossary.get(term));
       }
       p.facts.productionGuide(d,game,topic,combined);
      }
     }
    }catch(Exception ignored){}
 }
 static boolean unitSubpage(Document overview,String page,String edition,String topic,String name){
  if(edition.isEmpty()||!name.startsWith(page+"/")||!norm(name.substring(page.length()+1)).equals(edition))return false;
  if(norm(page).equals(norm(topic)))return true;
  for(Element row:overview.select("tr")){
   if(row.childrenSize()==2&&row.child(0).text().matches("음역|별칭|영문명|원명")&&
      norm(row.child(1).text().replaceFirst("\\[[0-9]+\\]$","")).equals(norm(topic)))return true;
  }
  return false;
 }
 static Page article(Document d,String game,String topic,String q,boolean linked){
  Page p=new Page(d.location());String key=norm(topic);
  if(Evidence.habitat(q)&&d.title().contains(topic)&&!namedCatch(d.title(),topic))return p;
  if((sequence(q)||Evidence.metric(q))&&!linked){
   String desc=norm(d.select("meta[name=description]").attr("content"));
   linked=desc.startsWith(norm(game)+key);
   for(Element active:d.select("button[class*=active],a[aria-current=page]"))
    if(norm(active.text()).endsWith(norm(game)))linked=true;
  }
  if(Evidence.draw(q)){
   try{p.facts.drawGuide(d,game,topic,q);}catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,d.location());p.score=300;Followup.findArtwork(p,d,game);}
   return p;
  }
  if(Evidence.fullGrowth(q)){
   try{p.facts.progression(d,game,topic,q);}catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;return p;}
  }
  if(Evidence.affinity(q)){
   if(Evidence.sequel(d.title(),game)||(!linked&&!belongs(d,game)))return p;
   p.coverKeywords=d.select("meta[name=keywords]").attr("content");
   try{p.facts.typeChart(d,topic);if(p.facts.guide==null)p.facts.percentChart(d,game,topic);}catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;return p;}
  }
  if(linked&&(Evidence.sale(q)||Evidence.habitat(q))){
   String[] parts=d.title().split(" [-|–] ");
   if(parts.length==2&&parts[1].matches("[A-Za-z0-9 ]{3,46} Wiki")&&
      Arrays.asList(p.label.split("[.]")).contains(norm(parts[1]))){
    p.artTitle=parts[1].replaceFirst(" Wiki$","");
   }
  }
  if(Evidence.sale(q)){
   try{
    if(linked||belongs(d,game))p.facts.qualityPrices(d,topic);
    if(p.facts.guide==null)p.facts.catalogSale(d,game,topic);
    if(p.facts.guide==null)p.facts.catchPrice(d,game,topic);
   }catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;}
   return p;
  }
  if(Evidence.phaseHP(q)||Evidence.clearGold(q)){
   try{
    if(Evidence.phaseHP(q))p.facts.phaseStats(d,game,topic,q);
    else p.facts.removedGold(d,game,topic,q);
   }catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;}
   return p;
  }
  if(Evidence.attachment(q)){
   try{p.facts.attachmentGuide(d,game,topic,q);}catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;}
   return p;
  }
  if(Evidence.shop(q)){
   String canonical=d.select("link[rel=canonical]").attr("abs:href");
   if(Web.safe(canonical)&&Web.host(canonical).equals(p.label))p.url=canonical;
   try{p.facts.shopInfo(d,game,topic,q);}catch(JSONException ignored){}
   return p;
  }
  if(Evidence.months(q)){
   try{p.facts.seasonalGuide(d,game,topic);}catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;}
   return p;
  }
  if(Evidence.budget(q)){
   try{p.facts.budgetGuide(d,game,topic);}catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;}
   return p;
  }
  if(Evidence.spawn(q)){
   if(!linked||!Evidence.exactTitle(d.title(),topic))return p;
   try{
    if(q.endsWith("고도"))p.facts.altitude(d,topic,q);
    else{
     Element en=d.selectFirst("a[hreflang=en][data-title]");
     if(en==null||!Web.host(en.absUrl("href")).equals(Web.host(d.location())))return p;
     Document source=Web.doc(en.absUrl("href"));
     String name=en.attr("data-title");
     if(name.length()<2||!Web.host(source.location()).equals(Web.host(d.location()))||!Evidence.exactTitle(source.title(),name))return p;
     p=new Page(source.location());
     p.facts.naturalSpawn(source,name);
    }
    if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;}
   }catch(Exception ignored){}
   return p;
  }
  if(Evidence.focusedArticle(q)){
   if(Evidence.ammo(q)){
    if(!Evidence.inventoryPage(d,game,topic))return p;
   }else if(!Evidence.special(q)&&!Evidence.unitQuery(q)&&!Evidence.bossQuery(q)&&(!belongs(d,game)||Evidence.sequel(d.title(),game)))return p;
   try{
    if(Evidence.special(q))p.facts.specialGuide(d,game,topic,q);
    else if(Evidence.unitQuery(q))p.facts.unitGuide(d,game,topic,q);
    else if(Evidence.bossQuery(q))p.facts.bossGuide(d,game,topic,q);
    else if(Evidence.abilityQuery(q))p.facts.abilityGuide(d,game,topic,q);
    else if(Evidence.profile(q))p.facts.profileGuide(d,topic,q);
    else if(Evidence.placement(q))p.facts.placementGuide(d,topic);
    else if(Evidence.food(q))p.facts.foodGuide(d,game,topic,q);
    else if(Evidence.entry(q))p.facts.entryGuide(d,topic);
    else if(Evidence.ammo(q)){
     p.facts.ammoGuide(d,topic);
     if(p.facts.guide!=null&&p.facts.guide.has("ammoSize"))
      p.itemDescription=d.select("meta[property=og:description]").attr("content");
    }
    else if(Evidence.harvest(q))p.facts.harvestGuide(d,topic);
    else if(Evidence.upgrade(q))p.facts.upgradeGuide(d,topic,q);
    else{
     p.facts.cardCost(d,topic,q);
     if(p.facts.guide==null&&!q.endsWith(" 비용 피해"))p.facts.resourceGuide(d,topic,q);
    }
   }catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,d.location());p.score=300;Followup.findArtwork(p,d,game);}
   return p;
  }
  if(Evidence.equipment(q)){
   try{p.facts.equipmentGuide(d,game,topic,q);}catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,d.location());p.score=300;}
   return p;
  }
  if(Evidence.discovery(q)){
   if(Evidence.combo(q)&&norm(d.title()).startsWith(norm(game)+"무기목록")){
    String target=weaponLink(d,topic);
    if(target.isEmpty())return p;
    try{
     Document entry=Web.doc(target);
     if(!Web.host(entry.location()).equals(p.label))return p;
     d=entry;p=new Page(d.location());
    }catch(Exception ignored){return p;}
   }
   try{p.facts.discoveryGuide(d,game,topic,q);}catch(JSONException ignored){}
   if(p.facts.guide!=null&&!p.facts.guide.has("itemArt")){p.add(topic,q,d.location());p.score=300;}
   return p;
  }
  if(Evidence.production(q)){
   try{
    readUnit(p,d,game,topic,Collections.emptyMap());
    // Some overview pages now link the edition-specific stat sheet separately.
    if(p.facts.guide==null&&!linked){
     String page=d.title().split(" [-|–] ")[0];
     String edition=norm(game).replaceFirst("리마스터$","");
     for(Element a:d.select("a[title][href]")){
      String name=a.attr("title"),url=a.absUrl("href");
      boolean qualified=name.startsWith(page+"(")&&name.endsWith(")")&&norm(name).equals(norm(page)+edition);
      if((!qualified&&!unitSubpage(d,page,edition,topic,name))||
         !Web.safe(url)||!Web.host(url).equals(p.label))continue;
      try{
       Document sheet=Web.doc(url);
       if(Web.host(sheet.location()).equals(p.label)&&norm(sheet.title().split(" [-|–] ")[0]).equals(norm(name))){
        Page match=article(sheet,game,topic,q,true);
        if(match.facts.guide!=null)return match;
       }
      }catch(Exception ignored){if(Thread.currentThread().isInterrupted())return p;}
      break;
     }
    }
    if(p.facts.guide==null&&norm(d.title().split(" [-|–] ")[0]).equals(key)){
     // Disambiguation pages can link to separate unit sheets for each edition.
     Set<String> paths=new LinkedHashSet<>();
     for(Element a:d.select("a[title][href]")){
      String url=a.absUrl("href"),name=norm(a.attr("title"));
      if(name.length()>key.length()+14||!name.endsWith(key)||name.equals(key)||url.contains("#"))continue;
      if(Web.safe(url)&&Web.host(url).equals(p.label))paths.add(url);
      if(paths.size()==3)break;
     }
     Map<String,String> labels=new HashMap<>();
     List<Document> sheets=new ArrayList<>();
     for(String path:paths)try{
      Document sheet=Web.doc(path);
      if(!Web.host(sheet.location()).equals(p.label)||!norm(sheet.title().split(" [-|–] ")[0]).endsWith(key))continue;
      Map<String,String> names=Evidence.resourceLabels(sheet);
      if(names==null)return p;
      for(String term:names.keySet())if(labels.containsKey(term)&&!labels.get(term).equals(names.get(term)))return p;
      labels.putAll(names);sheets.add(sheet);
     }catch(Exception ignored){if(Thread.currentThread().isInterrupted())return p;}
     for(Document sheet:sheets){
      Page match=new Page(sheet.location());
      readUnit(match,sheet,game,topic,labels);
      if(match.facts.guide!=null){p=match;d=sheet;break;}
     }
    }
   }catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,d.location());p.score=300;Followup.findArtwork(p,d,game);}
   return p;
  }
  if(Evidence.pity(q)){
   try{if(Evidence.guarantee(q))p.facts.guaranteeGuide(d,game,topic);else p.facts.pityGuide(d,game,q);}catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,d.location());p.score=300;}
   return p;
  }
  if(Evidence.processQuery(q)){
   try{p.facts.processGuide(d,game,topic,q);}catch(JSONException ignored){}
   if(p.facts.guide!=null){p.add(topic,q,d.location());p.score=300;}
   return p;
  }
  if(Evidence.unlock(q)){
   try{p.facts.unlockInfo(d,game,topic,q);}catch(Exception ignored){}
   if(p.facts.guide!=null){p.add(topic,q,d.location());p.score=300;}
   return p;
  }
  if(Evidence.gates(q)){
   if(!Evidence.raidPage(d,game,topic))return p;
   try{p.facts.gates(d,q);}catch(Exception ignored){}
   if(p.facts.guide!=null){p.add(topic,q,d.location());p.score=300;}
   return p;
  }
  if(Evidence.needsStats(q)){
   try{
    if(p.facts.itemRequirements(d,game,topic)){
     p.add(topic,q,p.url);p.score=300;Followup.findArtwork(p,d,game);return p;
    }
   }catch(JSONException ignored){}
  }
  if(Evidence.duration(q)){
   try{
    p.facts.skillDuration(d,game,topic);
    if(p.facts.guide!=null){p.add(topic,p.facts.guide.getString("effectTime"),d.location());p.score=300;}
   }catch(JSONException ignored){}
   return p;
  }
  if(Evidence.cooldown(q)){
   if(!Evidence.skillPage(d,game,topic))return p;
   try{p.facts.skill(d,game,topic);}catch(Exception ignored){}
   if(p.facts.guide!=null){p.add(topic,p.facts.guide.optString("seconds"),d.location());p.score=300;Followup.findArtwork(p,d,game);}
   return p;
  }
  if(key.length()<2||(!linked&&!belongs(d,game))||!d.select(".noarticletext,.mw-search-results").isEmpty())return p;
  String title=d.select("h1").text();if(title.isEmpty())title=d.title();
  boolean exact=norm(title).equals(key)||norm(d.title().split(" [-|–] ")[0]).equals(key);
  boolean focused=exact||norm(title).contains(key)||norm(d.title()).contains(key);
  if(!exact&&!norm(d.title()+" "+title+" "+d.body().text()).contains(key))return p;
  for(Element tabs:d.select(".tabber")){
   Element keep=null;
   for(Element panel:tabs.select(".tabber__panel")){
    if(norm(panel.id().replaceFirst("-[0-9]+$","")).equals(norm(game))){keep=panel;break;}
   }
   if(keep!=null)for(Element panel:tabs.select(".tabber__panel"))if(panel!=keep&&panel.parent()==keep.parent())panel.remove();
  }
  if(place(q)||Evidence.loot(q))try{p.facts.inspect(d,game,topic,q);}catch(Exception ignored){}
  if(focused&&Evidence.affinity(q))p.weaponIndex=Followup.weaponIndex(d);
  d.select("script,style,noscript,nav,footer,form,.navbox,.reference,.references,.mw-editsection,.mw-references-wrap,.hoverbox__display,.toc,.ad,sup.reference").remove();
  Visuals.extract(p,d,topic,q,exact);
  Element root=d.selectFirst(".mw-parser-output,article,main,.guideTop,.guide_content,[itemprop=articleBody]");
  if(root==null)root=d.body();
  if(focused&&q.endsWith(" 제작 재료")&&p.facts.craftingGrid(root,topic)){
   p.add(topic,q,p.url);p.score=300;return p;
  }
  if(focused){
   p.facts.fields(root,q);
   try{if(Evidence.needsStats(q))p.facts.requirements(d,topic);else p.facts.guide(d,q,topic);}catch(Exception ignored){}
  }
  if(gear(q)&&focused){
   for(Element t:root.select("table")){
    Element first=t.selectFirst("tr");if(first==null)continue;
    List<String> head=first.children().eachText();
    if(head.size()<2||head.size()>5||!norm(head.get(0)).matches(".*(부위|슬롯|slot|position|장비종류|部位).*"))continue;
    JSONArray grid=new JSONArray();grid.put(new JSONArray(head));
    for(Element row:t.select("tr")){
     if(row==first||grid.length()>=8)continue;
     List<String> cells=row.children().eachText();
     if(cells.size()==head.size()&&row.text().length()<115)grid.put(new JSONArray(cells));
    }
    if(grid.length()>p.table.length()&&grid.length()>2)p.table=grid;
   }
  }
  String heading=title;
  List<String[]> candidates=new ArrayList<>();
  for(Element e:root.select("p,h2,h3,tr,.druid-row,.subSectionDesc,.pi-data,article li")){
   String tag=e.tagName();
   if(tag.matches("h[23]")){heading=e.text();continue;}
   String name=heading,value=e.text();
   if(tag.equals("tr")){
    if(e.childrenSize()<2||e.select("td").isEmpty()||!e.select("table").isEmpty())continue;
    List<String> cells=new ArrayList<>();
    for(Element col:e.children()){
     String text=col.text();
     if(text.isEmpty())text=col.select("img[alt]").eachAttr("alt").stream().findFirst().orElse("").replaceFirst("(?i)( icon)?\\.(webp|jpg|png)$","");
     if(!text.isEmpty())cells.add(text);
    }
    if(cells.size()<2)continue;
    name=cells.remove(0);value=String.join(" · ",cells);
   }else if(e.hasClass("druid-row")||e.hasClass("pi-data")){
    Element field=e.selectFirst(".druid-label,.pi-data-label"),data=e.selectFirst(".druid-data,.pi-data-value");
    if(field==null||data==null)continue;
    name=field.text();value=data.text();
    if(value.isEmpty())value=String.join(" / ",data.select("img[alt]").eachAttr("alt")).replaceAll("(?i)( icon)?\\.(png|webp|jpg)","");
   }else if(value.length()<22)continue;
   if(value.length()<1||value.length()>2000||name.length()>150)continue;
   boolean direct=norm(name+" "+value).contains(key);
   if(!direct&&!(focused&&(exact||relevance(heading+" "+name+" "+value,q)>=5)))continue;
   int rank=4*relevance(name+" "+value,q)+(relevance(heading,q)>=5?12:0)+(direct?5:0)+(tag.equals("tr")?1:0);
   if(value.matches(".*(알아보겠|살펴보겠|소개하겠|이번 글|참고하시|바로가기|in this guide|read more).*"))continue;
   if(gear(q)&&value.matches(".*(추천합니다|추천하며|착용|장착|세트|equip|recommended).*"))rank+=12;
   candidates.add(new String[]{name,value,String.valueOf(rank)});
   if(candidates.size()>=160)break;
  }
  candidates.sort((a,b)->Integer.parseInt(b[2])-Integer.parseInt(a[2]));
  for(String[] r:candidates)p.add(r[0],r[1],d.location());
  if(p.rows.isEmpty()&&p.facts.translations.size()>1)p.add(title,"드롭 목록 · "+p.facts.translations.size()+"개",d.location());
  if(p.rows.isEmpty()&&p.facts.rates.length()>0)p.add(title,"확률표",d.location());
  boolean structured=p.facts.guide!=null||p.facts.conditions.length()+p.facts.ingredients.length()>0;
  if(structured&&p.rows.isEmpty())p.add(title,"세부 정보",d.location());
  p.score=(structured?220:0)+(!p.facts.x.isEmpty()?135:0)+(p.facts.translations.size()>1||p.facts.rates.length()>0?175:0)+(p.table.length()>0?95:0)+(p.table.optJSONArray(0)!=null&&p.table.optJSONArray(0).toString().matches(".*(추천|종결|recommended|best).*")?55:0)+(exact?100:65)+(!candidates.isEmpty()&&Integer.parseInt(candidates.get(0)[2])>=12?40:0);p.note="원문 발췌 · 패치와 서버에 따라 달라질 수 있어요.";
  return p;
 }
 static Page wiki(String game,String topic,String q,String family)throws Exception{
  String slug=norm(game);
  if(!slug.matches("[a-z0-9]{2,50}")||topic.length()<2)return null;
  String host=slug+"."+family;
  Document d=Web.doc("https://"+host+"/wiki/Special:Search?"+(family.equals("wiki.gg")?"search":"query")+"="+Web.enc(topic.toLowerCase(Locale.ROOT)));
  if(!host.equals(Web.host(d.location()))&&!belongs(d,game))return null;
  for(Element a:d.select(".mw-search-result-heading a,.unified-search__result__title")){
   String link=a.absUrl("href");
   if(Web.host(link).equals(Web.host(d.location()))&&norm(a.text()).contains(norm(topic))){
    d=Web.doc(link);break;
   }
  }
  return article(d,game,topic,q,false);
 }
 static String destination(Element a)throws Exception{
  String url=a.absUrl("href");
  return url.contains("uddg=")?URLDecoder.decode(url.split("uddg=")[1].split("&")[0],"UTF-8"):url;
 }
 static boolean wikiMatch(String game,String host){
  try{
   Document d=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(game+" wiki"));
   Set<String> matches=new HashSet<>();
   for(Element a:d.select(".result:not(.result--ad) a.result__a")){
    String u=destination(a);
    if(host.equals(Web.host(u)))matches.add(u);
   }
   return matches.size()>=2;
  }catch(Exception ignored){return false;}
 }
 static Document koreanResults(String terms)throws Exception{
  return Web.doc("https://search.naver.com/search.naver?query="+Web.enc(terms));
 }
 static boolean wikiHost(Document results,String host){
  for(Element a:results.select("a[href^=https]")){
   String url=a.absUrl("href");
   if(!Web.host(url).equals(host))continue;
   if(url.endsWith("/")||norm(a.text()).endsWith("wiki")||a.text().endsWith("위키"))return true;
  }
  return false;
 }
 static Page framePage(Document page,String game,String topic,String q,Set<String> roster)throws JSONException{
  Page frame=new Page(page.location());
  frame.facts.frameGuide(page,game,topic,q,roster);
  frame.facts.punishWindow(q);
  frame.facts.stateGuards(page,topic);
  if(frame.facts.guide!=null){frame.add(topic,q,page.location());frame.score=300;}
  return frame;
 }
 static Page translatedFrame(String game,String q,String topic)throws Exception{
  String fighter=Evidence.owner(topic),move=Evidence.ability(topic);
  if(!move.matches("[약중강] +[가-힣]{2,12}"))return null;
  String base=move.substring(1).trim();
  for(Element hit:weaponLinks(game+" "+q)){
   String url=destination(hit);
   if(!hit.text().startsWith(base+" - ")||!Web.safe(url)||!Web.host(url).contains("wiki"))continue;
   Document def=Web.doc(url);
   if(!Web.host(url).equals(Web.host(def.location())))return null;
   String script=Evidence.moveScript(def,base);
   if(script.isEmpty())return null;
   Set<String> names=Collections.singleton(fighter);
   for(Element entry:weaponLinks(game+" "+fighter+" 프레임")){
    String link=destination(entry);
    if(!Web.safe(link)||!entry.text().contains(fighter+" 가이드")||!norm(entry.text()).contains(norm(game)))continue;
    Document bio=Web.doc(link);
    if(!Web.host(link).equals(Web.host(bio.location()))||!belongs(bio,game)||!bio.select("h1").text().equals(fighter))continue;
    for(Element a:bio.select("a[href]")){
     if(!norm(a.text()).matches("프레임데이터|프레임표"))continue;
     String path=a.absUrl("href");
     if(!Web.safe(path)||!Web.host(link).equals(Web.host(path)))continue;
     Document page=Web.doc(path);
     if(!Web.host(path).equals(Web.host(page.location())))return null;
     String label=Evidence.strengthLabel(page,move.substring(0,1),script);
     if(label.isEmpty())return null;
     Page p=framePage(page,game,fighter+" "+label,q,names);
     if(p.facts.guide==null)return null;
     p.facts.guide.put("expandedMove",label).put("definitionHost",Web.host(url));
     p.add(topic,"기술명 대조",def.location());
     return p;
    }
   }
   break;
  }
  return null;
 }
 static Page localFrameGuide(String game,String q,String topic)throws Exception{
  String name=Evidence.owner(topic);
  Document hits=koreanResults(game+" "+name+" 프레임표");
  Map<String,String> tables=new LinkedHashMap<>();
  String prefix=norm(game)+"프레임표";
  for(Element a:hits.select("a[href^=https]")){
   String[] parts=a.text().split(" - ",2);
   if(parts.length!=2||!norm(parts[0]).equals(prefix)||!parts[1].matches("[a-zA-Z]{2,18}"))continue;
   String url=a.absUrl("href");
   if(Web.safe(url))tables.put(norm(parts[1]),url);
  }
  if(tables.isEmpty()||Thread.currentThread().isInterrupted())return null;
  Document profiles=koreanResults(game+" "+name);
  for(Element a:profiles.select("a[href^=https]")){
   String url=a.absUrl("href"),label=a.text().split(" [-|–] ",2)[0];
   if(!Web.safe(url)||!Web.host(url).contains("wiki")||!Evidence.profileLabel(label,name))continue;
   if(Thread.currentThread().isInterrupted())return null;
   Document bio=Web.doc(url);
   if(!Web.host(url).equals(Web.host(bio.location()))||!bio.title().split(" [-|–] ",2)[0].equals(label))return null;
   String alias=Evidence.profileName(bio,game,topic),link=tables.get(norm(alias));
   if(link==null||Thread.currentThread().isInterrupted())return null;
   Document page=Web.doc(link);
   if(!Web.host(link).equals(Web.host(page.location()))||!norm(page.title()).equals(prefix+norm(alias)))return null;
   Page result=framePage(page,game,topic,q,Collections.singleton(alias));
   if(result.facts.guide!=null)return result;
   String move=Evidence.ability(topic);
   String expanded=Evidence.definedMove(bio,page,move);
   if(expanded.isEmpty()&&move.matches("[가-힣]{4,9}")&&!Thread.currentThread().isInterrupted()){
    for(Element anchor:bio.select("a[href]")){
     if(!anchor.text().equals(move.substring(1)))continue;
     String definition=anchor.absUrl("href");
     if(!Web.safe(definition)||!Web.host(url).equals(Web.host(definition)))continue;
     Document article=Web.doc(definition);
     if(!Web.host(url).equals(Web.host(article.location())))return null;
     expanded=Evidence.variantMove(article,page,move);
     url=article.location();
     break;
    }
   }
   if(expanded.isEmpty())return null;
   result=framePage(page,game,name+" "+expanded,q,Collections.singleton(alias));
   if(result.facts.guide!=null){
    result.facts.guide.put("expandedMove",expanded).put("definitionHost",Web.host(url));
    result.add(topic,"기술명 대조",url);
   }
   return result;
  }
  return null;
 }
 static Page localDrawGuide(String game,String q,String topic)throws Exception{
  for(String term:new String[]{topic,"천장 계산기"}){
   if(Thread.currentThread().isInterrupted())return null;
   Document results=koreanResults(game+" "+term);
   for(Element link:results.select("a[href^=https]")){
    String url=link.absUrl("href"),label=link.text();
    if(!Web.safe(url)||Evidence.sequel(label,game))continue;
    if(term.equals(topic)){
     if(!norm(label).equals(norm(game+topic)))continue;
    }else{
     String prefix=norm(label.split("천장 계산기",2)[0]);
     if(!label.contains("천장 계산기")||prefix.length()<2||!norm(game).endsWith(prefix))continue;
    }
    if(Thread.currentThread().isInterrupted())return null;
    try{
     Document doc=Web.doc(url);
     if(!Web.host(url).equals(Web.host(doc.location())))break;
     Page page=article(doc,game,topic,q,false);
     if(page.facts.guide!=null)return page;
    }catch(java.io.IOException ignored){}
    break;
   }
  }
  return null;
 }
 static boolean sameArticleHost(String source,String target){
  if(!Web.safe(source)||!Web.safe(target))return false;
  if(Web.host(source).equals(Web.host(target)))return true;
  // Mobile redirects may change only the presentation subdomain.
  return source.startsWith("https://www.")&&target.equals("https://m."+source.substring("https://www.".length()));
 }
 static Page vulnerabilityGuide(String game,String q,String topic)throws Exception{
  Document hits=koreanResults(game+" "+topic+" 약점");
  Set<String> seen=new HashSet<>();
  List<String> links=new ArrayList<>();
  Pattern named=Pattern.compile(".*공략.*[“\"] *"+Pattern.quote(topic)+" *[”\"].*");
  for(Element a:hits.select("a[href^=https]")){
   String text=a.text(),url=a.absUrl("href");
   if(!text.contains(topic)||!Web.safe(url))continue;
   if(named.matcher(text).matches())links.add(0,url);
   else if(text.matches(".*(약점|취약).*"))links.add(url);
  }
  for(String url:links){
   if(!seen.add(url))continue;
   if(seen.size()>3)break;
   try{
    Document d=Web.doc(url);
    if(!sameArticleHost(url,d.location()))continue;
    JSONObject data=Evidence.vulnerability(d,game,topic);
    if(data==null)continue;
    Page page=new Page(d.location());
    page.score=240;page.facts.guide=data;
    page.add(topic,data.getString("weakness"),page.url);
    if(!data.optBoolean("roster")){
     String image=d.select("meta[property=og:image]").attr("content");
     if(Web.safe(image))page.photo(new Visuals.Picture(image,topic,page.url,"공략 대표 이미지",80));
    }
    return page;
   }catch(java.io.IOException ignored){}
  }
  return null;
 }
 // A result heading only selects candidates. Require the character and game on the page.
 static Set<String> growthLinks(Document hits,String game,String topic){
  Set<String> links=new LinkedHashSet<>();
  for(Element link:hits.select("a[href^=https]")){
   String title=norm(link.text());
   if(title.length()>70||!title.contains(norm(topic))||!title.contains(norm(game))||
      !title.matches(".*(육성|돌파|승급)(재료|소재).*")||Evidence.sequel(link.text(),game))continue;
   String url=link.absUrl("href").split("#",2)[0];
   if(Web.safe(url))links.add(url);
   if(links.size()==2)break;
  }
  return links;
 }
 static Page koreanGrowth(String game,String q,String topic)throws Exception{
  Document hits=koreanResults(game+" "+topic+" 육성 재료");
  for(String url:growthLinks(hits,game,topic)){
   if(Thread.currentThread().isInterrupted())break;
   try{
    Page page=article(Web.doc(url),game,topic,q,false);
    if(page.facts.guide!=null&&page.facts.guide.has("stageCount"))return page;
   }catch(java.io.IOException ignored){}
  }
  return null;
 }
 static Page koreanGuide(String game,String q,String topic)throws Exception{
  boolean weapons=q.equals(topic+" 무기 추천");
  Document results=koreanResults(game+" "+(weapons?q:topic));
  if(Evidence.production(q)){
   String base=norm(game).replaceFirst("리마스터$",""),key=norm(topic);
   Set<String> visited=new HashSet<>();
   for(int pass=0;pass<2&&!Thread.currentThread().isInterrupted();pass++){
    if(pass==1)results=koreanResults(game+" "+topic+" 나무위키");
    Map<String,Integer> candidates=new LinkedHashMap<>();
    for(Element link:results.select("a[href^=https]")){
     String url=link.absUrl("href").split("#",2)[0],name=norm(link.text());
     if(!Web.safe(url)||!Web.host(url).contains("wiki")||visited.contains(url))continue;
     // The excerpt may identify an alias absent from the title.
     if(name.length()>55){
      if(name.startsWith(base)&&name.contains(key))candidates.putIfAbsent(url,1);
      continue;
     }
     if(!name.startsWith(key)&&!name.contains(base))continue;
     int rank=name.startsWith(key)?(name.contains(base)?0:1):2;
     candidates.put(url,Math.min(rank,candidates.getOrDefault(url,rank)));
    }
    List<String> ordered=new ArrayList<>(candidates.keySet());
    ordered.sort(Comparator.comparingInt(candidates::get));
    int tries=0;
    for(String url:ordered){
     if(tries++>=2||visited.size()>=3||Thread.currentThread().isInterrupted())break;
     visited.add(url);
     try{
      Document unit=Web.doc(url);
      if(!Web.host(url).equals(Web.host(unit.location())))continue;
      Page result=article(unit,game,topic,q,false);
      if(result.facts.guide!=null)return result;
     }catch(java.io.IOException ignored){}
    }
   }
   return null;
  }
  Map<String,Integer> links=new LinkedHashMap<>();
  for(Element a:results.select("a[href^=https]")){
   String url=a.absUrl("href"),title=norm(a.text()),host=Web.host(url);
   if(!Web.safe(url)||host.equals(Web.host(results.location()))||a.text().length()>110||
      !title.contains(norm(topic))||Evidence.sequel(a.text(),game))continue;
   if(weapons&&!host.contains("wiki"))continue;
   boolean wiki=host.contains("wiki")&&(weapons||title.startsWith(norm(topic)));
   if(q.endsWith(" 제작법 재료")&&!wiki)continue;
   if(!wiki&&!title.contains(norm(game)))continue;
   int priority=wiki?0:title.startsWith(norm(game+topic))&&title.matches(".*(날씨|시간|위치|조건|장소).*")?1:
    title.startsWith(norm(game+topic))?2:3;
   links.merge(url,priority,Math::min);
  }
  Set<String> hosts=new HashSet<>();
  CompletionService<Page> ready=new ExecutorCompletionService<>(readers);
  List<Future<Page>> pending=new ArrayList<>();
  List<String> urls=new ArrayList<>(links.keySet());
  urls.sort(Comparator.comparingInt(links::get));
  for(String url:urls){
   String host=Web.host(url);
   if(!hosts.add(host))continue;
   pending.add(ready.submit(()->{
    Document d=Web.doc(url);
    if(!host.equals(Web.host(d.location()))||Evidence.sequel(d.title(),game))return null;
    if(weapons){
     Page p=new Page(d.location());
     p.facts.guide=Evidence.weaponOptions(d,game,topic);
     if(p.facts.guide==null)return null;
     p.add(topic,d.title(),p.url);p.score=300;return p;
    }
    boolean linked=false;
    if(!belongs(d,game)&&!Evidence.bossQuery(q)&&!Evidence.unitQuery(q)){
     if(links.get(url)!=0||!norm(d.title().split(" [-|–] ")[0]).equals(norm(topic)))return null;
     linked=wikiHost(koreanResults(game+" 위키"),host);
     if(!linked)return null;
    }
    if(q.endsWith(" 제작법 재료")){
     if(!norm(d.select("h1").text()).equals(norm(topic)))return null;
     Page recipe=new Page(d.location());
     if(!recipe.facts.craftingGrid(d,topic)&&!recipe.facts.recipeEquation(d,topic)&&!recipe.facts.craftingBox(d,topic))return null;
     recipe.add(topic,d.title(),recipe.url);recipe.score=300;return recipe;
    }
    return article(d,game,topic,q,linked);
   }));
   if(pending.size()==3)break;
  }
  try{
   for(int i=0;i<pending.size();i++)try{
    Page page=ready.take().get();
    if(page!=null&&page.facts.guide!=null)return page;
   }catch(ExecutionException ignored){}
  }finally{for(Future<Page> f:pending)f.cancel(true);}
  return null;
 }
 static Page seasonalRecord(String game,String q,String topic)throws Exception{
  try{
   Document hits=koreanResults(game+" "+topic+" 아이템 검색");
   for(Element link:hits.select("a[href^=https]")){
    String url=link.absUrl("href");
    if(!Web.safe(url)||!norm(link.text().split(" [-|–] ")[0]).equals(norm(topic))
      ||!norm(link.text()).contains(norm(game)))continue;
    Document record=Web.doc(url);
    if(!Web.host(record.location()).equals(Web.host(url)))break;
    Page match=article(record,game,topic,q,false);
    if(match.facts.guide!=null)return match;
    break;
   }
  }catch(java.io.IOException ignored){}
  return null;
 }
 static Page web(String game,String q,String topic)throws Exception{
  String terms=Evidence.searchTerms(q);
  String alt=Evidence.metric(q)?(terms.equals(q)?topic+" 확률":q):q.replaceFirst(" (추천|최적|종결|선마|마스터) "," ");
  if(Evidence.equipment(q)){
   String cat=Evidence.category(q);
   boolean slots=q.endsWith(" 칸 비용");
   terms=slots?topic+" "+cat+" 비용":cat+" "+topic;
   alt=slots?topic:topic+" "+cat+" 획득";
  }
  if(Evidence.milestone.matcher(q).find()){terms=topic+" 랭크업 임무 표";alt=topic+" 랭크업 재료 표";}
  if(q.endsWith(" 필요 체력")){terms=topic+" 하트";alt=topic+" 획득 조건";}
  if(Evidence.combo(q))alt=q.endsWith(" 돌파 조합")?"스킬 돌파 조합표":"무기 목록";
  if(Evidence.unlockRule(q))alt=topic.matches("[가-힣]{2,12}의 [가-힣 ]{2,20}")?topic.substring(0,topic.indexOf("의 "))+" 해금 조건":topic.contains(" ")?topic.substring(0,topic.lastIndexOf(' '))+" 해금":topic+" 잠금 해제";
  if(Evidence.production(q))alt=topic+" 광물 가스 보급품";
  if(Evidence.budget(q)){
   terms="천장 "+topic;alt=topic+" 픽업 천장";
   Page calculator=drawCalculator(game,q,topic);
   if(calculator!=null)return calculator;
  }
  if(Evidence.pity(q))alt=topic+" 천장 계산기";
  if(Evidence.guarantee(q)){terms="천장";alt=topic+" 천장";}
  if(Evidence.processQuery(q))alt=topic+(q.endsWith("룬 순서")?" 룬워드 재료":" 진화 비용");
  if(Evidence.gates(q))alt=q.replace("관문별 골드","골드 보상");
  if(Evidence.placement(q)||Evidence.food(q)){terms=topic;alt=topic+(Evidence.food(q)?" 레시피":" 건설 조건");}
  if(Evidence.special(q)){
   terms=topic+(game.matches("[A-Za-z0-9 ':.-]+")?" 나무위키":"");
   alt=terms;
  }
  if(Evidence.spawn(q)){terms=topic;alt=topic+" 위키";}
  if(Evidence.unitQuery(q)){terms=topic;alt=topic+(q.endsWith("비용")?" 비용":" 희귀도");}
  if(Evidence.bossQuery(q)){terms=topic;alt=topic+(q.endsWith("체력")?" 체력":" 보상");}
  if(Evidence.abilityQuery(q)){terms=topic;alt=topic+(q.endsWith("포인트")?" 궁극기 비용":" 재사용 대기시간");}
  if(Evidence.profile(q)){terms=topic;alt=topic+" 캐릭터 가이드";}
  if(Evidence.frames(q)){terms=topic+" 프레임";alt=Evidence.owner(topic)+" 프레임표";}
  if(Evidence.entry(q)){terms=q;alt=topic;}
  if(Evidence.draw(q)){terms=topic+" 확률";alt=topic+" "+Evidence.rankOf(q)+" 확률";}
  if(Evidence.ammo(q)){terms=topic;alt=topic+" 탄약";}
  if(Evidence.harvest(q)){terms=topic;alt=topic+" 수확 시기";}
  if(Evidence.upgrade(q)){terms=topic;alt=topic+" 강화";}
  if(Evidence.skillCost(q)){
   // Multiword card names can also look like an actor and skill. Keep the
   // complete subject and the requested resource on the first lookup.
   boolean split=!q.endsWith(" 비용 피해")&&!Evidence.actor(topic).isEmpty();
   terms=split&&q.startsWith(topic+" ")?q.substring(0,q.lastIndexOf(' ')):topic;
   alt=split?Evidence.actor(topic)+" 스킬":topic+" 카드";
  }
  if(Evidence.habitat(q)){terms=topic;alt=topic+" 시간 장소";}
  if(q.endsWith("F 반격 가드 프레임")&&!Evidence.normalAttack(Evidence.ability(topic)).equals(norm(Evidence.ability(topic)))){
   alt=Evidence.owner(topic)+" 프레임 데이터";
  }
  if(Evidence.sale(q)){terms=topic;alt="물고기 판매 가격";}
  if(Evidence.phaseHP(q)){terms=topic+" 체력";alt=q;}
  if(Evidence.clearGold(q)){terms=topic+" 골드";alt=topic+" 보상 삭제";}
  if(Evidence.attachment(q)){terms=topic+" 탄창";alt=topic;}
  if(Evidence.shop(q)){terms=topic;alt=topic+" 아이템";}
  if(Evidence.months(q)){
   terms=topic+" 아이템 검색";alt=topic+" 북반구";
   Page match=seasonalRecord(game,q,topic);
   if(match!=null)return match;
  }
  // Bare equipment names surface category indexes that omit stat terminology.
  if(Evidence.needsStats(q))alt=topic;
  if(Evidence.cooldown(q))alt=topic+" 재사용 대기시간";
  if(Evidence.affinity(q)){terms=topic+" 약점";alt=topic+" 약점 속성";}
  if(Evidence.materialType.matcher(q).find())alt=q.replaceFirst("재료$","소재");
  if(Evidence.fullGrowth(q)){
   terms=topic+" 육성 재료";
   alt=q.replace(" 전체 "," ");
  }
  Page first=null;
  boolean localProduction=Evidence.production(q)&&topic.matches(".*[가-힣].*");
  if(localProduction)try{
   Page local=koreanGuide(game,q,topic);
   if(local!=null)return local;
  }catch(java.io.IOException ignored){}
  try{first=webResults(game,q,topic,terms);}
  catch(java.io.IOException failure){
   if(!localProduction&&Evidence.structuredRequest(q)&&topic.matches(".*[가-힣].*")){
    try{Page local=koreanGuide(game,q,topic);if(local!=null)return local;}catch(java.io.IOException ignored){}
   }
   if(alt.equals(terms))throw failure;
  }
  if(Evidence.gates(q)&&(first==null||first.facts.guide==null)&&!Thread.currentThread().isInterrupted()){
   String prefix=game+" "+topic+" ";
   for(Element a:weaponLinks(game+" "+q.replace("관문별 골드","골드 보상 귀속"))){
    String url=destination(a);
    if(!a.text().startsWith(prefix)||!a.text().contains("클리어")||!a.text().contains("더보기")||!Web.safe(url))continue;
    try{
     Document doc=Web.doc(url);
     if(!Web.host(url).equals(Web.host(doc.location())))break;
     Page page=new Page(doc.location());
     page.facts.splitRewards(doc,game,topic,q);
     if(page.facts.guide!=null){page.add(topic,q,page.url);page.score=300;return page;}
    }catch(java.io.IOException|JSONException ignored){}
    break;
   }
  }
  if(!alt.equals(terms)&&(first==null||first.rows.isEmpty()||first.score<=25||(Evidence.metric(q)||Evidence.structuredRequest(q))&&first.facts.guide==null)&&!Thread.currentThread().isInterrupted()){
   try{
    if(first!=null&&!first.facts.magazineModel.isEmpty()){
     String model=first.facts.magazineModel;
     Page match=webResults(game,q,model,topic+" "+model+" 장탄수");
     if(match==null||match.facts.guide==null)return null;
     match.facts.guide.put("catalogName",model).put("verifiedBy",first.label).put("secondURL",first.url);
     match.add(topic,"모델명 대조 "+model,first.url);
     return match;
    }
    // A time-only question may still need a hemisphere-specific catalog.
    if(Evidence.habitat(q)&&!Evidence.months(q)){
     Page record=seasonalRecord(game,topic+" 월별 출현 시간 장소",topic);
     if(record!=null&&Evidence.hasHours(record.facts.guide))return record;
    }
    Page retry=webResults(game,q,topic,alt);
    if(Evidence.clearGold(q)&&(retry==null||retry.facts.guide==null)&&!Thread.currentThread().isInterrupted())
     return webResults(game,q.replace("클리어 골드","관문별 골드"),topic,topic+" 골드 보상");
    if(Evidence.combo(q)&&(retry==null||retry.facts.guide==null)&&!Thread.currentThread().isInterrupted())
     return webResults(game,q,topic,topic+" 진화 조건");
    if(retry!=null&&(retry.facts.guide!=null||!Evidence.frames(q))&&
       (first==null||retry.facts.guide!=null||retry.score>first.score||first.rows.isEmpty()))return retry;
   }catch(java.io.IOException ignored){}
  }
  if(Evidence.frames(q)&&(first==null||first.facts.guide==null)&&!Thread.currentThread().isInterrupted()){
   String table=Evidence.owner(topic)+" 프레임표";
   if(!table.equals(alt)&&!table.equals(terms))return webResults(game,q,topic,table);
  }
  return first;
 }
 // A partial listing never becomes a guide without an independent price and stat match.
 static boolean confirmCapacity(Page source,Page check,String topic,String q)throws JSONException{
  if(source==null||check==null||source.label.equals(check.label))return false;
  JSONObject a=source.facts.magazineData,b=check.facts.magazineData;
  if(!a.getBoolean("primary")||b.getBoolean("primary")||!a.getString("season").equals(b.getString("season"))||
     !a.getJSONArray("capacity").toString().equals(b.getJSONArray("capacity").toString()))return false;
  List<String> tiers=Arrays.asList("기본","흰","파랑","보라");
  for(int i=0;i<tiers.size();i++){
   if(!q.endsWith(" "+tiers.get(i)+" 탄창 장탄수"))continue;
   source.facts.guide=a.put("tiers",new JSONArray(tiers)).put("selected",i).put("verifiedBy",check.label).put("secondURL",check.url);
   source.add(topic,q,source.url);
   source.add(topic,"시즌 및 장탄수 대조",check.url);
   source.score=300;
   return true;
  }
  return false;
 }
 static boolean confirmShop(Page source,Page check,String topic,String q)throws JSONException{
  if(source==null||check==null||source.label.equals(check.label))return false;
  JSONObject a=source.facts.listing,b=check.facts.listing;
  if(a==null||b==null||!a.getBoolean("source")||b.getBoolean("source")||
     a.optBoolean("power")!=b.optBoolean("power")||a.getBoolean("attack")!=b.getBoolean("attack")||!a.getString("price").equals(b.getString("price"))||
     !a.getString("stat").equals(b.getString("stat")))return false;
  if(a.getString("image").isEmpty())a.put("image",b.getString("image"));
  if(a.optBoolean("power")&&!b.optString("patch").isEmpty()&&!a.optString("patch").equals(b.optString("patch")))
   a.put("patch",a.optString("patch").isEmpty()?b.optString("patch"):a.optString("patch")+" / "+b.optString("patch"));
  source.facts.guide=a.put("verifiedBy",check.label).put("secondURL",check.url);
  source.add(topic,q,source.url);
  source.add(topic,"가격 및 능력치 대조",check.url);
  source.score=300;
  return true;
 }
 static boolean namedCatch(String title,String topic){
  return Pattern.compile("(?<![가-힣])"+Pattern.quote(topic)+"(?![가-힣])").matcher(title).find();
 }
 // A shorter entry is a suggestion only. Require a matching wiki and a
 // different publisher that lists the same standalone name for this game.
 static Page shorterCatch(Document results,String game,String q,String topic){
  if(!topic.matches("[가-힣]{3,10}")||Evidence.months(q))return null;
  String label=topic.substring(1),link="",host="";
  Set<String> sources=new HashSet<>();
  try{
   for(Element a:results.select(".result:not(.result--ad) a.result__a")){
    String title=a.text(),url=destination(a);
    if(!Web.safe(url)||Evidence.sequel(title,game))continue;
    if(namedCatch(title,topic))return null;
    if(!namedCatch(title,label))continue;
    String domain=Web.host(url);
    if(domain.contains("wiki")&&title.split(" [-|–] ")[0].equals(label)){
     link=url;host=domain;
    }else if(norm(title).contains(norm(game)))sources.add(domain);
   }
   sources.remove(host);
   if(link.isEmpty()||sources.isEmpty())return null;
   Document page=Web.doc(link);
   if(!host.equals(Web.host(page.location()))||!page.title().split(" [-|–] ")[0].equals(label)||
      Evidence.sequel(page.title(),game)||(!belongs(page,game)&&!wikiHost(koreanResults(game+" 위키"),host)))return null;
   Page result=article(page,game,label,label+" 출현 시간 장소",true);
   if(result.facts.guide==null||!result.facts.guide.has("habitat"))return null;
   result.facts.guide.put("suggestedCatch",label);
   return result;
  }catch(Exception ignored){return null;}
 }
 static Page webResults(String game,String q,String topic,String terms)throws Exception{
  // A catalog search can surface item pages hidden by general game guides.
  // shopInfo still requires the game on the primary page and a second source.
  String keywords=Evidence.shop(q)&&terms.equals(topic+" 아이템")?terms:game+" "+terms;
  Document d=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(keywords));
  Set<String> verified=new HashSet<>();boolean checked=false;
  Set<String> fighters=new LinkedHashSet<>();
  if(Evidence.frames(q)){
   fighters.add(Evidence.owner(topic));
   for(Element hit:d.select("a.result__a")){
    if(norm(hit.text()).contains(norm(game))&&!Evidence.sequel(hit.text(),game))
     Evidence.fighterNames(hit.text(),Evidence.owner(topic),fighters);
   }
  }
  Map<String,String> itemIndexes=new LinkedHashMap<>();
  List<String> supplemental=new ArrayList<>();
  List<String[]> checkMeta=new ArrayList<>();
  String bossIndex="";
  Page p=new Page(d.location());p.note="검색 결과 발췌 · 원문 확인 필요";p.score=25;
  for(Element item:d.select(".result:not(.result--ad)")){
   Element a=item.selectFirst("a.result__a");if(a==null)continue;
   String url=a.absUrl("href");
   if(url.contains("uddg="))url=URLDecoder.decode(url.split("uddg=")[1].split("&")[0],"UTF-8");
   String preview=item.select(".result__snippet").text(),line=norm(a.text()+" "+preview);
    if(Evidence.sale(q)){
     if(!Web.safe(url))continue;
     if(Evidence.catalogTitle(a.text(),game,topic)||Web.host(url).contains("wiki")&&(norm(a.text().split(" [-|–] ")[0]).equals(norm(topic))||a.text().contains("물고기")))
      checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
   if(!Web.safe(url))continue;
   if(Evidence.affinity(q)&&norm(a.text()).startsWith(norm(game+topic+" 약점"))){
    checkMeta.add(new String[]{a.text(),preview,url});
    continue;
   }
   if(Evidence.focusedArticle(q)){
    if(Evidence.phaseHP(q)||Evidence.clearGold(q)){
     if(line.contains(norm(topic))&&(Evidence.phaseHP(q)?norm(a.text()).startsWith(norm(topic+game)):
        Web.host(url).contains("wiki")&&preview.contains("골드")))
      checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
    if(Evidence.attachment(q)){
     if(Evidence.magazineHeading(a.text(),topic))
      checkMeta.add(new String[]{a.text(),preview,url.split("#",2)[0]});
     continue;
    }
    if(Evidence.shop(q)){
     if(a.text().startsWith(topic)&&!Evidence.sequel(a.text(),game)&&
        !a.text().matches("(?i).*(arena|아레나|전략적 팀|칼바람|모바일|구버전|테스트 서버).*"))
      checkMeta.add(new String[]{a.text(),preview,url.split("#",2)[0]});
     continue;
    }
    if(Evidence.months(q)){
     String label=a.text().split(" [-|–] ")[0];
     if((norm(label).equals(norm(topic))&&line.contains(norm(game)))||
        (Evidence.contractedLabel(label,topic)&&norm(a.text()).contains(norm(game))))
      checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
    if(Evidence.budget(q)){
     if(a.text().contains("천장")&&line.contains(norm(game))&&line.contains(norm(topic))&&!Evidence.sequel(a.text(),game))
      checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
    if(Evidence.spawn(q)){
     if(Web.host(url).contains("wiki")&&Evidence.exactTitle(a.text(),topic))checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
    if(Evidence.special(q)){
     String candidate=Evidence.castName(a.text(),game);
     if(!candidate.isEmpty()&&(Evidence.closeName(candidate,topic)||topic.matches("[A-Za-z '-]+")))
      checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
    if(Evidence.unitQuery(q)){
     String title=norm(a.text().split(" [-|–] ")[0]);
     if(title.equals(norm(topic))||title.equals(norm(topic+game)))checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
    if(Evidence.bossQuery(q)){
     String boss=a.text().split(" [-|–] ")[0];
     if(bossIndex.isEmpty()&&Web.host(url).contains("wiki")&&!preview.contains(topic))bossIndex=url;
     if(norm(boss).equals(norm(game))&&Web.host(url).contains("wiki"))bossIndex=url;
     else if(norm(boss).equals(norm(topic))||Web.host(url).contains("wiki")&&boss.endsWith(" "+topic)&&topic.length()>=3||
        Web.host(url).contains("wiki")&&line.contains(norm(game))&&preview.contains(topic)&&preview.matches(".*(불린|부른|별명|통칭|약칭).*"))
      checkMeta.add(new String[]{boss,preview,url});
     continue;
    }
    if(Evidence.abilityQuery(q)||Evidence.profile(q)||Evidence.placement(q)||Evidence.food(q)){
     String title=norm(a.text());
     if(title.contains(norm(game))&&title.contains(norm(topic))&&!Evidence.sequel(title,game))
      checkMeta.add(new String[]{a.text(),preview,url});
     else if(Evidence.food(q)&&title.startsWith(norm(topic))&&title.contains("레시피"))supplemental.add(url);
     continue;
    }
    if(Evidence.frames(q)){
     if(norm(a.text()).contains(norm(game))&&a.text().contains("가이드")&&
        !Evidence.fighterIn(a.text(),fighters).isEmpty()&&!Evidence.sequel(a.text(),game)){
      checkMeta.add(new String[]{a.text(),preview,url});continue;
     }
     if(norm(a.text()).equals(norm(game)+"프레임표"))continue;
     if(norm(a.text()).contains(norm(game))&&a.text().matches(".*(프레임|기술표).*")&&!Evidence.sequel(a.text(),game))
      checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
    if(Evidence.entry(q)){
     String title=norm(a.text());
     if(!title.contains(norm(game))||Evidence.sequel(title,game))continue;
     if(title.contains("공식가이드")&&line.contains(norm(topic)))supplemental.add(url);
     if(Evidence.entryTitle(a.text(),topic))checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
    if(Evidence.draw(q)){
     if(line.contains(norm(game))&&(line.contains(norm(topic))||line.contains("확률"))&&!Evidence.sequel(a.text(),game))
      checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
    String name=norm(a.text()),target=Evidence.skillCost(q)&&!q.endsWith(" 비용 피해")&&!Evidence.actor(topic).isEmpty()?Evidence.actor(topic):topic;
    if(Evidence.ammo(q)){
     String label=a.text().split(" [-–] ",2)[0].trim();
     if(label.matches("[A-Za-z][A-Za-z0-9 -]{3,26}")&&name.contains(norm(game))&&name.matches(".*(아이템|무기)(db|도감).*")&&!Evidence.sequel(name,game))
      itemIndexes.put(label,url);
     if(Evidence.itemName(a.text(),topic)&&!Evidence.sequel(name,Evidence.shortTitle(game))
       &&(Evidence.exactTitle(a.text(),topic)||name.contains(norm(Evidence.shortTitle(game)))))checkMeta.add(new String[]{a.text(),preview,url});
     continue;
    }
    if(name.contains(norm(game))&&name.contains(norm(target))&&!Evidence.sequel(name,game))
     checkMeta.add(new String[]{a.text(),preview,url});
    continue;
   }
   if(Evidence.equipment(q)){
    String name=norm(a.text());
    if(Evidence.sequel(name,game))continue;
    if(name.startsWith(norm(topic)))supplemental.add(url);
    if(line.contains(norm(game))&&name.contains(norm(Evidence.category(q))))checkMeta.add(new String[]{a.text(),preview,url});
    continue;
   }
   if(Evidence.discovery(q)){
    String stem=Evidence.unlockRule(q)&&topic.contains(" ")?topic.substring(0,topic.lastIndexOf(' ')):topic;
    if(norm(a.text()).contains(norm(game))&&(line.contains(norm(stem))||line.matches(".*(목록|도감|해금|진화).*")))checkMeta.add(new String[]{a.text(),preview,url});
    continue;
   }
   if(Evidence.needsStats(q)&&norm(a.text().split("/")[0]).equals(norm(game))&&a.text().matches(".+/(무기|장비|아이템)/.+")){
    checkMeta.add(new String[]{a.text(),preview,url});continue;
   }
   if(Evidence.production(q)){
    if(Web.host(url).contains("wiki")||norm(a.text()).contains(norm(topic)))checkMeta.add(new String[]{a.text(),preview,url});
    continue;
   }
   if(Evidence.pity(q)){
    if(!norm(a.text()).contains(norm(game))||!norm(a.text()).contains("천장"))continue;
   }else if(Evidence.cooldown(q)||Evidence.duration(q)){
    if(!line.contains(norm(game))||!norm(a.text()).startsWith(norm(Evidence.owner(topic)))||!line.contains(norm(Evidence.ability(topic))))continue;
   }else if(!line.contains(norm(topic)))continue;
   String domain=Web.host(url);
   if(!line.contains(norm(game))&&!norm(domain).contains(norm(game))&&!(sequence(q)&&norm(a.text()).startsWith(norm(topic))&&a.text().contains("스킬"))){
    // A missing title in a snippet is acceptable only after the document confirms the game.
    if(Evidence.gates(q)&&norm(a.text().split(" [-|] ")[0]).endsWith(norm(topic))){
     checkMeta.add(new String[]{a.text(),preview,url});continue;
    }
    if(Evidence.structuredRequest(q)&&norm(a.text()).startsWith(norm(topic))){
     checkMeta.add(new String[]{a.text(),preview,url});continue;
    }
    if(Evidence.transition.matcher(q).find()&&norm(a.text()).startsWith(norm(topic))&&a.text().matches(".*(확률|강화).*")){
     checkMeta.add(new String[]{a.text(),preview,url});continue;
    }
    if(checked||!domain.contains("wiki")||!norm(a.text()).startsWith(norm(topic)))continue;
    checked=true;
    if(!wikiMatch(game,domain))continue;
    verified.add(domain);
   }
   p.add(a.text(),preview,url);
  }
  List<Callable<Page>> reads=new ArrayList<>();
  Set<String> seen=new HashSet<>();
  List<String[]> candidates=new ArrayList<>(p.rows);
  if(Evidence.special(q)&&!topic.matches("[A-Za-z '-]+")){
   boolean exact=false;
   Set<String> names=new HashSet<>();
   for(String[] hit:checkMeta){
    String name=norm(Evidence.castName(hit[0],game));
    names.add(name);
    if(name.equals(norm(topic)))exact=true;
   }
   if(exact)checkMeta.removeIf(hit->!norm(Evidence.castName(hit[0],game)).equals(norm(topic)));
   else if(names.size()>1)return null;
  }
  if(Evidence.bossQuery(q)&&!bossIndex.isEmpty()&&checkMeta.size()==1&&!norm(checkMeta.get(0)[0]).equals(norm(topic))){
   String name=checkMeta.get(0)[0],index=bossIndex;
   reads.add(()->{
    Document hub=Web.doc(index);
    for(Element a:hub.select("a[title][href]")){
     String target=a.absUrl("href");
     if(name.equals(a.attr("title"))&&Web.safe(target)&&Web.host(target).equals(Web.host(index)))
      return article(Web.doc(target),game,topic,q,false);
    }
    return null;
   });
  }
  if(Evidence.months(q)){
   boolean exact=false;
   Set<String> names=new HashSet<>();
   for(String[] hit:checkMeta){
    String label=norm(hit[0].split(" [-|–] ")[0]);
    names.add(label);
    if(label.equals(norm(topic)))exact=true;
   }
   if(exact)checkMeta.removeIf(hit->!norm(hit[0].split(" [-|–] ")[0]).equals(norm(topic)));
   else if(names.size()>1)return null;
  }
  candidates.addAll(checkMeta);
  if(Evidence.shop(q)){
   candidates.removeIf(hit->hit[0].matches(".*(?:클래식|증강 추천|패치 [0-9.]+~[0-9.]+).*"));
   candidates.sort(Comparator.comparingInt(hit->hit[0].contains("가격")?0:1));
  }
  if(Evidence.structuredRequest(q))candidates.sort(Comparator.comparingInt(r->{
   if(Evidence.fullGrowth(q)&&norm(r[0]).contains(norm(topic))&&norm(r[0]).contains("육성재료")&&norm(r[0]).contains(norm(game)))return -4;
   if(Evidence.fullGrowth(q)&&norm(r[0]).contains(norm(topic)+"육성재료"))
    return norm(r[1]).contains("단계별")?-3:-2;
   String name=norm(r[0]);
   if(Evidence.affinity(q)&&name.startsWith(norm(game+topic+" 약점")))return -2;
   if(Evidence.abilityQuery(q))return name.startsWith(norm(topic+game))?0:1;
   if(Evidence.profile(q)&&name.startsWith(norm(topic))&&name.contains("빌드"))return 0;
   if(Evidence.profile(q))return name.matches(".*(육성|가이드|캐릭터정보).*")?0:1;
   if(Evidence.placement(q)||Evidence.food(q))return name.matches(".*(도감|레시피|배치).*")?0:1;
   if(Evidence.frames(q)){
    boolean exact=!Evidence.fighterIn(r[0],fighters).isEmpty();
    return (exact?0:2)+(name.contains("프레임")?0:1);
   }
   if(Evidence.entry(q))return name.matches(".*(최저레벨|최소레벨|던전|임무).*")?0:1;
   if(Evidence.draw(q)){
    if(name.startsWith(norm(game+topic)))return 0;
    return name.contains("확률")&&name.contains(norm(Evidence.rankOf(q)))?1:2;
   }
   if(Evidence.ammo(q))return Evidence.exactTitle(r[0],topic)||r[0].contains("|")?0:1;
   if(Evidence.harvest(q))return name.matches(".*(수확|재배|성장).*")?0:1;
   if(Evidence.upgrade(q))return Evidence.exactTitle(r[0],topic)?0:2;
   if(Evidence.skillCost(q)){
    if(Evidence.exactTitle(r[0],topic)&&name.contains("카드"))return 0;
    return name.matches(".*(빌드|육성|스킬|특성).*")?1:2;
   }
   if(Evidence.equipment(q))return name.matches(".*(공략|효과).*")?0:1;
   if(Evidence.discovery(q)){
    if(q.endsWith(" 돌파 조합")&&name.startsWith(norm(game)+"스킬"))return -1;
    if(Evidence.combo(q)&&name.startsWith(norm(game)+"무기목록"))return -1;
    if(name.contains(norm(topic))||name.matches(".*(목록|도감).*"))return 0;
    String stem=topic.contains(" ")?topic.substring(0,topic.lastIndexOf(' ')):topic;
    return norm(r[0]+" "+r[1]).contains(norm(stem))?1:2;
   }
   if(Evidence.production(q))return Web.host(r[2]).contains("wiki")?0:1;
   if(Evidence.pity(q))return name.contains("픽업")?0:1;
   if(Evidence.processQuery(q)||Evidence.unlock(q))return name.contains(norm(game))&&name.contains(norm(topic))?(name.contains("표")?0:1):2;
   if(Evidence.gates(q))return norm(r[0].split(" [-|] ")[0]).endsWith(norm(topic))?0:1;
   if(Evidence.habitat(q)&&Web.host(r[2]).contains("wiki")&&name.startsWith(norm(topic)))return -1;
   if(Evidence.habitat(q))return name.contains(norm(topic))&&name.matches(".*(날씨|위치|시간|장소).*")?0:1;
   if(Evidence.needsStats(q)&&r[0].matches(".+/(무기|장비|아이템)/.+"))return -1;
   if(Evidence.needsStats(q))return name.contains(norm(topic))&&name.matches(".*(요구|능력치|스탯).*")?0:1;
   if(!name.startsWith(norm(topic)))return 2;
   return name.matches(".*(약점|재료|소재).*")?0:1;
  }));
  if(Evidence.metric(q))candidates.sort(Comparator.comparingInt(r->{
   String title=norm(r[0]);
   if(!title.contains(norm(topic)))return 3;
   if(title.contains(norm(game)))return 0;
   if(title.contains("확률")&&title.contains("성공"))return 1;
   return 2;
  }));
  boolean wikiPending=false;
  for(String[] row:candidates){
   // These guides require a matching title. Skip unrelated results before opening the page.
   if((Evidence.processQuery(q)||Evidence.unlock(q))&&(!norm(row[0]).contains(norm(game))||!norm(row[0]).contains(norm(topic))))continue;
   String link=row[2],host=Web.host(link);
   if(!seen.add(host)||host.endsWith("youtube.com")||host.equals("youtu.be"))continue;
   if(Evidence.months(q)&&Evidence.contractedLabel(row[0].split(" [-|–] ")[0],topic)){
    String label=row[0].split(" [-|–] ")[0];
    reads.add(()->{
     Document doc=Web.doc(link);
     if(!Web.host(doc.location()).equals(host))return null;
     Page page=article(doc,game,label,q,false);
     if(page.facts.guide!=null)page.facts.guide.put("catalogName",label);
     return page;
    });
   }else if(Evidence.frames(q)){
    reads.add(()->{
     Document page=Web.doc(link);
     Set<String> roster=new LinkedHashSet<>(fighters);
     if(page.title().contains("가이드")&&belongs(page,game)&&!Evidence.fighterIn(page.title(),roster).isEmpty()){
      for(Element a:page.select("a[href]")){
       if(!norm(a.text()).matches("프레임데이터|프레임표"))continue;
       String path=a.absUrl("href");
       if(Web.safe(path)&&Web.host(path).equals(host)){page=Web.doc(path);break;}
      }
     }
     if(page.title().matches(".*프레임표 - [a-zA-Z]+")&&Evidence.fighterIn(page.title(),roster).isEmpty()){
      for(Element a:d.select("a.result__a")){
       String[] parts=a.text().split(" [-|–] ")[0].split("/",2);
       String name=parts[0];
       if(!name.matches(java.util.regex.Pattern.quote(Evidence.owner(topic))+"(?: [가-힣]{1,10})?"))continue;
       String profile=destination(a);
       if(!Web.safe(profile)||!Web.host(profile).contains("wiki"))continue;
       Document bio=Web.doc(profile);
       if(parts.length==2){
        Element parent=bio.selectFirst("a[title=\""+name+"\"][href]");
        if(parent==null)continue;
        String target=parent.absUrl("href");
        if(!Web.safe(target)||!Web.host(target).equals(Web.host(profile)))continue;
        bio=Web.doc(target);
       }
       String alias=Evidence.profileName(bio,game,topic);
       if(!alias.isEmpty())roster.add(alias);
       break;
      }
     }
     return framePage(page,game,topic,q,roster);
    });
   }else if((Evidence.sale(q)||Evidence.spawn(q)||Evidence.habitat(q))&&host.contains("wiki")&&norm(row[0].split(" [-|–] ")[0]).equals(norm(topic))){
    wikiPending=true;
    reads.add(0,()->{
     Document page=Web.doc(link);
     if(!host.equals(Web.host(page.location()))||Evidence.sequel(page.title(),game)||
        !norm(page.title().split(" [-|–] ")[0]).equals(norm(topic)))return null;
     // A translated wiki can omit the localized game title. Require the
     // publisher domain to match the masthead and independent search hits.
     if(!belongs(page,game)){
      String[] titleParts=page.title().split(" [-|–] ");
      boolean canonical=Evidence.habitat(q)&&titleParts.length==2&&titleParts[1].endsWith(" Wiki")
        &&norm(page.select("h1").text()).equals(norm(topic))
        &&Arrays.asList(host.split("[.]")).contains(norm(titleParts[1]))&&wikiMatch(game,host);
      if(!canonical&&!wikiHost(koreanResults(game+" 위키"),host))return null;
     }
     return article(page,game,topic,q,true);
    });
   }else reads.add(()->{Document page=Web.doc(link);return article(page,game,topic,q,verified.contains(Web.host(page.location())));});
   if((Evidence.focusedArticle(q)||Evidence.equipment(q)||Evidence.production(q)||Evidence.discovery(q))&&reads.size()>=3)break;
   if(reads.size()>=(gear(q)||place(q)||sequence(q)||Evidence.metric(q)||Evidence.structuredRequest(q)?6:3))break;
  }
  List<Page> docs=new ArrayList<>();
  // Respect result order, but stop waiting for the remaining pages on a complete match.
  Page rulePage=null,artPage=null;
  Page magPrimary=null,magOther=null;
  Page growthPage=null,metricPage=null,habitatPage=null,shopSource=null,shopCheck=null;
  List<Future<Page>> pending=new ArrayList<>();
  // Matching magazine tiers need two independent pages. Return on agreement.
  long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(Evidence.attachment(q)?10:7);
  try{
   // A verified reward table or unlock guide need not wait for a slower, unrelated hit.
   CompletionService<Page> ready=(Evidence.affinity(q)||Evidence.focusedArticle(q)||Evidence.equipment(q)||Evidence.discovery(q)||Evidence.production(q)||Evidence.pity(q)||Evidence.gates(q)||Evidence.unlock(q))?new ExecutorCompletionService<>(readers):null;
   for(Callable<Page> read:reads)pending.add(ready==null?readers.submit(read):ready.submit(read));
   for(Future<Page> f:pending){
    try{
     long remaining=Math.max(0,end-System.nanoTime());
     if(ready!=null){f=ready.poll(remaining,TimeUnit.NANOSECONDS);if(f==null)break;}
     Page page=f.get(remaining,TimeUnit.NANOSECONDS);
     if(page==null)continue;
     if(Evidence.attachment(q)){
      if(page.facts.guide!=null)return page;
      if(!page.facts.magazineModel.isEmpty()){
       if(p.facts.magazineModel.isEmpty())p=page;
       else if(!p.facts.magazineModel.equals(page.facts.magazineModel))return null;
      }
      JSONObject data=page.facts.magazineData;
      if(data==null)continue;
      if(data.getBoolean("primary"))magPrimary=page;else magOther=page;
      if(confirmCapacity(magPrimary,magOther,topic,q))return magPrimary;
      continue;
     }
     if(Evidence.shop(q)){
      JSONObject item=page.facts.listing;
      if(item==null)continue;
      if(item.getBoolean("source"))shopSource=page;else shopCheck=page;
      if(!confirmShop(shopSource,shopCheck,topic,q))continue;
      return shopSource;
     }
     if(Evidence.unlockRule(q)&&page.facts.guide!=null){
      if(page.facts.guide.has("itemArt"))artPage=page;
      if(page.facts.guide.has("unlockText")){
       rulePage=page;end=Math.min(end,System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(2300));
      }
      if(rulePage!=null&&artPage!=null&&rulePage.facts.guide.getString("matchedName").equals(artPage.facts.guide.getString("matchedName"))){
       rulePage.facts.guide.put("image",artPage.facts.guide.getString("itemArt")).put("effect",artPage.facts.guide.getString("effect")).put("artSource",artPage.label);
       return rulePage;
      }
      continue;
     }
     if(page.facts.guide!=null&&!page.rows.isEmpty()){
      JSONObject data=page.facts.guide;
      if(data.has("ammoSize"))for(Map.Entry<String,String> entry:itemIndexes.entrySet()){
       if(!Evidence.itemName(page.itemDescription,entry.getKey()))continue;
       data.put("catalogName",entry.getKey());
       page.catalogs.add(entry.getValue());
       break;
      }
      if(data.has("foodAlias"))page.catalogs.addAll(supplemental);
      if(data.has("levelRange"))page.catalogs.addAll(supplemental);
      if(data.has("gearInfo"))page.catalogs.addAll(supplemental);
      if(data.has("habitat")){
       for(String[] item:candidates)if(norm(item[0]).startsWith(norm(topic))&&item[0].matches(".*(도감|정보|검색|위키|아이템).*")&&!item[2].equals(page.url))page.catalogs.add(item[2]);
      }
      if(data.has("supplies")){
       List<String[]> references=new ArrayList<>(candidates);
       String section=data.optString("category","");
       references.sort(Comparator.comparingInt(entry->{
        String title=norm(entry[0]),summary=norm(entry[1]);
        if(summary.matches(".*(수급처|획득처|드롭처|파밍장소).*"))return 0;
        if(title.contains(section)&&summary.contains(section+"재료"))return 1;
        return title.contains(section)?2:3;
       }));
       for(String[] option:references)if(norm(option[0]).contains(norm(topic))&&option[0].matches(".*(재료|육성|승급|소재).*"))page.materialPages.add(option[2]);
      }
      if(Evidence.fullGrowth(q)&&data.optInt("stageCount",-1)==0){
       growthPage=page;
       end=Math.min(end,System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(1800));
       continue;
      }
      if(data.has("habitat")&&wikiPending&&!data.has("locationMap")){
       if(habitatPage==null){
        habitatPage=page;
        end=Math.min(end,System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(3600));
       }
       continue;
      }
      if(!data.has("metrics"))return page;
      if(metricPage==null){
       metricPage=page;
       end=Math.min(end,System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(1200));
      }else if(!page.label.equals(metricPage.label)){
       JSONObject prior=metricPage.facts.guide;
       String lhs=prior.getJSONArray("metrics").toString();
       String rhs=data.getJSONArray("metrics").toString();
       prior.put("second",page.label).put("secondURL",page.url).put("secondPatch",data.optString("context","")).put("agrees",lhs.equals(rhs));
       return metricPage;
      }
     }
     docs.add(page);
    }catch(ExecutionException|CancellationException|TimeoutException ignored){}
   }
  }finally{for(Future<Page> f:pending)f.cancel(true);}
  if(growthPage!=null)return growthPage;
  if(rulePage!=null)return rulePage;
  if(habitatPage!=null)return habitatPage;
  if(Evidence.habitat(q)&&terms.equals(topic)&&!Thread.currentThread().isInterrupted()){
   Page alternative=shorterCatch(d,game,q,topic);
   if(alternative!=null)return alternative;
  }
  if(metricPage!=null)return metricPage;
  Page best=p;
  for(Page page:docs)if(!page.rows.isEmpty()&&page.score>best.score)best=page;
  if(best.facts.guide!=null)return best;
  for(Page page:docs)if(page!=best){
   for(Visuals.Picture ph:page.photos)best.photo(ph);
   if(best.rows.size()<4)for(String[] row:page.rows)best.add(row[0],row[1],row[2]);
  }
  return best;
 }
 static Page community(Store s,String q,String topic)throws Exception{
  if(s.id.isEmpty())return null;
  Document d=Web.doc("https://steamcommunity.com/app/"+s.id+"/guides/?l=koreana&searchText="+Web.enc(topic));
  Page p=new Page(d.location());p.note="커뮤니티 가이드 · 작성자 의견 포함";p.score=35;
  for(Element a:d.select("a.workshopItemCollection")){
   String url=a.absUrl("href");
   if(!s.id.equals(a.attr("data-appid"))||!norm(a.text()).contains(norm(topic))||!Web.host(url).equals("steamcommunity.com"))continue;
   String title=a.select(".workshopItemTitle").text();
   p.add(title,a.select(".workshopItemShortDesc").text(),url);
   if(p.rows.size()==1){
    try{
     Page full=article(Web.doc(url),s.title,topic,q,true);
     if(!full.rows.isEmpty())return full;
    }catch(Exception ignored){}
   }
  }
  return p;
 }
 // Resolve a translated store title only if an independent result uses the same title.
 static String catalogName(Document results,String game)throws Exception{
  return catalogName(results.select(".result:not(.result--ad) a.result__a"),game);
 }
 static String catalogName(Elements links,String game)throws Exception{
  String digits=game.replaceAll("[^0-9]","");
  Set<String> independent=new HashSet<>(),storeNames=new HashSet<>();
  for(Element link:links){
   String host=Web.host(destination(link)),title=link.text().trim();
   if(host.equals("store.steampowered.com")){
    if(!destination(link).contains("/app/"))continue;
    String name=title.replaceFirst("^Steam의 +","").replaceFirst("(?i)^Save [0-9]+% on ","").replaceFirst("(?i) on Steam$","");
    if(name.matches("[A-Za-z][A-Za-z0-9 :'-]{1,60}")&&digits.equals(name.replaceAll("[^0-9]","")))storeNames.add(norm(name));
   }else if(!host.isEmpty()&&!host.endsWith("steampowered.com"))independent.add(norm(title.replaceFirst(" +[-–] +나무위키$","")));
  }
  storeNames.retainAll(independent);
  return storeNames.size()==1?storeNames.iterator().next():"";
 }
 static Page catalogGuide(String game,String topic,boolean weapon)throws Exception{
  String engine="https://html.duckduckgo.com/html/?q=";
  Future<String> name=network.submit(()->catalogName(Web.doc(engine+Web.enc(game)),game));
  String alias=null;
  Set<String> seen=new HashSet<>();
  try{
   for(String suffix:weapon?new String[]{" 무기 스탯"," 가격 탄창"}:new String[]{" 제작 재료"," 제작법"}){
    if(Thread.currentThread().isInterrupted())throw new InterruptedException();
    Document results;
    try{results=Web.doc(engine+Web.enc(game+" "+topic+suffix));}catch(java.io.IOException ex){continue;}
    for(Element link:results.select(".result:not(.result--ad) a.result__a")){
     String title=norm(link.text()),key=norm(topic),url=destination(link);
     if(!weapon&&title.startsWith(key)&&title.endsWith("위키")&&Web.host(url).endsWith(".wiki")
        &&Web.safe(url)&&seen.add(url)&&seen.size()<=2&&wikiMatch(game,Web.host(url))){
      try{
       Document wiki=Web.doc(url);
       Page grid=new Page(wiki.location());
       if(Web.host(url).equals(Web.host(grid.url))&&norm(wiki.select("h1").text()).equals(key)
          &&grid.facts.craftingGrid(wiki,topic)){
        grid.add(topic,wiki.title(),grid.url);grid.score=300;return grid;
       }
      }catch(java.io.IOException ignored){}
     }
     boolean prefixed=!weapon&&title.startsWith(norm(game)+key+"조합법");
     boolean gameFirst=weapon&&link.text().startsWith(game+" "+topic+":")&&title.contains("가격");
     if((!gameFirst&&!prefixed&&!title.startsWith(key))||!Web.safe(url)||!gameFirst&&!title.matches(weapon?".*(무기|스탯|통계|stats).*":".*(제작법|조합법|레시피|recipe|database).*"))continue;
     if(!seen.add(url))continue;
     if(seen.size()>4)return null;
     try{
      Document d=Web.doc(url);
      if(!weapon){
       Element recipe=d.selectFirst("section.recipe-contents header a.recipe-link[href]");
       if(recipe!=null){
        String target=recipe.absUrl("href");
        if(Web.safe(target)&&Web.host(target).equals(Web.host(d.location())))d=Web.doc(target);
       }
      }
      Page p=new Page(d.location());
      // Defer waiting for a title match until the source itself is available.
      // A timeout on one result must not discard a later successful lookup.
      if(alias==null)try{alias=name.get(3,TimeUnit.SECONDS);}
      catch(ExecutionException failed){alias="";}
      catch(TimeoutException pending){/* only accept the literal game title */}
      p.facts.catalog(d,game,alias==null?"":alias,topic,weapon);
      if(p.facts.guide!=null){p.add(topic,d.title(),p.url);p.score=300;return p;}
     }catch(java.io.IOException|JSONException ignored){}
    }
   }
   return null;
  }finally{name.cancel(true);}
 }
 static Elements weaponLinks(String terms)throws Exception{
  try{
   return Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(terms)).select(".result:not(.result--ad) a.result__a");
  }catch(java.io.IOException unavailable){
   if(Thread.currentThread().isInterrupted())throw unavailable;
   return koreanResults(terms).select("a[href^=https]");
  }
 }
 static Page weaponStats(String game,String topic,boolean reload)throws Exception{
  boolean local=topic.matches(".*[가-힣].*");
  Future<Elements> titles=reload&&!local?network.submit(()->weaponLinks(game)):null;
  try{
   Elements hits=weaponLinks(game+" "+topic);
   if(!reload||local){
    for(Element link:hits){
     String url=destination(link);
     if(!Web.safe(url)||!Evidence.exactTitle(link.text(),topic)||!Web.host(url).contains("wiki"))continue;
     Document d=Web.doc(url);
     Page p=new Page(d.location());
     p.facts.magazine(d,game,topic);
     if(p.facts.guide!=null&&(!reload||p.facts.focusReload())){p.add(topic,d.title(),p.url);return p;}
     break;
    }
    if(reload)for(Element link:hits){
     if(!link.text().contains("무기 통계")||!Evidence.exactTitle(link.text(),topic))continue;
     String url=destination(link);
     if(!Web.safe(url))continue;
     Document doc=Web.doc(url);
     Page p=new Page(doc.location());
     p.facts.reloadTable(doc,game,topic);
     if(p.facts.guide!=null){p.add(topic,doc.title(),p.url);return p;}
     break;
    }
    return null;
   }
   Elements names=titles.get(6,TimeUnit.SECONDS);
   String alias=catalogName(names,game),title="";
   for(Element link:names)if(norm(link.text()).equals(alias)&&!alias.isEmpty()){title=link.text();break;}
   if(title.isEmpty())return null;
   String english=title;
   CompletionService<Document> jobs=new ExecutorCompletionService<>(readers);
   List<Future<Document>> pending=new ArrayList<>();
   try{
    for(Element link:hits){
     String url=destination(link);
     if(!Web.safe(url)||!norm(link.text()).startsWith(norm(topic))||!norm(link.text()).contains(alias))continue;
     pending.add(jobs.submit(()->Web.doc(url)));break;
    }
    Elements sources=weaponLinks(english+" "+topic+" reload time");
    Set<String> hosts=new HashSet<>();
    for(Element link:sources){
     String url=destination(link);
     if(!Web.safe(url)||!link.text().toLowerCase(Locale.ROOT).contains("reload time")||!hosts.add(Web.host(url)))continue;
     pending.add(jobs.submit(()->Web.doc(url)));
     if(hosts.size()==2)break;
    }
    List<Page> times=new ArrayList<>();
    Page stats=null;
    long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(6);
    for(int i=0;i<pending.size();i++){
     Future<Document> job=jobs.poll(until-System.nanoTime(),TimeUnit.NANOSECONDS);
     if(job==null)break;
     try{
      Document doc=job.get();
      Page p=new Page(doc.location());
      String seconds=Evidence.reload(doc,english,topic);
      if(!seconds.isEmpty()){p.add(topic,seconds+"초",p.url);times.add(p);}
      else{p.facts.catalog(doc,game,alias,topic,true);if(p.facts.guide!=null)stats=p;}
     }catch(ExecutionException|JSONException ignored){}
    }
    if(times.isEmpty())return null;
    times.sort(Comparator.comparingDouble(p->Double.parseDouble(p.rows.get(0)[1].replace("초",""))));
    Page p=times.get(0);
    String low=p.rows.get(0)[1],high=times.get(times.size()-1).rows.get(0)[1];
    JSONArray rows=new JSONArray().put(Evidence.pair("재장전",low.equals(high)?low:low.replace("초","")+" ~ "+high));
    for(Page source:times){
     rows.put(Evidence.pair(source.label,source.rows.get(0)[1]));
     if(source!=p)p.rows.addAll(source.rows);
    }
    String image="";
    if(stats!=null){
     image=stats.facts.guide.optString("image");
     rows.put(Evidence.pair("탄창 · "+stats.label,stats.facts.guide.getJSONArray("catalog").getJSONArray(1).getString(1)));
     p.add(topic,"탄창",stats.url);
    }
    p.facts.guide=new JSONObject().put("metrics",rows).put("profile",true).put("category","재장전 시간")
     .put("condition",english+"　·　"+(low.equals(high)?"공개 표 기준":"자료별 수치 차이")).put("image",image);
    return p;
   }finally{for(Future<?> job:pending)job.cancel(true);}
  }finally{if(titles!=null)titles.cancel(true);}
 }
 static Page launchNotice(String game,String topic)throws Exception{
  Document hits=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(game+" "+topic));
  int remaining=2;
  for(Element a:hits.select(".result:not(.result--ad) a.result__a")){
   String url=destination(a);
   if(!Web.safe(url)||!a.text().matches("시즌 [0-9]{1,2} Act [0-9]{1,2}[.] "+java.util.regex.Pattern.quote(topic)+" - .*"+java.util.regex.Pattern.quote(game)+".*"))continue;
   if(remaining--<=0||Thread.currentThread().isInterrupted())break;
   Document d=Web.doc(url);
   if(!Web.host(url).equals(Web.host(d.location())))continue;
   Page p=new Page(d.location());
   p.facts.launchEntry(d,game,topic);
   if(p.facts.guide!=null){p.add(topic,"시즌 공지",p.url);return p;}
  }
  return null;
 }
 static Page raid(String game,String q,String topic)throws Exception{
  String mode=q.substring(topic.length(),q.lastIndexOf(" 입장 ")).trim();
  Document hits=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(game+" "+q));
  Future<Document> wiki=null,manual=null;
  try{
   for(Element a:hits.select(".result:not(.result--ad) a.result__a")){
    String url=destination(a);
    if(!Web.safe(url))continue;
    if(!mode.isEmpty()&&manual==null&&a.text().contains(" "+topic+" 패턴 정리 | ")){
     manual=readers.submit(()->Web.doc(url));continue;
    }
    if(!mode.isEmpty()&&manual==null&&a.text().contains(" "+topic+" 입장 조건과 패턴 연습 안내 | ")){
     manual=readers.submit(()->{
      Document index=Web.doc(url);
      if(!Web.host(url).equals(Web.host(index.location()))||!index.select("h1").text().equals(topic+": 입장 조건과 패턴 연습"))return null;
      for(Element item:index.select("a[href]")){
       String guide=item.absUrl("href");
       if(!item.text().startsWith("공식 표에서 선행 퀘스트")||!Web.safe(guide))continue;
       Document doc=Web.doc(guide);
       return Web.host(guide).equals(Web.host(doc.location()))?doc:null;
      }
      return null;
     });
     continue;
    }
    if(!Evidence.raidIdentity(a.text(),game,topic))continue;
    if(Web.host(url).contains("wiki")){
     if(wiki==null)wiki=readers.submit(()->Web.doc(url));
    }else if(!mode.isEmpty()&&manual==null&&norm(a.text()).equals(norm(topic)))
     manual=readers.submit(()->Web.doc(url));
   }
   if(wiki==null)return mode.isEmpty()?launchNotice(game,topic):null;
   Document d=wiki.get();
   Page p=new Page(d.location());
   Document reference=manual==null?null:manual.get();
   p.facts.raidGuide(d,reference,game,topic,mode);
   if(p.facts.guide==null)return null;
   p.add(topic,q,p.url);
   if(reference!=null)p.add(topic,mode+" 최저 입장 레벨 대조",reference.location());
   return p;
  }finally{
   if(wiki!=null)wiki.cancel(true);
   if(manual!=null)manual.cancel(true);
  }
 }
 // Require cross-result evidence before accepting an untranslated game/map pair.
 static boolean pairedMap(Elements links,String pair,String game,String topic)throws Exception{
  return pairedMap(links,pair,game,topic,"");
 }
 static boolean pairedMap(Elements links,String pair,String game,String topic,String catalog)throws Exception{
  if(!pair.matches("[a-z]{1,8}[0-9]+ [a-z]{3,20}"))return false;
  String[] parts=pair.split(" ");
  String version=game.replaceFirst("^.*?([0-9]+)$","$1");
  if(!version.matches("[0-9]+")||!parts[0].replaceAll("[a-z]","").equals(version))return false;
  boolean full=false,localized=false;
  for(Element link:links){
   String title=link.text().toLowerCase(Locale.ROOT);
   Element result=link.closest(".result");
   // Check a localized abbreviation against a separately verified store title.
   if(!catalog.isEmpty()&&title.startsWith(parts[0]+" ")&&title.contains(" - ")){
    String expanded=norm(title.split(" - ",2)[1]);
    if(expanded.startsWith(catalog)&&expanded.substring(catalog.length()).matches("(?:맵|지도|map).*"))full=true;
   }
   if(title.startsWith(pair+" ")&&result!=null&&norm(result.text()).contains(norm(game))&&!Evidence.sequel(result.text(),game))full=true;
   if(title.matches(parts[0]+"(?:[^a-z0-9].*)?")&&title.contains(topic)&&
      destination(link).toLowerCase(Locale.ROOT).matches(".*[/_-]"+parts[1]+"[-_/].*"))localized=true;
  }
  return full&&localized;
 }
 static JSONObject mapData(Document doc,String topic,String pair)throws Exception{
  String title=doc.title().toLowerCase(Locale.ROOT);
  if(!title.matches(".*(콜아웃|callouts?).*"))return null;
  String key=pair.isEmpty()?topic:pair.split(" ")[1];
  if(pair.isEmpty()?!title.contains(topic):!title.startsWith(pair+" "))return null;
  String image="";
  for(Element img:doc.select("img[src]")){
   String src=img.absUrl("src"),path=src.toLowerCase(Locale.ROOT).split("[?#]")[0];
   if(!Visuals.usable(src)||!Web.host(src).equals(Web.host(doc.location())))continue;
   if((img.attr("alt").contains(topic)&&img.attr("alt").contains("콜아웃")&&path.matches(".*[-_/]callouts?[.](png|webp|jpe?g)"))||
      path.matches(".*[/_-]"+java.util.regex.Pattern.quote(key.toLowerCase(Locale.ROOT))+"[-_]interactive[-_]map[.](jpg|png|webp)")){
    image=src;break;
   }
  }
  if(image.isEmpty())return null;
  JSONObject zones=new JSONObject();
  Map<String,List<String>> groups=new LinkedHashMap<>();
  for(Element script:doc.select("script[type=application/json]")){
   String data=script.data();int pos=data.indexOf("\"callouts\":[");
   if(pos<0||data.length()>500000)continue;
   JSONArray calls=new JSONArray(data.substring(pos+11));
   for(int i=0;i<Math.min(100,calls.length());i++){
    JSONObject call=calls.optJSONObject(i);
    if(call==null||!call.optBoolean("inGame"))continue;
    String group=call.optString("region"),name=call.optString("name");
    if(group.isEmpty()||name.isEmpty()||group.length()>24||name.length()>24)continue;
    if(!groups.containsKey(group))groups.put(group,new ArrayList<>());
    groups.get(group).add(name);
    if(group.matches("[A-Z] Site")){
     if(!zones.has(group))zones.put(group,new JSONArray());
     String en=call.optString("en");
     JSONArray entry=new JSONArray().put(name).put(en.length()<=24?en:"");
     double x=call.optDouble("x"),y=call.optDouble("y");
     if(x>=0&&x<=100&&y>=0&&y<=100)entry.put(x).put(y);
     zones.getJSONArray(group).put(entry);
    }
   }
   break;
  }
  boolean localized=!groups.isEmpty();
  if(!localized)for(Element h:doc.select("h2")){
   if(!h.text().endsWith(" 콜아웃"))continue;
   String group=h.text().replaceFirst(" 콜아웃$","").replaceFirst("^([A-Z]) 사이트$","$1 Site");
   if(group.equals(h.text())||!group.matches("[a-zA-Z ]{2,18}"))continue;
   List<String> names=new ArrayList<>();
   JSONArray sections=new JSONArray(),items=new JSONArray();
   String heading=group;
   for(Element e=h.nextElementSibling();e!=null&&!e.tagName().equals("h2")&&names.size()<36;e=e.nextElementSibling()){
    if(e.tagName().equals("h3")){
     if(items.length()>0)sections.put(new JSONArray().put(heading).put(items));
     items=new JSONArray();
     heading=e.text().length()<=34?e.text():group;
    }
    for(Element b:e.select("li > b:first-child,li > strong:first-child")){
     String name=b.text().replaceFirst(":$","");
     if(name.matches("[a-zA-Z0-9 '-]{2,20}(?: [(][a-zA-Z0-9 ]{1,14}[)])?")&&!names.contains(name)&&names.size()<36){names.add(name);items.put(name);}
    }
   }
   if(items.length()>0)sections.put(new JSONArray().put(heading).put(items));
   if(names.size()>=2){
    groups.put(group,names);
    if(group.matches("[A-Z] Site"))zones.put(group,sections);
   }
  }
  JSONArray rows=new JSONArray();
  for(String region:groups.keySet()){
   if(rows.length()>=5)break;
   List<String> names=groups.get(region);
   rows.put(new JSONArray().put(region).put(mapNames(names)));
  }
  return rows.length()<2?null:new JSONObject().put("mapRows",rows).put("zones",zones).put("mapImage",image).put("inGame",localized);
 }
 static String mapNames(List<String> names){
  StringBuilder b=new StringBuilder();
  for(String name:names){
   if(b.length()+name.length()>54)break;
   if(b.length()>0)b.append(" · ");
   b.append(name);
  }
  return b.toString();
 }
 static Page calloutMap(String game,String topic)throws Exception{
  Document search=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(game+" "+topic+" 콜아웃"));
  Elements links=search.select(".result:not(.result--ad) a.result__a");
  // Reserve the last fetch for a corroborated bilingual match on numbered titles.
  boolean numbered=game.matches(".*[가-힣].*[0-9]$");
  int count=0;String catalog=null;
  for(Element a:links){
   String url=destination(a),title=a.text().toLowerCase(Locale.ROOT);
   if(!Web.safe(url)||!title.matches(".*(콜아웃|callouts?).*"))continue;
   String pair="";
   if(!title.contains(topic)){
    if(!title.matches("^[a-z]+[0-9]+ [a-z]+ (콜아웃|callouts?).*"))continue;
    pair=title.split(" ")[0]+" "+title.split(" ")[1];
    if(!pairedMap(links,pair,game,topic)){
     if(!numbered||!pair.split(" ")[0].replaceAll("[a-z]","").equals(game.replaceAll("[^0-9]","")))continue;
     if(catalog==null)catalog=catalogName(Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(game)),game);
     if(!pairedMap(links,pair,game,topic,catalog))continue;
    }
   }
   if(numbered&&pair.isEmpty()&&count>=2)continue;
   if(++count>3)break;
   try{
    Document doc=Web.doc(url);
    if(!Web.host(url).equals(Web.host(doc.location())))continue;
    String identity=doc.title()+" "+doc.select("meta[name=keywords]").attr("content")+" "+doc.select("h1").text();
    if(pair.isEmpty()&&(!norm(identity).contains(norm(game))||Evidence.sequel(identity,game)))continue;
    JSONObject data=mapData(doc,topic,pair);
    if(data==null)continue;
    Page p=new Page(doc.location());p.facts.guide=data;p.add(topic,doc.title(),p.url);p.score=300;return p;
   }catch(java.io.IOException|JSONException ignored){}
  }
  return null;
 }
 // Bind both numbers to the named resource. Ignore daily production and overflow pools.
 static String recoveryRule(String text,String topic){
  String s=text.replace(" ","").toLowerCase(Locale.ROOT);
  String label=java.util.regex.Pattern.quote(topic.replace(" ","").toLowerCase(Locale.ROOT));
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?<!예비)(?<!비축)(?<!보너스)"+label+
    "(?:[(][가-힣]{1,8}[)])?(?:은|는|이|가)(?:최대(?:치)?([1-9][0-9]{1,3}),)?"+
    "([1-9][0-9]{0,2})분(?:마다|에)1(?:개|포인트|pt)?(?:씩|,)").matcher(s);
  String rule="";
  while(m.find()){
   String tail=s.substring(m.end(),Math.min(s.length(),m.end()+88));
   if(!tail.matches(".{0,32}회복.*"))continue;
   String limit=m.group(1);
   if(limit==null){
    java.util.regex.Matcher cap=java.util.regex.Pattern.compile(
     "회복(?:되고|되며|됩니다[.]|된다[.])[,]?(?:저장)?(?:최대치|최대|상한)(?:는|은)?"+
     "(?:[0-9]+에서(?:[0-9]+(?:을|를)거쳐)?[0-9.]+버전부터)?([1-9][0-9]{1,3})(?![0-9,]|에서)").matcher(tail);
    if(!cap.find())continue;
    limit=cap.group(1);
   }
   String candidate=m.group(2)+":"+limit;
   if(!rule.isEmpty()&&!rule.equals(candidate))return "";
   rule=candidate;
  }
  return rule;
 }
 static Page recovery(String game,String topic)throws Exception{
  Document results=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(game+" "+topic+" 자연 회복 최대"));
  Map<String,String> sources=new LinkedHashMap<>();
  String rule="";
  for(Element item:results.select(".result:not(.result--ad)")){
   Element a=item.selectFirst("a.result__a");
   if(a==null||!norm(a.text()).contains(norm(game))||Evidence.sequel(a.text(),game))continue;
   String url=destination(a);
   if(!Web.safe(url))continue;
   String parsed=recoveryRule(item.select(".result__snippet").text(),topic);
   if(parsed.isEmpty())continue;
   if(!rule.isEmpty()&&!rule.equals(parsed))return null;
   rule=parsed;
   sources.put(Web.host(url).replaceFirst("^(?:www|m)[.]",""),url);
  }
  if(sources.size()<2)return null;
  int attempts=0;
  for(String url:sources.values()){
   if(++attempts>3)break;
   try{
    Document doc=Web.doc(url);
    String heading=doc.title().isEmpty()?doc.select("h1").text():doc.title();
    if(!Web.host(url).equals(Web.host(doc.location()))||!norm(heading).contains(norm(game))||Evidence.sequel(heading,game))continue;
    String found=recoveryRule(doc.text(),topic);
    if(found.isEmpty())continue;
    if(!rule.equals(found))return null;
    String[] values=rule.split(":");
    Page p=new Page(doc.location());
    String other="";
    for(String alt:sources.values())if(!alt.equals(url)){other=alt;break;}
    p.facts.guide=new JSONObject().put("recoveryMinutes",Integer.parseInt(values[0]))
      .put("capacity",Integer.parseInt(values[1])).put("comparisonHost",Web.host(other));
    p.add(topic,heading,p.url);p.add(topic,"검색 요약 대조 · "+Web.host(other),other);p.score=300;
    return p;
   }catch(java.io.IOException ignored){}
  }
  return null;
 }
 static String numberedEdition(String game){
  String[] words=game.split(" +");
  if(words.length!=3||words[0].length()<3||words[2].length()<3||words[1].length()!=1)return game;
  int n=" 일이삼사오육칠팔구".indexOf(words[1]);
  return n>0?words[0]+" "+n+" "+words[2]:game;
 }
 static Page rankedGuide(String game,String q,String topic)throws Exception{
  if(q.equals(topic+" 룬 순서")){
   for(String title:new LinkedHashSet<>(Arrays.asList(game,numberedEdition(game))))try{
    Document db=koreanResults(title+" "+topic+" 룬워드");
    for(Element a:db.select("a[href^=https]")){
     if(!norm(a.text()).startsWith(norm(topic+" 아이템 DB "+title)))continue;
     String link=a.absUrl("href");
     if(!Web.safe(link))continue;
     Document doc=Web.doc(link);
     if(!Web.host(doc.location()).equals(Web.host(link)))break;
     Page p=new Page(doc.location());
     p.facts.guide=Evidence.socketList(doc,title,topic);
     if(p.facts.guide!=null&&!title.equals(game))p.facts.guide.put("edition",title);
     if(p.facts.guide!=null){p.add(topic,doc.title(),p.url);p.score=300;return p;}
     break;
    }
   }catch(java.io.IOException ignored){}
  }
  Document hits=koreanResults(game+" "+q);
  Set<String> visited=new HashSet<>();
  for(Element a:hits.select("a[href^=https]")){
   String url=a.absUrl("href");
   if(!Evidence.titleMatch(a.text(),game,topic)||!Web.safe(url)||!visited.add(url))continue;
   if(visited.size()>2||Thread.currentThread().isInterrupted())break;
   try{
    Document doc=Web.doc(url);
    Page p=new Page(doc.location());
    p.facts.guide=q.endsWith("룬 순서")?Evidence.orderedRunes(doc,game,topic):Evidence.passiveGuide(doc,game,topic);
    if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;return p;}
   }catch(java.io.IOException ignored){}
  }
  return null;
 }
 static String[] gripRule(String game)throws Exception{
  Set<String> checked=new HashSet<>();
  for(String suffix:new String[]{" 장비 무기"," 양손잡기 근력"}){
   if(Thread.currentThread().isInterrupted())return null;
   try{
    for(Element link:weaponLinks(game+suffix)){
     String url=destination(link);
     if(!Web.safe(url)||!Evidence.gripTitle(link.text(),game)||!checked.add(url))continue;
     if(checked.size()>2||Thread.currentThread().isInterrupted())return null;
     try{
      Document doc=Web.doc(url);
      if(!Web.host(url).equals(Web.host(doc.location())))continue;
      String factor=Evidence.gripFactor(doc,game);
      if(!factor.isEmpty())return new String[]{factor,doc.location()};
     }catch(java.io.IOException ignored){if(Thread.currentThread().isInterrupted())return null;}
    }
   }catch(java.io.IOException ignored){if(Thread.currentThread().isInterrupted())return null;}
  }
  return null;
 }
 static Page drawCalculator(String game,String q,String topic){
   try{
    Document hits=koreanResults(game+" 천장 계산기");
    Set<String> checked=new HashSet<>();
    for(Element link:hits.select("a[href^=https]")){
     String url=link.absUrl("href"),prefix=norm(link.text().split("천장 계산기",2)[0]);
     if(!link.text().contains("천장 계산기")||prefix.length()<2||!norm(game).startsWith(prefix)
        ||!Web.safe(url)||!checked.add(url))continue;
     if(checked.size()>2||Thread.currentThread().isInterrupted())break;
     Document doc=Web.doc(url);
     Page p=new Page(doc.location());
     p.facts.calculatorBudget(doc,game,topic);
     if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;return p;}
    }
   }catch(Exception ignored){if(Thread.currentThread().isInterrupted())return null;}
   return null;
 }
 // Query only the public index terms, never the player's balance or transcript.
 static Elements indexLinks(String terms)throws Exception{
  try{
   Elements hits=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(terms)).select(".result:not(.result--ad) a.result__a");
   if(!hits.isEmpty())return hits;
  }catch(java.io.IOException e){if(Thread.currentThread().isInterrupted())throw e;}
  try{
   Elements hits=unpackResults(Web.doc("https://www.bing.com/search?q="+Web.enc(terms)));
   if(!hits.isEmpty())return hits;
  }catch(java.io.IOException e){if(Thread.currentThread().isInterrupted())throw e;}
  return koreanResults(terms).select("a[href^=https]");
 }
 static Elements unpackResults(Document doc){
  Elements hits=new Elements();
  for(Element a:doc.select("li.b_algo a[href]:not(.tilk)")){
   String url=a.absUrl("href");
   if(!Web.safe(url))continue;
   if(Web.host(url).equals("www.bing.com")){
    okhttp3.HttpUrl redirect=okhttp3.HttpUrl.parse(url);
    String encoded=redirect.queryParameter("u");
    if(!redirect.encodedPath().equals("/ck/a")||encoded==null||!encoded.startsWith("a1"))continue;
    try{url=new String(Base64.getUrlDecoder().decode(encoded.substring(2)),java.nio.charset.StandardCharsets.UTF_8);}
    catch(IllegalArgumentException malformed){continue;}
   }
   if(Web.safe(url))hits.add(a.attr("href",url));
  }
  return hits;
 }
 static Page drawCost(String game,String q,String topic)throws Exception{
  // Keep the balance local. A planner must identify both game and currency.
  Set<String> planners=new HashSet<>();
  for(String suffix:new String[]{" 수급 계산기"," 뽑기"}){
   if(Thread.currentThread().isInterrupted())return null;
   try{
    for(Element link:indexLinks(game+" "+topic+suffix)){
     if(!Evidence.plannerTitle(link.text().split(" - ",2)[0],game,topic))continue;
     String url=destination(link);
     if(!Web.safe(url)||!planners.add(url))continue;
     if(planners.size()>2)break;
     Document doc=Web.doc(url);
     if(!Web.host(url).equals(Web.host(doc.location())))continue;
     Page page=new Page(doc.location());
     page.facts.plannerPrice(doc,game,topic);
     if(page.facts.guide!=null){page.add(topic,q,page.url);page.score=300;return page;}
     break;
    }
   }catch(java.io.IOException ignored){if(Thread.currentThread().isInterrupted())return null;}
  }
  Page calculator=drawCalculator(game,q,topic);
  if(calculator!=null)return calculator;
  if(!Thread.currentThread().isInterrupted())try{
   for(Element a:koreanResults(game+" "+topic+" 모집").select("a[href^=https]")){
    if(!Evidence.recruitmentTitle(a.text(),game))continue;
    String url=a.absUrl("href");
    if(!Web.safe(url)||!url.contains("/w/")||url.contains("#"))continue;
    Document d=Web.doc(url);
    if(!Web.host(url).equals(Web.host(d.location())))break;
    Page p=new Page(d.location());
    p.facts.recruitmentPrice(d,game,topic);
    if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;return p;}
    break;
   }
  }catch(java.io.IOException ignored){if(Thread.currentThread().isInterrupted())return null;}
  Document hits=koreanResults(game+" 나무위키");
  Set<String> checked=new HashSet<>();
  for(Element a:hits.select("a[href^=https]")){
   String url=a.absUrl("href");
   if(!Evidence.drawTitle(a.text(),game)||!url.contains("/w/")||url.contains("#")||!Web.safe(url)||!checked.add(url))continue;
   if(checked.size()>2||Thread.currentThread().isInterrupted())break;
   try{
    Document d=Web.doc(url);
    Page p=new Page(d.location());
    p.facts.drawPrice(d,game,topic);
    if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;return p;}
   }catch(java.io.IOException ignored){}
  }
  return null;
 }
 // A short mode nickname may exist only on the index page. Require the same
 // heading, a written expansion and a complete, independently totalled list.
 static Page categoryIndex(Document doc,String game,String topic)throws JSONException{
  String title=doc.title();
  java.util.regex.Matcher expanded=Pattern.compile("(?:^|\\s)"+Pattern.quote(game)+" *[(]([가-힣A-Za-z0-9 :·-]{2,28})[)] *"+Pattern.quote(topic)+"(?: |$)").matcher(title);
  if(!expanded.find()||!Web.safe(doc.location()))return null;
  java.util.regex.Matcher total=Pattern.compile(Pattern.quote(topic)+" *([1-9][0-9]{0,3}) *개").matcher(title);
  if(!total.find())return null;
  int count=Integer.parseInt(total.group(1));
  if(total.find())return null;
  Pattern group=Pattern.compile("([가-힣A-Za-z]{2,10}) *"+Pattern.quote(topic)+" *([1-9][0-9]{0,3}) *개");
  for(Element list:doc.select("ul,ol")){
   if(list.childrenSize()<2||list.childrenSize()>5)continue;
   JSONArray groups=new JSONArray();
   int sum=0;
   Set<String> labels=new HashSet<>();
   for(Element child:list.children()){
    java.util.regex.Matcher m=group.matcher(child.text());
    if(!m.matches()||!labels.add(m.group(1)))break;
    int value=Integer.parseInt(m.group(2));
    sum+=value;
    groups.put(new JSONArray().put(m.group(1)).put(value));
   }
   if(sum!=count||groups.length()!=list.childrenSize())continue;
   java.util.regex.Matcher patch=Pattern.compile("패치 *([0-9]{1,3}[.][0-9]{1,3})\\b").matcher(title);
   Page p=new Page(doc.location());
   p.facts.guide=new JSONObject().put("groups",groups).put("total",count)
    .put("expanded",expanded.group(1)).put("edition",patch.find()?patch.group(1):"");
   Element filters=doc.selectFirst("[role=group][aria-label=분류]");
   if(filters!=null){
    LinkedHashSet<String> tags=new LinkedHashSet<>();
    for(Element btn:filters.select("button[aria-pressed]")){
     String label=btn.text().trim();
     if(label.matches("전체|모든 *분류"))continue;
     if(!label.matches("[가-힣A-Za-z ]{1,10}")){tags.clear();break;}
     tags.add(label);
    }
    if(tags.size()>=2&&tags.size()<=10)p.facts.guide.put("filters",new JSONArray(tags));
   }
   p.add(topic,title,p.url);
   return p;
  }
  return null;
 }
 static Page categorySearch(String game,String topic)throws Exception{
  int checked=0;
  for(Element hit:indexLinks(game+" "+topic+" 종류")){
   if(!hit.text().contains(game)||!hit.text().contains(topic))continue;
   String url=destination(hit);
   if(!Web.safe(url))continue;
   if(++checked>3)break;
   try{
    Page index=categoryIndex(Web.doc(url),game,topic);
    if(index!=null)return index;
   }catch(Exception ignored){}
  }
  return null;
 }
 // Require the purchase column and an independent statement in the article to agree.
 static Page coinPrice(Document doc,String game,String topic)throws JSONException{
  String[] title=doc.title().split(" +[-–—] +",2);
  if(title.length!=2||!norm(title[0]).equals(norm(topic))||
     !norm(title[1]).replaceFirst("^공식","").equals(norm(game)+"위키"))return null;
  Pattern gold=Pattern.compile("금화 +([1-9][0-9]{0,5})닢");
  String price="",resale="";
  for(Element row:doc.select("tr")){
   Elements cells=row.children();
   if(cells.size()!=2||!norm(cells.first().text()).equals("구매가판매가"))continue;
   Elements values=cells.last().select("span[title]");
   if(values.size()!=2)return null;
   Element first=values.first(),second=values.last();
   if(!cells.last().text().replaceAll("[\\s\\u00a0]","").equals(
      (first.text()+"/"+second.text()).replaceAll("[\\s\\u00a0]","")))return null;
   java.util.regex.Matcher amount=gold.matcher(first.attr("title")),sale=gold.matcher(second.attr("title"));
   if(!amount.matches()||!first.ownText().trim().equals(amount.group(1))||
      !sale.matches()||!second.ownText().trim().equals(sale.group(1))||
      !price.isEmpty()&&(!price.equals(amount.group(1))||!resale.equals(sale.group(1))))return null;
   resale=sale.group(1);
   price=amount.group(1);
  }
  if(price.isEmpty())return null;
  for(Element p:doc.select("p")){
   if(p.closest("table")!=null||!norm(p.text()).startsWith(norm(topic)))continue;
   for(Element span:p.select("span[title]")){
    if(!span.attr("title").equals("금화 "+price+"닢"))continue;
    Node next=span.nextSibling();
    if(next==null||!next.toString().matches("(?s)^ *(?:으)?로 *구매할 *수 *있.*"))continue;
    String lead=p.text().split(Pattern.quote(span.text()),2)[0];
    java.util.regex.Matcher shop=Pattern.compile("([가-힣]{1,10}(?: +[가-힣]{1,10})?)으로부터 *$").matcher(lead);
    String vendor=shop.find()?shop.group(1):"";
    Page result=new Page(doc.location());
    result.facts.guide=new JSONObject().put("coinPrice",price).put("coinSale",resale).put("vendor",vendor);
    result.add(topic,"구매가 "+price+" 금화",result.url);
    return result;
   }
  }
  return null;
 }
 static Page query(String game,String q,String topic,String id)throws Exception{
  if(norm(game).length()<2||(norm(topic).length()<2&&!(topic.matches("[가-힣]")&&Evidence.raidEntry(q)))||topic.length()>80||game.length()>80||q.length()>140)return null;
  if(q.equals(topic+" 금화 구매가")){
   int seen=0;
   for(Element link:indexLinks(game+" "+topic)){
    if(!norm(link.text().split(" +[-–—] +",2)[0]).equals(norm(topic))||!norm(link.text()).contains(norm(game)))continue;
    String url=destination(link);
    if(!Web.safe(url))continue;
    if(++seen>3)break;
    try{
     Page page=coinPrice(Web.doc(url),game,topic);
     if(page!=null)return page;
    }catch(java.io.IOException ignored){if(Thread.currentThread().isInterrupted())return null;}
   }
   return null;
  }
  if(q.equals(topic+" 종류")){
   Page index=categorySearch(game,topic);
   if(index!=null)return index;
  }
  java.util.regex.Matcher rank=java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(topic)+" ([1-6])레벨 쿨타임").matcher(q);
  if(rank.matches()){
   int checked=0;
   for(Element link:weaponLinks(game+" "+topic)){
    if(!norm(link.text().split(" - ",2)[0]).equals(norm(Evidence.owner(topic)+game)))continue;
    String url=destination(link);
    if(!Web.safe(url)||++checked>2)break;
    Document doc=Web.doc(url);
    Page p=new Page(doc.location());
    p.facts.skillRank(doc,game,topic,Integer.parseInt(rank.group(1)));
    if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;return p;}
   }
   return null;
  }
  if(q.equals(topic+" 진화에 필요한 사탕")){
   int checked=0;
   for(Element a:weaponLinks(game.replace(" ","")+" "+topic+" 진화")){
    if(!norm(a.text()).contains(norm(topic+" 진화"))||!a.text().contains("사탕"))continue;
    String link=destination(a);
    if(!Web.safe(link))continue;
    if(++checked>2||Thread.currentThread().isInterrupted())break;
    try{
     Document doc=Web.doc(link);
     Page p=new Page(doc.location());
     p.facts.evolutionCost(doc,game,topic);
     if(p.facts.guide!=null){p.add(topic,doc.title(),p.url);p.score=300;return p;}
    }catch(java.io.IOException ignored){}
   }
   return null;
  }
  if(q.equals(topic+" 단차 비용"))return drawCost(game,q,topic);
  if(q.equals(topic+" 양손 필요 능력치")){
   Future<String[]> rule=readers.submit(()->gripRule(game));
   try{
    Page base=query(game,topic+" 필요 능력치",topic,id);
    if(base==null||base.facts.guide==null||!base.facts.guide.has("weaponType"))return null;
    JSONObject guide=base.facts.guide.put("twoHand",true);
    try{
     String[] match=rule.get(3,TimeUnit.SECONDS);
     if(match!=null&&Web.safe(match[1])){
      guide.put("gripFactor",match[0]).put("gripSource",Web.host(match[1]));
      base.add("양손 근력 보정",match[0]+"배",match[1]);
     }
    }catch(ExecutionException|TimeoutException unavailable){}
    return base;
   }finally{rule.cancel(true);}
  }
  if(q.equals(topic+" 무기 추천"))return koreanGuide(game,q,topic);
  if(q.equals(topic+" 진화 조합"))try{
   for(Element a:weaponLinks(game+" "+q)){
    if(!a.text().startsWith(game+" 무기 진화 "))continue;
    String url=destination(a);
    if(!Web.safe(url))continue;
    Document doc=Web.doc(url);
    if(!Web.host(doc.location()).equals(Web.host(url)))break;
    Page p=new Page(doc.location());
    p.facts.guide=Evidence.formulaGuide(doc,game,topic);
    if(p.facts.guide!=null){p.add(topic,q,p.url);p.score=300;return p;}
    break;
   }
  }catch(java.io.IOException ignored){if(Thread.currentThread().isInterrupted())return null;}
  boolean season=q.equals(topic+" 이번 시즌 인기 빌드 패시브");
  if(season||q.equals(topic+" 룬 순서")){
   try{
    Page ranked=rankedGuide(game,q,topic);
    if(ranked!=null)return ranked;
   }catch(java.io.IOException ignored){}
   if(season)return null;
  }
  if((Evidence.cooldown(q)||Evidence.duration(q))&&!Evidence.ability(topic).isEmpty()){
   String owner=Evidence.owner(topic);
   if(Evidence.cooldown(q)&&game.matches(".+ [0-9]{1,2}")&&Evidence.ability(topic).contains(" ")){
    try{
     for(Element link:weaponLinks(game+" "+topic)){
      if(!link.text().split(" - ",2)[0].equals(owner))continue;
      String url=destination(link);
      if(!Web.safe(url)||!Web.host(url).contains("wiki"))continue;
      Document doc=Web.doc(url);
      Page p=new Page(doc.location());
      p.facts.rankedCooldown(doc,game,topic);
      if(p.facts.guide!=null){p.add(topic,doc.title(),p.url);return p;}
      break;
     }
    }catch(java.io.IOException ignored){if(Thread.currentThread().isInterrupted())return null;}
   }
   try{
    Document results=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(game+" "+owner+" 나무위키"));
    int checked=0;
    for(Element link:results.select(".result:not(.result--ad) a.result__a")){
     if(!norm(link.text()).startsWith(norm(owner))||!norm(link.text()).contains(norm(game).replaceFirst("[0-9]+$","")))continue;
     String url=destination(link);
     if(!Web.safe(url)||++checked>2)break;
     Page page=article(Web.doc(url),game,topic,q,false);
     if(page.facts.guide!=null)return page;
    }
   }catch(java.io.IOException ignored){}
  }
  if(q.equals(topic+" 자연 회복 주기"))return recovery(game,topic);
  if(q.equals(topic+" 콜아웃 지도"))return calloutMap(game,topic);
  if(Evidence.raidEntry(q)&&q.startsWith(topic+" "))return raid(game,q,topic);
  if(q.endsWith(" 탄창 용량")||q.endsWith(" 재장전 시간"))return weaponStats(game,topic,q.endsWith(" 재장전 시간"));
  if(q.endsWith(" 구매 가격 탄창"))return catalogGuide(game,topic,true);
  if(q.endsWith(" 제작법 재료")){
   if(q.equals(topic+" 제작법 재료")&&topic.contains(" "))try{
    for(Element link:weaponLinks(game+" "+topic+" 제작법")){
     if(!link.text().startsWith(topic+" — "+game+" 제작법,"))continue;
     String url=destination(link);
     if(!Web.safe(url))continue;
     Document doc=Web.doc(url);
     Page page=new Page(doc.location());
     page.facts.sectionRecipe(doc,game,topic);
     if(page.facts.guide!=null){page.add(topic,q,page.url);return page;}
     break;
    }
   }catch(java.io.IOException unavailable){if(Thread.currentThread().isInterrupted())return null;}
   Page recipe=catalogGuide(game,topic,false);
   boolean batch=!q.equals(topic+" 제작법 재료");
   if(recipe!=null&&(!batch||recipe.facts.guide.has("yieldCount")))return recipe;
   if(topic.matches(".*[가-힣].*"))try{
    Page local=koreanGuide(game,q,topic);
    if(local!=null)return local;
   }catch(java.io.IOException ignored){}
   Page fallback=query(game,topic+" 제작 재료",topic,id);
   if(fallback!=null&&fallback.facts.guide!=null&&fallback.facts.guide.has("yieldCount"))return fallback;
   return !batch&&fallback!=null&&fallback.facts.ingredients.length()>0?fallback:null;
  }
  if(Evidence.fullGrowth(q)&&topic.matches(".*[가-힣].*"))try{
   Page totals=koreanGrowth(game,q,topic);
   if(totals!=null)return totals;
  }catch(java.io.IOException ignored){}
  CompletionService<Page> jobs=new ExecutorCompletionService<>(network);
  List<Future<Page>> tasks=new ArrayList<>();
  boolean focusedGuide=Evidence.structuredRequest(q);
  Future<String> classification=network.submit(()->focusedGuide?"":Evidence.genre(game));
  Future<Store> catalog=network.submit(()->focusedGuide||id.isEmpty()&&game.matches("[A-Z0-9]{2,5}")?new Store():store(game,id));
  boolean articleOnly=Evidence.focusedArticle(q)||Evidence.fullGrowth(q);
  if(!articleOnly)tasks.add(jobs.submit(()->wiki(game,topic,q,"wiki.gg")));
  if(Evidence.frames(q)&&Evidence.ability(topic).matches("[약중강] +[가-힣]{2,12}"))
   tasks.add(jobs.submit(()->translatedFrame(game,q,topic)));
  if(Evidence.frames(q)&&Evidence.owner(topic).matches("[가-힣]+")&&
     Evidence.normalAttack(Evidence.ability(topic)).equals(norm(Evidence.ability(topic))))
   tasks.add(jobs.submit(()->localFrameGuide(game,q,topic)));
  if(Evidence.draw(q)&&game.matches(".*[가-힣].*"))tasks.add(jobs.submit(()->localDrawGuide(game,q,topic)));
  if(Evidence.affinity(q)&&topic.matches(".*[가-힣].*"))tasks.add(jobs.submit(()->vulnerabilityGuide(game,q,topic)));
  tasks.add(jobs.submit(()->web(game,q,topic)));
  if((place(q)||gear(q))&&game.matches(".*[a-zA-Z].*")){
   String extra=topic+(place(q)?" location map":" best equipment build");
   tasks.add(jobs.submit(()->web(game,extra,topic)));
  }
  if(!articleOnly)tasks.add(jobs.submit(()->wiki(game,topic,q,"fandom.com")));
  tasks.add(jobs.submit(()->community(catalog.get(),q,topic)));
  tasks.add(jobs.submit(()->{
   Store s=catalog.get();
   return !s.title.isEmpty()&&!norm(s.title).equals(norm(game))?wiki(s.title,topic,q,"wiki.gg"):null;
  }));
  long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);
  List<Page> found=new ArrayList<>();
  try{
   for(int i=0;i<tasks.size();i++){
    Future<Page> done=jobs.poll(Math.max(0,until-System.nanoTime()),TimeUnit.NANOSECONDS);if(done==null)break;
    try{
     Page p=done.get();if(p==null||p.rows.isEmpty())continue;
     if(p.facts.guide!=null)return p;
     found.add(p);
     if(p.score>=135)until=Math.min(until,System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(2100));
    }catch(ExecutionException ignored){}
   }
   if(focusedGuide||Evidence.metric(q)||found.isEmpty())return null;
   found.sort((a,b)->b.score-a.score);
   Page best=found.get(0);
   for(Page more:found){
    if(best.facts.guide!=null||more==best||more.score<45||more.url.equals(best.url))continue;
    int i=0;for(String[] row:more.rows){if(++i>3)break;best.add(row[0],row[1],row[2]);}
    for(Visuals.Picture ph:more.photos)best.photo(ph);
   }
   best.rows.sort((a,b)->Integer.compare(relevance(b[0]+" "+b[1],q),relevance(a[0]+" "+a[1],q)));
   try{
    Store s=catalog.get(1400,TimeUnit.MILLISECONDS);
    best.context=s.description.substring(0,Math.min(360,s.description.length()));
    if(best.facts.guide==null&&!s.id.isEmpty()&&(norm(s.title).equals(norm(game))||id.equals(s.id)))best.photo(new Visuals.Picture(s.image,s.title+" · 게임 대표 이미지",s.url,"게임 대표 이미지",1));
   }catch(TimeoutException|ExecutionException ignored){}
   if((place(q)&&best.facts.conditions.length()==0)||Evidence.loot(q))best.facts.supplement(game,topic,q);
   try{best.facts.genre=classification.get(1,TimeUnit.SECONDS);}catch(Exception ignored){}
   return best;
  }finally{
   for(Future<Page> job:tasks)job.cancel(true);
   classification.cancel(true);catalog.cancel(true);
  }
 }
}
