package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction51 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static JSONObject read(String text)throws Exception{
  return Research.article(Jsoup.parse(text,"https://data.example/"),"가상작","시험룡","시험룡 약점 속성",false).facts.guide;
 }
 public static void main(String[] args)throws Exception{
  String html="<title>시험룡 | 가상작</title><h1>시험룡</h1><h2>타입 상성</h2>"
    +"<p>약점: 빛 ×2.5 · 물 ×1.2 · 불 ×2.5</p><p>내성: 바람 ×0.6 · 독 ×0.4</p>";
  JSONObject data=read(html);
  check(data.getJSONArray("best").length()==2&&data.getString("avoid").equals("독 ×0.4"));
  check(data.getJSONArray("resistances").getJSONArray(0).getString(1).equals("×0.6"));
  check(read(html.replace("가상작","가상작 2"))==null);
  check(read(html.replace("시험룡","시험룡 변종"))==null);
  check(read(html.replace("물","빛"))==null);
  check(read(html.replace("독","물"))==null);
  check(read(html.replace("1.2","0.5"))==null);
  String post="<title>가상작 시험룡 약점</title><h1>가상작 시험룡 약점</h1>"
    +"<h2>시험룡 약점</h2><p>빛: 225% 피해</p><p>물: 125% 피해</p><p>시험룡을 노릴 때</p>";
  check(read(post).getString("multiplier").equals("×2.25"));
  check(read(post.replace("물:","빛:"))==null);
  check(read(post.replace("125%","100%"))==null);
  check(read(post.replace("시험룡을","다른적을"))==null);
  check(read(post.replace("가상작","가상작 2"))==null);
  String table="<table><caption>시험룡의 부위별 육질</caption><thead><tr><th>부위<th>물<th>빛</thead>"
    +"<tbody><tr><td>발<td>23<td>9<tr><td>팔<td>11<td>15</tbody></table>";
  check(Evidence.targetPart(Jsoup.parse(table),"시험룡","빛").equals("팔 (빛 육질 15)"));
  check(Evidence.targetPart(Jsoup.parse(table),"다른룡","빛").isEmpty());
  check(Evidence.targetPart(Jsoup.parse(table.replace("15","?")),"시험룡","빛").isEmpty());
  String link="<div class=result><a class=result__a href=https://trialgame.example/>Trial Game</a></div>";
  String keywords="가상작,Trial Game";
  check(Followup.localizedHome(Jsoup.parse(link),"가상작",keywords)!=null);
  check(Followup.localizedHome(Jsoup.parse(link),"가상작 2",keywords)==null);
  check(Followup.localizedHome(Jsoup.parse(link.replace("trialgame","other")),"가상작",keywords)==null);
  System.out.println("PASS attack multipliers, resistance, hit zones and localized title evidence");
 }
}
