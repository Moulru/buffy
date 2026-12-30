package app.sidekick.guide;
import org.jsoup.select.Elements;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import java.net.URLDecoder;
import org.json.*;
import org.jsoup.nodes.*;
import static app.sidekick.guide.Visuals.norm;

/** Accept only page-backed coordinates, map data and drop rates. Never execute remote code. */
final class Evidence {
 String x="",y="",gameAlias="",alias="",localURL="",pointSource="",rateSource="",genre="";
 final Map<String,String> translations=new LinkedHashMap<>();
 final Map<String,String> icons=new HashMap<>();
 final JSONArray rates=new JSONArray();
 JSONObject terrain;
 static final Pattern XY=Pattern.compile("(?<![.\\d])([−+-]?\\d{1,5})\\s*[,，]\\s*([−+-]?\\d{1,5})(?![.\\d%])");
 static boolean loot(String q){return q.toLowerCase(Locale.ROOT).matches(".*(드랍|드롭|보상|전리품|drop|loot).*");}
 static String name(String block,String local){
  if(local.matches("[a-zA-Z0-9 ':-]+"))return local;
  Matcher m=Pattern.compile(Pattern.quote(local)+"\\s*[(（]([A-Za-z][A-Za-z0-9' -]{1,44})[,，)）]").matcher(block);
  return m.find()?m.group(1).trim():"";
 }
 static String key(String v){return norm(v.replaceAll("(?i)\\s*\\((?:unidentified|variant \\d+)\\)|\\s+\\d+ \\d+$",""));}
 void inspect(Document d,String game,String topic,String q){
  String body=d.body().text();
  if(!norm(d.title()+" "+d.select("h1").text()).contains(norm(topic)))return;
  gameAlias=name(body,game);alias=name(body,topic);
  if(Research.place(q)){
   Map<String,Integer> counts=new LinkedHashMap<>();
   for(Element el:d.select("main p,article p,.entry-content p,.contents_style p,article tr,main tr")){
    String line=el.text().replace('−','-');
    if(!line.matches("(?i).*(좌표|위치|서식|출현|spawn|location|coordinates?).*"))continue;
    Matcher m=XY.matcher(line);
    while(m.find()){
     String k=m.group(1)+","+m.group(2);
     counts.put(k,counts.getOrDefault(k,0)+(norm(line).contains(norm(topic))?2:1));
    }
   }
   int high=0;
   for(Map.Entry<String,Integer> e:counts.entrySet())if(e.getValue()>high){
    high=e.getValue();String[] xy=e.getKey().split(",");x=xy[0];y=xy[1];
   }
   if(!x.isEmpty())pointSource=d.location();
  }
  if(!loot(q))return;
  Element h=d.selectFirst("h1");
  if(h!=null&&norm(h.text()).contains(norm(topic))&&h.nextElementSibling()!=null){
   String other=h.nextElementSibling().text().split("[,，(]")[0].trim();
   if(other.matches("[A-Z][a-zA-Z' -]{2,35}")&&alias.isEmpty())alias=other;
  }
  for(Element row:d.select("main li,main tr,article li,article tr")){
   Element parent=row.closest("section,table");
   if(parent==null||!parent.select("h2,h3,caption,thead").text().matches("(?i).*(드랍|드롭|보상|drops|loot).*"))continue;
   if(row.text().length()>160||row.select("li").size()>1)continue;
   String ko="",en="";
   for(Element col:row.select("span,td,a")){
    String t=col.text();
    if(t.length()>65||t.length()<2)continue;
    if(ko.isEmpty()&&t.matches("[가-힣0-9 ·'-]+"))ko=t;
    if(en.isEmpty()&&t.matches("[A-Z][A-Za-z0-9 :’'()_-]+"))en=t;
   }
   if(!ko.isEmpty()&&!en.isEmpty()){
    translations.put(key(en),ko);
    Element img=row.selectFirst("img[src]");
    if(img!=null&&Visuals.usable(img.absUrl("src")))icons.put(key(en),img.absUrl("src"));
   }
  }
  if(!translations.isEmpty())localURL=d.location();
  readRates(d,topic);
 }
 void readRates(Document d,String subject){
  if(!norm(d.title()+" "+d.select("h1").text()).contains(norm(subject)))return;
  if(!d.text().matches("(?i).*(drop|loot|드랍|드롭|전리품).*"))return;
  String heading="";
  for(Element el:d.select("h2,h3,table")){
   if(!el.tagName().equals("table")){heading=el.text();continue;}
   Element first=el.selectFirst("tr");if(first==null)continue;
   int a=-1,b=-1;
   for(int i=0;i<first.childrenSize();i++){
    String col=norm(first.child(i).text());
    if(col.matches(".*(item|reward|아이템|품목|보상|물품).*"))a=i;
    if(col.matches(".*(chance|droprate|probability|확률|드랍률|드롭률).*"))b=i;
   }
   if(a<0||b<0||a==b)continue;
   int group=heading.matches("(?i).*(guaranteed|확정|보장).*")?1:heading.matches("(?i).*(additional|extra|추가).*")?2:0;
   for(Element row:el.select("tr")){
    if(row.childrenSize()<=Math.max(a,b))continue;
    String item=row.child(a).text(),rate=row.child(b).text().trim();
    if(item.isEmpty()||item.length()>85||!rate.matches("(?:100|[0-9]{1,2})(?:\\.\\d+)?%")||Double.parseDouble(rate.replace("%",""))>100)continue;
    if(rates.length()<60)rates.put(new JSONArray(Arrays.asList(item,rate,group)));
   }
  }
  if(rates.length()>0)rateSource=d.location();
 }
 static JSONObject object(String text,String key)throws Exception{
  int i=text.indexOf("\""+key+"\":{");
  if(i<0)return null;
  int start=i+key.length()+3;
  return new JSONObject(new JSONTokener(text.substring(start,Math.min(start+60000,text.length()))));
 }
 void readMap(Document d,String subject)throws Exception{
  if(!norm(d.title()+" "+d.select("h1").text()).contains(norm(subject)))return;
  Matcher pairs=XY.matcher(d.body().text());boolean same=false;
  while(pairs.find())if(x.equals(pairs.group(1))&&y.equals(pairs.group(2)))same=true;
  if(!same)return;
  for(Element script:d.select("script")){
   String s=script.data().replace("\\\"","\"");
   if(!s.contains("\"worldMin\"")||!s.contains("\"markers\""))continue;
   JSONObject map=object(s,"map");if(map==null||!map.has("markers")||!map.has("config"))continue;
   JSONArray markers=map.getJSONArray("markers");
   if(markers.length()!=1)continue;
   JSONObject pin=markers.getJSONObject(0).getJSONObject("world");
   JSONObject config=map.getJSONObject("config"),meta=config.getJSONObject("meta");
   JSONObject min=meta.getJSONObject("worldMin"),max=meta.getJSONObject("worldMax");
   // A north/east world coordinate frame is mapped to column/right, row/down.
   double u=(pin.getDouble("y")-min.getDouble("y"))/(max.getDouble("y")-min.getDouble("y"));
   double v=(max.getDouble("x")-pin.getDouble("x"))/(max.getDouble("x")-min.getDouble("x"));
   String base=config.getString("tilesBase");
   int zoom=Math.min(meta.getInt("tileMaxZoom"),7);
   if(!Web.safe(base)||zoom<1||!(u>0&&v>0&&u<1&&v<1))continue;
   boolean layout=false;
   for(Element tile:d.select("img[src]"))if(tile.absUrl("src").startsWith(base+"/")&&tile.absUrl("src").matches(".*/[0-9]+/[0-9]+_[0-9]+\\.webp.*")){layout=true;break;}
   if(!layout)continue;
   terrain=new JSONObject().put("u",u).put("v",v).put("base",base).put("zoom",zoom).put("url",d.location());
   return;
  }
 }
 JSONArray ingredients=new JSONArray(),conditions=new JSONArray();
 void fields(Element root,String q){
  if(q.matches("(?i).*(제작|재료|조합|레시피|craft|recipe).*")){
   String heading="";
   Pattern amount=Pattern.compile("^(.{1,32}?)\\s*(?:[×xX*]\\s*(\\d{1,5})\\s*개?|(\\d{1,5})\\s*개)$");
   for(Element block:root.select("h2,h3,h4,ul,ol")){
    if(block.tagName().startsWith("h")){heading=block.text();continue;}
    if(!heading.matches("(?i).*(재료|조합법|레시피|ingredients|recipe).*")||block.childrenSize()>6)continue;
    JSONArray items=new JSONArray();
    for(Element item:block.children()){
     Matcher m=amount.matcher(item.text());
     if(!m.matches())break;
     items.put(new JSONArray(Arrays.asList(m.group(1).trim(),m.group(2)==null?m.group(3):m.group(2))));
    }
    if(items.length()>=2&&items.length()==block.childrenSize()){ingredients=items;return;}
   }
  }
  if(!Research.place(q))return;
  for(Element table:root.select("table")){
   JSONArray fields=new JSONArray();boolean where=false,when=false;
   for(Element row:table.select("tr")){
    if(row.childrenSize()!=2||!row.select("table").isEmpty())continue;
    String k=norm(row.child(0).text());
    if(!k.matches("위치|장소|서식지|출현장소|시간대?|계절|날씨|출현시간|시즌|조건|선행조건|그림자|전제조건|필요조건|필요낚시레벨|크기"))continue;
    Element cell=row.child(1).clone();cell.select("p").before(" │ ");cell.select("br").before(" ");
    String v=cell.text().replaceFirst("^│ *","");
    if(v.isEmpty()||v.length()>95)continue;
    if(k.equals("필요낚시레벨"))k="낚시 레벨";
    if(k.contains("시간"))v=clockRange(v);
    where|=k.matches("위치|장소|서식지|출현장소");when|=k.contains("시간")||k.equals("계절");
    fields.put(new JSONArray(Arrays.asList(k,v)));
   }
   if(where&&when&&fields.length()>=3&&fields.length()<=5){conditions=fields;return;}
  }
 }
 static final Pattern transition=Pattern.compile("(\\d{1,3})(성|강|단계|레벨)\\s+(\\d{1,3})\\2\\s+성공 확률$");
 static final Pattern damage=Pattern.compile("(머리|몸통|다리) 피해량$");
 static boolean metric(String q){return transition.matcher(q).find()||damage.matcher(q).find();}
 static String searchTerms(String q){
  return damage.matcher(q).replaceFirst("피해량");
 }
 static int column(List<String> labels,String name){
  int i=labels.indexOf(name);
  return i==labels.lastIndexOf(name)?i:-1;
 }
 void metrics(Document d,String q,String topic)throws Exception{
  Matcher change=transition.matcher(q),hit=damage.matcher(q);
  boolean upgrade=change.find();
  if(!upgrade&&!hit.find())return;
  String title=norm(d.title());
  if(!title.contains(norm(topic)))return;
  for(Element table:d.select("table")){
   Element head=table.selectFirst("tr");if(head==null||head.childrenSize()<4)continue;
   List<String> labels=new ArrayList<>();
   for(Element cell:head.children())labels.add(norm(cell.text()).replaceFirst("확률$",""));
   String[] names=upgrade?new String[]{"성공","유지","파괴"}:new String[]{"머리","몸통","다리"};
   if(!labels.get(0).matches(upgrade?"강화구간|강화단계|단계|구간":"거리|사거리|거리구간|거리m|사거리m"))continue;
   int[] at={column(labels,names[0]),column(labels,names[1]),column(labels,names[2])};
   if(Math.min(at[0],Math.min(at[1],at[2]))<1)continue;
   JSONArray rows=new JSONArray();
   String range=upgrade?Pattern.quote(change.group(1))+change.group(2)+"?(?:→|->|⇒)"+Pattern.quote(change.group(3))+change.group(2):"(?i)\\d+(?:[.]\\d+)?m?(?:~|–|-|〜)\\d+(?:[.]\\d+)?m";
   boolean invalid=false;
   for(Element row:table.select("tr")){
    if(row==head||row.childrenSize()==0)continue;
    String interval=row.child(0).text().replaceAll("\\s+","");
    if(!upgrade&&labels.get(0).endsWith("m")&&!interval.endsWith("m"))interval+="m";
    if(!upgrade)interval=interval.replaceAll("[–〜-]","~");
    if(!interval.matches(range)){if(!upgrade)invalid=true;continue;}
    if(row.childrenSize()!=labels.size()){invalid=true;break;}
    JSONArray cells=new JSONArray().put(upgrade?row.child(0).text():interval);double sum=0;
    for(int index:at){
     Element valueCell=row.child(index).clone();
     if(!upgrade)for(Element sub:valueCell.select("small"))if(sub.text().matches("^[0-9]+발.*ms$"))sub.remove();
     String value=valueCell.text().replace(" ","");
     if(!value.matches(upgrade?"\\d{1,3}(?:[.]\\d+)?%":"\\d{1,5}(?:[.]\\d+)?")){invalid=true;break;}
     sum+=Double.parseDouble(value.replace("%",""));cells.put(value);
    }
    if(invalid||upgrade&&Math.abs(sum-100)>.02){invalid=true;break;}
    rows.put(cells);
   }
   if(invalid||rows.length()<1||rows.length()>(upgrade?1:4))continue;
   String image="",context="",note="";
   if(upgrade){
    for(Element r:d.select("tr"))if(r.childrenSize()==2&&norm(r.child(0).text()).matches("계산대상|적용대상|적용기준")&&r.child(1).text().length()<55){context=r.child(1).text();break;}
    for(Element p:d.select("p")){
     String line=p.text().split("(?<=다[.]) ")[0];
     if(line.length()<=75&&line.matches(".*(방지|보호).*성공 확률.*")){note=line;break;}
    }
   }else{
    Matcher patch=Pattern.compile("패치\\s*\\d+(?:\\.\\d+)+").matcher(d.title());
    if(patch.find())context=patch.group();
    else for(Element option:d.select("select[name*=patch] option[selected]")){
     Matcher v=Pattern.compile("\\d+[.]\\d+").matcher(option.text());
     if(v.find()){context="패치 "+v.group();break;}
    }
    Element h=d.selectFirst("h1");
    if(h==null||!norm(h.text()).startsWith(norm(topic)))continue;
    for(Element img:d.select("main img[alt][width]")){
     String url=img.absUrl("src");
     if(!img.attr("width").matches("[4-9]\\d\\d|1\\d{3}")||!Visuals.usable(url))continue;
     String slug=d.location().replaceAll("/+$","").replaceAll(".*/","");
     if(norm(img.attr("alt")).startsWith(norm(topic))||slug.matches("[a-zA-Z-]{3,40}")&&norm(img.attr("alt")).startsWith(norm(slug))){image=url;break;}
    }
   }
   guide=new JSONObject().put("metrics",rows).put("labels",new JSONArray(Arrays.asList(names)))
    .put("target",upgrade?0:Arrays.asList(names).indexOf(hit.group(1))).put("upgrade",upgrade)
    .put("context",context).put("note",note).put("image",image);
   return;
  }
 }
 static final Pattern materialType=Pattern.compile("(승급|돌파|각성|진화|한계돌파|강화|승격|초월)\\s*(?:재료|소재)$");
 // Require a named subject in both the article introduction and the weakness line.
 static JSONObject articleWeakness(Document d,String game,String topic)throws JSONException{
  if(norm(game).length()<2||!d.title().contains(topic)||!d.title().contains("공략")||
     d.title().matches(".*(비교|모음|목록).*"))return null;
  String name=Pattern.quote(topic);
  Pattern intro=Pattern.compile("^(?:이번에는 |오늘은 )?"+Pattern.quote(game)+
    " *의 (?:간판 |대표 )?(?:몬스터|보스) *[“\"]? *"+name+" *[”\"]? *(?:을|를) *공략.*");
  Pattern line=Pattern.compile("^[▲•]? *"+name+" *(?:은|는) ([가-힣, ]{1,40})(?:이|가) 약점이며 "+
    "([가-힣]{1,5}) *(?:와|과) *([가-힣]{1,5}) 속성에 약(?:하며|합니다|하다)(?: [가-힣 ]{1,50})?[.]?$");
  boolean identified=false;
  String elements=null,parts=null;
  for(Element e:d.select("div,p,li")){
   if(e.childrenSize()>0&&e.select("div,p,li").size()>1)continue;
   String text=e.text();
   if(text.length()>150)continue;
   if(intro.matcher(text).matches()){identified=true;continue;}
   if(!identified||!text.contains(topic)||!text.contains("속성"))continue;
   Matcher m=line.matcher(text);
   if(!m.matches()||elements!=null||text.matches(".*(아니|않|과거|이전|변경|제외).*"))return null;
   parts=m.group(1);
   elements=m.group(2)+" · "+m.group(3);
  }
  if(elements==null)return null;
  return new JSONObject().put("weakness",elements).put("unranked",true)
    .put("defenses",new JSONObject().put("약점 속성",elements).put("약점 부위",parts));
 }
 // Keep a boss profile separate from a roster. Roster rows must carry their own name.
 static JSONObject vulnerability(Document d,String game,String topic)throws JSONException{
  if(norm(topic).length()<2||sequel(d.title(),game))return null;
  boolean direct=Research.belongs(d,game);
  boolean listed=false;
  for(String s:d.select("meta[name=keywords]").attr("content").split(",")){
   if(sequel(s,game))return null;
   if(norm(s).equals(norm(game)))listed=true;
  }
  JSONObject article=articleWeakness(d,game,topic);
  if(article!=null)return article;
  if(!direct&&!listed)return null;
  Pattern row=Pattern.compile(Pattern.quote(topic)+" *(?:[(][가-힣 ]{1,12}[)] *)?[-:：] *([가-힣]{1,5}속성) +(취약|조금 *취약) *[(]([1-9][0-9]?%)[)]");
  Set<String> values=new HashSet<>();
  for(Element e:d.select("b,strong,li,p,tr")){
   Matcher m=row.matcher(e.text());
   if(m.matches())values.add(m.group(1)+" "+m.group(2)+" "+m.group(3));
   else if(e.text().startsWith(topic+" ")&&e.text().contains("취약 없음")&&e.text().length()<50)return null;
  }
  if(values.size()>1)return null;
  if(!values.isEmpty())return new JSONObject().put("weakness",values.iterator().next()).put("roster",true);
  String title=d.title().split(" +[:|] +")[0].trim();
  if(!direct||!title.endsWith(" "+topic)||!norm(title).contains(norm(game))||title.matches(".*(?:비교|모음|[&/]).*"))return null;
  Pattern item=Pattern.compile("(약점|내성|면역) *[:：] *([가-힣]{1,8}(?: [가-힣]{1,6})?(?:, *[가-힣]{1,8}(?: [가-힣]{1,6})?){0,7})");
  JSONObject found=null;
  for(Element list:d.select("ul,ol")){
   JSONObject group=new JSONObject();
   for(Element line:list.children()){
    Matcher m=item.matcher(line.text());
    if(!m.matches())continue;
    if(group.has(m.group(1)))return null;
    group.put(m.group(1),m.group(2));
   }
   if(!group.has("약점")||group.length()<2||group.getString("약점").matches(".*(불명|없음|미확인|무효).*"))continue;
   if(found!=null)return null;
   Set<String> unique=new HashSet<>();
   for(String field:new String[]{"약점","내성","면역"})if(group.has(field))
    for(String name:group.getString(field).split(", *"))if(!unique.add(norm(name)))return null;
   found=new JSONObject().put("weakness",group.getString("약점")).put("defenses",group);
  }
  return found;
 }
 static boolean affinity(String q){return norm(q).matches(".*(약점속성|속성약점|약점원소|원소약점)$");}
 static boolean needsStats(String q){return q.endsWith("필요 능력치");}
 static boolean duration(String q){return q.endsWith(" 지속 시간");}
 static boolean cooldown(String q){return q.endsWith("쿨타임");}
 static String owner(String subject){return subject.split(" ",2)[0];}
 static String ability(String subject){return subject.substring(owner(subject).length()).trim();}
 static boolean skillPage(Document d,String game,String subject){
  String skill=ability(subject),title=norm(d.title());
  if(skill.isEmpty()||!title.startsWith(norm(owner(subject))))return false;
  if(title.matches(".*"+Pattern.quote(norm(game))+"[0-9].*"))return false;
  if(title.contains(norm(game)))return true;
  String family=norm(game).replaceFirst("[0-9]+$","");
  if(family.length()<2||!title.contains(family)||family.equals(norm(game)))return false;
  // A dated roster entry may establish that the character debuted in this edition.
  for(Element li:d.select("li")){
   String entry=norm(li.text());
   if(entry.matches("[0-9]{4}년[0-9]{1,2}월[0-9]{1,2}일"+Pattern.quote(norm(game)+norm(owner(subject)))+"추가"))return true;
  }
  boolean here=false;
  for(Element part:d.select("h2,h3,h4,h5,li")){
   if(part.tagName().startsWith("h"))here=norm(part.text()).contains(norm(skill));
   else if(here&&norm(part.text()).contains(norm(game)))return true;
  }
  return false;
 }
 void skillDuration(Document d,String game,String subject)throws JSONException{
  String skill=ability(subject),title=norm(d.title()),edition=norm(game);
  if(skill.isEmpty()||!norm(d.title().split("[(（|/]",2)[0]).equals(norm(owner(subject)))||edition.length()<2)return;
  String family=edition.replaceFirst("[0-9]+$","");
  boolean numbered=!family.equals(edition);
  if(family.length()<2||!title.contains(family))return;
  Matcher version=Pattern.compile(Pattern.quote(family)+"[0-9]+").matcher(title);
  while(version.find())if(!version.group().equals(edition))return;
  JSONObject result=null;
  Elements blocks=d.select("h2,h3,h4,h5,table,.wiki-paragraph");
  for(int i=0;i<blocks.size();i++){
   Element h=blocks.get(i);
   if(!h.tagName().matches("h[2-5]"))continue;
   String label=h.text().replace("[편집]","").replaceFirst("^([0-9.]+ *)?([A-Z] *- *)?","").replaceFirst("[(（].*$","").trim();
   if(!norm(label).equals(norm(skill)))continue;
   Element table=null;
   boolean editionMatch=!numbered||title.contains(edition);
   Pattern season=Pattern.compile(Pattern.quote(game)+" +[0-9]{1,3}시즌");
   for(int j=i+1;j<blocks.size();j++){
    Element part=blocks.get(j);
    if(part.tagName().matches("h[2-5]"))break;
    if(table==null&&part.tagName().equals("table")&&part.select("strong,b").text().contains("지속"))table=part;
    if(!editionMatch&&part.hasClass("wiki-paragraph")&&season.matcher(part.text()).find())editionMatch=true;
   }
   if(!editionMatch||table==null)continue;
   String cast="",seconds="",limit="";
   for(Element field:table.select("strong,b")){
    if(field.closest("table")!=table||!(field.nextSibling() instanceof TextNode))continue;
    String key=norm(field.text()),value=((TextNode)field.nextSibling()).text().replaceFirst("^ *[:：] *","").trim();
    if(key.equals("시전시간")&&value.matches("시전 [0-9.]+초, 회복 [0-9.]+초"))cast=value;
    if(!key.equals("지속시간"))continue;
    Matcher m=Pattern.compile("([0-9]{1,3}(?:[.][0-9]+)?초)(?: [(]최대 공격 횟수 ([0-9]{1,3}회)[)])?").matcher(value);
    if(!seconds.isEmpty()||!m.matches())return;
    seconds=m.group(1);limit=m.group(2);
   }
   if(seconds.isEmpty())continue;
   if(result!=null)return;
   result=new JSONObject().put("effectTime",seconds).put("cast",cast).put("hitLimit",limit);
  }
  guide=result;
 }
 void skill(Document d,String game,String subject)throws Exception{
  String skill=ability(subject);
  if(!skillPage(d,game,subject))return;
  boolean here=false;
  for(Element block:d.select("h2,h3,h4,h5,table,strong,b")){
   if(block.tagName().matches("strong|b")){
    if(!here)continue;
    Matcher inline=Pattern.compile("^(?:재사용 *대기시간|쿨타임) *([0-9]{1,3}(?:[.][0-9]+)?초)$").matcher(block.text());
    if(!inline.matches())continue;
    Element box=block.parent();
    for(int level=0;box!=null&&level<7&&box.text().length()<650;level++,box=box.parent()){
     Element icon=box.selectFirst("img[alt][src]");
     if(icon==null||!norm(icon.attr("alt")).endsWith(norm(skill)))continue;
     String photo=icon.absUrl("src");
     guide=new JSONObject().put("seconds",inline.group(1)).put("image",Visuals.usable(photo)?photo:"");
     return;
    }
    continue;
   }
   if(!block.tagName().equals("table")){
    String text=block.text().replace("[편집]","").replaceFirst("[(（].*$","").trim();
    here=norm(text).endsWith(norm(skill))&&!text.matches(".*(패치|변경|과거|역사|삭제).*");
    continue;
   }
   if(!here)continue;
   String seconds="",duration="",cast="";
   for(Element field:block.select("strong,b")){
    if(field.closest("table")!=block)continue;
    String label=norm(field.text());
    if(!(field.nextSibling() instanceof TextNode))continue;
    String value=((TextNode)field.nextSibling()).text().replaceFirst("^\\s*[:：]\\s*","").trim();
    if(label.matches("재사용대기시간|쿨타임")&&value.matches("[0-9]{1,3}(?:[.][0-9]+)?\\s*초"))seconds=value;
    if(label.matches("지속시간|시전시간")&&value.contains("초")&&value.length()<75&&!value.matches(".*(증가|감소|변경).*")){
     if(label.equals("지속시간"))duration=value;else cast=value;
    }
   }
   if(seconds.isEmpty())continue;
   String image="",desc="";
   Element icon=block.selectFirst("img[src]"),first=block.selectFirst("tr");
   if(icon!=null&&Visuals.usable(icon.absUrl("src")))image=icon.absUrl("src");
   if(first!=null&&first.text().length()<66&&first.text().matches(".*[가-힣].*")&&!first.text().contains("대기"))desc=first.text();
   guide=new JSONObject().put("seconds",seconds).put("cast",cast).put("duration",duration).put("description",desc).put("image",image);
   return;
  }
 }
 static boolean gripTitle(String title,String game){
  String name=norm(game),heading=norm(title);
  return name.length()>=2&&heading.startsWith(name)&&heading.substring(name.length()).matches("(?:장비)?무기(?:양손.*|$|나무위키)");
 }
 static String gripFactor(Document d,String game){
  if(!gripTitle(d.title(),game))return "";
  Matcher m=Pattern.compile("양손(?:으로|잡기|잡기할경우)(?:무기를)?(?:잡는다면|할경우|잡으면|들면)?(?:현재|그시점에만)?근력(?:수치가|스탯을|이|을)?([1-3][.][0-9]{1,2})배(?:로증가|강화|로계산)(?!하지않|하지못|되지않|되지못|하지는않)").matcher(d.body().text().replaceAll("\\s+",""));
  String factor="";
  while(m.find()){
   if(!factor.isEmpty()&&!factor.equals(m.group(1)))return "";
   factor=m.group(1);
  }
  return factor;
 }
 // Read adjacent header/value rows only in the requested item's section.
 boolean itemRequirements(Document d,String game,String subject)throws JSONException{
  String title=d.title().split(" [-|–] ")[0];
  if(!norm(title.split("/")[0]).equals(norm(game)))return false;
  boolean active=false;
  String image="",ability="",type="";
  for(Element el:d.select("h2,h3,h4,h5,img,table")){
   if(el.tagName().startsWith("h")){
    if(active)break;
    active=norm(el.text().replaceFirst("^[0-9. ]+","").replaceFirst("\\[.*$","")).equals(norm(subject));
    continue;
   }
   if(!active)continue;
   if(el.tagName().equals("img")){
    if(image.isEmpty()&&type.isEmpty()&&Visuals.usable(el.absUrl("src")))image=el.absUrl("src");
    continue;
   }
   List<Element> rows=el.select("tr");
   for(int i=0;i<rows.size();i++){
    Element row=rows.get(i);
    if(row.closest("table")!=el)continue;
    for(int j=0;j+1<row.childrenSize();j+=2){
     String label=norm(row.child(j).text()),val=row.child(j+1).text();
     if(val.length()>24)continue;
     if(label.equals("전투기술"))ability=val;
     if(label.equals("무기유형"))type=val;
    }
    if(i+2>=rows.size()||row.childrenSize()!=1||!norm(row.text()).matches("(무기|장비)?(착용)?(필요|요구)(능력치|스탯)"))continue;
    Element names=rows.get(i+1),values=rows.get(i+2);
    int n=names.childrenSize();
    if(n<2||n>7||n!=values.childrenSize()||names.closest("table")!=el||values.closest("table")!=el)return false;
    JSONArray stats=new JSONArray();
    Set<String> seen=new HashSet<>();
    for(int k=0;k<n;k++){
     String name=names.child(k).text(),value=values.child(k).text();
     if(!name.matches("[가-힣]{1,6}")||!seen.add(name))return false;
     if(value.matches("[-—]|없음|0"))continue;
     if(!value.matches("[1-9][0-9]{0,2}"))return false;
     stats.put(pair(name,value));
    }
    if(stats.length()==0)return false;
    guide=new JSONObject().put("requirements",stats).put("image",image)
      .put("condition","착용 요구 능력치").put("weaponType",type).put("technique",ability);
    return true;
   }
  }
  return false;
 }
 void requirements(Document d,String subject)throws Exception{
  String key=norm(subject),location="",context="",recent="";
  for(Element e:d.select("p,h2,h3,h4,table")){
   if(!e.tagName().equals("table")){
    String line=e.text();
    if(line.length()<100&&line.matches(".*(요구|필요|착용).*(스탯|능력치).*")){context=line;recent="";}
    else if(line.length()<85&&line.contains("기준"))recent=line;
    else if(e.tagName().startsWith("h")){context="";recent="";}
    continue;
   }
   Element header=e.selectFirst("tr");if(header==null)continue;
   for(Element row:e.select("tr")){
    if(row.childrenSize()==2&&norm(row.child(0).text()).matches(Pattern.quote(key)+"(위치|입수처|획득처|획득방법)")&&row.child(1).text().length()<65)
     location=row.child(1).text();
   }
   if(context.isEmpty()||header.childrenSize()<3||header.childrenSize()>7||!norm(header.child(0).text()).matches("무기명?|이름|장비명?|아이템명?"))continue;
   for(Element row:e.select("tbody tr")){
    if(row.childrenSize()!=header.childrenSize()||!norm(row.child(0).text()).equals(key))continue;
    JSONArray stats=new JSONArray();boolean valid=true;
    for(int i=1;i<header.childrenSize();i++){
     String label=header.child(i).text(),v=row.child(i).text();
     if(v.matches("요구 없음|없음|[-—]"))continue;
     if(!v.matches("\\d{1,3}")||!label.matches("[가-힣]{1,6}")||label.matches("공격력|방어력|가격|무게|등급")){valid=false;break;}
     stats.put(new JSONArray(Arrays.asList(label,v)));
    }
    if(valid&&stats.length()>=2){
     guide=new JSONObject().put("requirements",stats).put("location",location).put("condition",recent);
     return;
    }
   }
  }
 }
 static final Pattern gateIntent=Pattern.compile(" (노말|노멀|하드|싱글|일반|어려움|헬|익스트림) 관문별 골드$");
 static boolean gates(String q){return gateIntent.matcher(q).find();}
 static boolean fullGrowth(String q){return q.endsWith(" 전체 돌파 재료")||q.endsWith(" 전체 승급 재료");}
 // Use only labeled character totals or explicit additional costs per consecutive stage.
 void progression(Document d,String game,String topic,String q)throws JSONException{
  Matcher type=materialType.matcher(q);
  if(!type.find()||!type.group(1).matches("승급|돌파")||sequel(d.title(),game)||
     !norm(d.title()).contains(norm(topic))||!norm(d.select("h1").text()).contains(norm(topic)))return;
  boolean linked=Research.belongs(d,game);
  if(!linked)for(Element a:d.select("a[href] strong")){
   if(norm(a.text()).equals(norm(game))&&d.location().startsWith(a.parent().absUrl("href"))){linked=true;break;}
  }
  if(!linked)return;
  String label=type.group(1),heading="";
  // Keep the ascension-only list separate from combined skill and level totals.
  if(norm(d.select("h1").text()).equals(norm(topic))){
   for(Element list:d.select("ul:has(img[alt])")){
    Element block=list.parent();
    if(block==null||block.childrenSize()!=1||block.previousElementSibling()==null)continue;
    Matcher range=Pattern.compile("^Lv[.]1 *→ *Lv[.]([1-9][0-9]{1,2}) *"+label+" 재료$").matcher(block.previousElementSibling().text());
    if(!range.matches()||list.childrenSize()<2||list.childrenSize()>10)continue;
    JSONArray totals=new JSONArray();
    Set<String> seen=new HashSet<>();
    for(Element item:list.children()){
     if(!item.tagName().equals("li")||item.select("img[alt]").size()!=1)return;
     String name=item.selectFirst("img[alt]").attr("alt").trim();
     if(name.length()>24||norm(name).isEmpty()||!seen.add(norm(name)))return;
     Matcher count=Pattern.compile("^"+Pattern.quote(name)+" *× *([1-9][0-9,]{0,10})$").matcher(item.text());
     if(!count.matches()||numberCell(count.group(1)).isEmpty())return;
     totals.put(pair(name,numberCell(count.group(1))));
    }
    String icon=d.select("meta[property=og:image]").attr("abs:content");
    boolean paired=d.select("img[alt][src]").stream().anyMatch(img->img.absUrl("src").equals(icon)&&norm(img.attr("alt")).equals(norm(topic)));
    guide=new JSONObject().put("supplies",totals).put("category",label).put("image",paired&&Visuals.usable(icon,true)?icon:"")
     .put("stageCount",0).put("scope","Lv.1 → "+range.group(1)+" · "+label+"만");
    return;
   }
  }
  boolean incremental=d.body().text().contains("각 단계의 추가 소모량");
  for(Element el:d.select("h2,h3,h4,table")){
   if(!el.tagName().equals("table")){heading=norm(el.text());continue;}
   List<Element> rows=el.select("tr");
   if(rows.isEmpty()||rows.size()>250||el.select("table").size()!=1)continue;
   String header=norm(rows.get(0).text());
   JSONArray totals=new JSONArray();
   int stages=0;
   if(heading.matches("(캐릭터)?"+label+"(재료|소재)")&&header.matches("재료(수량|개수)")){
    Set<String> seen=new HashSet<>();
    for(int i=1;i<rows.size();i++){
     Element row=rows.get(i);
     if(row.childrenSize()!=2)return;
     String name=row.child(0).text(),value=numberCell(row.child(1).text().replaceFirst(" *개$",""));
     if(value.isEmpty()||name.length()>24||norm(name).isEmpty()||!seen.add(norm(name)))return;
     totals.put(pair(name,value));
    }
   }else if(incremental&&header.equals("단계개방조건필요재료")){
    Map<String,Integer> counts=new LinkedHashMap<>();
    for(int i=1;i<rows.size();i++){
     Element row=rows.get(i);
     if(row.childrenSize()!=3)return;
     String level=norm(row.child(0).text());
     if(!level.matches("(돌파|승급)[0-9]+단계"))continue;
     if(!level.matches("(돌파|승급)"+(++stages)+"단계")||!norm(row.child(1).text()).matches("(돌파|승급)단계기준"))return;
     Element items=row.child(2);
     if(items.childrenSize()==1&&items.child(0).tagName().equals("div")&&items.ownText().isEmpty())items=items.child(0);
     if(items.childrenSize()==0||!items.ownText().isEmpty())return;
     Set<String> stage=new HashSet<>();
     for(Element item:items.children()){
      Matcher m=Pattern.compile("^(.{1,24}?) +([0-9,]+)개$").matcher(item.text());
      if(!m.matches()||m.group(1).matches(".*[0-9]개.*")||numberCell(m.group(2)).isEmpty()||!stage.add(norm(m.group(1))))return;
      String name=m.group(1);
      long sum=counts.getOrDefault(name,0)+(long)amount(m.group(2));
      if(sum>999999999)return;
      counts.put(name,(int)sum);
     }
    }
    if(stages<2)return;
    for(Map.Entry<String,Integer> entry:counts.entrySet())totals.put(pair(entry.getKey(),numberCell(entry.getValue().toString())));
   }else continue;
   if(totals.length()<2||totals.length()>10)return;
   String image="";
   Element icon=d.selectFirst("img[src*=/character/]");
   if(icon!=null&&norm(d.select("h1").text()).equals(norm(topic)))image=icon.absUrl("src");
   else if(d.select("h3").first()!=null&&norm(d.selectFirst("h3").text()).contains(norm(topic)))
    image=d.select("meta[property=og:image]").attr("abs:content");
   guide=new JSONObject().put("supplies",totals).put("category",label).put("image",Visuals.usable(image)?image:"")
    .put("stageCount",stages).put("scope",stages>0?"1~"+stages+"단계 합계 · 레벨업 제외":"캐릭터 재료표 · 특성 제외");
   return;
  }
 }
 static boolean attachment(String q){return q.endsWith(" 탄창 장탄수");}
 JSONObject magazineData;
 String magazineModel="";
 static final String modelNumber="[A-Z]{1,4}-?[0-9]{2,4}";
 static boolean magazineHeading(String title,String topic){
  if(!itemName(title,topic))return false;
  if(norm(title).startsWith(norm(topic)))return true;
  String label=title.split(" [-|–] ",2)[0];
  if(topic.matches(modelNumber))return label.matches("[A-Za-z]{2,18} "+Pattern.quote(topic));
  return label.matches("(?i)"+modelNumber+" "+Pattern.quote(topic)+"(?: .*)?");
 }
 void attachmentGuide(Document d,String game,String topic,String q)throws JSONException{
  String title=d.title(),key=norm(topic);
  if(key.length()<2||!magazineHeading(title,topic)||sequel(title,game))return;
  if(q.endsWith(" 기본 탄창 장탄수")&&exactTitle(title,topic)&&exactTitle(d.select("h1").text(),topic)
    &&inventoryPage(d,game,topic)){
   // Mixed edition tables alone cannot identify the base capacity.
   // Require an explicit prose value and never infer an extended tier.
   String count="",ammo="";
   Pattern plain=Pattern.compile("기본 *장탄수[가는:]? *([1-9][0-9]{0,2}) *발");
   Elements rows=d.select("tr:not(:has(table))");
   for(Element row:rows){
    Matcher base=plain.matcher(row.text());
    while(base.find()){
     if(!count.isEmpty()&&!count.equals(base.group(1)))return;
     count=base.group(1);
    }
   }
   if(!count.isEmpty()){
    for(Element row:rows){
     if(row.childrenSize()!=2||!norm(row.child(0).text()).equals("장탄수사용탄약"))continue;
     Matcher spec=Pattern.compile("([1-9][0-9]{0,2})(?:[/ (].{0,60})? +([0-9]{1,2}(?:[.][0-9]+)?mm)").matcher(row.child(1).text());
     if(!ammo.isEmpty()||!spec.matches()||!count.equals(spec.group(1)))return;
     ammo=spec.group(2);
    }
    if(!ammo.isEmpty()){
     guide=new JSONObject().put("capacity",new JSONArray().put(Integer.parseInt(count)))
       .put("tiers",new JSONArray().put("기본")).put("selected",0).put("ammo",ammo);
     return;
    }
   }
  }
  if(q.endsWith(" 대용량 탄창 장탄수")){
   String label=title.split(" [-|–] ")[0];
   // Bind a localized name to a catalog model only on its own game-specific page.
   String localized=label.split("[(（]",2)[0].trim();
   if(localized.matches(Pattern.quote(topic)+" "+modelNumber)&&exactTitle(d.select("h1").text(),localized)
      &&inventoryPage(d,game,localized)){
    magazineModel=localized.substring(topic.length()+1);
    return;
   }
   if(!Research.belongs(d,game))return;
   if(topic.matches(modelNumber)&&label.matches("[A-Za-z]{2,18} "+Pattern.quote(topic)))key=norm(label);
   if(!norm(label).equals(key))return;
   JSONObject result=null;
   for(Element table:d.select("table:has(th:containsOwn(장탄수))")){
    Map<String,String> fields=new HashMap<>();
    for(Element th:table.select("th")){
     Element td=th.nextElementSibling();
     if(td!=null&&td.tagName().equals("td")&&fields.put(th.text(),td.text())!=null)return;
    }
    if(!key.equals(norm(fields.getOrDefault("이름",""))))continue;
    Matcher pair=Pattern.compile("일반 *: *([1-9][0-9]{0,2}) *발? *대용량 *: *([1-9][0-9]{0,2}) *발?").matcher(fields.getOrDefault("장탄수",""));
    if(result!=null||!pair.matches())return;
    int base=Integer.parseInt(pair.group(1)),extended=Integer.parseInt(pair.group(2));
    if(base>=extended)return;
    result=new JSONObject().put("capacity",new JSONArray().put(base).put(extended))
      .put("tiers",new JSONArray().put("기본").put("대용량")).put("selected",1);
    String ammo=fields.getOrDefault("탄약","");
    if(ammo.matches("[0-9.]+ *mm"))result.put("ammo",ammo);
    if(d.select("div.imgarea img[src]").size()==1){
     String image=d.selectFirst("div.imgarea img[src]").absUrl("src");
     if(Visuals.usable(image))result.put("image",image);
    }
   }
   guide=result;
   return;
  }
  String body=d.body().text(),name=d.select("h1").text();
  if(!magazineHeading(name,topic)||!body.contains("탄창"))return;
  Element list=d.selectFirst("h3:contains(탄창) + ul");
  // A single-wield label may qualify the secondary data table. Keep
  // the exact name, season and independent tier checks on the primary.
  if(list==null&&name.equals(topic+" (단일)")&&title.startsWith(name+" ")&&
     d.select("meta[name=description]").attr("content").startsWith(name+"의 "))name=topic;
  if(!norm(name).equals(key)&&!(name.matches(modelNumber+" "+Pattern.quote(topic))&&norm(title).startsWith(norm(name))))return;
  String prefix=game.split(" ")[0];
  if(prefix.length()<2||!norm(title).contains(norm(prefix))||sequel(title,prefix))return;
  Matcher season=Pattern.compile("시즌 *([1-9][0-9]{0,2})(?![0-9])").matcher(list!=null?title:body);
  if(!season.find())return;
  String version=season.group(1);
  if(list!=null){
   if(!body.contains("기준 시즌 "+version+" ·")||list.select("li").size()!=4)return;
  }else if(!norm(d.select("meta[name=description]").attr("content")).contains(norm(game))||
           !body.contains("데이터 기준 · 시즌 "+version+" "))return;
  String[] colors={"없음","흰","파랑","보라"},grades={"기본 · 파츠 없음","1 · 일반","2 · 희귀","3 · 에픽"};
  JSONArray values=new JSONArray();
  int previous=0;
  for(int i=0;i<4;i++){
   String digits=" *([1-9][0-9]{0,2}) *";
   Matcher count=list!=null?Pattern.compile("^"+digits+colors[i]+"$").matcher(list.select("li").get(i).text()):
     Pattern.compile(Pattern.quote(grades[i])+digits+"발").matcher(body);
   if(!count.find())return;
   int n=Integer.parseInt(count.group(1));
   if(n<=previous||count.find())return;
   values.put(n);
   previous=n;
  }
  magazineData=new JSONObject().put("catalogName",name).put("capacity",values).put("season",version).put("primary",list!=null);
 }
 static boolean shop(String q){return q.endsWith(" 상점 가격 구매")||q.endsWith(" 상점 가격 공격력")||q.endsWith(" 상점 가격 재사용");}
 JSONObject listing;
 void shopInfo(Document d,String game,String topic,String q)throws JSONException{
  String title=d.title(),desc=d.select("meta[name=description]").attr("content");
  if(!title.startsWith(topic)||!title.substring(topic.length()).matches("^[ :|—–-].*")||
     (title+" "+desc).matches("(?i).*(arena|아레나|전략적 팀|칼바람|모바일|구버전|패치 전|테스트 서버).*")||
     sequel(title,game)||norm(game).length()<2)return;
  if(q.endsWith(" 상점 가격 구매")){
   String body=d.body().text(),name=Pattern.quote(topic);
   Matcher ability=Pattern.compile(name+" 제공 능력치: [+]([1-9][0-9]{0,3}) 주문력").matcher(body);
   Matcher total=Pattern.compile(name+" 가격은 ([0-9,]+) 골드").matcher(body);
   Matcher detail=Pattern.compile("총 가격 ([0-9,]+) 조합 비용 [0-9,]+ 판매 가격 [0-9,]+ 주문력 능력치와 효과 주문력 ([1-9][0-9]{0,3}) ").matcher(body);
   boolean source=norm(body).contains(norm(game+"에서 "+topic+" 아이템"))&&ability.find()&&total.find();
   boolean secondary=d.select("h1").text().equals(topic)&&detail.find();
   if(source||secondary){
    String cost=numberCell(source?total.group(1):detail.group(1)),power=source?ability.group(1):detail.group(2);
    if(cost.isEmpty()||source&&secondary||(source?(ability.find()||total.find()):detail.find()))return;
    String icon="";
    for(Element img:d.select("img[alt][src]"))if(img.attr("alt").equals(topic)&&Visuals.usable(img.absUrl("src"))){
     icon=img.absUrl("src");break;
    }
    Matcher patch=Pattern.compile(source?"([0-9]+[.][0-9]+) 패치 "+Pattern.quote(game):"패치 ([0-9]+[.][0-9]+) "+name).matcher(body);
    listing=new JSONObject().put("source",source).put("price",cost).put("stat",power).put("power",true)
      .put("attack",false).put("bonus",new JSONArray()).put("image",icon).put("patch",patch.find()?patch.group(1):"");
    return;
   }
   shopInfo(d,game,topic,topic+" 상점 가격 공격력");
   if(listing==null)shopInfo(d,game,topic,topic+" 상점 가격 재사용");
   return;
  }
  boolean attack=q.endsWith("공격력");
  String name=Pattern.quote(topic),price="",stat="",image="",patch="";
  JSONArray rows=new JSONArray();
  boolean source=false;
  if(attack){
   Matcher cost=Pattern.compile(name+" 가격 ([0-9,]+) 골드").matcher(desc);
   Matcher primary=Pattern.compile(name+"(?:의 능력치는| 제공 능력치:) [+]([0-9]+) 공격력").matcher(d.body().text());
   if(cost.find()&&primary.find()){
    String text=d.body().text();
    if(!norm(text).contains(norm(game+"에서 "+topic+" 아이템"))||!text.contains(topic+" 가격은 "+cost.group(1)+" 골드"))return;
    source=true;price=cost.group(1);stat=primary.group(1);
    Matcher version=Pattern.compile("(?:^| )([0-9]+[.][0-9]+) 패치 "+name+" 가격").matcher(desc);
    if(version.find())patch=version.group(1);
    Matcher more=Pattern.compile(name+"의 능력치는 [+]"+stat+" 공격력, [+]([0-9]+%) 치명타 확률, [+]([0-9]+%) 치명타 피해량").matcher(text);
    if(more.find())rows.put(pair("치명타 확률","+"+more.group(1))).put(pair("치명타 피해량","+"+more.group(2)));
    Matcher drain=Pattern.compile(Pattern.quote(primary.group())+", [+]([0-9]+%) 생명력 흡수").matcher(text);
    if(drain.find())rows.put(pair("생명력 흡수","+"+drain.group(1)));
    Matcher recipe=Pattern.compile(name+" 가격은 "+Pattern.quote(price)+" 골드입니다: (.{2,45}?) [+] 조합 비용 ([0-9,]+) 골드").matcher(text);
    if(recipe.find())rows.put(pair("재료",recipe.group(1))).put(pair("조합 비용",recipe.group(2)+" 골드"));
   }else{
    Matcher other=Pattern.compile("^"+name+" 효과와 조합법 .{1,32}: ([0-9]+) 공격력[^.]{0,80}[.] 가격 ([0-9,]+)골드").matcher(desc);
    if(!other.find())return;
    stat=other.group(1);price=other.group(2);
   }
   for(Element img:d.select("img[src][alt]")){
    if(!img.attr("alt").split(" [-–|] ")[0].equals(topic)||!Visuals.usable(img.absUrl("src")))continue;
    image=img.absUrl("src");break;
   }
  }else{
   Element icon=d.selectFirst("img[src*=cooldown]");
   if(icon!=null&&norm(desc).contains(norm(game))&&d.select("img[src*=cooldown]").size()==1){
    Element box=icon.parent();
    stat=box.text();
    for(int i=0;i<6&&box!=null;i++,box=box.parent()){
     Element gold=box.selectFirst("img[alt=Gold]");
     if(gold==null||box.select("h1").size()!=1||!box.select("h1").text().equals(topic))continue;
     price=gold.parent().text();
     Element img=box.selectFirst("img[src*=/items/]");
     if(img!=null&&Visuals.usable(img.absUrl("src")))image=img.absUrl("src");
     String text=box.text();
     Matcher duration=Pattern.compile("지속시간: ([0-9]+(?: / [0-9]+){0,4})초").matcher(text);
     if(duration.find())rows.put(pair("지속시간",duration.group(1)+"초"));
     Matcher distance=Pattern.compile("최대 ([0-9]+) *유닛 거리").matcher(text);
     if(distance.find())rows.put(pair("최대 거리",numberCell(distance.group(1))+" 유닛"));
     Matcher limit=Pattern.compile("([가-힣 ]{2,22}으로부터) 피해를 받으면 ([0-9]+) *초 동안 "+name+"을 사용할 수 없").matcher(text);
     if(limit.find())rows.put(pair("사용 제한",limit.group(1).trim().replaceFirst("으로부터$","")+" 피격 후 "+limit.group(2)+"초"));
     source=true;break;
    }
   }else{
    Matcher other=Pattern.compile(name+" 재사용 대기시간: ([0-9]+)초(?: · 마나: [0-9]+)? 가격 가격: ([0-9,]+)골드").matcher(d.body().text());
    if(!other.find())return;
    stat=other.group(1);price=other.group(2);
   }
  }
  if(numberCell(price).isEmpty()||!stat.matches("[1-9][0-9]{0,3}"))return;
  listing=new JSONObject().put("source",source).put("price",numberCell(price)).put("stat",stat)
   .put("attack",attack).put("bonus",rows).put("image",image).put("patch",patch);
 }
 static boolean months(String q){return q.endsWith(" 월별 출현 시간 장소");}
 static String clock24(String value){
  Matcher m=Pattern.compile("(?i)^(1[0-2]|[1-9])(?::([0-5][0-9]))? *(am|pm)$").matcher(value);
  if(!m.matches())return "";
  int hour=Integer.parseInt(m.group(1))%12+("pm".equalsIgnoreCase(m.group(3))?12:0);
  return String.format(Locale.ROOT,"%02d:%s",hour,m.group(2)==null?"00":m.group(2));
 }
 // Allow one contracted Korean vowel only when the full listing confirms the game.
 static boolean contractedLabel(String longName,String shortName){
  String a=norm(longName),b=norm(shortName);
  if(b.length()<3||a.length()!=b.length()+1)return false;
  for(int i=0;i<b.length();i++){
   int syllable=a.charAt(i)-'가';
   if(syllable<0||syllable>=11172||syllable%588!=20*28||a.charAt(i+1)!='아')continue;
   String merged=a.substring(0,i)+(char)(a.charAt(i)-18*28)+a.substring(i+2);
   if(merged.equals(b))return true;
  }
  return false;
 }
 static String dailyRanges(String start,String end){
  String[] from=start.split(" */ *",-1),to=end.split(" */ *",-1);
  if(from.length!=to.length||from.length>4)return "";
  List<String> spans=new ArrayList<>();
  for(int i=0;i<from.length;i++){
   String a=clock24(from[i]),b=clock24(to[i]);
   if(a.isEmpty()||b.isEmpty()||a.equals(b))return "";
   spans.add(a+" - "+b);
  }
  return String.join(" / ",spans);
 }
 void seasonalGuide(Document d,String game,String topic)throws JSONException{
  if(!norm(d.title().split(" [-|–] ")[0]).equals(norm(topic))||!Research.belongs(d,game)||sequel(d.title(),game))return;
  String range="(?:1[0-2]|[1-9])월 *(?:-|~|–) *(?:1[0-2]|[1-9])월";
  List<Element> keys=d.select("div,td,th");
  if(keys.stream().filter(el->el.ownText().trim().equals("북반구")).count()!=1)return;
  for(Element start:keys){
   if(!start.ownText().trim().equals("북반구")||start.parent()==null||start.parent().parent()==null)continue;
   Map<String,String> data=new HashMap<>();
   for(Element row:start.parent().parent().children()){
    if(row.childrenSize()!=2)continue;
    String key=norm(row.child(0).text());
    if(!key.matches("입수|북반구|남반구|시작시간|종료시간"))continue;
    if(data.put(key,row.child(1).text())!=null)return;
   }
   if(!data.containsKey("입수"))for(Element label:keys){
    if(!label.ownText().trim().equals("입수")||label.parent().childrenSize()!=2||label.elementSiblingIndex()!=0)continue;
    if(data.put("입수",label.parent().child(1).text())!=null)return;
   }
   String place=data.get("입수"),north=data.get("북반구"),south=data.get("남반구");
   if(place==null||place.length()>30||place.isEmpty()||north==null||south==null||!north.matches(range)||!south.matches(range))continue;
   JSONArray rows=new JSONArray().put(pair("장소",place)).put(pair("북반구",north)).put(pair("남반구",south));
   if("하루종일".equals(data.get("시작시간"))&&"하루종일".equals(data.get("종료시간")))rows.put(pair("시간","하루 종일"));
   else{
    String times=dailyRanges(data.getOrDefault("시작시간",""),data.getOrDefault("종료시간",""));
    if(!times.isEmpty())rows.put(pair("시간",times));
   }
   guide=new JSONObject().put("habitat",rows);
   for(Element img:d.select("img[alt][src]"))if(norm(img.attr("alt")).equals(norm(topic))&&Visuals.usable(img.absUrl("src"))){
    guide.put("portrait",img.absUrl("src"));break;
   }
   Element price=d.selectFirst("span:matchesOwn(^ *판매가)");
   if(price!=null&&!numberCell(price.text().replace("판매가","").trim()).isEmpty())
    rows.put(pair("판매가",numberCell(price.text().replace("판매가","").trim())));
   return;
  }
 }
 static boolean hasHours(JSONObject guide)throws JSONException{
  JSONArray rows=guide.getJSONArray("habitat");
  for(int i=0;i<rows.length();i++)if(rows.getJSONArray(i).getString(0).equals("시간"))return true;
  return false;
 }
 static boolean habitat(String q){return q.endsWith("출현 시간 장소");}
 static boolean raidPage(Document d,String game,String topic){
  String title=d.title().split(" [-|] ")[0],key=norm(topic);
  if(!norm(title.substring(title.lastIndexOf('/')+1)).equals(key)&&!norm(title).equals(norm(game)+key))return false;
  if(Research.belongs(d,game))return true;
  for(Element a:d.select("li a[href]")){
   String[] path=a.text().split("/");
   if(path.length>1&&norm(path[0]).equals(norm(game))&&norm(title).startsWith(norm(path[1])))return true;
  }
  return false;
 }
 static boolean sale(String q){return q.endsWith(" 한 마리 판매가");}
 static String salePrice(String text){
  return text.matches("[1-9][0-9]{0,2}(?:,[0-9]{3}){1,2}|[1-9][0-9]{0,7}")?text:"";
 }
 // Keep profession columns aligned with the source's quality icons.
 void qualityPrices(Document d,String topic)throws JSONException{
  if(!norm(d.title().split(" [-|–] ")[0]).equals(norm(topic)))return;
  for(Element title:d.select("tr")){
   if(!norm(title.text()).equals("판매가격"))continue;
   Element head=title.nextElementSibling(),data=head==null?null:head.nextElementSibling();
   if(data==null||head.childrenSize()!=data.childrenSize()||head.childrenSize()<1||head.childrenSize()>3||
      !norm(head.child(0).text()).equals("기본가격"))continue;
   JSONArray labels=new JSONArray(),matrix=new JSONArray();
   List<String> icons=new ArrayList<>();
   String unit="";
   for(int i=0;i<head.childrenSize();i++){
    String label=head.child(i).text().replaceAll(" *[(]"," (");
    if(!label.matches("[가-힣 ]{1,10}(?: [(][+][0-9]{1,3}%[)])?"))return;
    labels.put(label);
    List<Element> rows=data.child(i).select("tr");
    if(rows.size()<2||rows.size()>5||i>0&&matrix.length()!=rows.size())return;
    long previous=0;
    for(int j=0;j<rows.size();j++){
     Element row=rows.get(j);
     if(row.childrenSize()!=2)return;
     Matcher m=Pattern.compile("([0-9,]+) *([가-힣]{1,5})").matcher(row.child(1).text());
     if(!m.matches()||salePrice(m.group(1)).isEmpty()||!unit.isEmpty()&&!unit.equals(m.group(2)))return;
     unit=m.group(2);
     int value=amount(m.group(1));
     if(value<=previous)return;
     previous=value;
     Element icon=row.selectFirst(".foreimage img[src]");
     String src=icon==null?"":icon.absUrl("src");
     if(j==0?!src.isEmpty():!Visuals.usable(src))return;
     if(i==0){
      if(icons.contains(src))return;
      icons.add(src);matrix.put(new JSONArray());
     }else if(!icons.get(j).equals(src))return;
     matrix.getJSONArray(j).put(value);
    }
   }
   guide=new JSONObject().put("prices",matrix).put("columns",labels).put("icons",new JSONArray(icons))
     .put("unitName",unit).put("image",portrait(d,topic));
   return;
  }
 }
 // An item card can declare a price without naming the currency.
 // Do not infer its unit from a game or a nearby unrelated price.
 static boolean catalogTitle(String title,String game,String topic){
  String[] parts=title.split(" [|] ");
  return parts.length==3&&norm(parts[0]).equals(norm(topic))&&parts[1].endsWith("아이템 검색")&&
    norm(parts[2]).equals(norm(game))&&!sequel(title,game);
 }
 void catalogSale(Document d,String game,String topic)throws JSONException{
  if(!catalogTitle(d.title(),game,topic)||!d.select("meta[property=og:title]").attr("content").equals(topic)||
     !d.select(".t-main").text().equals(topic)||!d.select("a[href]").text().contains("물고기"))return;
  Elements prices=d.select(".price-pill--sell");
  if(prices.size()!=1||!prices.first().ownText().equals("판매가"))return;
  String price=salePrice(prices.select("b").text());
  if(price.isEmpty())return;
  Map<String,String> values=new HashMap<>();
  for(Element key:d.select(".cute-key")){
   if(!key.text().matches("입수|시작 시간|종료 시간|북반구|남반구"))continue;
   Element val=key.nextElementSibling();
   if(val!=null&&val.hasClass("cute-val")&&values.put(key.text(),val.text())!=null)return;
  }
  String place=values.getOrDefault("입수",""),start=values.getOrDefault("시작 시간",""),end=values.getOrDefault("종료 시간","");
  String clock="(?:1[0-2]|[1-9])(?:am|pm)";
  if(!place.matches("[가-힣 ]{1,15}")||!start.matches(clock)||!end.matches(clock))return;
  JSONObject card=new JSONObject().put("catchName",topic).put("saleValue",amount(price)).put("unitName","")
    .put("place",place).put("hours",start+" ~ "+end);
  for(String region:Arrays.asList("북반구","남반구")){
   String dates=values.getOrDefault(region,"");
   if(!dates.matches("(?:1[0-2]|[1-9])월 - (?:1[0-2]|[1-9])월"))return;
   card.put(region,dates);
  }
  guide=card;
 }
 void catchPrice(Document d,String game,String topic)throws JSONException{
  String key=norm(topic);
  if(key.length()<2||!d.title().contains("물고기")||sequel(d.title(),game))return;
  JSONObject candidate=null;
  int near=0;
  boolean exactSeen=false;
  for(Element table:d.select("table")){
   Element header=table.selectFirst("tr");
   if(header==null||!header.text().contains("판매"))continue;
   Map<String,Integer> cols=new HashMap<>();
   String unit="";
   for(Element cell:header.children()){
    String label=norm(cell.text());
    Matcher m=Pattern.compile("판매 *(?:가격|가) *[(]([가-힣]{1,6})[)]").matcher(cell.text());
    if(m.matches()){label="판매";unit=m.group(1);}
    cols.put(label,cell.elementSiblingIndex());
   }
   if(unit.isEmpty()||!cols.keySet().containsAll(Arrays.asList("이름","판매","최초등장","출현시간","출현장소")))continue;
   for(Element row:table.select("tr")){
    if(row.childrenSize()!=header.childrenSize()||row==header)continue;
    String name=row.child(cols.get("이름")).text().split(" ")[0];
    boolean exact=key.equals(norm(name));
    if(exact)exactSeen=true;
    if(!exact&&!(name.matches("[가-힣]{3,}")&&key.length()==name.length()+1&&key.endsWith(name)))continue;
    if(!norm(row.child(cols.get("최초등장")).text()).equals(norm(game)))continue;
    String price=salePrice(row.child(cols.get("판매")).text());
    String place=row.child(cols.get("출현장소")).text(),time=row.child(cols.get("출현시간")).text();
    if(price.isEmpty()||place.length()>24||time.length()>28)continue;
    JSONObject item=new JSONObject().put("catchName",name).put("saleValue",amount(price)).put("unitName",unit)
      .put("place",place).put("hours",time).put("tentative",!exact);
    String range="(?:1[0-2]|[1-9])월 *(?:-|~|–) *(?:1[0-2]|[1-9])월";
    for(String region:Arrays.asList("북반구","남반구")){
     Integer column=cols.get("출현기간"+region);
     if(column==null)continue;
     String months=row.child(column).text();
     if(months.matches(range+"(?: +"+range+")?"))item.put(region,months.replaceAll("월 +","월 · "));
    }
    if(cols.containsKey("모습")){
     String src=row.child(cols.get("모습")).select("img").attr("abs:src");
     if(Visuals.usable(src))item.put("image",src);
    }
    if(exact){guide=item;return;}
    candidate=item;near++;
   }
  }
  if(!exactSeen&&near==1)guide=candidate;
 }
 static boolean phaseHP(String q){return q.endsWith("페이즈 체력");}
 static boolean clearGold(String q){return q.endsWith(" 클리어 골드");}
 void phaseStats(Document d,String game,String topic,String q)throws JSONException{
  Matcher match=Pattern.compile(" (이지|노멀|노말|하드|익스트림|헬) ([1-9])페이즈 체력$").matcher(q);
  if(!match.find()||!norm(d.title()).startsWith(norm(topic))||!Research.belongs(d,game)||sequel(d.title(),game))return;
  String mode=match.group(1),stage=match.group(2)+"페이즈",heading="";
  JSONObject result=null;
  for(Element el:d.select("h2,h3,h4,h5,h6,table")){
   if(!el.tagName().equals("table")){heading=norm(el.text().replaceFirst("^(?:[0-9]+[.])+ +","").replace("[편집]",""));continue;}
   if(!heading.equals(norm(stage))&&!heading.equals(norm(stage+mode+"전용")))continue;
   Element first=el.selectFirst("tr");
   if(first==null||!norm(first.text()).endsWith(norm(topic)))continue;
   String hp="",timer="",armor="";
   for(Element row:el.select("tr")){
    if(row.childrenSize()!=2)continue;
    String k=norm(row.child(0).text()),v=row.child(1).text();
    if(k.equals("hp")||k.equals("체력"))hp=v;
    if(k.equals("제한시간")&&v.matches("[1-9][0-9]{0,2} *(분|초)"))timer=v;
    if(k.equals("물리방어")&&v.matches("[0-9]{1,4}%"))armor=v;
   }
   String prefix=heading.equals(norm(stage))?"(?:^| )"+mode+" *: *":"^";
   Matcher m=Pattern.compile(prefix+"([1-9][0-9]{0,2}(?:,[0-9]{3}){4,5}) *[(]([0-9]+)조(?: *([0-9]{1,4})억)?[)]").matcher(hp);
   if(!m.find())continue;
   long n=Long.parseLong(m.group(1).replace(",",""));
   long units=n/100000000L;
   if(n%100000000L!=0||!Long.toString(units/10000).equals(m.group(2))||units%10000!=(m.group(3)==null?0:amount(m.group(3)))||result!=null)return;
   result=new JSONObject().put("phaseHP",m.group(1)).put("trillions",java.math.BigDecimal.valueOf(units,4).stripTrailingZeros().toPlainString())
     .put("mode",mode).put("stage",stage).put("timer",timer).put("armor",armor);
   if(timer.endsWith("초"))result.put("perSecond",Math.ceil(units/Double.parseDouble(timer.replaceAll("[^0-9]",""))));
  }
  guide=result;
 }
 void removedGold(Document d,String game,String topic,String q)throws JSONException{
  String desc=norm(d.select("meta[property=og:description]").attr("content"));
  if(!desc.contains(norm(game+topic))||sequel(d.title(),game)||!d.body().text().contains(topic))return;
  String mode=q.substring(topic.length()).trim().split(" ")[0];
  Pattern removal=Pattern.compile("(20[0-9]{2}[.][01][0-9][.][0-3][0-9]) [^.]{0,24}(?:업데이트|패치)[^.,]{0,15}, *([가-힣]{1,8} 보상(?:과 [가-힣]{1,8} 보상)?)을 제외한 모든 보상이 (?:삭제|제거)되었다[.]");
  boolean rewards=false;
  for(Element el:d.select("h2,h3,h4,div:has(> br)")){
   if(!el.tagName().equals("div")){rewards=editionName(el).endsWith("보상");continue;}
   if(!rewards)continue;
   String s=el.ownText();
   if(!s.contains("골드")||!s.contains(mode)||s.length()>3500)continue;
   Matcher m=removal.matcher(s);
   if(!m.find()||m.group(2).contains("골드")||!s.substring(m.end()).trim().isEmpty()||
      m.group().matches(".*(싱글|하드|노말|노멀|일부|예정|예상|루머).*"))continue;
   java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("yyyy.MM.dd",Locale.ROOT);
   fmt.setLenient(false);
   try{if(fmt.parse(m.group(1)).after(new Date()))continue;}catch(java.text.ParseException bad){continue;}
   guide=new JSONObject().put("removedGold",m.group(1)).put("kept",m.group(2)).put("mode",mode);
   return;
  }
 }
 // Historical reward tables may list equal bound and tradable shares separately.
 // Require the explicit rate, exact difficulty and reconciled subtotals.
 void splitRewards(Document d,String game,String topic,String q)throws JSONException{
  Matcher mode=gateIntent.matcher(q);
  String date=d.select("meta[property=article:published_time]").attr("content");
  if(!mode.find()||!date.matches("20[0-9]{2}-[01][0-9]-[0-3][0-9]T.*")||
     !d.title().startsWith(game+" "+topic+" ")||!d.title().contains("더보기")||
     !d.select("p").text().contains("귀속 골드 50%"))return;
  Pattern amount=Pattern.compile("([1-9][0-9]{0,5}) 귀속 골드 \\1 골드");
  Pattern fee=Pattern.compile("([0-9]{1,6}) 골드");
  Pattern range=Pattern.compile("(?:합계 )?1~([2-5])관(\\([1-9]주\\))?");
  JSONObject match=null;
  for(Element t:d.select("table")){
   Element heading=t.previousElementSibling();
   if(heading==null||!heading.tagName().matches("h[2-4]")||!heading.text().equals(mode.group(1)+" 난이도 보상"))continue;
   Elements lines=t.select("tr");
   if(lines.isEmpty()||!lines.first().text().equals("관문 클리어 보상 더보기 보상 클리어 골드 더보기 소모 골드"))continue;
   JSONArray rows=new JSONArray(),totals=new JSONArray();
   Set<Integer> seen=new HashSet<>();
   for(int i=1;i<lines.size();i++){
    Element r=lines.get(i);
    if(r.childrenSize()==2&&r.child(1).text().startsWith("더보기 후 골드"))continue;
    if(r.childrenSize()!=5)return;
    String label=r.child(0).text();
    Matcher m=amount.matcher(r.child(3).text()),f=fee.matcher(r.child(4).text()),sub=range.matcher(label);
    if(!m.matches()||!f.matches())return;
    int gross=2*Integer.parseInt(m.group(1)),cost=Integer.parseInt(f.group(1));
    if(cost>gross)return;
    if(sub.matches()){
     int count=Integer.parseInt(sub.group(1)),gold=0,spend=0;
     if(count>rows.length()||!seen.add(count))return;
     for(int j=0;j<count;j++){
      gold+=rows.getJSONArray(j).getInt(1);
      spend+=rows.getJSONArray(j).getInt(2);
     }
     if(gross!=gold||cost!=spend)return;
     totals.put(new JSONArray().put(label.replace("합계 ","")).put(gross).put(cost));
    }else{
     if(!seen.isEmpty()||!label.matches((rows.length()+1)+"관문( \\(2주마다 1번\\))?"))return;
     rows.put(new JSONArray().put(label.replace(" (2주마다 1번)","(격주)")).put(gross).put(cost));
    }
   }
   if(match!=null||!seen.contains(rows.length()))return;
   match=new JSONObject().put("gates",rows).put("totals",totals).put("mode",mode.group(1))
     .put("currency","총 골드").put("asOf",date.substring(0,10));
  }
  if(match!=null)guide=match;
 }
 void gates(Document d,String q)throws Exception{
  Matcher mode=gateIntent.matcher(q);if(!mode.find())return;
  String difficulty=mode.group(1);
  Pattern gold=Pattern.compile("^([\\d,]+)\\s*(귀속\\s*)?골드(?:\\s*,.*)?$");
  Pattern fee=Pattern.compile("^[-−]?\\s*([\\d,]+)\\s*골드$");
  Pattern sum=Pattern.compile("^1[-~–](\\d)관(?:문)?(?:\\((\\d+주)\\))?$");
  for(Element t:d.select("table")){
   Element first=t.selectFirst("tr");
   if(first==null||!norm(first.text()).matches(Pattern.quote(difficulty)+"(?:난이도)?보상"))continue;
   JSONArray rows=new JSONArray(),totals=new JSONArray();
   int paid=0,cost=0;boolean header=false,ok=true,complete=false;
   String currency="";
   for(Element r:t.select("tr")){
    if(r==first)continue;
    List<String> cols=r.children().eachText();
    if(cols.size()<3)continue;
    if(!header){header=norm(r.text()).matches("(구분|관문)보상더보기(소모|비용)?골드");if(!header)break;continue;}
    int n=cols.size();
    String label=cols.get(n-3).replaceAll("\\s+","");
    Matcher range=sum.matcher(label);
    boolean subtotal=range.matches();
    if(!subtotal&&!label.matches("[1-9]관문?")){ok=false;break;}
    Matcher reward=gold.matcher(cols.get(n-2)),extra=fee.matcher(cols.get(n-1));
    if(!reward.matches()||!extra.matches()){ok=false;break;}
    String unit=reward.group(2)==null?"골드":"귀속 골드";
    if(!currency.isEmpty()&&!currency.equals(unit)){ok=false;break;}
    currency=unit;
    int gross=Integer.parseInt(reward.group(1).replace(",","")),spend=Integer.parseInt(extra.group(1).replace(",",""));
    if(spend>gross||gross>10000000){ok=false;break;}
    if(!subtotal){
     if(totals.length()>0||rows.length()>=5||label.charAt(0)-'0'!=rows.length()+1){ok=false;break;}
     rows.put(new JSONArray().put(label).put(gross).put(spend));paid+=gross;cost+=spend;
    }else{
     int count=Integer.parseInt(range.group(1)),a=0,b=0;
     if(count>rows.length()||totals.length()>=2){ok=false;break;}
     for(int i=0;i<count;i++){JSONArray line=rows.getJSONArray(i);a+=line.getInt(1);b+=line.getInt(2);}
     if(a!=gross||b!=spend){ok=false;break;}
     if(count==rows.length()&&paid==a&&cost==b)complete=true;
     totals.put(new JSONArray().put(label).put(a).put(b));
    }
   }
   if(ok&&complete&&rows.length()>=2){
    guide=new JSONObject().put("gates",rows).put("totals",totals).put("mode",difficulty).put("currency",currency);
    return;
   }
  }
 }
 void magazine(Document d,String game,String topic)throws JSONException{
  if(!exactTitle(d.title(),topic))return;
  boolean linked=false;
  for(Element a:d.select("a[title]"))if(norm(a.attr("title")).equals(norm(game))){linked=true;break;}
  if(!linked)return;
  Set<Element> blocks=new LinkedHashSet<>();
  for(Element img:d.select("img[alt][src]")){
   String alt=norm(img.attr("alt"));
   if(!alt.startsWith(norm(game))||!alt.endsWith(norm(topic)))continue;
   Element parent=img.parent();
   for(int i=0;i<9&&parent!=null;i++,parent=parent.parent())if(parent.tagName().equals("div"))blocks.add(parent);
   if(blocks.size()>=24)break;
  }
  blocks.addAll(d.select("table"));
  for(Element table:blocks){
   String text=table.text();
   if(text.length()>1200||!norm(text).startsWith(norm(topic)))continue;
   Matcher mag=Pattern.compile("탄창(?: 용량)? *(\\d{1,3}) */ *(\\d{1,4}) *발").matcher(text);
   if(!mag.find())continue;
   String size=mag.group(1),reserve=mag.group(2);
   if(mag.find())continue;
   String image="";
   for(Element img:table.select("img[alt][src]")){
    String alt=norm(img.attr("alt"));
    if(alt.startsWith(norm(game))&&alt.endsWith(norm(topic))&&Visuals.usable(img.absUrl("src"))){image=img.absUrl("src");break;}
   }
   JSONArray rows=new JSONArray().put(pair("탄창",size+"발")).put(pair("예비 탄약",reserve+"발"));
   Matcher stat=Pattern.compile("(장착|재장전) (?:속도|시간) ([0-9]+(?:[.][0-9]+)?) *초").matcher(text);
   Set<String> fields=new HashSet<>();
   while(stat.find()){
    if(!fields.add(stat.group(1)))return;
    rows.put(pair(stat.group(1),stat.group(2)+"초"));
   }
   guide=new JSONObject().put("metrics",rows).put("profile",true).put("category","탄창 용량").put("condition",game+"　·　기본 장비").put("image",image);
   return;
  }
 }
 boolean focusReload()throws JSONException{
  if(guide==null||!guide.optString("category").equals("탄창 용량"))return false;
  JSONArray source=guide.getJSONArray("metrics"),rows=new JSONArray();
  JSONArray time=null;
  for(int i=0;i<source.length();i++){
   JSONArray row=source.getJSONArray(i);
   if(row.getString(0).equals("재장전")){
    if(time!=null)return false;
    time=row;
   }
  }
  if(time==null)return false;
  rows.put(time);
  for(int i=0;i<source.length();i++)if(source.getJSONArray(i)!=time)rows.put(source.getJSONArray(i));
  guide.put("metrics",rows).put("category","재장전 시간");
  return true;
 }
 static String reload(Document d,String title,String topic){
  if(!d.title().toLowerCase(Locale.ROOT).contains("reload")||sequel(d.title(),title))return "";
  Pattern identity=Pattern.compile("(?iu)(?<![\\p{L}0-9])"+Pattern.quote(title)+"(?![a-z0-9]| +[0-9])");
  if(!identity.matcher(d.body().text()).find())return "";
  String found="";
  for(Element table:d.select("table")){
   Element header=table.selectFirst("tr");
   if(header==null||header.childrenSize()<2)continue;
   boolean seconds=header.child(1).text().matches("(?i)reload( time)? *[(]s(ec(onds)?)?[)]");
   for(Element row:table.select("tr")){
    if(row.childrenSize()<2)continue;
    Element name=row.child(0).clone();name.select("small").remove();
    if(!norm(name.text()).equals(norm(topic)))continue;
    Matcher val=Pattern.compile("([0-9]{1,2}(?:[.][0-9]{1,3})?)"+(seconds?"":" (?:s|seconds?)")).matcher(row.child(1).text());
    if(!val.matches())continue;
    if(!found.isEmpty()&&!found.equals(val.group(1)))return "";
    found=val.group(1);
   }
  }
  return found;
 }
 boolean recipeEquation(Document d,String topic)throws JSONException{
  Pattern term=Pattern.compile("(?:파일:)?([가-힣A-Za-z0-9 ]{1,24}?)(?:\\.png)? +([1-9][0-9]{0,2})개");
  JSONObject found=null;
  for(Element cell:d.select("table:has(th:matchesOwn(^(조합법|제작법)$)) td:containsOwn(=)")){
   String[] sides=cell.text().split(" = ",-1);
   if(sides.length!=2)continue;
   Matcher output=term.matcher(sides[1]);
   if(!output.matches()||!norm(output.group(1)).equals(norm(topic)))continue;
   String[] inputs=sides[0].split(" \\+ ",-1);
   if(inputs.length<2||inputs.length>5||found!=null)return false;
   Set<String> seen=new HashSet<>();
   JSONArray rows=new JSONArray();
   for(String input:inputs){
    Matcher part=term.matcher(input);
    if(!part.matches()||!seen.add(norm(part.group(1))))return false;
    rows.put(pair(part.group(1),part.group(2)+"개"));
   }
   found=new JSONObject().put("catalog",rows).put("yieldCount",Integer.parseInt(output.group(2))).put("note","조합법 기준");
  }
  if(found==null)return false;
  guide=found;
  return true;
 }
 // Read only the item's own crafting section. Processing inputs elsewhere
 // on the same page belong to different recipes.
 boolean craftingBox(Document d,String topic)throws JSONException{
  org.jsoup.select.Elements boxes=d.select("table#infoboxtable");
  if(boxes.size()!=1)return false;
  Element box=boxes.first();
  if(!norm(box.select("#infoboxheader").text()).equals(norm(topic)))return false;
  boolean crafting=false;
  String unlock="";
  Element ingredients=null;
  for(Element row:box.select("tr")){
   if(row.childrenSize()==0||!row.child(0).id().equals("infoboxsection"))continue;
   String title=row.child(0).text();
   if(row.childrenSize()==1){crafting=title.equals("제작");continue;}
   if(!crafting||row.childrenSize()!=2||!row.child(1).id().equals("infoboxdetail"))continue;
   if(title.equals("제작법 입수처"))unlock=row.child(1).text();
   if(title.equals("재료")){
    if(ingredients!=null)return false;
    ingredients=row.child(1);
   }
  }
  if(ingredients==null||!ingredients.ownText().isEmpty())return false;
  JSONArray rows=new JSONArray();
  Set<String> seen=new HashSet<>();
  for(Element part:ingredients.children()){
   if(part.tagName().equals("style")||part.tagName().equals("link"))continue;
   if(!part.hasClass("nametemplate")||part.select("a[title]").size()!=1)return false;
   Element link=part.selectFirst("a[title]");
   String name=link.text();
   if(name.isEmpty()||name.length()>24||!name.equals(link.attr("title"))||!seen.add(norm(name)))return false;
   Matcher amount=Pattern.compile(Pattern.quote(name)+" *[(]([1-9][0-9]{0,3})[)]").matcher(part.text());
   if(!amount.matches())return false;
   rows.put(pair(name,amount.group(1)+"개"));
  }
  if(rows.length()==0||rows.length()>5)return false;
  Element icon=box.selectFirst("img[src]");
  String photo=icon!=null&&icon.closest("tr")!=ingredients.parent()?icon.absUrl("src"):"";
  guide=new JSONObject().put("catalog",rows).put("image",Visuals.usable(photo)?photo:"")
    .put("note",unlock.isEmpty()||unlock.length()>48?"제작법 기준":"제작법 획득 · "+unlock);
  return true;
 }
 boolean craftingGrid(Element root,String topic){
  for(Element grid:root.select(".mcui-Crafting_Table")){
   Element result=grid.selectFirst(".mcui-output [title]");
   if(result==null||!norm(result.attr("title")).equals(norm(topic)))continue;
   String count=grid.select(".mcui-output").text().trim();
   if(count.isEmpty())count="1";
   if(!count.matches("[1-9][0-9]{0,2}"))continue;
   Map<String,Integer> totals=new LinkedHashMap<>();
   JSONArray layout=new JSONArray(),slots=new JSONArray();
   Set<String> listed=null;
   for(Element slot:grid.select(".mcui-input .invslot")){
    layout.put(slot.childrenSize()!=0);
    if(slot.childrenSize()==0&&slot.text().isEmpty()){slots.put(0);continue;}
    Element item=slot.selectFirst("[title]");
    if(item==null||!slot.text().isEmpty())return false;
    if(slot.hasClass("animated")){
     Set<String> options=new LinkedHashSet<>();
     for(Element option:slot.children()){
      Element link=option.selectFirst("a[title]");
      if(!option.hasClass("invslot-item")||link==null||link.select("img").size()!=1)return false;
      String value=link.attr("title").trim();
      if(value.isEmpty()||!options.add(value))return false;
     }
     String group=String.join(" 또는 ",options);
     if(options.size()<2)return false;
     if(group.length()>26){
      // Collapse variants only when the same row explicitly allows any member.
      Element row=grid.closest("tr");
      Element label=row==null?null:row.selectFirst("td");
      if(label==null||label.select("a[title]").isEmpty())return false;
      String category=label.select("a[title]").attr("title");
      if(category.isEmpty()||category.length()>16)return false;
      List<String> names=new ArrayList<>();
      for(Element a:label.select("a[title]")){
       if(!a.text().equals(a.attr("title")))return false;
       names.add(a.text());
      }
      listed=new LinkedHashSet<>(names);
      if(listed.size()!=names.size()||!label.text().replaceAll(" *[+] *","+").equals("아무 "+String.join("+",names)))return false;
      for(String value:options)if(!value.endsWith(" "+category))return false;
      group=category;
     }
     totals.put(group,totals.getOrDefault(group,0)+1);
     slots.put(new ArrayList<>(totals.keySet()).indexOf(group)+1);
     continue;
    }
    if(slot.select("img").size()!=1)return false;
    String name=item.attr("title").trim();
    if(name.isEmpty()||name.length()>26)return false;
    totals.put(name,totals.getOrDefault(name,0)+1);
    slots.put(new ArrayList<>(totals.keySet()).indexOf(name)+1);
   }
   if(listed!=null&&!listed.equals(totals.keySet()))return false;
   if(totals.isEmpty()||totals.size()>5)return false;
   JSONArray rows=new JSONArray();
   for(String k:totals.keySet())rows.put(pair(k,totals.get(k)+"개"));
   Element img=result.selectFirst("img[src]");
   String photo=img==null?"":img.absUrl("src");
   try{
    guide=new JSONObject().put("catalog",rows).put("yieldCount",Integer.parseInt(count))
      .put("image",Web.safe(photo)?photo:"").put("note","조합표 기준");
    if(layout.length()==9&&totals.size()==1&&!totals.keySet().iterator().next().contains(" 또는 "))
     guide.put("grid",layout);
    if(slots.length()==9&&totals.size()>1&&!grid.hasClass("shapeless")&&grid.select("[class*=shapeless]").isEmpty())
     guide.put("slotIds",slots);
    return true;
   }catch(JSONException ignored){return false;}
  }
  return false;
 }
 // A game-prefixed recipe must agree with both the summary and the crafting steps.
 static JSONObject listedRecipe(Document d,String game,String topic)throws JSONException{
  String heading=topic+" 조합법";
  if(!d.title().split(" *[·|]",2)[0].equals(game+" "+heading)||
     !d.select("h1").text().equals(heading)||d.select("h2#how").size()!=1)return null;
  Element list=d.selectFirst("h2#how + ol");
  if(list==null||list.childrenSize()!=1||!list.child(0).tagName().equals("li"))return null;
  Element step=list.child(0),formula=step.selectFirst("div"),station=step.selectFirst("p");
  if(formula==null||station==null||!station.text().startsWith("제작대: "))return null;
  String bench=station.text().substring(5).trim();
  if(bench.isEmpty()||bench.length()>30)return null;
  String[] sides=formula.text().split("→",-1);
  if(sides.length!=2)return null;
  Matcher out=Pattern.compile(Pattern.quote(topic)+" *× *([1-9][0-9]{0,2})").matcher(sides[1].trim());
  if(!out.matches())return null;
  String[] parts=sides[0].split("[+]",-1);
  if(parts.length<2||parts.length>5)return null;
  Set<String> names=new HashSet<>();
  List<String> summary=new ArrayList<>();
  JSONArray rows=new JSONArray();
  for(String part:parts){
   Matcher m=Pattern.compile("([가-힣A-Za-z0-9 '-]{1,25}?) *× *([1-9][0-9]{0,3})").matcher(part.trim());
   if(!m.matches()||!names.add(norm(m.group(1))))return null;
   rows.put(pair(m.group(1),m.group(2)+"개"));
   summary.add(m.group(1)+" "+m.group(2));
  }
  if(!d.select("header .answer-line span:not([aria-hidden])").text().equals(String.join(" + ",summary)+" · "+bench))return null;
  return new JSONObject().put("catalog",rows).put("yieldCount",Integer.parseInt(out.group(1)))
    .put("note","제작대　"+bench).put("weapon",false).put("image","");
 }
 // Require the localized card and its independent on-page material list to agree.
 static JSONObject singleMaterial(Document d,String game,String alias,String topic)throws JSONException{
  if(!d.select("h1").text().equals(topic))return null;
  String[] title=d.title().split(" [|] ");
  if(title.length!=2||!title[0].matches(Pattern.quote(topic)+" 제작법 [–-] 재료"))return null;
  String owner=norm(title[1]);
  if(owner.isEmpty()||(!owner.equals(norm(game))&&!owner.equals(alias)))return null;
  String summary=d.select("meta[name=description]").attr("content");
  String prefix=title[1]+"에서 "+topic+" 제작 방법: ";
  Matcher m=Pattern.compile(Pattern.quote(prefix)+"([1-9][0-9]{0,2})× ([가-힣A-Za-z ]{1,20})[.](?: |$)").matcher(summary);
  if(!m.lookingAt())return null;
  String item=m.group(2).trim();
  org.jsoup.select.Elements labels=d.select("div:matchesOwn(^재료$)");
  if(labels.size()!=1||item.isEmpty())return null;
  Element list=labels.first().nextElementSibling();
  if(list==null||list.select("a[title]").size()!=1||!list.select("a").attr("title").equals(item)
     ||!list.text().replace(" ","").equals(item.replace(" ","")+"×"+m.group(1)))return null;
  return new JSONObject().put("catalog",new JSONArray().put(pair(item,m.group(1)+"개")))
    .put("note","제작 1회 기준");
 }
 void catalog(Document d,String game,String alias,String topic,boolean weapon)throws JSONException{
  String key=norm(topic);
  JSONArray rows=new JSONArray();
  String photo="",note="";int yieldCount=0;
  if(weapon){
   // Bind the localized definition list to a single game and weapon.
   if(d.title().startsWith(game+" "+topic+":")&&d.select("h1").size()==1
      &&d.select("h1").text().startsWith(topic+" ("+game+" ")&&!sequel(d.title(),game)){
    String cost="",capacity="";
    for(Element field:d.select("dt")){
     String label=field.text();
     if(!label.equals("가격")&&!label.equals("탄창"))continue;
     Element value=field.nextElementSibling();
     if(value==null||!value.tagName().equals("dd"))return;
     if(label.equals("가격")){
      if(!cost.isEmpty()||!value.text().matches("[1-9][0-9]{0,2}(,[0-9]{3})?"))return;
      cost=value.text();
     }else{
      if(!capacity.isEmpty()||!value.text().matches("[1-9][0-9]{0,2}"))return;
      capacity=value.text();
     }
    }
    String priceText=game+"의 "+cost+" 크레딧";
    if(!cost.isEmpty()&&!capacity.isEmpty()&&d.select("p").text().contains(priceText)){
     rows.put(pair("구매 가격",cost+" 크레딧")).put(pair("탄창",capacity+"발"));
     Matcher patch=Pattern.compile("[(]패치 ([0-9]{1,3}[.][0-9]{1,3})[)]$").matcher(d.title());
     String version=patch.find()?"자료 기준 패치 "+patch.group(1):"게임 내 구매";
     photo=d.select("meta[property=og:image]").attr("content");
     guide=new JSONObject().put("catalog",rows).put("weapon",true).put("note",version)
       .put("image",Web.safe(photo)?photo:"");
     return;
    }
   }
   for(Element tag:d.select("script[type=application/ld+json]")){
    if(tag.data().length()>48000)continue;
    JSONObject product;
    try{product=new JSONObject(tag.data());}catch(JSONException ignored){continue;}
    if(!"Product".equals(product.optString("@type"))||!key.equals(norm(product.optString("name"))))continue;
    JSONArray props=product.optJSONArray("additionalProperty");if(props==null)continue;
    Map<String,String> data=new HashMap<>();
    for(int i=0;i<props.length();i++){
     JSONObject prop=props.optJSONObject(i);if(prop==null)continue;
     String field=norm(prop.optString("name")),value=prop.optString("value");
     if(data.containsKey(field)&&!value.equals(data.get(field)))return;
     data.put(field,value);
    }
    String actual=norm(data.getOrDefault("game",""));
    if(actual.isEmpty()||(!actual.equals(norm(game))&&!actual.equals(alias)))continue;
    String price=data.getOrDefault("ingameprice",""),mag=data.getOrDefault("magazine","");
    if(!price.matches("[$][0-9]{1,5}(,[0-9]{3})?")||!mag.matches("[0-9]{1,3} */ *[0-9]{1,4}"))continue;
    String[] ammo=mag.split(" */ *");
    rows.put(pair("구매 가격",price)).put(pair("탄창",ammo[0]+"발")).put(pair("예비 탄약",ammo[1]+"발"));
    String reward=data.getOrDefault("killaward","");
    if(reward.matches("[$][0-9,]{1,7}"))rows.put(pair("처치 보상",reward));
    photo=product.optString("image");note=data.get("game")+" · 게임 내 구매";break;
   }
  }else{
   Element box=d.selectFirst("section.recipe-contents");
   if(box==null){
    guide=listedRecipe(d,game,topic);
    if(guide==null)guide=singleMaterial(d,game,alias,topic);
    return;
   }
   Element output=box==null?null:box.selectFirst("header a.recipe-part");
   if(output==null||!norm(output.text().replaceFirst("× *[0-9]+$","")).equals(key))return;
   Matcher units=Pattern.compile("× *([1-9][0-9]{0,2})$").matcher(output.text());
   if(units.find())yieldCount=Integer.parseInt(units.group(1));
   String owner=norm(d.title().replaceFirst("^.*?\\|","").replaceFirst("(?i) Database$",""));
   if(owner.isEmpty()||(!owner.equals(norm(game))&&!owner.equals(alias)))return;
   Element list=box.selectFirst("ul.recipe-ingredients");if(list==null||list.childrenSize()>5)return;
   List<String> names=new ArrayList<>(),amounts=new ArrayList<>();
   for(Element li:list.children()){
    Element primary=li.clone();primary.select("details").remove();
    Matcher m=Pattern.compile("^(.{1,25}?)\\s*×\\s*([1-9][0-9]{0,3})$").matcher(primary.text());
    if(!m.matches())return;
    names.add(m.group(1).trim());amounts.add(m.group(2));
   }
   if(names.size()<2)return;
   for(Element alt:box.select("nav a[aria-label]")){
    String[] parts=alt.attr("aria-label").replaceFirst("^대체 재료 [0-9]+, *","").split(" *[+] *");
    List<String> other=new ArrayList<>(Arrays.asList(parts));if(other.size()!=names.size())continue;
    int missing=-1;
    for(int i=0;i<names.size();i++)if(!other.remove(names.get(i)))missing=i;
    if(other.size()==1&&missing>=0&&other.get(0).length()<22&&amounts.get(missing).equals("1")){
     names.set(missing,names.get(missing)+" 또는 "+other.get(0));break;
    }
   }
   for(int i=0;i<names.size();i++)rows.put(pair(names.get(i),amounts.get(i)+"개"));
   String station=String.join(" / ",box.select(".recipe-requirements a").eachText());
   if(station.isEmpty()||station.length()>35)return;
   note="제작대　"+station;
   Element img=box.selectFirst("header img[src]");if(img!=null)photo=img.absUrl("src");
  }
  if(rows.length()>0)guide=new JSONObject().put("catalog",rows).put("weapon",weapon).put("note",note).put("image",Web.safe(photo)?photo:"");
  if(guide!=null&&yieldCount>0)guide.put("yieldCount",yieldCount);
 }
 static JSONArray pair(String label,String value){return new JSONArray().put(label).put(value);}
 static final Pattern milestone=Pattern.compile(" ([1-9][0-9]?)레벨 해금 조건$");
 static boolean unlock(String q){return milestone.matcher(q).find()||q.endsWith(" 필요 체력");}

