package app.sidekick.guide;
import org.jsoup.Jsoup;
class Extraction43 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  check(Evidence.admission("입장 명성: 8,100[3] → 2,300").equals("2,300"));
  check(Evidence.admission("입장 명성: 8100[1] → -").isEmpty());
  check(Evidence.admission("입장 명성: 8100 입장 명성: 2300").isEmpty());
  String wiki="<title>안개 성/보스 - 위키</title><a title='연습장/보스'></a>입장 가능 레벨 85 출현 지역 동쪽 숲 주요 보상 상자";
  String manual="<h1>안개 성</h1><table><tr><th>구분</th><th>하드/헬</th></tr><tr><td>최저 입장 가능 레벨</td><td>85</td></tr></table>";
  Evidence e=new Evidence();
  e.raidGuide(Jsoup.parse(wiki),Jsoup.parse(manual),"연습장 2","안개 성","하드");
  check(e.guide==null);
  e.raidGuide(Jsoup.parse(wiki),Jsoup.parse(manual),"연습장","안개 성","이지");
  check(e.guide==null);
  e.raidGuide(Jsoup.parse(wiki),Jsoup.parse(manual.replace("85","99")),"연습장","안개 성","하드");
  check(e.guide==null);
  e.raidGuide(Jsoup.parse(wiki),Jsoup.parse(manual),"연습장","안개 성","하드");
  check(e.guide!=null&&e.guide.toString().contains("동쪽 숲"));
  System.out.println("PASS admission changes, difficulty and independent minimum levels");
 }
}
