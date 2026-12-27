package app.sidekick.guide;
import org.jsoup.Jsoup;

class Extraction42 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String doc="<title>새벽 - 위키</title><a title='연습장'></a><div><img alt='연습장 장비 새벽' src='https://example.org/item.webp'>"
   +"새벽 재장전 속도 1.2 초 탄창 12 / 48 발</div>";
  Evidence e=new Evidence();
  e.magazine(Jsoup.parse(doc),"연습장 2","새벽");
  check(e.guide==null);
  e.magazine(Jsoup.parse(doc.replace("48 발","48 발 탄창 20 / 80 발")),"연습장","새벽");
  check(e.guide==null);
  e.magazine(Jsoup.parse(doc),"연습장","새벽");
  check(e.guide.toString().contains("12발")&&e.guide.toString().contains("48발")&&e.guide.toString().contains("1.2초"));
  check(e.focusReload()&&e.guide.getJSONArray("metrics").getJSONArray(0).getString(1).equals("1.2초"));
  Evidence conflict=new Evidence();
  conflict.magazine(Jsoup.parse(doc.replace("48 발","48 발 재장전 시간 2 초")),"연습장","새벽");
  check(!conflict.focusReload());
  conflict.magazine(Jsoup.parse(doc.replace("재장전","장착")),"연습장","새벽");
  check(!conflict.focusReload());
  String rows="<title>Reload times</title>Demo 2<table><tr><th>Name</th><th>Reload (s)</th></tr>"
   +"<tr><td>Test-3</td><td>1.8</td></tr></table>";
  check(Evidence.reload(Jsoup.parse(rows),"Demo 2","Test-3").equals("1.8"));
  check(Evidence.reload(Jsoup.parse(rows),"Demo","Test-3").isEmpty());
  check(Evidence.reload(Jsoup.parse(rows),"Demo 2","Test").isEmpty());
  check(Evidence.reload(Jsoup.parse(rows.replace("(s)","(ms)")),"Demo 2","Test-3").isEmpty());
  System.out.println("PASS magazine, reserve, reload units and sequel checks");
 }
}
