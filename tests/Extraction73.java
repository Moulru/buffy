package app.sidekick.guide;
import org.jsoup.Jsoup;

public class Extraction73 {
 static boolean timing(String s)throws Exception{
  Evidence e=new Evidence();
  e.reloadTable(Jsoup.parse(s),"연습장","새벽");
  return e.guide!=null&&e.guide.getJSONArray("metrics").getJSONArray(1).getString(1).equals("3.2초");
 }
 public static void main(String[] args)throws Exception{
  String title="연습: 왕국 구슬·소환 계산기";
  String html="<title>"+title+"</title><h1>"+title+"</h1>뽑기 1회당 구슬 120개";
  Evidence e=new Evidence();
  e.plannerPrice(Jsoup.parse(html),"연습 왕국","구슬");
  if(e.guide==null||e.guide.getInt("unit")!=120||
     Evidence.plannerTitle(title,"연습 왕국 2","구슬")||
     Evidence.plannerTitle(title,"연습 왕국","구"))throw new AssertionError();
  String row="전술 재장전 · 게임 수치 1.8초 빈 탄창 재장전 · 게임 수치 3.2초";
  String s="<title>새벽 (단일) 무기 통계</title><strong>연습장 무기 통계</strong><h1>새벽 (단일)</h1>"+row;
  if(!timing(s)||timing(s+row)||timing(s.replace("연습장","연습장 2"))||
     timing(s.replace("단일","쌍수"))||timing(s.replace("1.8초","18%"))||
     timing(s.replace("빈 탄창","기본")))throw new AssertionError();
  System.out.println("PASS calculator punctuation and separate reload states");
 }
}
