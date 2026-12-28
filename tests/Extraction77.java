package app.sidekick.guide;
import org.jsoup.Jsoup;

public class Extraction77 {
 static boolean accepts(String html)throws Exception{
  Evidence e=new Evidence();
  e.plannerPrice(Jsoup.parse(html),"연습장","달의 조각");
  return e.guide!=null&&e.guide.getInt("unit")==135;
 }
 public static void main(String[] args)throws Exception{
  String title="<title>연습장 달의 조각 수급 — 버전별 계산기 | 자료실</title><h1>달의 조각 수급</h1>";
  String rule="뽑기 기준 달의 조각 135개를 1회로 계산";
  String page=title+rule;
  if(!accepts(page)||accepts(page.replace("연습장","연습장 2"))||
     accepts(page.replace("h1","h2"))||accepts(title+"할인 "+rule)||
     accepts(page+rule.replace("135","150"))||accepts(title+rule.replace("달의","해의")))
   throw new AssertionError("conversion");
  System.out.println("PASS compound currency conversion and edition checks");
 }
}
