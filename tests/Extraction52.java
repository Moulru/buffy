package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction52 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static JSONObject read(String text)throws Exception{
  Evidence e=new Evidence();
  e.guaranteeGuide(Jsoup.parse("<title>시험작 천장</title>"+text),"시험작","은빛 조각");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String unit="<p>1회당 75은빛 조각</p>";
  String sum="<p>한정 소환 45%는 픽업 캐릭터. 다음 최고 등급은 반드시 픽업 캐릭터로 확정됩니다. "
    +"40회(실패) + 40회(확정) = 80회, 은빛 조각 6,000개</p>";
  check(read(unit+sum).getInt("guaranteed")==40);
  check(read(sum)==null);
  check(read(unit+sum.replace("6,000","6,100"))==null);
  check(read(unit+sum.replace("캐릭터","무기"))==null);
  check(read(unit+sum.replace("40회(실패)","30회(실패)"))==null);
  check(read(unit+sum.replace("반드시","아마"))==null);
  check(read(unit+sum+unit.replace("75","70"))==null);
  String faq="<h3>픽업 캐릭터 은빛 조각 비용</h3><p>누적 0, 픽업 보장이 없다면 80회, 은빛 조각 6,000개. "
    +"50/50 실패 후 다음 등급이 픽업으로 확정된 상태라면 40회, 3,000개</p>";
  check(read(unit+faq).getInt("unit")==75);
  check(read(unit+faq.replace("3,000","3,500"))==null);
  String home="<div class=result><a class=result__a href=https://studio.example/>『시험작:새로운 길』 공식 홈페이지</a></div>";
  String other="<div class=result><a class=result__a href=https://games.example/>시험작: 새로운 길 - 게임</a></div>";
  check(Followup.expandedTitle(Jsoup.parse(home),"시험작").isEmpty());
  check(Followup.expandedTitle(Jsoup.parse(home+other),"시험작").equals("시험작새로운길"));
  check(Followup.expandedTitle(Jsoup.parse(home+other.replace("길","길 2")),"시험작").isEmpty());
  System.out.println("PASS conditional currency bounds, price conflicts and subtitle checks");
 }
}
