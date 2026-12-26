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
  String shortWiki=wiki.replace("안개 성","빛(연습장)");
  String chart="<h1>빛 패턴 정리</h1><a title='연습장 사이트 열기'></a><table><tr><th>난이도<th>입장 레벨<th>보스 레벨<tr><td>하드<td>85<td>100</table>";
  for(String bad:new String[]{chart.replace("85","84"),chart.replace("연습장","연습장 2"),chart.replace("하드","이지"),chart+chart}){
   Evidence f=new Evidence();
   f.raidGuide(Jsoup.parse(shortWiki),Jsoup.parse(bad),"연습장","빛","하드");
   check(f.guide==null);
  }
  Evidence f=new Evidence();
  f.raidGuide(Jsoup.parse(shortWiki),Jsoup.parse(chart),"연습장","빛","하드");
  check(f.guide!=null&&f.guide.toString().contains("보스 레벨"));
  check(!Evidence.raidIdentity("빛(연습장 2)/정보","연습장","빛"));
  String notice="<title>연습장</title><h1>시즌 3 Act 1. 시험 레이드</h1>&lt;시험 레이드&gt; 채널은 명성 1,234부터 입장이 가능합니다."
   +"<table><tr><td>입장 레벨<td>80레벨<tr><td>권장 파티 인원<td>4인<tr><td>권장 명성<td>1,234</table>";
  for(String bad:new String[]{notice.replaceFirst("1,234","1,999"),notice.replace("시험 레이드","시험 레이드 하드"),notice.replace("연습장","연습장 2")}){
   Evidence g=new Evidence();
   g.launchEntry(Jsoup.parse(bad),"연습장","시험 레이드");
   check(g.guide==null);
  }
  Evidence g=new Evidence();
  g.launchEntry(Jsoup.parse(notice),"연습장","시험 레이드");
  check(g.guide!=null&&g.guide.getBoolean("historical"));
  System.out.println("PASS admission changes, difficulty and independent minimum levels");
 }
}
