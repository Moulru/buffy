package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction41 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String html="<title>연습장 3</title><link rel=alternate hreflang=ko href='/ko/연습장-3/a'>"
   +"<link rel=alternate hreflang=en href='/en/test-3/b'>";
  String url="https://example.org/ko/연습장-3/a";
  check(Followup.alternateTitle(Jsoup.parse(html,url),"연습장 3").equals("test 3"));
  check(Followup.alternateTitle(Jsoup.parse(html.replace("test-3","test-2"),url),"연습장 3").isEmpty());
  JSONObject card=new JSONObject().put("name","보호").put("canUpgrade",true)
   .put("definition","방어도를 4 얻습니다.").put("upgradedDefinition","방어도를 9 얻습니다.");
  String source="<title>보호 (전사) - 연습장 3</title><h1>보호</h1><div data-card='"+card+"'>방어도를 4 얻습니다.</div>";
  Evidence e=new Evidence();
  e.upgradeGuide(Jsoup.parse(source),"보호","보호 강화 피해");
  check(e.guide==null);
  e.upgradeGuide(Jsoup.parse(source),"보호","보호 강화 방어도");
  check(e.guide.toString().contains("+5")&&e.guide.toString().contains("전사"));
  String cost="<title>별빛 - 카드</title><section><table><tr><th>종류</th><td>주문</td><th>에너지 비용</th><td>2</td></tr>"
   +"<tr><th>효과</th><td>피해를 9 줍니다.</td></tr></table></section>";
  e=new Evidence();
  e.cardCost(Jsoup.parse(cost.replace("피해를","조건 충족 시 피해를")),"별빛","별빛 비용 피해");
  check(e.guide==null);
  e.cardCost(Jsoup.parse(cost),"별빛","별빛 비용 피해");
  check(e.guide.getBoolean("cardPair")&&e.guide.toString().contains("에너지 비용"));
  System.out.println("PASS card defense changes, direct damage and localized edition match");
 }
}
