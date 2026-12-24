package app.sidekick.guide;
import org.jsoup.Jsoup;
class Extraction37 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String doc="<title>예린(연습장)</title><h2>특수 기술</h2><table><tr><td>특수 기술 얼음벽 (Ice Wall) 공격을 차단합니다. 개수 : 2개 충전 시간 : 6초</td></tr></table>";
  Evidence e=new Evidence();
  e.specialGuide(Jsoup.parse(doc),"연습장 2","애린","애린 특수 기술 목록");
  check(e.guide==null);
  e.specialGuide(Jsoup.parse(doc),"연습장","애린","애린 특수 기술 목록");
  check(e.guide.getJSONArray("metrics").length()==4);
  check(!Evidence.closeName("예린","애림"));
  String list="<title>빛님(Example Game)</title><table><tr><td>The Light 빛님</td></tr></table><h2>고유 기술</h2><table><tr><td>광선 BEAM<details>설명</details></td><td>발광 GLOW<details>설명</details></td></tr></table>";
  e=new Evidence();
  e.specialGuide(Jsoup.parse(list),"Example Game","Night","Night 고유 기술 목록");
  check(e.guide==null);
  e.specialGuide(Jsoup.parse(list),"Example Game","Light","Light 고유 기술 목록");
  check(e.guide.getJSONArray("metrics").length()==2);
  System.out.println("PASS skill ownership and localized labels");
 }
}
