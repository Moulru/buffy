package app.sidekick.guide;
import org.jsoup.Jsoup;

class Extraction61 {
 public static void main(String[] args)throws Exception{
  String html="<title>연습장 - Google Play 앱</title><h1>연습장</h1>"+
   "<img alt='스크린샷 1/5' src='https://play-lh.googleusercontent.com/art'>";
  String url="https://play.google.com/store/apps/details?id=org.example.game";
  if(Followup.storeArt(Jsoup.parse(html,url),"연습장")==null||
     Followup.storeArt(Jsoup.parse(html,url),"연습장 2")!=null||
     Followup.storeArt(Jsoup.parse(html,url+".mobile"),"연습장")!=null||
     Followup.storeArt(Jsoup.parse(html.replace("스크린샷","아이콘"),url),"연습장")!=null||
     Followup.storeArt(Jsoup.parse(html,url.replace("play.google.com","example.org")),"연습장")!=null)
    throw new AssertionError();
  Evidence e=new Evidence();
  e.calculatorBudget(Jsoup.parse("<title>연습장 천장 계산기</title><h1>연습장 확률 계산기</h1>"+
    "<p>천장 규칙(80회차 픽업 확정)에 따라 최대 80회를 넘지 않습니다. 다음 같은 종류 모집으로 이월됩니다. "+
    "개편 전 배너 종료 시 소멸. 보석 기준 1뽑(보석 50)</p>"),"연습장","보석");
  if(!e.guide.has("carry")||e.guide.has("reset")||e.guide.getInt("unit")!=50)throw new AssertionError();
  System.out.println("PASS store artwork, listing identity and icon exclusion");
 }
}
