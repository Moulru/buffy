package app.sidekick.guide;
import org.jsoup.Jsoup;
class Extraction90 {
 static org.json.JSONObject stats(String html)throws Exception{
  Evidence facts=new Evidence();
  facts.catalog(Jsoup.parse(html),"시험작","","시험총",true);
  return facts.guide;
 }
 public static void main(String[] args)throws Exception{
  String html="<title>시험작 시험총: 가격 (패치 3.02)</title><h1>시험총 (시험작 소총)</h1>"+
    "<p>시험작의 1,500 크레딧짜리 무기</p><dl><dt>가격<dd>1,500<dt>탄창<dd>22</dl>";
  org.json.JSONObject g=stats(html);
  if(!g.getString("note").endsWith("3.02")||!g.getJSONArray("catalog").toString().contains("22발"))throw new AssertionError();
  for(String bad:new String[]{html.replace("시험작","시험작 2"),html.replace("500 크","000 크"),
     html.replace("22","22/44"),html.replace("시험총 (","다른총 ("),html+"<dl><dt>탄창<dd>45</dl>"})
   if(stats(bad)!=null)throw new AssertionError("wrong weapon data");
  Evidence f=new Evidence();
  f.fields(Jsoup.parse("<table><tr><td>위치<td>바다<tr><td>시간대<td>오전<tr><td>필요 낚시 레벨<td>7</table>"),"출현 시간 장소");
  if(!f.conditions.toString().contains("낚시 레벨"))throw new AssertionError();
  String li="<li>낚시 찌는 육지로부터 4칸 이상 떨어져 있어야 합니다.</li>";
  String title="<h1>시험어</h1>";
  f.guide(Jsoup.parse(title+li),"출현 시간 장소","시험어");
  if(!f.guide.getString("castRange").contains("4칸"))throw new AssertionError();
  f.guide(Jsoup.parse(title+li+li.replace("4","7")),"출현 시간 장소","시험어");
  if(f.guide.has("castRange"))throw new AssertionError();
  System.out.println("PASS localized stats and catch requirements");
 }
}