 // Accept ordered ranges only when every rank maps to exactly one stage.
 void unlockInfo(Document d,String game,String topic,String q)throws Exception{
  String title=norm(d.title()),base=norm(game);
  if(!title.contains(base)||!title.contains(norm(topic))||title.matches(".*"+Pattern.quote(base)+"[0-9].*"))return;
  Matcher level=milestone.matcher(q);
  JSONArray rows=new JSONArray();
  if(level.find()){
   int wanted=Integer.parseInt(level.group(1));
   Pattern range=Pattern.compile("(\\d{1,2})\\s*[~～]\\s*(\\d{1,2})(랭크|레벨|단계)[^,.]{0,45}?(LV\\s*\\d{1,2})[은는]\\s*((?:Normal|Hard|노말|일반|하드)?)\\s*(\\d+-\\d+(?:\\s*[·,]\\s*\\d+-\\d+)+)",Pattern.CASE_INSENSITIVE);
   for(Element p:d.select("p,li")){
    String text=p.text();
    if(text.length()>550||!norm(text).contains(norm(topic))||!text.contains("클리어")||!text.contains("보상"))continue;
    Matcher m=range.matcher(text);
    String mode="";int previous=0;
    while(m.find()){
     int lo=Integer.parseInt(m.group(1)),hi=Integer.parseInt(m.group(2));
     String[] stages=m.group(6).split("\\s*[·,]\\s*");
     if(!m.group(5).isEmpty())mode=m.group(5);
     else if(previous+1!=lo)mode="";
     previous=hi;
     if(wanted<lo||wanted>hi||hi-lo+1!=stages.length||mode.isEmpty())continue;
     Matcher branch=Pattern.compile("(\\d+호점)").matcher(text);
     String scope=branch.find()?branch.group(1):"";
     String reward=m.group(4);
     Matcher name=Pattern.compile(Pattern.quote(topic)+"\\s+([가-힣 ]{2,15})\\s+LV").matcher(text);
     if(name.find())reward=name.group(1)+" "+reward;
     rows.put(new JSONArray().put("필요 단계").put(mode+" "+stages[wanted-lo]));
     rows.put(new JSONArray().put(text.contains("최초 클리어")?"최초 클리어 보상":"클리어 보상").put(reward));
     Matcher path=Pattern.compile("([가-힣]{2,10}\\s*→\\s*[가-힣 ]{2,12}?)(?:을|를) ").matcher(text);
     if(path.find())rows.put(new JSONArray().put("메뉴").put(path.group(1)));
     if(wanted<hi)rows.put(new JSONArray().put("다음 · "+(wanted+1)+m.group(3)).put(mode+" "+stages[wanted-lo+1]));
     guide=new JSONObject().put("unlock",rows).put("scope",scope+" "+wanted+m.group(3));return;
    }
   }
  }else if(q.endsWith(" 필요 체력")){
   Pattern needed=Pattern.compile("(?:체력|하트)[을를이가 ]{0,3}([1-9]\\d?)(칸|개).{0,14}(?:해야|만들어야|필요|이상)");
   String count="",unit="",exception="",full="";
   for(Element p:d.select("p")){
    String s=p.text();if(s.length()>320)continue;
    for(String line:s.split("[.!?] +")){
     Matcher m=needed.matcher(line);
     if(norm(line).contains(norm(topic))&&line.matches(".*(뽑|얻|획득|사용|장착).*")&&m.find()){
      if(!count.isEmpty()&&!count.equals(m.group(1)))return;
      count=m.group(1);unit=m.group(2);
     }
     if(line.length()<75&&line.matches(".*(하트|체력).*(통하지 않|포함되지 않|인정되지 않).*"))exception=line.replaceFirst("^(여담으로|참고로) ","");
     if(!count.isEmpty()&&line.matches(".*(?<![0-9])"+count+"칸의 (하트|체력).*(꽉|가득) 채워야.*"))full="가득 채운 상태";
    }
   }
   if(count.isEmpty())return;
   rows.put(new JSONArray().put("필요 체력").put(count+unit));
   if(!full.isEmpty())rows.put(new JSONArray().put("시도 전").put(full));
   if(!exception.isEmpty())rows.put(new JSONArray().put("예외").put(exception));
   guide=new JSONObject().put("unlock",rows).put("scope","획득 조건");
  }
 }
 static boolean titleMatch(String title,String game,String topic){
  String key=norm(game),t=norm(title);
  return t.contains(key)&&t.contains(norm(topic))&&!t.matches(".*"+Pattern.quote(key)+"[0-9].*");
 }
 // Preserve the database's order, including intentionally repeated runes.
 static JSONObject socketList(Document d,String game,String topic)throws JSONException{
  String[] header=d.title().split(" [-|–] ");
  if(header.length<3||!norm(header[0]).equals(norm(topic))||!norm(header[1]).equals("아이템db")
    ||norm(game).isEmpty()||norm(topic).isEmpty()||sequel(header[2],game))return null;
  String title=header[2];
  int end=title.lastIndexOf(' ');
  if(!norm(title).equals(norm(game))&&(end<0||!norm(title.substring(0,end)).equals(norm(game))))return null;
  if(d.select("dl.runes-list").size()!=1)return null;
  Element list=d.selectFirst("dl.runes-list");
  JSONArray steps=new JSONArray(),info=new JSONArray();
  String field="",base="",level="";
  java.util.Set<String> fields=new java.util.HashSet<>();
  for(Element e:list.children()){
   if(e.tagName().equals("dt")){
    field=norm(e.text());
    if(!fields.add(field))return null;
    continue;
   }
   if(!e.tagName().equals("dd"))return null;
   if(field.equals("조합룬")){
    String rune=e.select(".name").text();
    if(!base.isEmpty()||!rune.matches("[가-힣]{1,10} *룬")||!rune.equals(e.text()))return null;
    steps.put(rune);
   }else if(field.equals("필요아이템")){
    if(!base.isEmpty())return null;
    base=e.text();
   }else if(field.equals("최소필요레벨"))level=e.text();
  }
  int n=steps.length();
  Matcher slots=Pattern.compile("([2-6]) *(?:홈|소켓) +([가-힣 /,·]{1,30})").matcher(base);
  if(!slots.matches()||Integer.parseInt(slots.group(1))!=n)return null;
  info.put(pair("필요한 홈",n+"개")).put(pair("장비",slots.group(2)));
  if(level.matches("[1-9][0-9]{0,2}"))info.put(pair("최소 레벨",level));
  return new JSONObject().put("runes",steps).put("catalog",info).put("note","왼쪽부터 순서대로 장착");
 }
 static JSONObject orderedRunes(Document d,String game,String topic)throws JSONException{
  if(!titleMatch(d.title(),game,topic)||!norm(d.title()).contains(norm(topic)+"룬워드"))return null;
  String[] ord={"첫번째","두번째","세번째","네번째","다섯번째","여섯번째"};
  JSONObject result=null;
  for(Element table:d.select("table")){
   if(!norm(table.text()).contains("첫번째"))continue;
   JSONArray steps=new JSONArray(),info=new JSONArray();
   String slots="",base="";
   for(Element row:table.select("tr")){
    if(row.childrenSize()!=2)return null;
    String key=norm(row.child(0).text()),v=row.child(1).text();
    if(key.endsWith("번째")){
     if(steps.length()>=ord.length||!key.equals(ord[steps.length()])||!v.matches("[가-힣]{1,8} *룬"))return null;
     steps.put(v);
    }else if(key.matches("필요(홈|소켓)")){
     if(!slots.isEmpty())return null;
     slots=norm(v);
    }else if(key.equals("제작가능부위"))base=v;
   }
   if(result!=null||steps.length()<2||!slots.matches(steps.length()+"(홈|소켓)"))return null;
   info.put(pair("필요한 홈",slots));
   if(base.matches("[가-힣, /]{1,24}"))info.put(pair("장비",base));
   result=new JSONObject().put("catalog",info).put("runes",steps).put("note","왼쪽부터 순서대로 장착");
  }
  return result;
 }
 static JSONObject passiveGuide(Document d,String game,String topic)throws JSONException{
  if(!titleMatch(d.title(),game,topic)||!norm(d.title()).contains(norm(topic)+"추천빌드"))return null;
  String name="",phase="";
  JSONArray stages=new JSONArray();
  boolean active=false;
  for(Element e:d.select("p,h2,h3,table")){
   String line=e.text();
   if(!e.tagName().equals("table")){
    if(e.closest("table")!=null)continue;
    Matcher header=Pattern.compile("^[0-9]{1,2}[.] *(.{1,65})$").matcher(line);
    if(header.matches()){
     if(active)break;
     active=!name.isEmpty()&&norm(header.group(1)).equals(norm(name)+"패시브스킬트리");
    }
    if(active&&line.matches("(초반|중반|후반|엔드게임) 성장 우선순위"))phase=line.split(" ")[0];
    continue;
   }
   if(!active&&norm(line).startsWith("순위추천빌드추천전직")){
    List<Element> rows=e.select("tr");
    if(rows.size()<2||!name.isEmpty())return null;
    Element first=rows.get(1);
    if(first.childrenSize()<3||!first.child(0).text().equals("1위"))return null;
    name=first.child(1).text()+" "+first.child(2).text();
    if(!name.matches("[가-힣A-Za-z0-9 ]{3,28}"))return null;
   }
   if(!active||phase.isEmpty()||!norm(line).startsWith("우선순위투자방향"))continue;
   List<Element> rows=e.select("tr");
   if(rows.size()<4)return null;
   List<String> picks=new ArrayList<>();
   for(int i=1;i<=3;i++){
    Element row=rows.get(i);
    if(row.childrenSize()!=2||!row.child(0).text().equals(i+"순위")||!row.child(1).text().matches("[가-힣 ]{2,16}"))return null;
    picks.add(row.child(1).text());
   }
   stages.put(pair(phase,String.join(" → ",picks)));phase="";
   if(stages.length()==3)break;
  }
  return stages.length()==0?null:new JSONObject().put("passivePlan",stages).put("buildName",name);
 }
 // The subject is the starting form. Do not invert a destination-based guide.
 void evolutionCost(Document doc,String game,String topic)throws JSONException{
  if(!topic.matches("[가-힣A-Za-z]{2,16}"))return;
  String title=doc.title();
  int end=title.indexOf(']');
  if(!title.startsWith("[")||end<2||!norm(title.substring(1,end)).equals(norm(game))||
     !title.substring(end+1).trim().startsWith(topic+" 진화"))return;
  String text=doc.body().text();
  if(text.length()>180000)return;
  String name=Pattern.quote(topic);
  Matcher rule=Pattern.compile(name+" 진화에(?:는)? "+name+"의 사탕 ([1-9][0-9]{0,4})개가 필요").matcher(text);
  if(!rule.find())return;
  String count=rule.group(1);
  Matcher prices=Pattern.compile(name+"의 사탕 ([1-9][0-9]{0,4})개").matcher(title+" "+text);
  while(prices.find())if(!prices.group(1).equals(count))return;
  Matcher summary=Pattern.compile("사탕 ([1-9][0-9]{0,4})개").matcher(title);
  if(!summary.find()||!summary.group(1).equals(count))return;
  guide=new JSONObject().put("catalog",new JSONArray().put(pair(topic+"의 사탕",count+"개")))
   .put("label","진화 비용").put("note",topic+" 진화 · 추가 조건 미확인");
 }
 static boolean processQuery(String q){return q.endsWith(" 룬 순서")||q.endsWith(" 진화 사탕");}
 void processGuide(Document d,String game,String topic,String q)throws JSONException{
  String title=norm(d.title());
  if(!title.contains(norm(game))||!title.contains(norm(topic))||title.matches(".*"+Pattern.quote(norm(game))+"[0-9].*"))return;
  JSONArray rows=new JSONArray();
  String note,label;
  if(q.endsWith(" 룬 순서")){
   if(norm(d.select("h1").text()).equals(norm(topic))){
    for(Element section:d.select("section")){
     if(!section.select("h2,h3").text().matches("룬어 제작|룬워드 제작")||!section.text().contains("순서대로"))continue;
     List<Element> steps=section.select("ol > li");
     if(steps.size()<2||steps.size()>6||section.select("ol").size()!=1)return;
     String equipment="",slots="";
     for(Element key:section.select("dt")){
      Element value=key.nextElementSibling();
      if(value==null||!value.tagName().equals("dd"))continue;
      if(norm(key.text()).matches("베이스종류|장비종류"))equipment=value.text();
      if(norm(key.text()).matches("필요홈|필요소켓"))slots=norm(value.text());
     }
     if(!slots.matches(steps.size()+"(?:홈|소켓)")||!equipment.matches("[가-힣 ·,/]{1,24}"))return;
     JSONArray sequence=new JSONArray();
     for(Element step:steps){
      String name=step.select("strong").text();
      if(!step.select("span").text().equals(String.valueOf(sequence.length()+1))||!name.matches("[가-힣]{1,10}"))return;
      sequence.put(name.endsWith("룬")?name:name+" 룬");
     }
     String quality=section.text().contains("일반(회색) 홈 아이템")?"일반(회색) ":"";
     rows.put(pair("베이스",quality+equipment)).put(pair("필요한 홈",steps.size()+"개"));
     guide=new JSONObject().put("catalog",rows).put("runes",sequence).put("label","룬 조합").put("note","왼쪽부터 순서대로 장착");
     return;
    }
   }
   String order="",base="";int sockets=0;
   Pattern parts=Pattern.compile("([①-⑨])\\s*([가-힣]{1,10}룬)");
   for(Element p:d.select("p,li")){
    String s=p.text();if(s.length()>350)continue;
    if(s.contains("①")&&s.contains("룬")){
     Matcher m=parts.matcher(s);List<String> steps=new ArrayList<>();
     while(m.find()){
      if(m.group(1).charAt(0)-'①'!=steps.size())return;
      steps.add(m.group(2));
     }
     if(steps.size()<2||steps.size()>6||s.split("[①-⑨]",-1).length!=steps.size()+1||!order.isEmpty())return;
     order=String.join(" → ",steps);sockets=steps.size();
    }
    Matcher equip=Pattern.compile("([가-힣]+(?:[(][가-힣]+[)])? (?:또는|혹은) [가-힣]+)에 만들").matcher(s);
    if(equip.find())base=equip.group(1);
   }
   if(order.isEmpty())return;
   label="룬 조합";note="왼쪽부터 차례대로";
   rows.put(pair("삽입 순서",order));
   if(!base.isEmpty())rows.put(pair("장비 예시",base));
   if(d.text().matches(".*(?:홈의 (?:갯수|개수)는 "+sockets+"개|"+sockets+"소켓).*"))rows.put(pair("필요한 홈",sockets+"개"));
  }else{
   Pattern evolution=Pattern.compile("([가-힣]{2,14})의 사탕 ([0-9]{1,5})개를 (?:사용해|써서) "+Pattern.quote(topic)+"(?:으)?로 진화");
   String origin="",quantity="";
   for(Element p:d.select("p")){
    Matcher match=evolution.matcher(p.text());if(!match.find())continue;
    if(!origin.isEmpty()&&(!origin.equals(match.group(1))||!quantity.equals(match.group(2))))return;
    origin=match.group(1);quantity=match.group(2);
   }
   if(origin.isEmpty())return;
   label="진화 조건";note=origin+" → "+topic;
   rows.put(pair(origin+"의 사탕",quantity+"개"));
   for(Element table:d.select("table")){
    if(!norm(table.text()).contains(norm(origin+"의 사탕 "+quantity+"개")))continue;
    for(Element tr:table.select("tr")){
     if(tr.childrenSize()<2||rows.length()>=4)continue;
     String name=tr.child(0).text(),value=tr.child(1).text();
     if(name.matches("(진화 아이템|파트너 진화 과제|리서치)")&&value.length()<37)rows.put(pair(name,value));
    }
    break;
   }
  }
  guide=new JSONObject().put("catalog",rows).put("label",label).put("note",note);
 }
 static boolean drawTitle(String title,String game){
  return norm(title).equals(norm(game))||title.matches(Pattern.quote(game)+"[!：:] +[A-Za-z: -]{2,22}");
 }
 // A planner may document a per-pull price without listing a ten-pull bundle.
 // Match the complete title before the currency, including edition numbers.
 static boolean plannerTitle(String title,String game,String currency){
  title=title.split(" [|] ",2)[0];
  int at=title.indexOf(" "+currency);
  if(at<=0||currency.isEmpty()||!title.endsWith("계산기"))return false;
  String rest=title.substring(at+1+currency.length());
  return (rest.startsWith(" ")||rest.startsWith("·"))&&
    title.substring(0,at).replaceAll("[:：] *"," ").equals(game.replaceAll("[:：] *"," "));
 }
 void reloadTable(Document d,String game,String topic)throws JSONException{
  String name=d.select("h1").text(),body=d.body().text();
  if(!name.matches(Pattern.quote(topic)+"(?: [(]단일[)])?")||!d.title().startsWith(name+" ")||
     body.length()>100000||d.select("strong").stream().noneMatch(e->e.ownText().equals(game+" 무기 통계")))return;
  Matcher m=Pattern.compile("전술 재장전 · 게임 수치 ([0-9]{1,2}(?:[.][0-9]{1,3})?)초 빈 탄창 재장전 · 게임 수치 ([0-9]{1,2}(?:[.][0-9]{1,3})?)초").matcher(body);
  if(!m.find())return;
  String loaded=m.group(1),empty=m.group(2);
  if(m.find()||Double.parseDouble(loaded)<=0||Double.parseDouble(empty)<=0)return;
  Matcher season=Pattern.compile("데이터 기준 · (시즌 [0-9]{1,3}) ").matcher(body);
  String scope=season.find()?season.group(1):"시즌 미확인";
  guide=new JSONObject().put("metrics",new JSONArray().put(pair("전술 재장전",loaded+"초")).put(pair("빈 탄창",empty+"초")))
    .put("profile",true).put("category","재장전 시간").put("condition",name+" · "+scope+" · 통계 페이지 기준");
 }
 void sectionRecipe(Document doc,String game,String item)throws JSONException{
  if(!doc.title().startsWith(item+" — "+game+" 제작법,")||
     !doc.select("h1").text().equals(item))return;
  Elements sections=doc.select("section#recipe");
  if(sections.size()!=1||!sections.select("h2").text().equals(item+" 제작법"))return;
  Elements entries=sections.select("li");
  if(entries.isEmpty()||entries.size()>7)return;
  Set<String> names=new HashSet<>();
  JSONArray rows=new JSONArray();
  for(Element entry:entries){
   Elements links=entry.select("a[href]");
   if(links.size()!=1)return;
   String name=links.text();
   if(!name.matches("[가-힣A-Za-z0-9 ]{1,26}")||!names.add(norm(name))||
      !links.select("img").attr("alt").equals(name+" – "+game+" 아이템"))return;
   Element count=entry.clone();
   count.select("a").remove();
   String amount=count.text().replace(" ","");
   if(!amount.matches("×[1-9][0-9]{0,3}"))return;
   rows.put(pair(name,amount.substring(1)+"개"));
  }
  guide=new JSONObject().put("catalog",rows).put("note","제작법 1회 기준 · 생산량 미확인");
  String photo=doc.select("meta[property=og:image]").attr("content");
  if(doc.select("meta[property=og:image:alt]").attr("content").equals(item+" – "+game+" 아이템")&&Web.safe(photo))
   guide.put("image",photo);
 }
 void skillRank(Document d,String game,String topic,int rank)throws JSONException{
  if(rank<1||rank>6||ability(topic).isEmpty()||
     !norm(d.title().split(" - ",2)[0]).equals(norm(owner(topic)+"("+game+")")))return;
  boolean active=false;
  String[] series=null;
  String image="",mana="",slot="",candidate="";
  for(Element part:d.select("h2,h3,h4,h5,table")){
   if(!part.tagName().equals("table")){
    String name=part.text().replace("[편집]","").replaceFirst("^([0-9.]+ *)?([A-Z] *- *)?","").trim();
    active=name.equals(ability(topic));
    Matcher hotkey=Pattern.compile("(?:^| )([A-Z]) *- *").matcher(part.text());
    slot=hotkey.find()?hotkey.group(1):"";
    candidate="";
    continue;
   }
   if(!active)continue;
   for(Element icon:part.select("img[alt]")){
    if(icon.closest("table")!=part)continue;
    if(!slot.isEmpty()&&icon.attr("alt").matches(".+ "+slot+"(?: [0-9]{4})?")&&Visuals.usable(icon.absUrl("src")))
     candidate=icon.absUrl("src");
    if(!icon.attr("alt").replace(" ","").matches("(?:.+-)?재사용대기시간"))continue;
    Element cell=icon.closest("td");
    if(series!=null||cell==null)return;
    String value=cell.text().replace(" ","");
    if(!value.matches("[1-9][0-9]?(?:[.][0-9]+)?(?:/[1-9][0-9]?(?:[.][0-9]+)?){0,5}"))return;
    series=value.split("/");
    Element row=cell.closest("tr");
    if(row!=null&&row.select("img[alt$=-마나]").size()==1){
     Element cost=row.selectFirst("img[alt$=-마나]").closest("td");
     if(cost!=null&&cost.closest("table")==part&&cost.text().matches("[0-9]{1,3}"))mana=cost.text();
    }
    image=candidate;
   }
  }
  if(series==null||rank>series.length)return;
  JSONArray rows=new JSONArray().put(pair(rank+"레벨",series[rank-1]+"초"));
  if(series.length==1)rows.put(mana.isEmpty()?pair("표기 방식","단일 수치"):pair("마나 소모",mana));
  else for(int i=0;i<series.length;i++)if(i+1!=rank)rows.put(pair((i+1)+"레벨",series[i]+"초"));
  guide=new JSONObject().put("metrics",rows).put("category","재사용 대기시간").put("image",image)
    .put("condition","스킬 "+rank+"레벨 · 가속 적용 전");
 }
 void rankedCooldown(Document d,String game,String topic)throws JSONException{
  if(!d.select("h1").text().equals(owner(topic))||!exactTitle(d.title(),owner(topic)))return;
  if(d.select("a").stream().noneMatch(a->a.text().equals(game+"/영웅")))return;
  String found=null;
  for(Element icon:d.select("img[alt='Cooldown symbol']")){
   Element cell=icon.closest("td"),table=icon.closest("table");
   if(cell==null||table==null||!table.select("tr").first().text().equals(ability(topic)))continue;
   String times=cell.text().replace(" ","");
   if(found!=null||!times.matches("[1-9][0-9]?(?:[.][0-9])?(?:/[1-9][0-9]?(?:[.][0-9])?){1,5}"))return;
   found=times;
  }
  if(found==null)return;
  String[] ranks=found.split("/");
  JSONArray rows=new JSONArray().put(pair("기본 대기시간",found.replace("/"," / ")+"초"));
  for(int i=0;i<ranks.length;i++)rows.put(pair((i+1)+"레벨",ranks[i]+"초"));
  guide=new JSONObject().put("metrics",rows).put("category","재사용 대기시간")
    .put("condition",game+" · 스킬 레벨별 · 가속 적용 전");
 }
 void plannerPrice(Document doc,String game,String currency)throws JSONException{
  String title=doc.title().trim(),body=doc.body().text();
  boolean conversion=doc.select("h1").text().equals(currency+" 수급")&&title.startsWith(game+" "+currency+" 수급 ");
  if(!currency.matches("[가-힣A-Za-z]{2,12}|[가-힣]{1,7}의 [가-힣]{2,6}")||body.length()>150000||
     !plannerTitle(title,game,currency)||
     (!conversion&&!body.contains(title))||!Pattern.compile("뽑기|모집|소환|헤드헌팅|가챠|추첨").matcher(body).find())return;
  Matcher prices=Pattern.compile("1회당 "+Pattern.quote(currency)+" ([1-9][0-9]{0,4})개").matcher(body);
  int unit=0;
  while(prices.find()){
   if(prices.start()>0&&Character.isDigit(body.charAt(prices.start()-1)))continue;
   String context=body.substring(Math.max(0,prices.start()-45),Math.min(body.length(),prices.end()+15));
   int cost=Integer.parseInt(prices.group(1));
   if(context.matches(".*(할인|이벤트 가격|변경 전|과거|첫 회|첫 구매).*")||unit!=0&&unit!=cost)return;
   unit=cost;
  }
  if(conversion){
   Matcher cost=Pattern.compile(Pattern.quote(currency)+" ([1-9][0-9]{0,4})개를 1회로 계산").matcher(body);
   while(cost.find()){
    String near=body.substring(Math.max(0,cost.start()-40),cost.end());
    if(!near.contains("뽑기")||near.matches(".*(할인|변경 전|과거|첫 회|첫 구매|이벤트).*"))return;
    int amount=Integer.parseInt(cost.group(1));
    if(unit!=0&&unit!=amount)return;
    unit=amount;
   }
  }
  // Some income planners express one pull as either currency or a ticket.
  if(doc.select("h1").text().equals(title)&&body.contains("보유 "+currency)){
   Matcher rule=Pattern.compile("재화 ([1-9][0-9]{0,4})개와 (?:전용 )?티켓 1장은 각각 뽑기 1회로 계산").matcher(body);
   while(rule.find()){
    int cost=Integer.parseInt(rule.group(1));
    String context=body.substring(Math.max(0,rule.start()-40),rule.end());
    if(context.matches(".*(할인|변경 전|과거|첫 회|첫 구매).*")||unit!=0&&unit!=cost)return;
    unit=cost;
   }
  }
  if(unit>0)guide=new JSONObject().put("unit",unit).put("currency",currency)
   .put("scope",(body.contains("한정")?"한정 모집":"모집")+" 계산기 기준 · 패치 미확인");
 }
 static boolean recruitmentTitle(String title,String game){
  String[] path=title.split("/",-1);
  return path.length==2&&drawTitle(path[0],game)&&path[1].matches("(?:[가-힣]{1,6} )?모집");
 }
 void recruitmentPrice(Document doc,String game,String currency)throws JSONException{
  String title=doc.title().split(" - ",2)[0];
  if(!recruitmentTitle(title,game)||!currency.matches("[가-힣A-Za-z]{2,12}"))return;
  String token=Pattern.quote(currency),text=doc.body().text();
  if(text.length()>250000)return;
  Matcher price=Pattern.compile("(?<![0-9])1명 모집 시 ([1-9][0-9]{0,4}) *"+token+
   ", 10명 모집 시 ([1-9][0-9]{0,5}) *"+token+"(?:이|가) 소모").matcher(text);
  int unit=0;
  while(price.find()){
   String context=text.substring(Math.max(0,price.start()-70),price.start());
   if(!context.contains("가챠")||context.matches(".*(유료|할인|과거|이전|변경 전|한정|특가|무료).*"))continue;
   int n=amount(price.group(1));
   if(n*10!=amount(price.group(2))||unit!=0&&unit!=n)return;
   unit=n;
  }
  if(unit>0)guide=new JSONObject().put("unit",unit).put("currency",currency).put("edition",title.split("/")[0]).put("scope","기본 모집 · 패치 미확인");
 }
 void drawPrice(Document doc,String game,String currency)throws JSONException{
  String title=doc.title().split(" - ",2)[0];
  if(!drawTitle(title,game)||!currency.matches("[가-힣A-Za-z]{2,12}"))return;
  String text=doc.body().text(),token=Pattern.quote(currency);
  if(text.length()>250000)return;
  Matcher cost=Pattern.compile("비용은 [^.!?]{0,30}?1회에 "+token+" ([1-9][0-9]{0,4})개, 10회에 "+token+" ([1-9][0-9]{0,5})개").matcher(text);
  int unit=0;
  while(cost.find()){
   String context=text.substring(Math.max(0,cost.start()-65),cost.start());
   if(!context.contains("뽑기")||context.matches(".*(유료|할인|과거|이전|변경 전|한정 특가).*"))continue;
   int n=amount(cost.group(1));
   if(n*10!=amount(cost.group(2))||unit!=0&&unit!=n)return;
   unit=n;
  }
  if(unit>0)guide=new JSONObject().put("unit",unit).put("currency",currency).put("edition",title).put("scope","일반 비용 · 패치 미확인");
 }
 static boolean budget(String q){return q.endsWith(" 천장 재화");}
 static int amount(String s){return Integer.parseInt(s.replace(",",""));}
 void calculatorBudget(Document doc,String game,String currency)throws JSONException{
  if(!currency.matches("[가-힣A-Za-z]{2,12}")||!doc.title().contains("천장 계산기")||
     !norm(doc.select("h1").text()).equals(norm(game)+"확률계산기"))return;
  String text=doc.body().text();
  if(text.length()>150000||!text.contains("픽업"))return;
  Matcher rule=Pattern.compile("천장 규칙.{1,120}?최대 ([1-9][0-9]{1,3})회를 넘지 않습니다").matcher(text);
  int cap=0,price=0;
  while(rule.find()){
   int n=amount(rule.group(1));
   if(cap!=0&&cap!=n||!rule.group().matches(".*(?<![0-9])"+n+"(?:회차|개|연).*"))return;
   cap=n;
  }
  String token=Pattern.quote(currency);
  Matcher cost=Pattern.compile(token+" [^.!?]{0,55}?기준 1(?:뽑|모집|회) *[(](?:"+token+" *)?([1-9][0-9,]{0,6})개?[)]").matcher(text);
  while(cost.find()){
   if(!cost.group(1).matches("[1-9][0-9]{0,5}|[1-9][0-9]{0,2},[0-9]{3}"))return;
   int n=amount(cost.group(1));
   if(price!=0&&price!=n)return;
   price=n;
  }
  if(cap==0||price==0)return;
  guide=new JSONObject().put("pulls",cap).put("unit",price).put("currency",currency).put("scope","계산기 자료 · 서버 미확인");
  String context=text.substring(0,Math.min(600,text.length()));
  if(context.contains("다음 같은 종류 모집으로 이월됩니다"))guide.put("carry","같은 종류 모집만");
  else if(!context.contains("개편 전")&&Pattern.compile("포인트[가는] 배너 종료 시 소멸").matcher(context).find())guide.put("reset","배너 종료 시");
 }
 void budgetGuide(Document doc,String game,String currency)throws JSONException{
  String text=doc.body().text(),title=doc.title();
  String intro=text.substring(0,Math.min(750,text.length()));
  if(!title.contains("천장")||sequel(title,game)||text.length()>250000||
     !text.contains("픽업")||!text.contains("교환")||sequel(intro,game)||
     (!norm(title).contains(norm(game))&&!norm(intro).contains(norm(game)))||
     !currency.matches("[가-힣A-Za-z]{2,12}"))return;
  String token=Pattern.quote(currency),num="([1-9][0-9]{0,2}(?:,[0-9]{3}){1,2}|[1-9][0-9]{0,6})";
  String pull="(?:회|연차|뽑|연)(?: *(?:모집|뽑기|소환))?";
  Pattern single=Pattern.compile("(?<![0-9])1"+pull+" *[=:] *"+token+" *"+num+" *개");
  Pattern total=Pattern.compile("천장 *[=:]? *([1-9][0-9]{1,3})"+pull+" *[=:] *"+token+" *"+num+" *개");
  Pattern bundle=Pattern.compile("(?<![0-9,])([1-9][0-9]{1,3})"+pull+"[^.!?]{0,85}(?:픽업|확정)[^.!?]{0,65}교환[^.!?]{0,24}[.]? *(?:필요한 )?"+token+" *[:=] *"+num+" *개 *[(]1"+pull+" *= *"+num+" *개[)]");
  int unit=0,count=0,sum=0;
  for(Element el:doc.select("p,li")){
   String s=el.text();
   if(s.length()>400||!s.contains(currency)||s.matches(".*(변경 전|할인|기존에는|예상|가정|루머|유출|아닙니다).*"))continue;
   Matcher a=single.matcher(s),b=total.matcher(s);
   while(a.find()){
    int n=amount(a.group(1));if(unit!=0&&unit!=n)return;unit=n;
   }
   while(b.find()){
    int n=amount(b.group(1)),t=amount(b.group(2));
    if(count!=0&&(count!=n||sum!=t))return;
    count=n;sum=t;
   }
  }
  Matcher combined=bundle.matcher(text);
  while(combined.find()){
   String context=text.substring(Math.max(0,combined.start()-120),combined.end());
   if(!context.contains("천장")||context.matches(".*(변경 전|할인|기존에는|예상|가정|루머|유출|아닙니다).*"))continue;
   int n=amount(combined.group(1)),t=amount(combined.group(2)),u=amount(combined.group(3));
   if((count!=0&&(count!=n||sum!=t))||(unit!=0&&unit!=u))return;
   count=n;sum=t;unit=u;
  }
  if(count==0||unit==0||(long)count*unit!=sum)return;
  String scope=text.contains("한국 서버 기준")?"한국 서버 자료":"서버 미확인";
  if(text.contains("AI 자동 번역"))scope+=" · 자동 번역문";
  guide=new JSONObject().put("pulls",count).put("unit",unit).put("currency",currency).put("scope",scope);
  if(Pattern.compile("기간이 지나면 [^.]{1,55}천장 카운트는 초기화됩니다").matcher(text).find())
   guide.put("reset","모집 기간 종료 시");
 }
 static boolean guarantee(String q){return q.equals("한정 캐릭터 천장 예산");}
 // Accept a failed first roll only if both the guarantee and the full cost
 // are supported. Reconcile the one-pull price with the published total.
 void guaranteeGuide(Document d,String game,String currency)throws JSONException{
  if(norm(game).length()<2||!norm(d.title()).contains(norm(game))||sequel(d.title(),game)||
    !d.title().contains("천장")||!currency.matches("[가-힣A-Za-z]{2,8}(?: [가-힣A-Za-z]{1,6})?"))return;
  String token=Pattern.quote(currency),num="([1-9][0-9]{0,2}(?:,[0-9]{3}){1,2}|[1-9][0-9]{0,6})";
  String count="([1-9][0-9]{0,2}) *회";
  Pattern price=Pattern.compile("(?:한 번에|(?<![0-9])1회당) *(?:"+token+" *"+num+"개|"+num+" *"+token+")");
  Pattern sum=Pattern.compile("(?<![0-9])"+count+" *[(](?:패배|실패)[)] *[+] *"+count+" *[(](?:보장|확정)[^)]{0,14}[)] *= *"+count+" *, *"+token+"(?:으로|로)? *"+num+"개");
  Pattern both=Pattern.compile("(?:천장|누적) *(?:횟수|카운트)?(?:가|이)? *(?:없고|0이고|0,?) *픽업 *(?:확정|보장)(?:도|이)? *(?:아니라면|없다면|없을 때) *"+count+" *, *"+token+" *"+num+"개.{0,30}50/50.{0,35}다음.{1,12}픽업으로 확정된 상태라면 *"+count+" *, *"+num+"개");
  int unit=0,limit=0,total=0,remaining=0;
  for(Element el:d.select("p,dd span")){
   String s=el.text();
   if(s.length()>480||!s.contains(currency)||s.matches(".*(루머|유출|변경 전|가정|예상|할인|테스트 서버).*"))continue;
   Matcher m=price.matcher(s);
   while(m.find()){
    int n=amount(m.group(1)==null?m.group(2):m.group(1));
    if(n>100000||unit!=0&&unit!=n)return;
    unit=n;
   }
   Matcher add=sum.matcher(s),pair=both.matcher(s);
   Element prev=el.previousElementSibling();
   int one,all,cost;
   if(prev!=null&&!s.matches(".*(변경|취소|무효).*")&&prev.text().contains("픽업 캐릭터")&&prev.text().contains(currency)&&pair.find()){
    one=amount(pair.group(3));all=amount(pair.group(1));cost=amount(pair.group(2));
    remaining=amount(pair.group(4));
   }else if(s.contains("한정")&&s.matches(".*[1-9][0-9]?%[는가] 픽업 캐릭터.*")&&s.matches(".*다음.{0,12}(?:100%|반드시) 픽업 캐릭터로 확정(?:됩니다|이다|된다).*")&&add.find()){
    one=amount(add.group(1));all=amount(add.group(3));cost=amount(add.group(4));
    if(one!=amount(add.group(2)))return;
   }else continue;
   if(all!=2*one||limit!=0&&(limit!=one||total!=cost))return;
   limit=one;total=cost;
  }
  if(limit==0||unit==0||2*limit*unit!=total||remaining!=0&&remaining!=limit*unit)return;
  guide=new JSONObject().put("guaranteed",limit).put("unit",unit).put("currency",currency);
 }
 static boolean pity(String q){return guarantee(q)||q.matches("한정 (무기|캐릭터|장비|동료|카드) 천장 확률");}
 // Keep the rate conditional on the rare roll. Require a guarantee in the same paragraph.
 void pityGuide(Document d,String game,String q)throws JSONException{
  String title=norm(d.title()),slug=norm(game);
  if(!pity(q)||!title.contains(slug)||title.matches(".*"+Pattern.quote(slug)+"[0-9].*")||!title.contains("천장"))return;
  String type=q.split(" ")[1];
  Pattern always=Pattern.compile("(?:항상|모두|전부|무조건) 픽업 "+type+".{0,22}?(?:늦어도|천장은?|최대) *([1-9][0-9]{0,3})(?:회|뽑)");
  Pattern chance=Pattern.compile("([1-9][0-9]?)%[는가] 픽업 "+type);
  Pattern sum=Pattern.compile("([1-9][0-9]{0,3})회 *[(][^)]{1,18}[)] *[+] *([1-9][0-9]{0,3})회 *[(][^)]{1,18}[)] *= *([1-9][0-9]{0,3})회");
  int limit=0,rate=0,total=0;
  String tip="";
  for(Element p:d.select("p,li")){
   String s=p.text();
   if(s.length()>390||!s.contains("픽업 "+type)||s.contains("루머")||s.contains("유출")||s.matches(".*(예상|가정|테스트 서버|변경 전|비교용).*"))continue;
   Matcher direct=always.matcher(s),odds=chance.matcher(s),rounds=sum.matcher(s);
   int n,r,w;
   if(direct.find()&&s.matches(".*"+type+" *(이벤트|배너|채널).*")&&!s.matches(".*(아니|않|없을).*")){
    n=Integer.parseInt(direct.group(1));w=n;r=100;
    if(s.matches(".*(이월된다|이월됩니다|이월돼|끼리 이어).*"))tip="같은 종류의 배너로 이월";
   }else if(odds.find()&&rounds.find()&&s.contains("한정")&&s.matches(".*다음.{0,18}(100%|반드시) 픽업 "+type+".*")&&!s.matches(".*(아니|않|없을).*")){
    n=Integer.parseInt(rounds.group(1));w=Integer.parseInt(rounds.group(3));r=Integer.parseInt(odds.group(1));
    if(n!=Integer.parseInt(rounds.group(2))||w!=2*n)return;
    tip="픽업 실패 후 다음 최고 등급에서 확정";
   }else continue;
   if(limit>0&&(n!=limit||rate!=r||w!=total))return;
   limit=n;rate=r;total=w;
  }
  if(limit==0)return;
  guide=new JSONObject().put("pity",limit).put("rate",rate).put("worst",total).put("tip",tip);
 }
 static String editionName(Element heading){
  return norm(heading.text().replaceFirst("^[0-9. ]+","").replace("[편집]",""));
 }
 String resourcePage="";
 static boolean production(String q){return q.endsWith(" 생산 비용");}
 // Image labels may carry an edition prefix and a faction suffix. Learn the resource
 // vocabulary from linked captions on the same page, never from the order of cells.
 static String resource(String label){
  String s=label.toLowerCase(Locale.ROOT);
  if(s.matches(".*(광물|미네랄|\\bminerals?\\b).*"))return "광물";
  if(s.matches(".*(가스|\\bgas\\b).*"))return "가스";
  if(s.matches(".*(인구수|보급품|\\bsupply\\b).*"))return "인구수";
  return "";
 }
 static String iconTerm(Element img){
  String[] words=img.attr("alt").toLowerCase(Locale.ROOT).split(" +");
  return words.length>1&&words[1].matches("[a-z]{3,20}")?words[1]:"";
 }
 static Map<String,String> resourceLabels(Document d){
  Map<String,String> labels=new HashMap<>();
  for(Element img:d.select("a[title] img[alt]")){
   String kind=resource(img.closest("a[title]").attr("title")),term=iconTerm(img);
   if(!kind.isEmpty()&&!term.isEmpty()){
    if(labels.containsKey(term)&&!labels.get(term).equals(kind))return null;
    labels.put(term,kind);
   }
  }
  return labels;
 }
 // Only use the default cell of a unit variant gallery on an edition-qualified sheet.
 static String defaultUnitIcon(Document d){
  String image="";
  for(Element cell:d.select("td:has(img[alt^=btn-unit-])")){
   if(!cell.text().equals("기본")||cell.select("img").size()!=1)continue;
   Element icon=cell.selectFirst("img[alt^=btn-unit-][src]");
   Element row=cell.parent(),gallery=row.previousElementSibling();
   if(icon==null||gallery==null||row.childrenSize()<2||!gallery.text().isEmpty()||
      gallery.select("img").size()<row.childrenSize()||
      row.select("img[alt^=btn-unit-]").size()!=row.childrenSize())continue;
   String url=icon.absUrl("src");
   if(!Visuals.usable(url))continue;
   if(!image.isEmpty()&&!image.equals(url))return "";
   image=url;
  }
  return image;
 }
 void productionGuide(Document d,String game,String topic)throws JSONException{
  productionGuide(d,game,topic,Collections.emptyMap());
 }
 void productionGuide(Document d,String game,String topic,Map<String,String> glossary)throws JSONException{
  String base=norm(game),key=norm(topic);
  String title=norm(d.title().split(" [-|] ")[0]);
  // Some articles only list themselves in campaign rosters. Require an exact
  // unit (edition) title before using a standalone performance section.
  String pageName=d.title().split(" [-|] ")[0].trim();
  int qualifier=pageName.lastIndexOf('(');
  boolean qualified=qualifier>0&&pageName.endsWith(")")&&norm(pageName.substring(0,qualifier)).equals(key)
    &&norm(pageName.substring(qualifier+1,pageName.length()-1)).equals(base);
  int slash=pageName.indexOf('/');
  qualified|=slash>0&&pageName.lastIndexOf('/')==slash&&norm(pageName.substring(0,slash)).equals(key)
    &&norm(pageName.substring(slash+1)).equals(base);
  String roster=qualified?base:"",image="";
  // Bind the current page to a unit list and an edition, even on pages with a longer title.
  for(Element self:d.select("a.wiki-self-link[title]")){
   if(!norm(self.attr("title")).equals(title))continue;
   boolean matched=false;
   for(Element part:self.getAllElements())for(TextNode word:part.textNodes())if(norm(word.text()).equals(key))matched=true;
   if(!matched)continue;
   // Responsive rosters may use nested divs instead of a table.
   String edition="";
   int depth=0;
   for(Element group:self.parents()){
    if(++depth>14||group.tagName().equals("body"))break;
    if(!group.tagName().matches("div|table"))continue;
    String label=group.text();
    if(label.length()>8000)break;
    if(!norm(label.substring(0,Math.min(label.length(),120))).matches(".{1,45}(?:의)?유닛.{0,10}목록.*"))continue;
    Element gameLink=group.selectFirst("a[title]");
    if(gameLink!=null)edition=norm(gameLink.attr("title"));
    break;
   }
   if(edition.isEmpty()||(!base.equals(edition)&&!base.equals(edition+"리마스터")))continue;
   if(!roster.isEmpty()&&!roster.equals(edition))return;
   roster=edition;
   Element icon=self.selectFirst("img[src]");
   if(icon!=null&&Visuals.usable(icon.absUrl("src")))image=icon.absUrl("src");
  }
  boolean named=norm(d.title().split(" [-|] ")[0]).equals(key);
  for(Element r:d.select("tr")){
   if(named)break;
   if(r.childrenSize()==2&&r.child(0).text().length()<10&&r.child(0).text().matches("음역|별칭|영문명|원명")&&norm(r.child(1).text().replaceFirst("\\[[0-9]+\\]$","")).equals(key))named=true;
  }
  if(!named&&roster.isEmpty())return;
  Map<String,String> labels=resourceLabels(d);
  if(labels==null)return;
  for(Map.Entry<String,String> item:glossary.entrySet()){
   if(labels.containsKey(item.getKey())&&!labels.get(item.getKey()).equals(item.getValue()))return;
   labels.put(item.getKey(),item.getValue());
  }
  boolean original=false,active=false;
  boolean hasExact=false;
  for(Element heading:d.select("h2"))if(editionName(heading).equals(base))hasExact=true;
  for(Element el:d.select("h2,table")){
   if(el.tagName().equals("h2")){
    String section=editionName(el);
    original=!hasExact&&!section.isEmpty()&&base.equals(section+"리마스터");
    active=section.equals(base)||original;
    if(!hasExact&&!roster.isEmpty()&&section.matches("성능|능력치|유닛정보")){
     active=true;original=!base.equals(roster);
    }
    continue;
   }
   if(!active||!(el.text().startsWith("기본 정보")||!roster.isEmpty()&&el.text().startsWith("비용 ")||(named||!roster.isEmpty())&&el.text().contains("생산 정보 생산 비용 "))||el.text().length()>1600)continue;
   Map<String,String> cost=new LinkedHashMap<>();
   String building="",producer="생산 건물",requires="",hotkey="",timing="";
   for(Element tr:el.select("tr")){
    for(int i=0;i+1<tr.childrenSize();i+=2){
     String k=tr.child(i).text();Element cell=tr.child(i+1);
     if(k.matches("(생산 )?비용")){
      for(Element img:cell.select("img[alt]")){
       String kind=resource(img.attr("alt"));
       if(kind.isEmpty())kind=labels.getOrDefault(iconTerm(img),"");
       Element group=img.closest("div");if(group==null||!cell.getAllElements().contains(group))continue;
       if(kind.isEmpty()){
        if(iconTerm(img).equals("time")&&group.ownText().matches("[0-9]{1,4} [(]아주 빠름 [0-9]{1,4}[)]")){
         String speed=group.ownText();
         if(!timing.isEmpty()&&!timing.equals(speed))return;
         timing=speed;
        }
        continue;
       }
       String v=group.ownText().trim();if(!v.matches("[0-9]{1,5}"))continue;
       if(cost.containsKey(kind)&&!cost.get(kind).equals(v))return;
       cost.put(kind,v);
      }
     }else if(k.matches("(생산|소환|훈련) 건물|생산 유닛")){
      if(!building.isEmpty()&&!building.equals(cell.text()))return;
      building=cell.text();
      producer=k;
     }
     else if(k.matches("필요 건물|요구 ?사항|요구 조건"))requires=cell.text();
     else if(k.endsWith("단축키"))hotkey=cell.text();
    }
   }
   if(cost.containsKey("광물")&&!cost.containsKey("가스")&&!building.isEmpty()&&!glossary.containsValue("가스")){
    for(Element link:el.select("tr a[title][href]")){
     if(!building.startsWith(link.text())||link.text().isEmpty())continue;
     String target=link.absUrl("href");
     if(Web.safe(target)&&Web.host(target).equals(Web.host(d.location())))resourcePage=target;
     break;
    }
   }
   if(!cost.containsKey("광물")||!cost.containsKey("가스")||building.isEmpty()||building.length()>28)continue;
   JSONArray rows=new JSONArray().put(pair("광물",cost.get("광물"))).put(pair("가스",cost.get("가스")));
   if(cost.containsKey("인구수"))rows.put(pair("인구수",cost.get("인구수")));
   rows.put(pair(producer,building+(hotkey.matches("[A-Z]")?"　·　"+hotkey:"")));
   if(!requires.isEmpty()&&requires.length()<30)rows.put(pair("선행 조건",requires));
   if(!timing.isEmpty())rows.put(pair("생산 시간 · 초",timing));
   if(image.isEmpty()&&el.text().contains("생산 정보 생산 비용 ")){
    Element first=el.selectFirst("tr");
    Element icon=first==null?null:first.selectFirst("img[src][alt~=\\b(?i:icon)\\b]");
    if(icon!=null&&Visuals.usable(icon.absUrl("src")))image=icon.absUrl("src");
   }
   if(qualified&&image.isEmpty())image=defaultUnitIcon(d);
   guide=new JSONObject().put("production",rows).put("unitIcon",image).put("note",original?"원작 자료 기준 · 리마스터 별도 검증 필요":"유닛 1기 기준");
   return;
  }
 }
 static boolean combo(String q){return q.endsWith(" 진화 조합")||q.endsWith(" 돌파 조합");}
 static boolean unlockRule(String q){return q.endsWith(" 해금 조건")&&!milestone.matcher(q).find();}
 static boolean discovery(String q){return combo(q)||unlockRule(q);}
 static String weaponLevel(Document d,String level){
  if(!norm(level).equals("최대레벨"))return level;
  int max=0;
  for(Element t:d.select("table")){
   List<Element> rows=t.select("tr");
   if(rows.size()<3||rows.size()>51||!norm(rows.get(0).text()).equals("레벨내용"))continue;
   if(max>0)return level;
   for(int i=1;i<rows.size();i++){
    Element row=rows.get(i);
    if(row.childrenSize()!=2||!norm(row.child(0).text()).equals("lv"+i))return level;
   }
   max=rows.size()-1;
  }
  return max>0?"최대 레벨 ("+max+")":level;
 }
 // Join a support-item table to a separate weapon progression table by exact weapon name.
 void pairedUpgrade(Document d,String topic)throws JSONException{
  String support="",effect="",result="",level="";
  Pattern weapon=Pattern.compile("^"+Pattern.quote(topic)+" *[(]([가-힣A-Za-z0-9 ]{2,24})[)]$");
  for(Element table:d.select("table")){
   List<Element> rows=table.select("tr");
   if(rows.size()<2||rows.size()>150)continue;
   Element head=rows.get(0);
   String header=norm(noNotes(head.text()));
   boolean pair=header.equals("이름설명돌파조합")&&head.childrenSize()==3;
   if(!pair){
    if(!header.startsWith("무기1단계")||!header.endsWith("파이널")||head.childrenSize()>15)continue;
    boolean ordered=true;
    for(int i=1;i<head.childrenSize()-1;i++)if(!norm(head.child(i).text()).equals(i+"단계"))ordered=false;
    if(!ordered)continue;
   }
   for(Element row:rows){
    if(row.childrenSize()!=head.childrenSize())continue;
    if(pair){
     if(!Arrays.asList(noNotes(row.child(2).text()).split(" *, *")).contains(topic))continue;
     String label=noNotes(row.child(0).text());
     if(!label.matches("[가-힣A-Za-z0-9 ]{2,24}")||!support.isEmpty()&&!support.equals(label))return;
     support=label;effect=noNotes(row.child(1).text());
    }else{
     Matcher m=weapon.matcher(noNotes(row.child(0).text()));
     if(!m.matches())continue;
     String rank=head.child(head.childrenSize()-2).text();
     if(!result.isEmpty()&&(!result.equals(m.group(1))||!level.equals(rank)))return;
     result=m.group(1);level=rank;
    }
   }
  }
  if(support.isEmpty()||result.isEmpty()||effect.length()>45)return;
  // Only use a shared image-label prefix if all three icons are present.
  Map<String,String> icons=new HashMap<>();
  for(Element img:d.select("img[alt][src]")){
   String src=img.absUrl("src");
   if(Visuals.usable(src))icons.put(norm(img.attr("alt")),src);
  }
  String prefix=null;
  for(String key:icons.keySet())if(key.endsWith(norm(topic))){
   String p=key.substring(0,key.length()-norm(topic).length());
   if(p.length()<=6&&icons.containsKey(p+norm(support))&&icons.containsKey(p+norm(result))){
    if(prefix!=null){prefix=null;break;}
    prefix=p;
   }
  }
  JSONArray steps=new JSONArray();
  for(String name:new String[]{topic,support,result})steps.put(pair(name,prefix==null?"":icons.get(prefix+norm(name))));
  String extra="";
  for(Element h:d.select("h2,h3,h4,h5,h6")){
   if(!h.text().replaceFirst("^[0-9. ]+","").replace("[편집]","").trim().equals(topic))continue;
   Element block=h;
   for(int i=0;i<5&&block!=null;i++,block=block.parent()){
    Element next=block.nextElementSibling();
    if(next==null||next.selectFirst("h2,h3,h4,h5,h6")!=null)continue;
    String body=next.text();
    if(body.length()>4500||!norm(body).contains(norm(support)))continue;
    Matcher skip=Pattern.compile("단,? ([가-힣0-9 ]{2,30}단계까지 올리면) 돌파스킬 없이 돌파가 가능").matcher(body);
    if(skip.find())extra=skip.group(1)+" 지원품 없이 돌파 가능";
    break;
   }
   break;
  }
  guide=new JSONObject().put("combination",steps).put("level",level).put("breakthrough",true)
    .put("action",effect).put("exception",extra);
 }
 static String noNotes(String s){return s.replaceAll("\\[[A-Za-z0-9가-힣]+\\]","").trim();}
 static JSONObject formulaGuide(Document d,String game,String topic)throws JSONException{
  if(game.isEmpty()||topic.length()<2||!d.title().startsWith(game+" 무기 진화 ")
     ||!d.select("h1").text().startsWith(game+" 무기 진화 "))return null;
  String text=d.body().text();
  if(text.length()>120000||!text.contains("무기를 최대 레벨")||!text.contains("대응 패시브 소지"))return null;
  Pattern formula=Pattern.compile("(?:^|[.,] )"+Pattern.quote(topic)+"[＋+]([가-힣 ]{2,18})=([가-힣 ]{2,20})(?=[,.]|$)");
  String support="",result="";
  for(Element p:d.select("p")){
   Matcher m=formula.matcher(p.text());
   while(m.find()){
    if(!support.isEmpty()&&(!support.equals(m.group(1))||!result.equals(m.group(2))))return null;
    support=m.group(1);result=m.group(2);
   }
  }
  if(support.isEmpty()||!text.contains(result+"("+topic+"＋"+support+")"))return null;
  Matcher chest=Pattern.compile("([1-9][0-9]?분 이후 보스의 보물상자)").matcher(text);
  if(!chest.find())return null;
  String action=chest.group();
  while(chest.find())if(!chest.group().equals(action))return null;
  JSONArray chain=new JSONArray().put(pair(topic,"")).put(pair(support,"")).put(pair(result,""));
  return new JSONObject().put("combination",chain).put("level","최대 레벨")
    .put("action",action+" 열기").put("exception","스테이지별 조건 미확인");
 }
 void discoveryGuide(Document d,String game,String topic,String q)throws JSONException{
  String title=norm(d.title()),slug=norm(game);
  if(!title.contains(slug)||title.matches(".*"+Pattern.quote(slug)+"[0-9].*"))return;
  if(combo(q)){
   if(q.endsWith(" 돌파 조합")){pairedUpgrade(d,topic);return;}
   if(!title.contains(norm(topic)))return;
   Pattern rule=Pattern.compile("^"+Pattern.quote(topic)+" *(?:을|를) (.{1,12}레벨)까지 올리고 (.{1,22}?) *(?:을|를) 보유한 상태에서,? (.{1,44}?) 열면 (.{1,22}?) *(?:으)?로 진화");
   for(Element p:d.select("p")){
    Matcher m=rule.matcher(p.text());if(!m.find())continue;
    String extra="";
    Element next=p.nextElementSibling();
    if(next!=null&&next.tagName().equals("p")&&next.text().matches(".*(일부|예외).*이전.*진화.*")&&next.text().length()<94)extra=next.text();
    JSONArray steps=new JSONArray();
    for(String name:new String[]{topic,m.group(2),m.group(4)}){
     String image="";
     for(Element img:d.select("img[alt][src]")){
      if(norm(img.attr("alt")).equals(norm(name))&&Visuals.usable(img.absUrl("src"))){image=img.absUrl("src");break;}
     }
     steps.put(pair(name,image));
    }
    guide=new JSONObject().put("combination",steps).put("level",weaponLevel(d,m.group(1))).put("action",m.group(3)+" 열기").put("exception",extra);
    return;
   }
  }else{
   if(!extractUnlock(d,topic)&&!catalogCost(d,topic)&&topic.contains(" ")){
    // Strip a trailing classification only when the article title independently lists it.
    int split=topic.lastIndexOf(' ');
    String category=topic.substring(split+1);
    if(category.length()>=2&&title.contains(norm(category)))extractUnlock(d,topic.substring(0,split));
   }
  }
 }
 // Join an explicit catalog entry to its cost within the same article.
 // A possessive prefix alone never establishes an alias.
 boolean catalogCost(Document d,String topic)throws JSONException{
  if(!topic.matches("[가-힣]{2,12}의 [가-힣 ]{2,20}"))return false;
  String key=topic.substring(0,topic.indexOf("의 ")),label="",unit="",amount="";
  Pattern entry=Pattern.compile("^[가-힣 ]{1,12} [-–] "+Pattern.quote(key)+", ([가-힣 ]{2,22})$");
  Pattern currency=Pattern.compile("^(?:각각 )?필요한 ([가-힣 ]{2,18}) (?:개수는|수량은) 아래.*");
  String previous="";
  int remaining=0;
  for(Element e:d.select("p,li,h2,h3,h4")){
   String line=e.text().trim();
   if(line.isEmpty())continue;
   Matcher name=entry.matcher(line);
   if(name.matches()){
    if(!label.isEmpty())return false;
    label=name.group(1);
   }
   Matcher cost=currency.matcher(line);
   if(!label.isEmpty()&&cost.matches()&&previous.contains("해금")&&previous.contains(cost.group(1))
       &&!previous.matches(".*(아니|않|과거|예전|변경).*")){
    if(!unit.isEmpty())return false;
    unit=cost.group(1);
    remaining=15;
   }else if(remaining>0){
    if(e.tagName().startsWith("h"))remaining=0;
    else if(line.startsWith(label+" ")){
     String value=line.substring(label.length()).trim();
     if(!amount.isEmpty()||!value.matches("[-–] [1-9][0-9]{0,3}개"))return false;
     amount=value.substring(2);
    }
    remaining--;
   }
   previous=line;
  }
  if(amount.isEmpty())return false;
  guide=new JSONObject().put("unlockText",unit+" "+amount).put("matchedName",key+" · "+label)
    .put("catalogCost",true).put("warning","질문과 명칭이 다름 · 추가 조건 미확인");
  return true;
 }
 boolean extractUnlock(Document d,String topic)throws JSONException{
   Pattern requirement=Pattern.compile("^"+Pattern.quote(topic)+" *(?:은|는|을|를) (.{2,55}?) (?:해금|잠금 해제)(?:합니다|됩니다|된다|한다)");
   for(Element p:d.select("p")){
    Matcher m=requirement.matcher(p.text());if(!m.find())continue;
    String condition=m.group(1).replaceFirst("하면$",""),warning="";
    if(condition.matches(".*(아니|않|과거|이전 버전|루머|불가능).*"))continue;
    if(condition.isEmpty())continue;
    for(String sentence:p.text().split("[.] +")){
     int excluded=sentence.indexOf("해금 진행이 기록되지 않");
     if(excluded>0&&excluded<=42)warning=sentence.substring(0,excluded)+"해금 진행이 기록되지 않음";
    }
    guide=new JSONObject().put("unlockText",condition).put("warning",warning).put("matchedName",topic);
    return true;
   }
   // Only accept a single labelled requirement on the exact item page.
   if(d.select("h1").size()==1&&norm(d.selectFirst("h1").text()).equals(norm(topic))){
    String condition="";
    for(Element label:d.select("dl dt")){
     if(!norm(label.text()).matches("해금조건|잠금해제조건"))continue;
     Element value=label.nextElementSibling();
     if(!condition.isEmpty()||value==null||!value.tagName().equals("dd"))return false;
     condition=value.text();
     if(!condition.matches(".{2,55}기")||condition.matches(".*(아니|않|과거|이전 버전|루머|불가능).*"))return false;
    }
    if(!condition.isEmpty()){
     guide=new JSONObject().put("unlockText",condition).put("warning","").put("matchedName",topic);
     return true;
    }
   }
   // A matching row can supply art and an effect, never an inferred unlock condition.
   for(Element tr:d.select("tr")){
    if(tr.childrenSize()<3||!tr.select("table").isEmpty())continue;
    if(!norm(tr.child(1).text().split("[(（]")[0]).equals(norm(topic)))continue;
    Element img=tr.child(0).selectFirst("img[src]");
    String effect=tr.child(2).text().split("[.] ")[0];
    if(img==null||!Visuals.usable(img.absUrl("src"))||effect.length()>58||!effect.endsWith("니다"))continue;
    guide=new JSONObject().put("itemArt",img.absUrl("src")).put("effect",effect).put("matchedName",topic);
    return true;
   }
   return false;
 }
 static boolean equipment(String q){return q.endsWith(" 칸 비용")||q.endsWith(" 제공자");}
 static String category(String q){
  String[] words=q.replaceFirst(" (칸 비용|제공자)$","").split(" ");
  return words[words.length-1];
 }
 static boolean sequel(String title,String game){
  return norm(title).matches(".*"+Pattern.quote(norm(game))+"(?:[2-9]|ii|iv).*");
 }
 void equipmentGuide(Document d,String game,String topic,String q)throws JSONException{
  String cat=category(q),title=norm(d.title()),desc=norm(d.select("meta[property=og:description]").attr("content"));
  if(norm(game).isEmpty()||!title.contains(norm(cat))||sequel(title,game)||sequel(desc,game))return;
  if(!title.contains(norm(game))&&!desc.startsWith("게임"+norm(game)+"공략"))return;
  boolean slots=q.endsWith(" 칸 비용");
  for(Element table:d.select("table")){
   Element header=table.selectFirst("tr");if(header==null)continue;
   String keys=norm(header.text());
   int columns=header.childrenSize();
   if(columns<3||!keys.contains(norm(cat)))continue;
   String column=norm(header.child(columns-2).text());
   if(!(slots?column.matches("(필요|장착|소모)?칸(수)?"):column.matches("npc|제공자")))continue;
   for(Element row:table.select("tr")){
    int n=row.childrenSize();if(n<3||row==header)continue;
    Element name=row.child(n-3),value=row.child(n-2),detail=row.child(n-1);
    if(!norm(name.text()).equals(norm(topic))&&!name.select("p").eachText().contains(topic))continue;
    JSONArray rows=new JSONArray();String loc="",image="";
    String v=value.text().replaceAll("\\s",""),effect="";
    if(slots){
     if(!v.matches("🔘{1,12}|[1-9]칸?"))continue;
     int count=v.startsWith("🔘")?v.codePointCount(0,v.length()):Integer.parseInt(v.substring(0,1));
     rows.put(pair("필요한 칸",count+"칸"));
     for(String line:detail.select("p").eachText()){
      if(line.startsWith("[획득법]"))loc=line.replaceFirst("^\\[획득법\\][^가-힣A-Za-z0-9]+","");
      if(line.startsWith("[효과]"))effect=line.substring(4).trim();
     }
     if(!loc.isEmpty()&&loc.length()<44)rows.put(pair("획득처",loc));
    }else{
     if(!v.matches("[가-힣]{2,12}"))continue;
     rows.put(pair("제공자",value.text()));
     Matcher gift=Pattern.compile(Pattern.quote(cat)+"(?:은|는) NPC들에게 ([가-힣]+?)(?:을|를) 선물하면").matcher(d.text());
     if(gift.find())rows.put(pair("받는 방법",gift.group(1)+" 선물"));
     effect=detail.ownText();
    }
    if(!effect.isEmpty()&&effect.length()<=80)rows.put(pair("효과",effect));
    Element icon=row.selectFirst("img[src]");
    if(icon!=null&&Visuals.usable(icon.absUrl("src")))image=icon.absUrl("src");
    guide=new JSONObject().put("gearInfo",rows).put("category",cat).put("location",loc).put("image",image);
    return;
   }
  }
 }
 static boolean harvest(String q){return q.endsWith(" 성장 기간");}
 static boolean skillCost(String q){return q.endsWith(" 비용 피해")||q.matches(".* (에너지|마나|기력) 소모량$");}
 static String actor(String topic){return topic.substring(0,Math.max(0,topic.lastIndexOf(' ')));}
 static String field(Element table,String labels,String format){
  String result="";
  for(Element tr:table.select("tr")){
   if(tr.childrenSize()!=2||!norm(tr.child(0).text()).matches(labels))continue;
   String value=tr.child(1).text().replace(" ","");
   if(!value.matches(format)||!result.isEmpty())return "";
   result=value;
  }
  return result;
 }
 void harvestGuide(Document d,String topic)throws JSONException{
  if(!norm(d.title()).contains(norm(topic)))return;
  for(Element table:d.select("table")){
   Element block=table.parent().tagName().equals("figure")?table.parent():table;
   Element heading=block.previousElementSibling();
   if(heading!=null&&heading.tagName().matches("h[2-5]")&&!norm(heading.text()).contains(norm(topic)))continue;
   String days=field(table,"성장(기간|시간)|첫수확","[1-9][0-9]{0,2}일");
   String season=field(table,"(재배)?계절","(봄|여름|가을|겨울)");
   if(days.isEmpty()||season.isEmpty())continue;
   JSONArray rows=new JSONArray().put(pair("첫 수확",days+" 후")).put(pair("재배 계절",season));
   String repeat=field(table,"재수확(주기|간격)?","[1-9][0-9]?일");
   String amount=field(table,"기본수확량","[1-9][0-9]?개");
   if(!repeat.isEmpty())rows.put(pair("재수확",repeat+"마다"));
   if(!amount.isEmpty())rows.put(pair("기본 수확량",amount));
   guide=new JSONObject().put("metrics",rows).put("category","재배");
   for(Element schedule:d.select("table")){
    if(!norm(schedule.select("th").text()).startsWith("파종일수확횟수"))continue;
    JSONArray dates=new JSONArray();
    for(Element tr:schedule.select("tr")){
     if(tr.childrenSize()<2)continue;
     String date=tr.child(0).text(),count=tr.child(1).text();
     if(date.matches(season+" [0-9]{1,2}(~[0-9]{1,2})?일( 이후)?")&&count.matches("[0-9]{1,2}회"))
      dates.put(pair(date,count));
    }
    Element wrap=schedule.parent().tagName().equals("figure")?schedule.parent():schedule;
    Element note=wrap.previousElementSibling();
    if(note==null||!note.tagName().equals("p"))continue;
    Element scope=note.previousElementSibling();
    if(scope==null||!norm(scope.text()).contains(norm(topic)))continue;
    if(dates.length()>1&&dates.length()<=5){
     guide.put("schedule",dates);
     Matcher condition=Pattern.compile("^(.{1,31})(?:를|을) 적용하지 않았을 때").matcher(note.text());
     if(condition.find())guide.put("condition",condition.group(1)+" 미적용");
    }
    break;
   }
   return;
  }
 }
 void resourceGuide(Document d,String topic,String q)throws JSONException{
  String name=actor(topic),ability=norm(topic.substring(name.length()));
  if(name.isEmpty()||ability.isEmpty()||!norm(d.title()).contains(norm(name)))return;
  String kind=q.replaceFirst(" 소모량$","");kind=kind.substring(kind.lastIndexOf(' ')+1);
  Pattern metric=Pattern.compile("^(?:원소)?("+kind+"(?:소모량|요구량|비용)|(?:기본)?지속시간|재사용대기시간|쿨타임)[:：]([0-9]{1,4}(?:[.][0-9]+)?)(초?)[.]?$");
  for(Element list:d.select("ul,ol")){
   Element section=list;
   for(int i=0;i<3&&section.parent()!=null&&section.previousElementSibling()==null;i++)section=section.parent();
   Element heading=section.previousElementSibling();
   if(heading!=null&&heading.text().isEmpty())heading=heading.previousElementSibling();
   if(heading==null||heading.text().length()>42||!norm(heading.text()).endsWith(ability))continue;
   String cost="",cool="",duration="";
   for(Element li:list.children()){
    Matcher m=metric.matcher(li.text().replaceAll("\\s",""));
    if(!m.matches())continue;
    if(m.group(1).startsWith(kind)&&m.group(3).isEmpty()){
     if(!cost.isEmpty())return;
     cost=m.group(2);
    }else if(!m.group(3).isEmpty()){
     if(m.group(1).contains("지속"))duration=m.group(2)+"초";
     else cool=m.group(2)+"초";
    }
   }
   if(cost.isEmpty())continue;
   JSONArray rows=new JSONArray().put(pair(kind+" 소모",cost));
   if(!duration.isEmpty())rows.put(pair("기본 지속",duration));
   if(!cool.isEmpty())rows.put(pair("재사용 대기",cool));
   String image="";
   Element next=list.nextElementSibling();
   if(next!=null&&next.tagName().equals("p")&&next.select("img[src]").size()==1)
    image=next.selectFirst("img[src]").absUrl("src");
   guide=new JSONObject().put("metrics",rows).put("category","스킬").put("caption",heading.text())
    .put("image",Visuals.usable(image)?image:"");
   return;
  }
 }
 static boolean upgrade(String q){return q.endsWith(" 강화 피해")||q.endsWith(" 강화 방어도");}
 static boolean ammo(String q){return q.endsWith(" 사용 탄약");}
 static String shortTitle(String game){
  String tail=game.substring(game.lastIndexOf(' ')+1);
  return tail.length()>=4&&tail.matches("[가-힣]+")?tail:game;
 }
 static boolean itemName(String heading,String topic){
  return Pattern.compile("(?i)(?<![a-z0-9-])"+Pattern.quote(topic)+"(?![a-z0-9-])").matcher(heading).find();
 }
 static boolean inventoryPage(Document d,String game,String topic){
  if(!itemName(d.title(),topic)||sequel(d.title(),shortTitle(game)))return false;
  if(Research.belongs(d,game))return true;
  // Require the localized game name to be linked to the title's original spelling.
  if(exactTitle(d.title(),topic)){
   for(Element link:d.select("a[title]")){
    String original=norm(link.attr("title"));
    if(original.length()>=4&&norm(d.title()).contains(original)&&!sequel(d.title(),original)
      &&norm(link.text()).endsWith(norm(game)))return true;
   }
  }
  String shortName=shortTitle(game);
  return !shortName.equals(game)&&d.title().endsWith("| "+shortName)
   &&d.selectFirst("[data-item-size]")!=null&&itemName(d.select("h1").text(),topic);
 }
 static final Pattern roundSize=Pattern.compile("(?i)(?<![0-9.])([0-9]{1,2}(?:[.][0-9]{1,2})?(?:[x×][0-9]{1,3})?mm)(?![a-z0-9])");
 void ammoGuide(Document d,String topic)throws JSONException{
  if(exactTitle(d.title(),topic))for(Element row:d.select("tr")){
   if(row.childrenSize()!=2||!norm(row.child(0).text()).matches("(장탄수)?(사용)?탄약"))continue;
   Matcher size=roundSize.matcher(row.child(1).text());
   if(!size.find())continue;
   String value=size.group(1);if(size.find())continue;
   Element table=row.closest("table");if(table==null)continue;
   JSONArray rows=new JSONArray().put(pair("사용 탄약",value));
   String modes=field(table,"발사모드","[가-힣0-9/·,]{2,24}");
   if(!modes.isEmpty())rows.put(pair("발사 모드",modes.replace("/"," · ")));
   String image="";
   Element first=table.selectFirst("tr");
   if(first!=null&&first.select("img[src]").size()==1)image=first.selectFirst("img[src]").absUrl("src");
   guide=new JSONObject().put("metrics",rows).put("category","탄약").put("ammoSize",value).put("image",Visuals.usable(image)?image:"");
   return;
  }
  Element h=d.selectFirst("h1");
  if(h==null||!itemName(h.text(),topic))return;
  Element section=h.closest("section");
  if(section==null&&h.nextElementSibling()!=null)section=h.nextElementSibling().selectFirst("section");
  if(section==null)return;
  for(Element description:section.select("p")){
   if(!itemName(description.text(),topic))continue;
   Matcher size=roundSize.matcher(description.text());
   if(!size.find())continue;
   String ammo=size.group(1);
   if(size.find()||!Pattern.compile("(?<![0-9.])"+Pattern.quote(ammo.substring(0,ammo.length()-2))+"(?![0-9.])").matcher(h.text()).find())continue;
   JSONArray rows=new JSONArray().put(pair("사용 탄약",ammo.replace("x","×")));
   Element slot=section.selectFirst("[data-item-size]");
   if(slot!=null&&slot.attr("data-item-size").matches("[1-9]x[1-9]"))
    rows.put(pair("가방 공간",slot.attr("data-item-size").replace("x"," × ")+"칸"));
   for(Element quest:section.parent().select("a[href*=/quest/]")){
    Element goal=quest.nextElementSibling();
    if(goal==null||!goal.text().matches("퀘스트를 완료하는 데 필요합니다 *x[0-9]{1,2}"))continue;
    String name=quest.text().replaceFirst("^탐구 +","");
    if(name.length()<=28)rows.put(pair("퀘스트 필요",name+" · "+goal.text().split("x")[1]+"개"));
    break;
   }
   String image="";
   for(Element img:section.select("img[alt][src]"))if(img.attr("alt").equals(h.text()))image=img.absUrl("src");
   guide=new JSONObject().put("metrics",rows).put("category","탄약").put("image",Visuals.usable(image)?image:"");
   return;
  }
 }
 // Stop at the first hit. Only the all-miss path matters, even when the rate rises.
 static JSONObject drawForecast(int draws,double base,int after,double step)throws JSONException{
  if(draws<1||draws>999||!(base>=0&&base<=100)||after<0||!(step>=0&&step<=100))return null;
  double miss=1;
  boolean guaranteed=false;
  for(int i=1;i<=draws;i++){
   double chance=base+Math.max(0,i-after)*step;
   if(chance>=100){guaranteed=true;miss=0;break;}
   miss*=1-chance/100;
  }
  return new JSONObject().put("draws",draws).put("miss",miss*100).put("certain",guaranteed)
    .put("increasing",step>0&&draws>after);
 }
 // Condition on the first success, then start a fresh streak for the remaining draws.
 static JSONObject multipleDraws(int draws,int goal,double base,int after,double step)throws JSONException{
  JSONObject result=drawForecast(draws,base,after,step);
  if(result==null||goal<1||goal>10||goal>draws)return null;
  if(goal==1)return result;
  double[] first=new double[draws+1],below=new double[draws+1];
  below[0]=1;
  int limit=draws+1;
  for(int i=1;i<=draws;i++){
   double chance=Math.min(1,(base+Math.max(0,i-after)*step)/100);
   first[i]=below[i-1]*chance;
   below[i]=below[i-1]*(1-chance);
   if(chance==1){limit=i;break;}
  }
  double[] noHit=below.clone();
  for(int k=2;k<=goal;k++){
   for(int n=draws;n>=k;n--){
    double sum=noHit[n];
    for(int i=1;i<=Math.min(n,limit);i++)sum+=first[i]*below[n-i];
    below[n]=Math.min(1,sum);
   }
   below[k-1]=1;
  }
  return result.put("minimum",goal).put("miss",below[draws]*100).put("certain",limit*goal<=draws);
 }
 static boolean draw(String q){return q.endsWith(" 등급 확률");}
 static String rankOf(String q){
  String[] words=q.split(" ");
  return words[words.length-3];
 }
 static final Pattern pct=Pattern.compile("(?:100|[0-9]{1,2})(?:[.][0-9]{1,6})?%");
 static boolean completeRates(Map<String,String> rates){
  if(rates.size()<2||rates.size()>6)return false;
  java.math.BigDecimal sum=java.math.BigDecimal.ZERO;
  for(String v:rates.values()){
   if(!pct.matcher(v).matches())return false;
   sum=sum.add(new java.math.BigDecimal(v.substring(0,v.length()-1)));
  }
  return sum.compareTo(java.math.BigDecimal.valueOf(100))==0;
 }
 void drawGuide(Document d,String game,String pool,String q)throws JSONException{
  String target=rankOf(q),key=norm(game),title=d.title().split(" [-—–|] ",2)[0];
  boolean scoped=norm(title).equals(key+norm(pool));
  String heading=d.select("h1").text().replaceFirst(" [-—–|] (?:확률|모집|뽑기|소환).*","");
  if(!scoped&&!norm(heading).equals(key))return;
  for(Element table:d.select("table")){
   Element header=table.selectFirst("tr");if(header==null)continue;
   Map<String,String> rates=new LinkedHashMap<>();
   JSONArray notes=new JSONArray();
   int after=0;double step=0;boolean resets=false;
   if(scoped&&norm(header.text()).matches("(레어도|희귀도|등급)(출현|획득|등장)?확률")){
    for(Element row:table.select("tr")){
     if(row==header||row.childrenSize()!=2)continue;
     String label=row.child(0).text().trim();
     if(label.matches("★{1,9}"))label=label.length()+"성";
     if(!label.matches("[1-9]성|[A-Z]{1,5}"))continue;
     if(rates.put(label,row.child(1).text().replace(" ",""))!=null)return;
    }
    if(!completeRates(rates)||!rates.containsKey(target))continue;
    String body=d.text();
    String grade=Pattern.quote(target);
    Matcher bonus=Pattern.compile("기본 "+grade+" 확률은 "+Pattern.quote(rates.get(target))+".{0,12}? ([0-9]{1,3})번째에도 "+grade+"이 나오지 않을 경우 1회마다 "+grade+" 등장확률이 ([0-9.]+)%p씩 증가").matcher(body);
    if(bonus.find()){
     if(!bonus.group(2).matches("[0-9]{1,3}(?:[.][0-9]{1,6})?"))return;
     after=Integer.parseInt(bonus.group(1));step=Double.parseDouble(bonus.group(2));
     if(after==0||step<=0||step>100)return;
     notes.put(pair("확률 상승",bonus.group(1)+"회 미획득 후 매회 +"+bonus.group(2)+"%p"));
     String near=body.substring(bonus.end(),Math.min(body.length(),bonus.end()+230));
     Matcher guarantee=Pattern.compile("([0-9]{1,3})회차에 도달하면 100%").matcher(near);
     if(guarantee.find()&&Integer.parseInt(guarantee.group(1))>Integer.parseInt(bonus.group(1)))notes.put(pair("연속 미획득 시",guarantee.group(1)+"회째 "+target+" 확정"));
     resets=near.contains(target+"을 획득하는 순간 즉시 "+rates.get(target)+"로 초기화");
     if(resets)notes.put(pair("초기화",target+" 획득 시 기본 확률로 복귀"));
    }
   }else{
    for(Element row:table.select("tr")){
     if(row==header||row.childrenSize()<2||row.childrenSize()!=header.childrenSize()||!norm(row.child(0).text()).equals(norm(pool)))continue;
     for(int i=1;i<header.childrenSize();i++){
      String label=header.child(i).text(),v=row.child(i).text();
      if(label.matches("[A-Z]{1,5}|[1-9]성")&&pct.matcher(v).matches()){
       if(rates.put(label,v)!=null)return;
      }else if(label.equals("비고")){
       Matcher extra=Pattern.compile("(?<![A-Za-z])([A-Z]{1,5}|[1-9]성) +([0-9.]+%)").matcher(v);
       int end=0;
       while(extra.find()){
        if(rates.put(extra.group(1),extra.group(2))!=null)return;
        end=extra.end();
       }
       String tip=v.substring(end).replaceFirst("^[. ·,]+","");
       if(tip.matches("[가-힣 ,·]{3,38}"))notes.put(pair("조건",tip));
      }else if(label.equals("마일리지")&&v.matches("[가-힣0-9 /]{2,25}"))notes.put(pair("누적 보상",v));
     }
    }
   }
   if(!completeRates(rates)||!rates.containsKey(target))continue;
   JSONArray chart=new JSONArray().put(pair(target,rates.get(target)));
   for(Map.Entry<String,String> r:rates.entrySet())if(!r.getKey().equals(target))chart.put(pair(r.getKey(),r.getValue()));
   guide=new JSONObject().put("distribution",chart).put("rules",notes)
     .put("drawRule",new JSONObject().put("after",after).put("step",step));
   Matcher count=Pattern.compile(Pattern.quote(pool)+" ([1-9][0-9]{0,2})회 (?:([1-9]|10)회이상 )?"+Pattern.quote(target)+" 등급 확률").matcher(q);
   if(count.matches()){
    double base=Double.parseDouble(rates.get(target).replace("%",""));
    int goal=count.group(2)==null?1:Integer.parseInt(count.group(2));
    if(goal>1&&step>0&&!resets)guide.put("resetUnknown",true);
    else guide.put("forecast",multipleDraws(Integer.parseInt(count.group(1)),goal,base,after,step));
   }
   return;
  }
 }
 static boolean raidEntry(String q){return q.endsWith(" 입장 명성")||q.matches(".+ (하드|노말|이지|익스트림|헬) 입장 레벨");}
 static String raidTitle(String title){
  return title.split(" [-–—|] ",2)[0].split("/",2)[0].replaceFirst("^.{1,30}? *[:：] *","").trim();
 }
 static boolean linkedGame(Document d,String game){
  if(sequel(d.title(),game))return false;
  if(Research.belongs(d,game))return true;
  for(Element a:d.select("a[title]"))
   if(norm(a.attr("title").split("/",2)[0]).equals(norm(game)))return true;
  return false;
 }
 static String admission(String text){
  String clean=text.replaceAll("\\[[0-9]+\\]","");
  Matcher m=Pattern.compile("입장 명성 *[:：] *([0-9][0-9,]*(?: *→ *[0-9][0-9,]*)*)").matcher(clean);
  if(!m.find())return "";
  String rest=clean.substring(m.end()).trim();
  if(rest.startsWith("→")||rest.startsWith("~")||rest.startsWith("이하"))return "";
  String value=m.group(1).replaceFirst("^.*→ *","");
  if(!value.matches("[1-9][0-9]{0,6}|[1-9][0-9]{0,2}(?:,[0-9]{3}){1,2}")||m.find())return "";
  return value;
 }
 static boolean raidIdentity(String title,String game,String topic){
  String name=raidTitle(title);
  return norm(name).equals(norm(topic))||norm(name).equals(norm(topic+game))&&
   name.matches(Pattern.quote(topic)+" *\\("+Pattern.quote(game)+"\\)");
 }
 static boolean raidChart(Document d,String game,String topic){
  if(!d.select("h1").text().equals(topic+" 패턴 정리")||sequel(d.title(),game))return false;
  for(Element a:d.select("a[title]"))if(a.attr("title").equals(game+" 사이트 열기"))return true;
  return false;
 }
 // A launch notice is historical evidence only. Never compare it with live player stats.
 void launchEntry(Document d,String game,String topic)throws JSONException{
  if(!Research.belongs(d,game)||sequel(d.title(),game))return;
  String heading=d.selectFirst("h1")==null?"":d.selectFirst("h1").text();
  Matcher season=Pattern.compile("(시즌 [0-9]{1,2} Act [0-9]{1,2})[.] "+Pattern.quote(topic)).matcher(heading);
  if(!season.matches())return;
  Matcher amount=Pattern.compile("<"+Pattern.quote(topic)+"> 채널은 명성 ([1-9][0-9]{0,2},[0-9]{3})부터 입장이 가능합니다").matcher(d.body().text());
  if(!amount.find())return;
  String fame=amount.group(1);
  if(amount.find())return;
  for(Element table:d.select("table")){
   Map<String,String> data=new HashMap<>();
   for(Element tr:table.select("tr"))if(tr.childrenSize()==2&&data.put(tr.child(0).text(),tr.child(1).text())!=null)return;
   if(!fame.equals(data.get("권장 명성")))continue;
   String level=data.getOrDefault("입장 레벨",""),party=data.getOrDefault("권장 파티 인원","");
   if(!level.matches("[0-9]{2,3}레벨")||!party.matches("[0-9]{1,2}인"))return;
   JSONArray rows=new JSONArray().put(pair("당시 명성",fame)).put(pair("당시 레벨",level)).put(pair("당시 권장 인원",party));
   guide=new JSONObject().put("category",season.group(1)+" · 시즌 공지").put("metrics",rows)
    .put("profile",true).put("historical",true).put("condition","현재 입장 명성 미확인").put("image","");
   return;
  }
 }
 static String sharedEntry(Document guide,String game,String topic,String mode,String level,String area){
  if(!guide.title().endsWith(" | "+game)||!guide.title().contains("가이드"))return "";
  String found="";
  for(Element heading:guide.select("h1")){
   if(!heading.text().equals(topic))continue;
   Element wrap=heading.nextElementSibling();
   if(wrap==null)continue;
   Element table=wrap.selectFirst("table");
   if(table==null||!table.select("thead th").text().equals("선행 퀘스트 난이도 처치 가능 횟수 입장 가능 레벨"))continue;
   Elements body=table.select("tbody > tr");
   if(body.isEmpty()||body.first().childrenSize()!=4)continue;
   Element row=body.first();
   String span=row.child(3).attr("rowspan");
   if(!span.matches("[2-9]")||!span.equals(row.child(0).attr("rowspan"))||!span.equals(row.child(2).attr("rowspan")))continue;
   int n=Integer.parseInt(span);
   String zone=row.child(0).text().replaceAll("[^가-힣 ]","").trim();
   if(zone.length()<2||!Arrays.asList(area.split(" ")).contains(zone)||body.size()<n||
      !row.child(3).text().matches("Lv[.] "+Pattern.quote(level)+" ~ Lv[.] *[1-9][0-9]{1,2}"))continue;
   Set<String> modes=new HashSet<>();
   for(int j=0;j<n;j++){
    Element r=body.get(j);
    if(r.childrenSize()!=(j==0?4:1)||!modes.add(r.child(j==0?1:0).text().replace("노멀","노말")))return "";
   }
   if(!modes.contains(mode))continue;
   if(!found.isEmpty())return "";
   found=zone;
  }
  return found;
 }
 void raidGuide(Document wiki,Document manual,String game,String topic,String mode)throws JSONException{
  if(!linkedGame(wiki,game)||!raidIdentity(wiki.title(),game,topic))return;
  String text=wiki.body().text();
  String image=wiki.select("meta[property=og:image]").attr("abs:content");
  JSONArray rows=new JSONArray();
  String note;
  if(mode.isEmpty()){
   if(wiki.title().split(" [-–—|] ",2)[0].contains("/"))return;
   String fame=admission(text);
   if(fame.isEmpty())return;
   rows.put(pair("입장 명성",fame));
   Matcher level=Pattern.compile("입장 레벨 *: *(\\d{1,3}) 참여 인원 *: *(최대 )?(\\d{1,2})인 입장 명성").matcher(text);
   if(!level.find())return;
   rows.put(pair("입장 레벨",level.group(1))).put(pair("참여 인원",(level.group(2)==null?"":level.group(2))+level.group(3)+"인"));
   Matcher weekly=Pattern.compile("주간 입장 제한 (\\d+회),? 주간 보상 제한 (\\d+회)").matcher(text);
   if(weekly.find()){
    rows.put(pair("주간 제한","입장 "+weekly.group(1)+" · 보상 "+weekly.group(2)));
    if(text.substring(weekly.end(),Math.min(text.length(),weekly.end()+110)).matches(".*실패 *시 주간 입장 횟수 복구.*"))
     rows.put(pair("실패 시","주간 입장 횟수 복구"));
   }
   note="기본 모드 기준　·　다른 난이도 제외";
  }else{
   if(manual==null)return;
   boolean chart=raidChart(manual,game,topic);
   boolean guidePage=manual.title().endsWith(" | "+game)&&manual.title().contains("가이드");
   if(!guidePage&&!chart&&!norm(manual.select("h1").text()).equals(norm(topic)))return;
   Matcher level=Pattern.compile("입장 가능 레벨 ([0-9]{1,3}) 출현 지역 ([가-힣 ]{1,20}?) 주요 보상").matcher(text);
   if(!level.find())return;
   String zone=guidePage?sharedEntry(manual,game,topic,mode,level.group(1),level.group(2)):"";
   if(guidePage&&zone.isEmpty())return;
   boolean verified=guidePage;
   if(!guidePage)for(Element table:manual.select("table")){
    Element head=table.selectFirst("tr");
    if(chart){
     if(head==null||head.childrenSize()<3||!head.child(0).text().equals("난이도")||
        !head.child(1).text().equals("입장 레벨")||!head.child(2).text().equals("보스 레벨"))continue;
     for(Element tr:table.select("tr")){
      if(tr.childrenSize()==0||!tr.child(0).text().equals(mode))continue;
      if(verified||tr.childrenSize()!=head.childrenSize()||!tr.child(1).text().equals(level.group(1))||
         !tr.child(2).text().matches("[0-9]{1,3}"))return;
      rows.put(pair("최소 레벨",level.group(1))).put(pair("보스 레벨",tr.child(2).text()));
      verified=true;
     }
     continue;
    }
    if(head==null||head.childrenSize()!=2||!Arrays.asList(head.child(1).text().split(" */ *")).contains(mode))continue;
    for(Element tr:table.select("tr")){
     if(tr.childrenSize()!=2||!tr.child(0).text().equals("최저 입장 가능 레벨"))continue;
     if(!tr.child(1).text().equals(level.group(1)))return;
     verified=true;
    }
   }
   if(!verified)return;
   if(!chart)rows.put(pair("최소 레벨",level.group(1)));
   rows.put(pair("출현 지역",level.group(2)));
   if(guidePage){
    Matcher quest=Pattern.compile("퀘스트: [(]Lv[.]"+level.group(1)+"[)] "+Pattern.quote("["+zone+"]")+" ([가-힣0-9 ]{2,28}?) 완료").matcher(text);
    if(quest.find())rows.put(pair("선행 퀘스트",quest.group(1)));
   }
   String guideText=manual.body().text();
   Matcher quest=Pattern.compile("선행 퀘스트 *- *'([^']{1,32})'").matcher(guideText);
   if(quest.find())rows.put(pair("선행 퀘스트",quest.group(1)));
   Matcher count=Pattern.compile("([가-힣/]+) *: *각각 일일 최대 (\\d+회) 입장 가능").matcher(guideText);
   if(count.find()&&Arrays.asList(count.group(1).split("/")).contains(mode))rows.put(pair("일일 입장","최대 "+count.group(2)));
   Matcher clear=Pattern.compile("처치 가능 횟수 *- *([가-힣/]+) *: *한 *달 *동안 (\\d+회) 클리어 가능").matcher(guideText);
   if(clear.find()&&Arrays.asList(clear.group(1).split("/")).contains(mode))rows.put(pair("월간 클리어",clear.group(2)+" · "+clear.group(1)));
   note=mode+"　·　"+Web.host(manual.location())+" 대조";
  }
  guide=new JSONObject().put("category","입장 조건").put("metrics",rows).put("profile",true)
   .put("condition",note).put("image",Visuals.usable(image)?image:"");
 }
 static boolean entry(String q){return q.endsWith(" 입장 레벨");}
 static boolean entryTitle(String title,String topic){
  String first=title.split(" [-–—|] ",2)[0];
  String name=norm(topic);
  return norm(first).equals(name)||norm(title).contains(name+"공략");
 }
 static String mapAfter(Element heading,String topic){
  for(Element el=heading.nextElementSibling();el!=null;el=el.nextElementSibling()){
   if(el.tagName().matches("h[1-6]"))break;
   if(!el.tagName().equals("figure"))continue;
   Element img=el.selectFirst("img[src]");
   if(img==null)continue;
   String caption=el.select("figcaption").text();
   for(Element n=el.nextElementSibling();caption.isEmpty()&&n!=null&&n.tagName().equals("p");n=n.nextElementSibling())caption=n.text().trim();
   if(norm(caption).matches(Pattern.quote(norm(topic))+"(?:입구|입장|던전|인던)?(?:위치|지도)"))return img.absUrl("src");
   break;
  }
  return "";
 }
 void entryGuide(Document d,String topic)throws JSONException{
  if(!entryTitle(d.title(),topic))return;
  JSONArray rows=new JSONArray();
  String image="",range="";
  for(Element h:d.select("h1,h2,h3")){
   Matcher level=Pattern.compile("^(.+?) *[(]입장 가능한 (?:최저|최소) 레벨 *: *([1-9][0-9]{0,2}) *레벨[)]$").matcher(h.text());
   if(!level.matches()||!norm(level.group(1)).equals(norm(topic)))continue;
   rows.put(pair("최소 입장",level.group(2)+"레벨"));
   Matcher band=Pattern.compile("공략 *[(]([0-9]{1,3})[~-]([0-9]{1,3})[)]").matcher(d.title());
   if(band.find()&&Integer.parseInt(level.group(2))<=Integer.parseInt(band.group(1))&&Integer.parseInt(band.group(1))<=Integer.parseInt(band.group(2)))rows.put(pair("공략 구간",band.group(1)+"~"+band.group(2)+"레벨"));
   Element next=h.nextElementSibling();
   if(next!=null&&next.tagName().equals("p")){
    Matcher feature=Pattern.compile("^[-–] *([가-힣 ]{2,15}) 사용 가능 레벨 *: *([0-9]{1,3})[-~]([0-9]{1,3})$").matcher(next.text());
    if(feature.matches())rows.put(pair(feature.group(1),feature.group(2)+"~"+feature.group(3)+"레벨"));
   }
   for(Element p:h.parent().select("p")){
    Matcher where=Pattern.compile("^(.+?)[은는] (.{2,43}?)를 통해 입장").matcher(p.text());
    if(where.find()&&norm(where.group(1)).equals(norm(topic))){
     rows.put(pair("입구",where.group(2).replace("에 위치한 "," · ")));break;
    }
   }
   image=mapAfter(h,topic);
   break;
  }
  if(rows.length()==0)for(Element table:d.select("table")){
   String levels=field(table,"레벨","[1-9][0-9]{0,2}~[1-9][0-9]{0,2}");
   if(levels.isEmpty()||!norm(table.text()).contains(norm(topic)))continue;
   String min=levels.split("~")[0];
   if(Integer.parseInt(min)>Integer.parseInt(levels.split("~")[1]))continue;
   Element unlock=d.selectFirst("h3:matchesOwn(^개방 조건$)");
   if(unlock==null||unlock.nextElementSibling()==null)continue;
   String quest=unlock.nextElementSibling().text();
   if(!quest.matches("\\["+min+"\\] *.{2,35}"))continue;
   rows.put(pair("최소 입장",min+"레벨")).put(pair("개방 퀘스트",quest.substring(quest.indexOf(']')+1).trim()));
   range=levels;
   for(Element b:d.select("b,strong")){
    if(!norm(b.text()).equals("적정레벨"))continue;
    Element box=b.parent();
    String stats=box.text();
    if(stats.length()>160||!stats.contains(levels))continue;
    Matcher summary=Pattern.compile("제한 시간: *([0-9]+분) 유형: *([0-9]+인) 던전 위치: *(.{1,32})$").matcher(stats);
    if(!summary.find())continue;
    rows.put(pair("파티 · 시간",summary.group(2)+" · "+summary.group(1))).put(pair("입구",summary.group(3)));
    Element map=box.selectFirst("figure img[src]");
    if(map!=null)image=map.absUrl("src");
    break;
   }
   break;
  }
  if(rows.length()==0)return;
  guide=new JSONObject().put("metrics",rows).put("category","던전 입장").put("entrance",true).put("image",Visuals.usable(image)?image:"");
  if(!range.isEmpty())guide.put("levelRange",range);
 }
 static boolean frames(String q){return q.endsWith(" 가드 프레임")||q.endsWith(" 발동 프레임");}
 static void fighterNames(String title,String name,Set<String> names){
  Matcher m=Pattern.compile("(?<![가-힣a-zA-Z])"+Pattern.quote(name)+" *[(]([A-Za-z]{2,18})[)]").matcher(title);
  if(m.find())names.add(m.group(1));
 }
 // Translate the three parts of a normal attack independently of game and roster.
 static String normalAttack(String move){
  Matcher parts=Pattern.compile("(앉아|앉은|서서|점프)(약|중|강)(손|발|펀치|킥)").matcher(norm(move));
  if(!parts.matches())return norm(move);
  String pose=parts.group(1).startsWith("앉")?"crouching":parts.group(1).equals("점프")?"jumping":"standing";
  String power=parts.group(2).equals("약")?"light":parts.group(2).equals("중")?"medium":"heavy";
  return pose+power+(parts.group(3).matches("손|펀치")?"punch":"kick");
 }
 static String moveScript(Document definition,String move){
  if(!definition.title().split(" [-|–] ",2)[0].equals(move)||!definition.select("h1").text().equals(move))return "";
  Matcher m=Pattern.compile(Pattern.quote(move)+" *[(（]([一-龥]{2,12})[,，)）]").matcher(definition.body().text());
  if(!m.find())return "";
  String name=m.group(1);
  while(m.find())if(!m.group(1).equals(name))return "";
  return name;
 }
 static String strengthLabel(Document page,String power,String script){
  if(script.isEmpty()||!power.matches("[약중강]"))return "";
  String index="약중강";
  String level="LMH".substring(index.indexOf(power),index.indexOf(power)+1);
  String ideogram="弱中強".substring(index.indexOf(power),index.indexOf(power)+1);
  String label="";
  for(Element card:page.select("article[data-ml-search]")){
   String data=card.attr("data-ml-search");
   if(!(" "+data+" ").contains(" "+ideogram+" "+script+" "))continue;
   Element link=card.selectFirst("a[href]");
   if(link==null||!label.isEmpty()||!link.text().matches(level+" [A-Za-z '-]{2,36}")||
      !data.startsWith(link.text().toLowerCase(Locale.ROOT)+" "))return "";
   label=link.text();
  }
  return label;
 }
 static String command(Element scope){
  if(scope==null)return "";
  List<String> buttons=new ArrayList<>();
  for(Element img:scope.select("img[alt]")){
   String token=img.attr("alt").trim();
   if(!token.matches("[a-zA-Z0-9]{1,4}|[↑↗→↘↓↙←↖+×]"))return "";
   buttons.add(token.toUpperCase(Locale.ROOT));
  }
  int n=buttons.size();
  if(n>=2&&n<=8&&scope.text().equals("(동시에)")&&buttons.get(n-2).matches("[1-9]")&&buttons.get(n-1).matches("[LR][PK]")){
   String button=buttons.remove(n-1);
   buttons.set(n-2,buttons.get(n-2)+"+"+button);
  }
  return buttons.size()<=8?String.join(" ",buttons):"";
 }
 static String stat(Element card,String key){
  for(Element label:card.select("span,li,b")){
   if(!label.ownText().equals(key))continue;
   Element value=label.nextElementSibling();
   String number=value==null?label.parent().ownText():value.text();
   if(number.matches("[+−-]?[0-9]{1,3}F?"))return number.replace("F","").replace('−','-');
  }
  return "";
 }
 static String fighterIn(String title,Set<String> names){
  for(String n:names)if(Pattern.compile("(?i)(?<![가-힣a-z0-9])"+Pattern.quote(n)+"(?![가-힣a-z0-9])").matcher(title).find())return n;
  return "";
 }
 // Require an explicit definition in the verified profile and a matching move in the frame table.
 static String definedMove(Document bio,Document table,String shortName){
  if(!shortName.matches("[가-힣]{2,8}"))return "";
  Matcher m=Pattern.compile("(?<![가-힣])"+Pattern.quote(shortName)+"(?:이)?라고 하면 (?:이 )?([가-힣]{2,16})(?:을|를) 말한").matcher(bio.body().text());
  if(!m.find())return "";
  String key=m.group(1);
  while(m.find())if(!m.group(1).equals(key))return "";
  for(Element label:table.select("li p"))if(norm(label.text()).equals(key))return label.text();
  return "";
 }
 // Accept an abbreviated modifier only when the base article also
 // names the requested form and lists the corresponding short stem.
 static String variantMove(Document definition,Document table,String requested){
  String base=definition.title().split(" - ",2)[0];
  if(!base.matches("[가-힣]{3,8}")||!requested.matches("[가-힣]"+Pattern.quote(base)))return "";
  String body=definition.body().text();
  if(!body.contains(requested))return "";
  String stem=requested.substring(0,requested.length()-1),match="";
  for(Element label:table.select("li p")){
   String text=norm(label.text());
   if(!text.matches("[가-힣]{2,4}"+Pattern.quote(base)))continue;
   if(!Pattern.compile(Pattern.quote(text)+" *[(] *"+Pattern.quote(stem)+" *(?:,|[)])").matcher(body).find())continue;
   if(!match.isEmpty()&&!match.equals(text))return "";
   match=text;
  }
  return match;
 }
 static boolean profileLabel(String full,String name){
  return full.matches(Pattern.quote(name)+"(?: [가-힣]{1,10})?")||full.matches("[가-힣]{1,10} "+Pattern.quote(name));
 }
 static String profileName(Document d,String game,String topic){
  String name=owner(topic),full=d.title().split(" [-|–] ")[0];
  if(!profileLabel(full,name)||
    !norm(d.body().text()).contains(norm(game))||!norm(d.body().text()).contains(norm(ability(topic))))return "";
  for(Element cell:d.select("td,th")){
   String line=cell.text();
   if(!line.startsWith(full+" ")||line.length()>90)continue;
   Matcher m=Pattern.compile("[|] *([A-Za-z]{2,18})(?: [A-Za-z]{2,20})?$").matcher(line);
   if(m.find())return m.group(1);
  }
  return "";
 }
 void punishWindow(String q)throws JSONException{
  Matcher speed=Pattern.compile(" ([1-9][0-9]?)F 반격 가드 프레임$").matcher(q);
  if(guide==null||!speed.find())return;
  Matcher block=Pattern.compile("가드 ([+-]?[0-9]{1,3})F$").matcher(guide.getString("headline"));
  if(!block.find()){guide=null;return;}
  int window=Math.max(0,-Integer.parseInt(block.group(1))),attack=Integer.parseInt(speed.group(1));
  guide.put("window",window).put("startup",attack);
 }
 void stateGuards(Document d,String topic)throws JSONException{
  if(guide==null||!guide.optString("headline").matches("가드 [+-]?[0-9]{1,3}F")||
     guide.optString("buttons").isEmpty())return;
  String move=norm(ability(topic));
  Map<String,String> values=new LinkedHashMap<>();
  for(Element p:d.select("li p")){
   Matcher tag=Pattern.compile("(.+?) *[(]([가-힣 ]{1,12}상태)[)]").matcher(p.text());
   if(!tag.matches()||!norm(tag.group(1)).equals(move))continue;
   Element row=p.closest("li"),button=row.selectFirst("img[src*=buttons][alt]");
   if(button==null||!command(button.parent()).equals(guide.getString("buttons")))continue;
   String state=tag.group(2),value=stat(row,"가드");
   if(value.isEmpty()||values.containsKey(state)&&!values.get(state).equals(value))return;
   values.put(state,value);
  }
  if(values.size()!=1)return;
  Map.Entry<String,String> variant=values.entrySet().iterator().next();
  if(!guide.has("startup")){
   if(!guide.getString("headline").equals("가드 "+variant.getValue()+"F"))
    guide.getJSONArray("frameRows").put(pair(variant.getKey(),variant.getValue()+"F"));
   return;
  }
  int loss=-Integer.parseInt(variant.getValue());
  if(loss!=guide.getInt("window"))
   guide.getJSONArray("frameRows").put(pair(variant.getKey(),variant.getValue()+"F · "+guide.getInt("startup")+"F "+(loss>=guide.getInt("startup")?"가능":"불가")));
 }
 // Duplicate stance entries must agree on input, startup and block disadvantage.
 boolean singleFrame(Document d,String move,String fighter,boolean block)throws JSONException{
  String keys="",speed="",guard="";
  for(Element label:d.select("li p")){
   if(!norm(label.text()).equals(norm(move)))continue;
   Element row=label.closest("li"),button=row.selectFirst("img[src*=buttons][alt]");
   String s=stat(row,"시작"),g=stat(row,"가드"),k=button==null?"":command(button.parent());
   if(!s.matches("[1-9][0-9]{0,2}")||g.isEmpty()||k.isEmpty())return true;
   if(!keys.isEmpty()&&(!keys.equals(k)||!speed.equals(s)||!guard.equals(g)))return true;
   keys=k;speed=s;guard=g;
  }
  if(keys.isEmpty())return false;
  String image="";
  for(Element img:d.select("a[href] img[alt]"))if(img.attr("alt").equalsIgnoreCase(fighter)){image=img.absUrl("src");break;}
  JSONArray rows=new JSONArray().put(pair("상대 기술 발동",speed+"F")).put(pair("가드 시 불리·유리",guard+"F"));
  framePanel(rows,block?"가드 "+guard+"F":"발동 "+speed+"F",image,keys);
  return true;
 }
 void frameGuide(Document d,String game,String topic,String q,Set<String> names)throws JSONException{
  if(!Research.belongs(d,game)||sequel(d.title(),game)||!d.title().contains("프레임"))return;
  String fighter=fighterIn(d.title(),names);
  if(fighter.isEmpty())return;
  String move=ability(topic),key=normalAttack(move);
  boolean block=q.endsWith(" 가드 프레임");
  for(Element card:d.select("article")){
   Element link=card.selectFirst("a[href]");
   if(link==null||!norm(link.text()).equals(key))continue;
   String start=stat(card,"발생"),guard=stat(card,"가드"),hit=stat(card,"히트"),damage=stat(card,"데미지");
   if(hit.isEmpty()&&card.select("span,li,b").stream().anyMatch(el->el.ownText().equals("히트")&&el.nextElementSibling()!=null&&el.nextElementSibling().text().matches("D(?: [+-][0-9]{1,3})?")))hit="다운";
   if(!start.matches("[1-9][0-9]*")||guard.isEmpty()||hit.isEmpty())continue;
   JSONArray rows=new JSONArray().put(pair("발동",start+"F")).put(pair("가드",guard+"F")).put(pair("히트",hit.equals("다운")?hit:hit+"F"));
   if(!damage.isEmpty())rows.put(pair("피해",damage));
   Element img=card.selectFirst("img[src]");
   String buttons=command(link.nextElementSibling());
   framePanel(rows,block?"가드 "+guard+"F":"발동 "+start+"F",img==null?"":img.absUrl("src"),buttons);
   return;
  }
  if(singleFrame(d,move,fighter,block))return;
  SortedMap<Integer,String> guards=new TreeMap<>(),inputs=new TreeMap<>();String start="";
  for(Element label:d.select("li p")){
   Matcher stage=Pattern.compile(Pattern.quote(norm(move))+"([1-6])").matcher(norm(label.text()));
   if(!stage.matches())continue;
   Element row=label.closest("li");
   String speed=stat(row,"시작"),guard=stat(row,"가드");
   if(!speed.matches("[1-9][0-9]*")||guard.isEmpty()||!start.isEmpty()&&!start.equals(speed))return;
   start=speed;
   int index=Integer.parseInt(stage.group(1));
   if(guards.put(index,guard)!=null)return;
   Element button=row.selectFirst("img[src*=buttons][alt]");
   if(button!=null)inputs.put(index,command(button.parent()));
  }
  if(guards.size()<2||guards.size()>4||guards.lastKey()!=guards.size())return;
  JSONArray rows=new JSONArray().put(pair("첫 타 발동",start+"F"));
  for(Map.Entry<Integer,String> g:guards.entrySet())rows.put(pair(g.getKey()+"타까지 가드",g.getValue()+"F"));
  String image="";
  for(Element img:d.select("a[href] img[alt]"))if(img.attr("alt").equalsIgnoreCase(fighter)){image=img.absUrl("src");break;}
  String sequence="";
  for(int i=1;i<=guards.size();i++){
   String keys=inputs.get(i);
   if(keys==null||keys.isEmpty()||keys.split(" ").length!=i||i>1&&!keys.startsWith(sequence+" ")){sequence="";break;}
   sequence=keys;
  }
  framePanel(rows,block?guards.lastKey()+"타 가드 "+guards.get(guards.lastKey())+"F":"발동 "+start+"F",image,sequence);
 }
 void framePanel(JSONArray rows,String value,String image,String buttons)throws JSONException{
  guide=new JSONObject().put("frameRows",rows).put("buttons",buttons).put("headline",value).put("image",Visuals.usable(image)?image:"");
 }
 static boolean placement(String q){return q.endsWith(" 배치 조건");}
 static boolean food(String q){return q.endsWith(" 음식 회복량");}
 static String signed(String v){return v.matches("[1-9].*|0[.].+")?"+"+v:v;}
 void foodGuide(Document d,String game,String topic,String q)throws JSONException{
  Element heading=d.selectFirst("h1");
  if(heading==null||!norm(heading.ownText()).equals(norm(topic)))return;
  String[] tokens=q.split(" ");
  if(tokens.length<4)return;
  String stat=tokens[tokens.length-3];
  if(!stat.matches("포만감|허기|정신력|체력"))return;
  for(Element table:d.select("table")){
   String amount=field(table,stat,"[+−-]?[0-9]{1,4}([.][0-9]{1,3})?");
   String duration=field(table,"조리시간|요리시간","[0-9]+(초|분)");
   if(amount.isEmpty()||duration.isEmpty())continue;
   JSONArray rows=new JSONArray().put(pair(stat,signed(amount)));
   List<String> other=new ArrayList<>();
   for(String label:new String[]{"허기","정신력","체력"}){
    String value=field(table,label,"[+−-]?[0-9]{1,4}([.][0-9]{1,3})?");
    if(!label.equals(stat)&&!value.isEmpty())other.add(label+" "+signed(value));
   }
   if(!other.isEmpty())rows.put(pair("추가 효과",String.join(" · ",other)));
   String expiry=field(table,"부패기간|유통기한","[0-9]+(일|시간)");
   rows.put(pair(expiry.isEmpty()?"조리":"조리 · 보관",duration+(expiry.isEmpty()?"":" · "+expiry)));
   Element header=heading.closest("header");
   if(header!=null)for(Element b:header.select("b,strong")){
    if(!norm(b.text()).equals("만드는법")||b.nextElementSibling()==null)continue;
    String recipe=b.nextElementSibling().text();
    if(recipe.length()<=42&&recipe.matches(".*[0-9].*"))rows.put(pair("조합 예시",recipe));
    break;
   }
   guide=new JSONObject().put("metrics",rows).put("category","음식").put("foodStat",stat);
   for(Element tr:table.select("tr")){
    if(tr.childrenSize()!=2||!norm(tr.child(0).text()).equals("조건"))continue;
    String condition=tr.child(1).text();
    if(!condition.isEmpty()&&condition.length()<=38)guide.put("condition","조리 조건　·　"+condition);
    break;
   }
   for(Element link:d.select("a[href]")){
    if(!norm(link.text()).startsWith(norm(game)))continue;
    Matcher alias=Pattern.compile("[A-Za-z][a-zA-Z' -]{4,44}").matcher(link.text());
    if(alias.find()){
     guide.put("foodAlias",alias.group().trim());
     break;
    }
   }
   return;
  }
 }
 void placementGuide(Document d,String topic)throws JSONException{
  Element heading=d.selectFirst("h1");
  if(heading==null||!norm(heading.text()).equals(norm(topic)))return;
  Element article=heading.closest("article");if(article==null)return;
  Map<String,String> data=new LinkedHashMap<>();
  for(Element label:article.select("dt")){
   Element dd=label.nextElementSibling();
   if(dd==null||!dd.tagName().equals("dd"))continue;
   String key=norm(label.text()),value=dd.text();
   if(!key.matches("배치조건|건설조건|해금기술|필요기술|완공효과|지속효과|기본생산비용"))continue;
   if(data.containsKey(key)&&!data.get(key).equals(value))return;
   if(value.length()<=52&&!value.isEmpty())data.put(key,value);
  }
  String terrain=data.containsKey("배치조건")?data.get("배치조건"):data.get("건설조건");
  if(terrain==null||terrain.length()>32)return;
  JSONArray rows=new JSONArray().put(pair("배치 조건",terrain));
  for(String key:new String[]{"해금기술","필요기술","기본생산비용","완공효과","지속효과"})
   if(data.containsKey(key))rows.put(pair(key.replace("기본생산비용","기본 비용").replace("기술"," 기술").replace("효과"," 효과"),data.get(key)));
  if(rows.length()<2||rows.length()>5)return;
  String image="";
  for(Element img:article.select("header img[src][alt]"))if(norm(img.attr("alt")).endsWith(norm(topic))){image=img.absUrl("src");break;}
  guide=new JSONObject().put("metrics",rows).put("category","건설")
   .put("image",Visuals.usable(image)?image:"");
  String rules=article.select("header .ruleset").text();
  if(!rules.isEmpty()&&rules.length()<=20)guide.put("condition","배치 조건　·　"+rules);
 }
 static boolean profile(String q){return q.matches(".+ 캐릭터 (?:(?:무기|속성|특성) )?(?:무기|속성|특성)");}
 static void recommendation(Document d,String topic,JSONArray rows)throws JSONException{
  Pattern rank=Pattern.compile("^1\\s*위\\s*[.:)]?\\s+([^⭐★]{2,26})[⭐★]+$");
  for(Element h:d.select("h2,h3,h4")){
   String title=h.text().replaceFirst("(?i)\\s*TOP\\s*[0-9]+$","").trim();
   int split=title.lastIndexOf("추천");
   if(split<1||!norm(title.substring(0,split)).equals(norm(topic)))continue;
   String type=title.substring(split+2).trim();
   if(!type.matches("[가-힣]{2,6}"))continue;
   Element el=h.nextElementSibling();
   for(int i=0;el!=null&&i<10&&!el.tagName().matches("h[1-6]");i++,el=el.nextElementSibling()){
    Matcher m=rank.matcher(el.text().replaceAll("([⭐★])\\s+","$1"));
    if(!m.matches())continue;
    rows.put(pair("글쓴이 추천 "+type,m.group(1).trim()));
    return;
   }
  }
 }
 void profileGuide(Document d,String topic,String q)throws JSONException{
  String[] requested=q.substring(q.lastIndexOf(" 캐릭터 ")+" 캐릭터 ".length()).split(" ");
  String field=requested[0],second=requested.length==2?requested[1]:"";
  for(Element table:d.select("table")){
   Map<String,String> data=new LinkedHashMap<>();
   boolean conflict=false;
   for(Element tr:table.select("tr")){
    if(tr.childrenSize()!=2&&tr.childrenSize()!=4)continue;
    for(int j=0;j<tr.childrenSize();j+=2){
     String label=tr.child(j).text().trim(),key=norm(label),value=tr.child(j+1).text().trim();
     if(!key.matches("이름|본명|캐릭터명|속성|무기|무기종류|무기타입")){
      if(!label.matches("[가-힣 ]{2,9}")||key.matches("성별|생일|성우|나이|키|체중|혈액형")||!value.matches("[가-힣A-Za-z ]{1,14}"))continue;
      key=label;
     }
     if(key.matches("이름|본명|캐릭터명")){key="이름";value=value.replaceFirst("\\s+[(][^()]+[)]$","");}
     if(key.startsWith("무기"))key="무기";
     if(data.containsKey(key)&&!data.get(key).equals(value))conflict=true;
     data.put(key,value);
    }
   }
   if(conflict||!data.containsKey("이름")||!norm(topic).equals(norm(data.get("이름")))||!data.containsKey(field))continue;
   String answer=data.get(field);
   if(!answer.matches("[가-힣A-Za-z0-9 ·/]{1,16}"))continue;
   JSONArray rows=new JSONArray().put(pair(field,answer));
   if(!second.isEmpty()){
    String other=data.get(second);
    if(other==null||!other.matches("[가-힣A-Za-z0-9 ·/]{1,16}"))continue;
    rows.put(pair(second,other));
   }
   recommendation(d,topic,rows);
   for(Map.Entry<String,String> e:data.entrySet()){
    if(rows.length()>=5||e.getKey().equals(field)||e.getKey().equals(second)||e.getKey().equals("이름")||e.getValue().isEmpty()||e.getValue().length()>24)continue;
    rows.put(pair(e.getKey(),e.getValue()));
   }
   if(rows.length()<2)continue;
   Element prev=table.previousElementSibling();
   if(prev!=null&&prev.tagName().equals("p")&&prev.text().trim().isEmpty()&&prev.childrenSize()==0)prev=prev.previousElementSibling();
   String image="";
   if(prev!=null&&prev.tagName().equals("figure")&&prev.select("img[src]").size()==1){
    Element h=prev.previousElementSibling();
    if(h!=null&&h.tagName().equals("p")&&h.text().isEmpty())h=h.previousElementSibling();
    if(h!=null&&norm(h.text()).matches(".*캐릭터(소개|정보)$"))image=prev.selectFirst("img").absUrl("src");
   }
   String posted=d.select("meta[property=article:published_time]").attr("content");
   String date=posted.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}(T.*)?")?"　·　공략 게시일 "+posted.substring(0,10):"";
   guide=new JSONObject().put("metrics",rows).put("profile",true).put("paired",!second.isEmpty()).put("category","캐릭터")
    .put("condition","캐릭터 기본 정보"+date).put("image",Visuals.usable(image)?image:"");
   return;
  }
  if(second.isEmpty())return;
  String desc=d.select("meta[name=description]").attr("content");
  if(!desc.matches(Pattern.quote(topic)+"(?:은[(]는[)]|는|은) .+"))return;
  Map<String,String> tags=new HashMap<>();
  String body=d.body().text();
  Matcher m=Pattern.compile("(속성|특성|무기)(?:은|는) ([가-힣]{1,10}?)(?: 속성)?(?:입니다[.]|,)").matcher(desc);
  while(m.find()){
   String key=m.group(1),value=m.group(2);
   if(tags.containsKey(key)||!body.contains(value))return;
   tags.put(key,value);
  }
  if(!tags.containsKey(field)||!tags.containsKey(second))return;
  String image="";
  for(Element img:d.select("img[alt][src]")){
   if(img.attr("alt").equals(topic)&&img.attr("width").matches("[2-9][0-9]{2}")){
    image=img.absUrl("src");break;
   }
  }
  JSONArray rows=new JSONArray().put(pair(field,tags.get(field))).put(pair(second,tags.get(second)));
  Matcher faction=Pattern.compile("에서 ([가-힣A-Za-z ]{2,18}) 소속").matcher(desc);
  if(faction.find()&&body.contains(faction.group(1)))rows.put(pair("소속",faction.group(1)));
  guide=new JSONObject().put("metrics",rows).put("profile",true).put("paired",true)
   .put("category","캐릭터").put("condition","캐릭터 기본 정보").put("image",Visuals.usable(image)?image:"");
 }
 static boolean abilityQuery(String q){return q.endsWith(" 궁극기 포인트")||q.endsWith(" 기본 재사용 시간");}
 void abilityGuide(Document d,String game,String topic,String q)throws JSONException{
  if(!norm(d.title()).startsWith(norm(topic+game))||sequel(d.title(),game))return;
  if(q.endsWith("포인트")){
   for(Element h:d.select("h2,h3,h4,h5")){
    Element parent=h.previousElementSibling(),panel=h.nextElementSibling();
    if(parent==null||!parent.tagName().matches("h[1-5]")||!parent.text().endsWith("궁극기")||panel==null)continue;
    Matcher skill=Pattern.compile("^(?:[0-9.]+ )?([A-Z]) *[-–] *(.{1,20})$").matcher(h.text());
    if(!skill.matches())continue;
    Element cost=null;
    for(Element el:panel.select("strong,b"))if(el.text().matches("[1-9][0-9]? *포인트")){
     if(cost!=null)return;
     cost=el;
    }
    if(cost==null)continue;
    int n=Integer.parseInt(cost.text().split(" *포인트")[0]);
    Matcher charge=Pattern.compile("◆+").matcher(panel.text());
    if(n>20||!charge.find()||charge.group().length()!=n||charge.find())continue;
    String image="";
    for(Element icon:panel.select("img[alt]")){
     if(!norm(icon.attr("alt").replaceFirst("[.][a-zA-Z0-9]+$","")).endsWith(norm(skill.group(2))))continue;
     image=icon.absUrl(icon.hasAttr("data-original")?"data-original":"src");break;
    }
    JSONArray rows=new JSONArray().put(pair("궁극기",n+"포인트")).put(pair("스킬",skill.group(2)+"  ·  "+skill.group(1)));
    Matcher damage=Pattern.compile("([가-힣]{1,6}) 피해 ([0-9]{1,4})(?= /|$)").matcher(cost.parent().text());
    while(rows.length()<5&&damage.find())rows.put(pair(damage.group(1)+" 피해",damage.group(2)));
    guide=new JSONObject().put("metrics",rows).put("category","궁극기").put("points",n)
      .put("condition","필요 포인트").put("image",Visuals.usable(image)?image:"");
    return;
   }
   return;
  }
  Element previous=null;
  for(Element table:d.select("table")){
   Element intro=previous;previous=table;
   if(intro==null||table.select("tr").size()!=1||intro.select("tr").size()!=1)continue;
   Element icon=null;
   for(Element img:intro.select("img[alt]"))if(norm(img.attr("alt")).endsWith(norm(topic)))icon=img;
   if(icon==null||intro.text().length()>62||intro.text().isEmpty())continue;
   String range="",time="";
   for(Element img:table.select("img[alt]")){
    Element cell=img.closest("td");if(cell==null)continue;
    String label=norm(img.attr("alt")),v=cell.text().replaceAll("\\[[0-9]+\\]|\\s","");
    if(label.matches(".*(쿨타임|재사용대기시간)$")){if(!time.isEmpty())return;time=v;}
    if(label.matches(".*(사거리|사정거리)(신규)?$")&&v.matches("[0-9]{1,5}"))range=v;
   }
   Matcher t=Pattern.compile("([1-9][0-9]{0,3})초?(?:/([0-9]{1,3})분)?").matcher(time);
   if(!t.matches())continue;
   int seconds=Integer.parseInt(t.group(1));
   if(t.group(2)!=null&&Integer.parseInt(t.group(2))*60!=seconds)continue;
   String pretty=seconds+"초"+(seconds%60==0?"  ·  "+seconds/60+"분":"");
   JSONArray rows=new JSONArray().put(pair("재사용",pretty));
   if(!range.isEmpty())rows.put(pair("사거리",range));
   rows.put(pair("효과",intro.text()));
   String image=icon.absUrl(icon.hasAttr("data-src")?"data-src":"src");
   guide=new JSONObject().put("metrics",rows).put("category","재사용 대기시간")
    .put("condition","기본 시간　·　가속 적용 전").put("image",Visuals.usable(image)?image:"");
   return;
  }
 }
 static boolean bossQuery(String q){return q.endsWith(" 처치 보상")||q.endsWith("회차 보스 체력");}
 static String numberCell(String text){
  if(!text.matches("[1-9][0-9]{0,8}|[1-9][0-9]{0,2}(,[0-9]{3}){1,2}"))return "";
  return String.format(Locale.US,"%,d",Integer.parseInt(text.replace(",","")));
 }
 void bossGuide(Document d,String game,String topic,String q)throws JSONException{
  String full=d.title().split(" [-|–] ")[0];
  if(sequel(d.title(),game)||norm(topic).length()<2)return;
  if(!norm(full).equals(norm(topic))){
   boolean shortName=full.endsWith(" "+topic)&&norm(topic).length()>=3;
   String desc=d.select("meta[property=og:description]").attr("content");
   if(!shortName&&!Pattern.compile("(?<![가-힣])"+Pattern.quote(topic)+"(?: *[(][^)]{1,24}[)])? *(?:으)?로 *(?:불린|부른)").matcher(desc).find())return;
  }
  boolean match=false;
  for(Element a:d.select("a[href]")){
   String[] path=a.text().split("/");
   if(path.length==2&&norm(path[0]).equals(norm(game))&&norm(path[1]).matches("보스|보스목록|몬스터")){match=true;break;}
  }
  // Some translated roster labels link to a list under the original title.
  if(!match&&norm(full).equals(norm(topic)))for(Element a:d.select("a[href][title]")){
   if(norm(a.text()).equals(norm(game+" 보스 목록"))&&a.attr("title").matches("[^/]+/보스")
      &&!sequel(a.attr("title"),game)){match=true;break;}
  }
  if(!match)return;
  boolean health=q.endsWith("체력");
  String[] words=q.split(" ");
  if(words.length<4)return;
  String requested=words[words.length-3];
  String phase=words[words.length-4];
  if(!phase.matches("[1-9]페이즈"))phase="";
  Map<Element,String> headings=new IdentityHashMap<>();
  String heading="";
  if(health)for(Element node:d.select("h2,h3,h4,h5,table")){
   if(node.tagName().equals("table"))headings.put(node,heading);
   else heading=norm(node.text().replaceFirst("^[0-9.]+ +","").replace("[편집]",""));
  }
  boolean mainFight=phase.isEmpty()&&headings.values().stream().anyMatch("보스전"::equals);
  String hp="",next="",weak="",item="",area="",reward="",gain="";
  for(Element table:d.select("table")){
   if(table.select("table").size()!=1)continue;
   List<Element> rows=table.select("tr");
   if(rows.isEmpty())continue;
   String header=norm(rows.get(0).text());
   if(header.startsWith(norm(full))){
    for(Element r:rows){
     if(r.childrenSize()!=2&&(health||r.childrenSize()!=4))continue;
     for(int col=0;col<r.childrenSize();col+=2){
      String k=norm(r.child(col).text()),v=r.child(col+1).text();
      if(v.length()>48)continue;
      if(k.matches("출현지역|등장지역|위치"))area=v;
      if(k.matches("아이템|드롭아이템"))item=v;
      if(health||!k.matches("보상|처치보상"))continue;
      // Accept an item on either side of a single unambiguous amount.
      Matcher m=Pattern.compile("^(?:([가-힣A-Za-z ]{2,24}) +)?([0-9,]+) *"+Pattern.quote(requested)+"(?: +(.{1,24}))?$").matcher(v);
      if(!m.matches())continue;
      String amount=numberCell(m.group(2));
      String loot=m.group(1)!=null?m.group(1):m.group(3);
      if(amount.isEmpty()||!reward.isEmpty()||m.group(1)!=null&&m.group(3)!=null)return;
      if(loot!=null){
       if(loot.contains(requested)||loot.matches(".*[0-9~%].*"))return;
       item=loot.trim();
      }
      reward=amount+" "+requested;
     }
    }
   }
   Matcher currency=Pattern.compile("^([가-힣]{1,8})(?:입수량|획득량)$").matcher(header);
   boolean payout=currency.matches();
   if(!health||rows.size()<3||(!payout&&!header.matches("hp|체력|생명력")))continue;
   List<String> levels=rows.get(1).children().eachText(),values=rows.get(2).children().eachText();
   if(!payout&&(!phase.isEmpty()||mainFight)&&!(mainFight?"보스전":phase).equals(headings.get(table)))continue;
   int i=column(levels,requested);
   if(i<0&&!levels.isEmpty()&&levels.get(0).equals("1주차"))i=column(levels,requested.replace("회차","주차"));
   if(i<0||levels.size()!=values.size()||levels.size()!=rows.get(1).childrenSize()||values.size()!=rows.get(2).childrenSize())continue;
   if(payout){
    String value=numberCell(values.get(i));
    if(!value.isEmpty()&&gain.isEmpty())gain=value+" "+currency.group(1);
    continue;
   }
   if(!hp.isEmpty())return;
   hp=numberCell(values.get(i));
   if(hp.isEmpty()||!requested.matches("[1-9][0-9]?회차"))return;
   if(i+1<levels.size()&&levels.get(i+1).replace("주차","회차").equals((Integer.parseInt(requested.replace("회차",""))+1)+"회차")&&!numberCell(values.get(i+1)).isEmpty())
    next=levels.get(i+1).replace("주차","회차")+"  ·  "+numberCell(values.get(i+1));
   for(int j=3;j+2<rows.size();j++){
    if(!norm(rows.get(j).text()).matches("감소율|경감률"))continue;
    Element keys=rows.get(j+1),rates=rows.get(j+2);
    if(keys.childrenSize()!=rates.childrenSize())continue;
    for(int k=0;k<keys.childrenSize();k++){
     String rate=rates.child(k).text().replace('−','-'),kind=keys.child(k).text();
     if(rate.matches("-[1-9][0-9]?%")&&kind.matches("[가-힣]{1,8}")&&weak.length()<22)
      weak+=(weak.isEmpty()?"":" · ")+kind+" "+rate;
    }
   }
  }
  if(health&&requested.equals("1회차")&&phase.matches("[12]페이즈")){
   Matcher split=Pattern.compile("(?<![0-9])(?:초회차|1회차) 기준 1페이즈 체력은 ([0-9,]{1,11})이지만 2페이즈 ([0-9,]{1,11})의 체력이 더해져 도합 ([0-9,]{1,11})의 체력").matcher(d.body().text());
   if(split.find()){
    String a=numberCell(split.group(1)),b=numberCell(split.group(2)),sum=numberCell(split.group(3));
    if(split.find()||a.isEmpty()||b.isEmpty()||sum.isEmpty()||
       Integer.parseInt(a.replace(",",""))+Integer.parseInt(b.replace(",",""))!=Integer.parseInt(sum.replace(",","")))return;
    String value=phase.startsWith("1")?a:b;
    if(!hp.isEmpty()&&!hp.equals(value))return;
    hp=value;
   }
  }
  String answer=health?hp:reward;
  if(answer.isEmpty())return;
  JSONArray fields=new JSONArray().put(pair(health?"체력":"보상",answer));
  if(!weak.isEmpty())fields.put(pair("피해 감소율",weak));
  if(!item.isEmpty())fields.put(pair("획득 아이템",item));
  if(!area.isEmpty())fields.put(pair("등장 지역",area));
  if(!gain.isEmpty()&&fields.length()<5)fields.put(pair("처치 보상",gain));
  if(!next.isEmpty()&&fields.length()<5)fields.put(pair("다음 회차",next));
  if(!health){
   Matcher level=Pattern.compile("([1-9][0-9]?회차) 기준 (?:보스전 )?권장 레벨[은이]? ([1-9][0-9]{0,2}레벨 (?:이상|이하))").matcher(d.body().text());
   if(level.find()){
    String tip=level.group(1)+"  ·  "+level.group(2);
    if(!level.find())fields.put(pair("권장 레벨",tip));
   }
  }
  String image=d.select("meta[property=og:image]").attr("abs:content");
  guide=new JSONObject().put("metrics",fields).put("category",health?"보스 체력":"처치 보상")
   .put("condition",health?requested+" 기준"+(mainFight?" · 보스전":phase.isEmpty()?"":" · "+phase)+(full.equals(topic)?"":" · "+full):"원문 보상 표　·　회차 미표기").put("image",Visuals.usable(image)?image:"");
 }
 static boolean unitQuery(String q){return q.endsWith(" 희귀도 정보")||q.endsWith(" 배치 비용");}
 void unitGuide(Document d,String game,String topic,String q)throws JSONException{
  String title=norm(d.title().split(" [-|–] ")[0]),key=norm(topic);
  if(sequel(d.title(),game)||(!title.equals(key)&&!title.equals(norm(topic+game))))return;
  boolean linked=title.equals(norm(topic+game));
  if(!linked)for(Element link:d.select("a[href]")){
   String[] path=link.text().split("/");
   if(path.length>1&&norm(path[0]).equals(norm(game))){linked=true;break;}
  }
  if(!linked||key.length()<2)return;
  boolean rarity=q.endsWith("희귀도 정보");
  String[] tokens=q.split(" ");
  if(tokens.length<3)return;
  String resource=tokens[tokens.length-3];
  String image="",unlock="";
  Map<String,String> values=new LinkedHashMap<>();
  for(Element table:d.select("table")){
   if(table.select("table").size()!=1)continue;
   List<Element> rows=table.select("tr");
   if(rows.size()<2)continue;
   if(norm(rows.get(0).text()).startsWith(key)){
    for(Element img:table.select("img[alt]")){
     if(!norm(img.attr("alt")).matches(Pattern.quote(key)+"(프로필이미지|아이콘|초상화)?"))continue;
     String src=img.absUrl(img.hasAttr("data-src")?"data-src":"src");
     if(Visuals.usable(src)){image=src;break;}
    }
    for(int i=1;i<rows.size();i++){
     if(rows.get(i-1).text().contains("잠금 해제")&&rows.get(i).text().length()<=26)unlock=rows.get(i).text();
     if(!rarity)continue;
     for(Element labels:rows.get(i).select("div")){
      Element data=labels.nextElementSibling();
      if(data==null||labels.childrenSize()<2||labels.childrenSize()!=data.childrenSize())continue;
      for(int j=0;j<labels.childrenSize();j++){
       String label=norm(labels.child(j).text()),value=data.child(j).text();
       if(!label.matches("희귀도|역할군|등급|직업")||!value.matches("[가-힣A-Za-z ]{1,18}"))continue;
       if(values.containsKey(label)&&!values.get(label).equals(value))return;
       values.put(label,value);
      }
     }
    }
   }
   if(rows.size()!=2||rows.get(0).childrenSize()!=rows.get(1).childrenSize())continue;
   List<String> labels=rows.get(0).children().eachText();
   if(labels.size()!=rows.get(0).childrenSize()||!labels.contains("희귀도"))continue;
   for(int i=0;i<labels.size();i++){
    String label=norm(labels.get(i)),value=rows.get(1).child(i).text();
    if(!label.equals(resource+"비용")&&!label.matches("희귀도|유형|공격대상|공격속도|사정거리"))continue;
    if(value.isEmpty()||value.length()>16)continue;
    if(values.containsKey(label)&&!values.get(label).equals(value)){
     if(label.equals(resource+"비용")||label.equals("희귀도"))return;
     continue;
    }
    values.put(label,value);
   }
  }
  String answer=values.get(rarity?(values.containsKey("희귀도")?"희귀도":"등급"):resource+"비용");
  if(answer==null||(!rarity&&!answer.matches("[0-9]{1,4}")))return;
  JSONArray fields=new JSONArray().put(pair(rarity?"희귀도":"소모량",rarity?answer:resource+" "+answer));
  if(!rarity&&!unlock.isEmpty())fields.put(pair("잠금 해제",unlock));
  if(!rarity&&values.containsKey("희귀도")&&values.containsKey("유형"))
   fields.put(pair("분류",values.remove("희귀도")+" · "+values.remove("유형")));
  for(String label:new String[]{"역할군","직업","희귀도","유형","공격대상","공격속도","사정거리"}){
   if(!values.containsKey(label)||rarity&&label.equals("희귀도")||fields.length()>=5)continue;
   fields.put(pair(label.replace("공격","공격 "),values.get(label)));
  }
  if(rarity)for(Element h:d.select("h2,h3,h4")){
   Matcher m=Pattern.compile("^(?:[0-9.]+ *)?((?:일반|기본|특수) 공격|궁극기) *[-–] *([가-힣A-Za-z0-9 ]{2,22})$").matcher(h.text().split("\\[")[0].trim());
   if(m.matches()&&fields.length()<5)fields.put(pair(m.group(1),m.group(2)));
  }
  if(fields.length()<2)return;
  guide=new JSONObject().put("metrics",fields).put("category",rarity?"희귀도":"배치 비용")
    .put("condition",game+"　·　기본 정보").put("image",image);
 }
 static boolean special(String q){return q.endsWith(" 기술 목록");}
 static String castName(String title,String game){
  Matcher m=Pattern.compile("^([^()/]{2,32})\\(([^()]+)\\)$").matcher(title.split(" [-|–] ")[0].trim());
  return m.matches()&&norm(m.group(2)).equals(norm(game))?m.group(1).trim():"";
 }
 // Allow one similar vowel or initial glide in a unique same-game name.
 static boolean closeName(String a,String b){
  String x=norm(a),y=norm(b);
  if(x.equals(y))return true;
  if(x.length()!=y.length()||x.length()<2)return false;
  int changes=0;
  for(int i=0;i<x.length();i++){
   int l=x.charAt(i)-0xac00,r=y.charAt(i)-0xac00;
   if(l==r)continue;
   if(l<0||r<0||l>11171||r>11171||l%28!=r%28||++changes>1)return false;
   int v=l/28%21,w=r/28%21;
   boolean glide=i==0&&((l/588==11&&(v==3||v==7))||(r/588==11&&(w==3||w==7)));
   if(l/588!=r/588&&!glide)return false;
   if(!(v==1||v==3||v==5||v==7)||!(w==1||w==3||w==5||w==7))return false;
  }
  return changes==1;
 }
 void specialGuide(Document d,String game,String topic,String q)throws JSONException{
  String name=castName(d.title(),game);
  if(name.isEmpty())return;
  if(!closeName(name,topic)){
   if(!topic.matches("[A-Za-z '-]+"))return;
   boolean confirmed=false;
   for(Element cell:d.select("tr:first-child > td,tr:first-child > th")){
    String text=norm(cell.text());
    if(text.equals(norm(topic+name))||text.equals(norm("The "+topic+name))||text.equals(norm(name+topic))){confirmed=true;break;}
   }
   if(!confirmed)return;
  }
  String kind=q.endsWith("고유 기술 목록")?"고유":"특수";
  boolean active=false;
  for(Element el:d.select("h2,h3,table")){
   if(!el.tagName().equals("table")){
    active=el.text().replaceAll("[0-9. ]|\\[편집\\]","").matches(kind+"(기술|능력|스킬)");
    continue;
   }
   if(!active||el.select("table").size()!=1)continue;
   JSONArray fields=new JSONArray();
   String caption=closeName(name,topic)&&!norm(name).equals(norm(topic))?"검색된 이름　·　"+name:kind+" 기술";
   List<Element> rows=el.select("tr");
   if(rows.size()==1&&rows.get(0).childrenSize()>=2&&rows.get(0).childrenSize()<=4){
    Set<String> seen=new HashSet<>();
    for(Element cell:rows.get(0).children()){
     Element detail=cell.selectFirst("details");
     if(detail==null)return;
     Element head=cell.clone();head.select("details").remove();
     String label=head.text().split(" [A-Z]")[0].trim();
     if(!label.matches("[가-힣0-9 ]{1,18}")||!seen.add(label))return;
     fields.put(pair("기술 "+seen.size(),label));
     Matcher unlock=Pattern.compile("([가-힣]+ 레벨 [0-9]+)을 달성하여 (.{1,15}) 잠금 해제").matcher(detail.text());
     if(unlock.find())caption=unlock.group(1)+" 기준　·　"+unlock.group(2)+"에게 기술 공유";
    }
   }else{
    Matcher skill=Pattern.compile("^"+kind+" (?:기술|능력|스킬) (.{1,26}?) *\\([^)]{1,60}\\) ([^.!?]{4,60}[.!?])").matcher(el.text());
    if(!skill.find())continue;
    fields.put(pair("명칭",skill.group(1).trim())).put(pair("효과",skill.group(2)));
    Matcher stat=Pattern.compile("(개수|[가-힣]+ 횟수|[가-힣]+ 시간|사거리) *: *([0-9.]+(?:개|회|초|m))").matcher(el.text());
    while(stat.find()&&fields.length()<5)fields.put(pair(stat.group(1),stat.group(2)));
   }
   String image=d.select("meta[property=og:image]").attr("abs:content");
   // Prefer a matching character thumbnail over the site's generic social card.
   if(topic.matches("[A-Za-z '-]{3,}")){
    Pattern token=Pattern.compile("(?i)(?:^| )"+Pattern.quote(topic)+"(?: |$)");
    for(Element img:d.select("img[alt][src]")){
     String alt=img.attr("alt"),src=img.absUrl("src");
     if(token.matcher(alt).find()&&alt.toLowerCase(Locale.ROOT).matches(".*(portrait|select|character).*")&&Visuals.usable(src)){
      image=src;break;
     }
    }
   }
   guide=new JSONObject().put("metrics",fields).put("skillOwner",name).put("condition",caption)
    .put("category",kind+" 기술").put("image",Visuals.usable(image)?image:"");
   return;
  }
 }
 static boolean spawn(String q){return q.endsWith(" 자연 생성 조건")||q.endsWith(" 생성 고도");}
 void altitude(Document d,String topic,String q)throws JSONException{
  String zone=q.substring(topic.length(),q.length()-" 생성 고도".length()).trim();
  if(!zone.matches("[가-힣]{1,12}"))return;
  for(Element p:d.select("p")){
   String text=p.text();
   if(!text.startsWith(topic)||!text.contains(zone))continue;
   Matcher m=Pattern.compile("Y *좌표 *(-?\\d+) *[~–-] *(-?\\d+),? *밝기 *(\\d+) *(이하|미만)").matcher(text);
   if(!m.find()||Integer.parseInt(m.group(2))<=Integer.parseInt(m.group(1))||!text.substring(0,m.start()).contains(zone))continue;
   JSONArray rows=new JSONArray().put(pair("Y",m.group(1)+" ~ "+m.group(2))).put(pair("밝기",m.group(3)+" "+m.group(4)));
   Matcher phase=Pattern.compile("([가-힣]{2,6})일 때 (?:더욱 |더 )?많이 생성").matcher(text);
   if(phase.find())rows.put(pair("출현 증가",phase.group(1)));
   phase=Pattern.compile("([가-힣]{2,6})일 때(?:에는|는)? 생성되지 않").matcher(text);
   if(phase.find())rows.put(pair("출현 안 함",phase.group(1)));
   String image=d.select("meta[property=og:image]").attr("abs:content");
   guide=new JSONObject().put("metrics",rows).put("profile",true).put("category","생성 높이").put("condition",zone+" 기준").put("image",Visuals.usable(image)?image:"");
   return;
  }
 }
 void naturalSpawn(Document d,String name)throws JSONException{
  for(Element p:d.select("p")){
   String intro=p.text();
   if(!intro.contains("spawn naturally"))continue;
   Matcher time=Pattern.compile("\\((\\d{1,2}:\\d\\d [AP]M)\\)").matcher(intro);
   Element list=p.nextElementSibling();
   if(!time.find()||list==null||!list.tagName().equals("ul")||list.nextElementSibling()==null)continue;
   String rules=list.text(),result=list.nextElementSibling().text();
   Matcher chance=Pattern.compile("([0-9]+/[0-9]+) \\(([0-9.]+%)\\) chance for (?:the )?"+Pattern.quote(name)+" to spawn",Pattern.CASE_INSENSITIVE).matcher(result);
   if(!chance.find())continue;
   JSONArray rows=new JSONArray().put(pair("자연 출현",chance.group(1)+" ("+chance.group(2)+")"));
   Matcher stats=Pattern.compile("at least (\\d+) maximum health and at least (\\d+) defense").matcher(rules);
   if(stats.find())rows.put(pair("한 명 이상","최대 체력 ≥ "+stats.group(1)+"　방어력 ≥ "+stats.group(2)));
   Matcher npc=Pattern.compile("At least (\\w+) town NPCs").matcher(rules);
   if(npc.find()){
    String n=npc.group(1);
    int index=Arrays.asList("zero","one","two","three","four","five","six","seven","eight","nine","ten").indexOf(n);
    if(index>0||n.matches("[0-9]+"))rows.put(pair("마을 NPC",(index>0?String.valueOf(index):n)+"명 이상"));
   }
   if(rules.contains("No boss is already alive"))rows.put(pair("다른 보스","생존 중이면 불가"));
   if(rules.contains("Time is not being accelerated"))rows.put(pair("시간 가속","사용 중이면 불가"));
   if(rows.length()<3)continue;
   String[] fraction=chance.group(1).split("/");
   double rate=Double.parseDouble(chance.group(2).replace("%",""));
   double ratio=100*Double.parseDouble(fraction[0])/Double.parseDouble(fraction[1]);
   if(!Double.isFinite(ratio)||rate>100||Math.abs(rate-ratio)>0.01)continue;
   String scope=rules.contains("has not yet been defeated in the current world")?"미처치 월드 · ":"";
   if(rules.contains("None of the following events are active"))rows.put(pair("일부 이벤트","진행 중이면 불가"));
   guide=new JSONObject().put("metrics",rows).put("category","자연 출현").put("spawnRate",rate)
    .put("condition",scope+time.group(1)+" 판정 · 주요 조건만 표시");
   return;
  }
 }
 static boolean focusedArticle(String q){return sale(q)||phaseHP(q)||clearGold(q)||attachment(q)||shop(q)||months(q)||budget(q)||spawn(q)||special(q)||unitQuery(q)||bossQuery(q)||abilityQuery(q)||profile(q)||placement(q)||food(q)||frames(q)||entry(q)||draw(q)||ammo(q)||harvest(q)||skillCost(q)||upgrade(q);}
 static boolean exactTitle(String title,String topic){
  return norm(title.split("\\s*[(（|•]|\\s+[-–—·]\\s+",2)[0]).equals(norm(topic));
 }
 void upgradeGuide(Document d,String topic,String q)throws JSONException{
  if(!exactTitle(d.title(),topic)||!norm(d.select("h1").text()).equals(norm(topic)))return;
  // Read inert structured card data only. The name and base text must match the rendered page.
  for(Element node:d.select("[data-cf-card],[data-card]")){
   String json=node.hasAttr("data-card")?node.attr("data-card"):node.attr("data-cf-card");
   if(!json.startsWith("{")||json.length()>12000)continue;
   JSONObject data;
   try{data=new JSONObject(json);}catch(JSONException invalid){continue;}
   JSONObject card=data.optJSONObject("card");if(card==null)card=data;
   if(!norm(card.optString("name")).equals(norm(topic))||card.optBoolean("upgraded")||!card.optBoolean("canUpgrade"))continue;
   String base=card.optString("definition"),after=card.optString("upgradedDefinition");
   if(base.length()>65||after.length()>65||!norm(node.text()).contains(norm(base)))continue;
   boolean defense=q.endsWith(" 강화 방어도");
   Pattern hit=Pattern.compile(defense?"^방어도를 ([0-9]{1,4}) 얻습니다[.]$":"^피해를 ([0-9]{1,4}) 줍니다[.](?: [가-힣0-9 .]+)?$");
   Matcher before=hit.matcher(base),plus=hit.matcher(after);
   if(!before.matches()||!plus.matches())continue;
   String change=before.group(1)+" → "+plus.group(1);
   JSONArray rows=new JSONArray().put(pair(defense?"방어도":"강화 피해",change));
   if(defense){
    int delta=Integer.parseInt(plus.group(1))-Integer.parseInt(before.group(1));
    rows.put(pair("강화 시 변화",(delta>0?"+":"")+delta));
   }
   Pattern stack=Pattern.compile("피해를 [0-9]+ 줍니다[.] ([가-힣]{1,10})[을를] ([0-9]+) 부여합니다[.]");
   Matcher initial=stack.matcher(base),enhanced=stack.matcher(after);
   if(initial.matches()&&enhanced.matches()&&initial.group(1).equals(enhanced.group(1))){
    rows.put(pair("피해",change)).put(pair(initial.group(1),initial.group(2)+" → "+enhanced.group(2)));
   }else if(!defense)rows.put(pair("기본",base)).put(pair("강화 후",after));
   String cost=card.optString("cost"),next=card.optString("upgradeCost");
   if(cost.matches("[0-9]+"))rows.put(pair("비용",next.matches("[0-9]+")&&!next.equals(cost)?cost+" → "+next:cost));
   String art=card.optString("art");
   guide=new JSONObject().put("metrics",rows).put("profile",defense).put("category","카드 강화").put("image",Visuals.usable(art)?art:"");
   if(defense){
    Matcher variant=Pattern.compile("^"+Pattern.quote(topic)+" *[(]([가-힣A-Za-z ]{1,20})[)]").matcher(d.title());
    guide.put("condition",(variant.find()?variant.group(1)+"　·　":"")+"기본 → 강화 후");
   }
   return;
  }
 }
 void cardCost(Document d,String topic,String q)throws JSONException{
  if(!exactTitle(d.title(),topic)||!d.title().contains("카드"))return;
  String[] words=q.split(" ");
  boolean combined=q.endsWith(" 비용 피해");
  String kind=words[words.length-2];
  for(Element table:d.select("table")){
   Map<String,String> fields=new HashMap<>();
   for(Element th:table.select("th")){
    Element value=th.nextElementSibling();
    if(value==null||!value.tagName().equals("td"))continue;
    String key=norm(th.text());
    if(fields.containsKey(key)&&!fields.get(key).equals(value.text()))return;
    fields.put(key,value.text());
   }
   if(combined){
    List<String> costs=new ArrayList<>();
    for(String key:fields.keySet())if(key.matches("(마나|에너지|기력)비용"))costs.add(key);
    if(costs.size()!=1)continue;
    kind=costs.get(0).replace("비용","");
   }
   String cost=fields.get(kind+"비용");
   if(cost==null||!cost.matches("[0-9]{1,3}")||!fields.containsKey("종류"))continue;
   JSONArray rows=new JSONArray().put(pair(kind+" 비용",cost));
   String effect=cardEffect(table.parent());
   if(combined){
    Matcher damage=Pattern.compile("피해를 ([0-9]{1,4}) 줍니다[.]?").matcher(effect);
    if(!damage.matches())continue;
    rows.put(pair("피해",damage.group(1)));
   }else if(!effect.isEmpty())rows.put(pair("효과",effect));
   for(String key:new String[]{"직업제한","종류","등급"}){
    String v=fields.get(key);
    if(v!=null&&v.matches("[가-힣 ]{1,12}"))rows.put(pair(key,v));
   }
   String image="";
   Element block=table.closest("[class*=card-detail]");
   if(block!=null&&block.select("[data-card-code] img[src]").size()==1)
    image=block.selectFirst("[data-card-code] img[src]").absUrl("src");
   guide=new JSONObject().put("metrics",rows).put("cardPair",combined).put("category","카드").put("edition",fields.get("확장팩"))
    .put("image",Visuals.usable(image)?image:"");
   return;
  }
 }
 static String cardEffect(Element parent){
  String effect="";
  for(Element tr:parent.select("tr")){
   if(tr.childrenSize()!=2||!norm(tr.child(0).text()).equals("효과"))continue;
   String text=tr.child(1).text();
   if(!effect.isEmpty()||!text.matches("[가-힣0-9 .,!%?]{2,48}"))return "";
   effect=text;
  }
  return effect;
 }
 static boolean structuredRequest(String q){return focusedArticle(q)||equipment(q)||discovery(q)||production(q)||pity(q)||processQuery(q)||unlock(q)||gates(q)||habitat(q)||cooldown(q)||duration(q)||needsStats(q)||affinity(q)||materialType.matcher(q).find();}
 // Only a leading explicit attribution in the character's own equipment list
 // establishes a signature. Later entries are listed options, not a ranking.
 static JSONObject weaponOptions(Document d,String game,String topic)throws JSONException{
  String title=d.title().split(" [-|–] ")[0];
  if(!title.equals(d.select("h1").text())||sequel(title,game))return null;
  String full=title.split("[(]")[0].trim();
  if(!full.equals(topic)&&!full.matches("[가-힣]{1,10} "+Pattern.quote(topic)))return null;
  boolean owned=false;
  for(Element link:d.select("a[title]")){
   String owner=link.attr("title").split("[:/]",2)[0];
   if(norm(owner).equals(norm(game))){owned=true;break;}
  }
  if(!owned||title.contains("(")&&!norm(title.substring(title.indexOf('(')+1).split("[:)]")[0]).equals(norm(game)))return null;
  boolean inside=false;
  String kind="",grade="";
  JSONArray choices=new JSONArray();
  for(Element e:d.select("h2,h3,h4,li")){
   String tag=e.tagName();
   if(tag.startsWith("h")){
    String text=e.text().replaceFirst("^[0-9.]+[.] *","").replace("[편집]","").trim();
    if(tag.equals("h4")&&inside){
     if(!text.matches("[1-9]성|[A-Z]급"))break;
     grade=text;continue;
    }
    if(inside)break;
    inside=text.matches("(?:추천 *)?(무기|(?:[A-Z]-)?엔진)");
    if(inside)kind=text.endsWith("무기")?"무기":"엔진";
    continue;
   }
   if(!inside||e.selectFirst("ul,ol")!=null)continue;
   Element label=e.selectFirst("strong");
   if(label==null)continue;
   String name=label.text(),line=e.text();
   if(!line.startsWith(name)||!name.matches("[가-힣A-Za-z0-9 ·'-]{2,24}"))continue;
   String body=line.substring(name.length()).trim();
   if(choices.length()==0&&!body.matches("(?:(?:"+Pattern.quote(full)+"|"+Pattern.quote(topic)+")의 *)?전용 *"+kind+"[ .。].*"))return null;
   Element group=e.parent().parent();
   String tier=grade;
   if(group!=null&&group.tagName().equals("li")&&group.selectFirst("strong")!=null){
    String rank=group.selectFirst("strong").text();
    if(rank.matches("[A-Z]급|[1-9]성"))tier=rank;
   }
   choices.put(pair(name,tier));
   if(choices.length()==4)break;
  }
  if(choices.length()<2)return null;
  Element og=d.selectFirst("meta[property=og:image]");
  String image=og==null?"":og.absUrl("content");
  for(Element icon:d.select("img[alt][src]")){
   if(norm(icon.attr("alt")).equals(norm(game+full+"아이콘"))&&Visuals.usable(icon.absUrl("src"))){
    image=icon.absUrl("src");break;
   }
  }
  return new JSONObject().put("weaponOptions",choices).put("owner",full).put("image",Visuals.usable(image)?image:"");
 }
 static String portrait(Document d,String topic){
  String key=norm(topic);
  for(Element img:d.select("img[alt][src]")){
   if(!norm(img.attr("alt")).equals(key)||!Visuals.usable(img.absUrl("src")))continue;
   if(img.attr("width").matches("[1-9]\\d{2,3}"))return img.absUrl("src");
  }
  Element og=d.selectFirst("meta[property=og:image]");
  if(og!=null&&norm(d.title()).startsWith(key)&&norm(d.select("h1").text()).contains(key)
    &&Visuals.usable(og.absUrl("content")))return og.absUrl("content");
  return "";
 }
 // Keep attacking weaknesses and defensive resistances in separate ranges.
 static Map<String,Integer> multipliers(Element line,String label){
  Map<String,Integer> rates=new LinkedHashMap<>();
  if(line==null||!line.text().matches(label+"(\\([^()]{1,30}\\))? *[:：].+"))return rates;
  String[] parts=line.text().split("[:：]",2)[1].split("·",-1);
  if(parts.length>12)return rates;
  for(String part:parts){
   Matcher m=Pattern.compile("([가-힣]{1,8}) *× *([0-9](?:\\.[0-9]{1,2})?)(?: *\\(이중 (?:약점|내성)\\))?").matcher(part.trim());
   if(!m.matches())return Collections.emptyMap();
   int rate=(int)Math.round(Double.parseDouble(m.group(2))*100);
   if((label.equals("약점")?rate<=100:rate>=100)||rates.put(m.group(1),rate)!=null)return Collections.emptyMap();
  }
  return rates;
 }
 static String factor(int n){return "×"+java.math.BigDecimal.valueOf(n,2).stripTrailingZeros().toPlainString();}
 void percentChart(Document d,String game,String topic)throws JSONException{
  String title=norm(d.title());
  if(!title.startsWith(norm(game+topic+" 약점"))||!norm(d.select("h1").text()).equals(title))return;
  String name=Pattern.quote(topic);
  String item="([가-힣]{1,8}) *: *([1-9][0-9]{2})% (?:데미지|피해) ";
  Matcher block=Pattern.compile(name+" 약점 ((?:"+item+"){2,6})"+name+"[을를] ").matcher(d.body().text());
  if(!block.find())return;
  Matcher row=Pattern.compile(item).matcher(block.group(1));
  if(block.find())return;
  Map<String,Integer> weak=new LinkedHashMap<>();
  while(row.find()){
   int value=Integer.parseInt(row.group(2));
   if(value<=100||weak.put(row.group(1),value)!=null)return;
  }
  setWeakness(d,topic,weak,Collections.emptyMap());
 }
 void typeChart(Document d,String topic)throws JSONException{
  Element h=d.selectFirst("h1");
  if(h==null||!norm(h.ownText()).equals(norm(topic))||!norm(d.title()).startsWith(norm(topic)))return;
  for(Element title:d.select("h2,h3")){
   if(!norm(title.text()).matches("타입상성|속성상성"))continue;
   Element line=title.nextElementSibling();
   Map<String,Integer> weak=multipliers(line,"약점");
   if(weak.isEmpty()||weak.size()>6)continue;
   Map<String,Integer> resist=multipliers(line.nextElementSibling(),"내성");
   if(!Collections.disjoint(weak.keySet(),resist.keySet()))return;
   setWeakness(d,topic,weak,resist);
   return;
  }
 }
 void setWeakness(Document d,String topic,Map<String,Integer> weak,Map<String,Integer> resist)throws JSONException{
   int max=Collections.max(weak.values());
   JSONArray chart=new JSONArray(),best=new JSONArray();
   for(String k:weak.keySet()){
    chart.put(new JSONArray().put(k).put(factor(weak.get(k))));
    if(weak.get(k)==max)best.put(k);
   }
   JSONObject result=new JSONObject().put("chart",chart).put("best",best).put("multiplier",factor(max)).put("image",portrait(d,topic));
   if(!resist.isEmpty()){
    JSONArray resistances=new JSONArray();
    for(Map.Entry<String,Integer> row:resist.entrySet())
     resistances.put(pair(row.getKey(),factor(row.getValue())));
    result.put("resistances",resistances);
    int min=Collections.min(resist.values());
    List<String> avoid=new ArrayList<>();
    for(String k:resist.keySet())if(resist.get(k)==min)avoid.add(k);
    if(avoid.size()<=3)result.put("avoid",String.join(" · ",avoid)+" "+factor(min));
   }
   guide=result;
 }
 static String targetPart(Document d,String topic,String element){
  return targetPart(d,topic,element,new JSONArray());
 }
 static String targetPart(Document d,String topic,String element,JSONArray scores){
  for(Element t:d.select("table")){
   if(!norm(t.select("caption").text()).equals(norm(topic+"의 부위별 육질")))continue;
   Element header=t.selectFirst("thead tr");
   if(header==null||header.childrenSize()==0||!header.child(0).text().equals("부위"))continue;
   int col=-1;
   for(int i=1;i<header.childrenSize();i++)if(header.child(i).text().equals(element)){if(col!=-1)return "";col=i;}
   if(col<0)continue;
   int max=0;
   Map<String,Integer> values=new LinkedHashMap<>();
   for(Element row:t.select("tbody tr")){
    if(row.childrenSize()!=header.childrenSize())return "";
    String name=row.child(0).text(),value=row.child(col).text();
    if(value.matches("[-—–]"))continue;
    if(!value.matches("[0-9]{1,3}"))return "";
    int n=Integer.parseInt(value);
    max=Math.max(n,max);
    if(!name.matches("[가-힣 ]{1,10}")||name.contains("명칭 없음"))continue;
    Integer previous=values.put(name,n);
    if(previous!=null&&previous!=n)return "";
   }
   if(max==0)return "";
   List<String> names=new ArrayList<>(values.keySet());
   names.sort((a,b)->Integer.compare(values.get(b),values.get(a)));
   int count=0;
   while(count<names.size()&&values.get(names.get(count))==max)count++;
   if(count==0||count>2)return "";
   for(String key:names.subList(0,Math.min(5,names.size())))
    scores.put(new JSONArray().put(key).put(values.get(key)));
   return String.join(" · ",names.subList(0,count))+" ("+element+" 육질 "+max+")";
  }
  return "";
 }
 void details(Document d,String q,String topic)throws Exception{
  String key=norm(topic);
  if(key.length()<2||!norm(d.title()).contains(key))return;
  if(affinity(q)){
   for(Element t:d.select("table")){
    String cap=norm(t.select("caption").text());
    if(!affinity(cap)||!cap.startsWith(key))continue;
    if(!cap.substring(key.length()).matches("의?(약점속성|속성약점|약점원소|원소약점)"))continue;
    Element head=t.selectFirst("thead tr"),data=t.selectFirst("tbody tr");
    if(head==null||data==null||t.select("tbody tr").size()!=1||head.childrenSize()!=data.childrenSize()||head.childrenSize()<2||head.childrenSize()>7)continue;
    Set<String> seen=new HashSet<>();JSONArray chart=new JSONArray(),best=new JSONArray();int max=0;
    for(int i=0;i<head.childrenSize();i++){
     String name=head.child(i).text(),stars=data.child(i).text().replace(" ","");
     if(!name.matches("[가-힣]{1,6}")||!seen.add(name)||!stars.matches("★{1,5}|[—–-]"))break;
     int n=stars.contains("★")?stars.length():0;
     if(n>max){max=n;best=new JSONArray();}
     if(n==max&&n>0)best.put(name);
     chart.put(new JSONArray(Arrays.asList(name,stars)));
    }
    if(chart.length()!=head.childrenSize()||max==0)continue;
    guide=new JSONObject().put("chart",chart).put("best",best).put("image",portrait(d,topic));
    if(best.length()==1){
     JSONArray scores=new JSONArray();
     guide.put("part",targetPart(d,topic,best.getString(0),scores));
     if(scores.length()>=2)guide.put("partScores",scores).put("image","");
    }
    return;
   }
   return;
  }
  Matcher type=materialType.matcher(q);if(!type.find())return;
  String label=type.group(1);
  if(!norm(d.select("h1").text()).contains(key))return;
  Pattern pair=Pattern.compile("^([가-힣A-Za-z0-9 ·'()-]{1,30}?)\\s*[×xX*]\\s*([1-9]\\d{0,2}(?:,\\d{3})+|[1-9]\\d{0,8})\\s*개?$");
  for(Element p:d.select("p,li")){
   Element mark=p.selectFirst("strong,b");
   if(mark==null||!norm(mark.text()).matches("(?:캐릭터)?"+label+"(?:재료|소재)"))continue;
   Element section=p.closest("section");
   Element h=section==null?null:section.selectFirst("h2,h3,h4");
   if(h!=null&&norm(h.text()).contains(label)&&!norm(h.text()).startsWith(label)&&!norm(h.text()).contains(key))continue;
   String text=p.text().replace('\u00a0',' ');if(!text.startsWith(mark.text()))continue;
   String[] parts=text.substring(mark.text().length()).replaceFirst("^[\\s:：]+","").split("\\s*(?:,(?!\\d{3}(?:\\D|$))|[;·])\\s*",-1);
   if(parts.length<2||parts.length>(fullGrowth(q)?10:6))continue;
   Set<String> seen=new HashSet<>();JSONArray list=new JSONArray();
   for(String part:parts){
    Matcher m=pair.matcher(part.trim());
    if(!m.matches()||!seen.add(norm(m.group(1))))break;
    list.put(new JSONArray(Arrays.asList(m.group(1).trim(),m.group(2))));
   }
   if(list.length()!=parts.length)continue;
   guide=new JSONObject().put("supplies",list).put("category",label).put("image",portrait(d,topic));
   return;
  }
 }
 static String clockRange(String text){
  Matcher m=Pattern.compile("(?i)\\b(1[0-2]|[1-9])(?::([0-5][0-9]))? *(am|pm)\\b").matcher(text);
  StringBuffer out=new StringBuffer();
  while(m.find()){
   int hour=Integer.parseInt(m.group(1))%12+("pm".equalsIgnoreCase(m.group(3))?12:0);
   m.appendReplacement(out,String.format(Locale.ROOT,"%02d:%s",hour,m.group(2)==null?"00":m.group(2)));
  }
  return m.appendTail(out).toString();
 }
 static int pixels(Element e,String property){
  Matcher m=Pattern.compile("(?:^|;)\\s*"+property+"\\s*:\\s*([0-9]{1,4})px\\s*(?:;|$)").matcher(e.attr("style"));
  return m.find()?Integer.parseInt(m.group(1)):-1;
 }
 static JSONObject locationMap(Document d,String topic)throws JSONException{
  if(!norm(d.title().split(" [-|–] ")[0]).equals(norm(topic))||d.select(".mapcontainer").size()!=1)return null;
  return readMap(d.selectFirst(".mapcontainer"));
 }
 static JSONObject readMap(Element map)throws JSONException{
  int w=pixels(map,"width"),h=pixels(map,"height");
  if(w<150||h<100||w>2048||h>2048)return null;
  Element base=map.selectFirst("img[width="+w+"][height="+h+"]");
  if(base==null||!Visuals.usable(base.absUrl("src")))return null;
  JSONArray pins=new JSONArray();
  for(Element pin:map.select(".maplocation")){
   Element img=pin.selectFirst("img[width][height]");
   int x=pixels(pin,"left"),y=pixels(pin,"top");
   if(img==null||x<0||y<0||!img.attr("width").matches("[0-9]{1,2}")||!img.attr("height").matches("[0-9]{1,2}"))return null;
   int dx=Integer.parseInt(img.attr("width")),dy=Integer.parseInt(img.attr("height"));
   if(x+dx>w||y+dy>h||pins.length()>=16)return null;
   pins.put(new JSONArray().put((x+dx/2.0)/w).put((y+dy/2.0)/h));
  }
  return pins.length()==0?null:new JSONObject().put("src",base.absUrl("src")).put("pins",pins);
 }
 JSONObject guide;
 void guide(Document d,String q,String topic)throws Exception{
  if(habitat(q)){
   if(conditions.length()==0)return;
   guide=new JSONObject().put("habitat",conditions).put("locationMap",locationMap(d,topic));
   if(norm(d.select("h1").text()).equals(norm(topic))&&conditions.toString().contains("낚시 레벨")){
    Set<String> distances=new HashSet<>();
    Pattern gap=Pattern.compile("육지(\\(다리 포함\\))?로부터 ([1-9][0-9]?)칸 이상 떨어져 있어야 합니다");
    for(Element li:d.select("li")){
     String text=li.text();
     if(!text.startsWith("낚시 찌")||text.length()>480)continue;
     Matcher hit=gap.matcher(text);
     while(hit.find())distances.add("일반 수면 · 육지"+(hit.group(1)==null?"":"(다리 포함)")+"에서 "+hit.group(2)+"칸 이상");
    }
    if(distances.size()==1)guide.put("castRange",distances.iterator().next());
   }
   List<Element> maps=d.select(".mapcontainer");
   if(maps.size()==2&&norm(d.title().split(" [-|–] ")[0]).equals(norm(topic))&&maps.get(0).parent()==maps.get(1).parent()){
    JSONObject first=readMap(maps.get(0)),second=readMap(maps.get(1));
    if(first!=null&&second!=null&&!first.getString("src").equals(second.getString("src"))){
     guide.put("locationMap",first).put("secondMap",second);
     for(Element p:d.select("p")){
      if(!p.text().startsWith(topic)||!p.text().contains("모든 계절")||!p.text().contains("잡을 수"))continue;
      Matcher m=Pattern.compile("모든 계절의 ([가-힣 ]{2,12}?)의 ").matcher(p.text());
      if(m.find()&&conditions.length()<5)conditions.put(pair(m.group(1),"모든 계절"));
      break;
     }
    }
   }
   return;
  }
  if(structuredRequest(q)){details(d,q,topic);return;}
  if(metric(q)){metrics(d,q,topic);return;}
  if(Research.sequence(q)){
   for(Element table:d.select("table")){
    if(!norm(table.select("thead,caption").text()).matches(".*(스킬빌드|스킬순서|skillorder|스킬트리).*"))continue;
    Element cell=table.selectFirst("tbody tr td");if(cell==null)continue;
    JSONArray steps=new JSONArray(),levels=new JSONArray();Set<String> keys=new HashSet<>();
    for(Element strong:cell.select("strong")){
     String k=strong.text();
     if(!k.matches("[A-Z]"))continue;
     Element icon=strong.previousElementSibling();
     if(icon!=null&&icon.tagName().equals("img")&&!icon.attr("alt").isEmpty()){
      if(!keys.add(k)){steps=new JSONArray();break;}
      String url=icon.absUrl("src");
      steps.put(new JSONArray(Arrays.asList(k,icon.attr("alt"),Visuals.usable(url)?url:"")));
     }else levels.put(k);
    }
    if(steps.length()<2||steps.length()>5)continue;
    if(levels.length()>18)levels=new JSONArray();
    guide=new JSONObject().put("steps",steps).put("levels",levels).put("title",d.title().split("[:|]")[0]);
    return;
   }
  }
  String field=norm(q).replaceFirst("^"+Pattern.quote(norm(topic)),"").replaceFirst("^(추천|종결|최적)","");
  if(!Research.gear(q)||field.length()<2)return;
  for(Element h:d.select("h2,h3,h4,h5")){
   String heading=norm(h.text());
   if(!heading.contains(field)||!heading.matches(".*(추천|종결|최적).*"))continue;
   String caption="",image="";
   Element el=h;
   for(int i=0;i<8&&(el=el.nextElementSibling())!=null;i++){
    if(el.tagName().matches("h[1-6]"))break;
    if(el.tagName().equals("figure")){
     if(!caption.isEmpty())break;
     caption=el.select("figcaption").text();
     Element pic=el.selectFirst("img");
     if(pic!=null&&Visuals.usable(pic.absUrl("src")))image=pic.absUrl("src");
     continue;
    }
    if(el.text().isEmpty())continue;
    Matcher m=Pattern.compile("^(.{2,24}?)\\s+([2-9])\\s*세트$").matcher(el.text());
    if(!m.matches()||caption.length()>36||!norm(caption).startsWith(norm(m.group(1))))break;
    guide=new JSONObject().put("name",caption).put("count",m.group(2)).put("field",field).put("image",image);
    return;
   }
  }
 }
 JSONObject json()throws Exception{
  JSONArray localized=new JSONArray();Set<String> used=new HashSet<>();
  for(int i=0;i<rates.length();i++){
   JSONArray r=rates.getJSONArray(i);String k=key(r.getString(0));
   used.add(k);localized.put(new JSONArray(Arrays.asList(translations.getOrDefault(k,r.getString(0)),r.getString(1),r.getInt(2),r.getString(0),icons.getOrDefault(k,""))));
  }
  for(String k:translations.keySet())if(!used.contains(k)&&localized.length()<60)
   localized.put(new JSONArray(Arrays.asList(translations.get(k),"미확인",3,"",icons.getOrDefault(k,""))));
  return new JSONObject().put("guide",guide).put("ingredients",ingredients).put("conditions",conditions).put("point",x.isEmpty()?"":x+", "+y).put("terrain",terrain)
    .put("coordUrl",pointSource).put("rateUrl",rateSource).put("localUrl",localURL).put("rates",localized).put("genre",genre);
 }
 static String genre(String title){
  try{
   Document d=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(title+(title.matches(".*[가-힣].*")?" 장르":" game genre")));
   int simulation=0,survival=0,rpg=0;
   Set<String> seen=new HashSet<>();
   for(Element row:d.select(".result:not(.result--ad)")){
    String domain=row.select(".result__url").text().split("/")[0];
    if(!domain.isEmpty()&&!seen.add(domain))continue;
    String line=row.text().toLowerCase(Locale.ROOT);
    if(line.matches(".*(농장|농사|시뮬레이션|farming|simulation).*"))simulation++;
    if(line.matches(".*(생존|서바이벌|survival).*"))survival+=line.matches(".*(크래프팅|crafting|제작|포획).*")?2:1;
    if(line.matches(".*(role.playing|rpg|롤플레잉).*"))rpg++;
   }
   if(survival>=2&&survival>=rpg)return "Survival";
   if(simulation>=2&&simulation>=rpg)return "Strategy";
   if(rpg>=2)return "RPG";
  }catch(Exception ignored){}
  return "";
 }
 void supplement(String game,String topic,String q){
  boolean map=Research.place(q);
  if(alias.isEmpty()||gameAlias.isEmpty()||(map?x.isEmpty():!loot(q)||rates.length()>0))return;
  String search=gameAlias+" "+alias+(map?" location map":" drop rates");
  try{
   Document index=Web.doc("https://html.duckduckgo.com/html/?q="+Web.enc(search));
   List<Callable<Evidence>> jobs=new ArrayList<>();
   Set<String> seen=new HashSet<>();
   for(Element a:index.select("a.result__a")){
    String s=a.absUrl("href");
    if(s.contains("uddg="))s=URLDecoder.decode(s.split("uddg=")[1].split("&")[0],"UTF-8");
    final String link=s;String host=Web.host(link);
    if(!Web.safe(link)||!norm(a.text()).contains(norm(alias))||!seen.add(host)||host.endsWith("youtube.com"))continue;
    if(!norm(a.text()+host+link).contains(norm(gameAlias)))continue;
    jobs.add(()->{
     Evidence e=new Evidence();
     Document d=Web.doc(link);
     if(map){e.x=x;e.y=y;e.readMap(d,alias);}
     else e.readRates(d,alias);
     return e;
    });
    if(jobs.size()>=9)break;
   }
   for(Future<Evidence> future:Research.readers.invokeAll(jobs,8,TimeUnit.SECONDS)){
    try{
     Evidence e=future.get();
     if(map&&e.terrain!=null){terrain=e.terrain;return;}
     if(!map&&e.rates.length()>0){
      int matches=0;
      for(int i=0;i<e.rates.length();i++)if(translations.containsKey(key(e.rates.getJSONArray(i).getString(0))))matches++;
      if(!translations.isEmpty()&&matches<Math.min(2,e.rates.length()))continue;
      for(int i=0;i<e.rates.length();i++)rates.put(e.rates.getJSONArray(i));
      rateSource=e.rateSource;return;
     }
    }catch(Exception ignored){}
   }
  }catch(Exception ignored){}
 }
}
