package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction49 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static JSONObject read(String html)throws Exception{
  Evidence e=new Evidence();
  e.processGuide(Jsoup.parse(html),"시험작","연습검","연습검 룬 순서");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String craft="<title>연습검 | 시험작</title><h1>연습검</h1><section><h2>룬어 제작</h2>"
   +"<p>순서대로 장착</p><ol><li><span>1</span><strong>별</strong></li>"
   +"<li><span>2</span><strong>달</strong></li></ol>"
   +"<dl><dt>베이스 종류</dt><dd>도검</dd><dt>필요 홈</dt><dd>2홈</dd></dl></section>";
  check(read(craft).getJSONArray("runes").getString(1).equals("달 룬"));
  check(read(craft.replace("2홈","3홈"))==null);
  check(read(craft.replace(">2<",">1<"))==null);
  check(read(craft.replace("시험작","시험작 2"))==null);
  String site="https://example.org/",link="<a href='/one'><img alt='연습검'></a>";
  check(Research.weaponLink(Jsoup.parse(link,site),"연습검").equals(site+"one"));
  check(Research.weaponLink(Jsoup.parse(link,site),"검").isEmpty());
  check(Research.weaponLink(Jsoup.parse(link+"<a href='/two'>연습검</a>",site),"연습검").isEmpty());
  check(Research.weaponLink(Jsoup.parse(link.replace("/one","https://other.example.org/"),site),"연습검").isEmpty());
  String levels="<table><tr><th>레벨</th><th>내용</th></tr><tr><td>Lv1</td><td>기본</td></tr><tr><td>Lv2</td><td>강화</td></tr></table>";
  check(Evidence.weaponLevel(Jsoup.parse(levels),"최대 레벨").endsWith("(2)"));
  check(Evidence.weaponLevel(Jsoup.parse(levels.replace("Lv2","Lv3")),"최대 레벨").equals("최대 레벨"));
  System.out.println("PASS socket order, sequel isolation, exact catalog links and consecutive levels");
 }
}
