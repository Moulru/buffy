package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction53 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static JSONObject health(String html)throws Exception{
  Evidence e=new Evidence();
  e.phaseStats(Jsoup.parse(html),"시험작","시험룡","시험룡 하드 2페이즈 체력");
  return e.guide;
 }
 static JSONObject gold(String html)throws Exception{
  Evidence e=new Evidence();
  e.removedGold(Jsoup.parse(html),"시험작","시험룡","시험룡 하드 클리어 골드");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String sheet="<title>시험룡(시험작)</title><h4>4.2. 2페이즈 (하드 전용)[편집]</h4>"
    +"<table><tr><th>시험룡<tr><td>HP<td>2,350,000,000,000 (2조 3500억)<tr><td>제한 시간<td>25초</table>";
  check(health(sheet).getString("trillions").equals("2.35"));
  check(health(sheet).getInt("perSecond")==940);
  check(health(sheet.replace("3500억","3400억"))==null);
  check(health(sheet.replace("2페이즈","3페이즈"))==null);
  check(health(sheet.replace("하드","노말"))==null);
  check(health(sheet.replace("시험작","시험작 2"))==null);
  String patch="<meta property=og:description content='시험작 시험룡'><h2>3. 보상</h2>"
    +"<div>시험룡 하드 골드<br>2020.02.01 패치로, 명예 보상을 제외한 모든 보상이 삭제되었다.</div>";
  check(gold(patch).getString("kept").equals("명예 보상"));
  check(gold(patch.replace("2020","2099"))==null);
  check(gold(patch.replace("명예","골드"))==null);
  check(gold(patch.replace("패치","싱글 패치"))==null);
  check(gold(patch.replace("시험작","다른작"))==null);
  System.out.println("PASS phase boundaries, HP units, difficulty and dated reward removal");
 }
}
