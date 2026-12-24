package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction44 {
 static JSONObject parse(String text)throws Exception{
  Evidence e=new Evidence();
  e.budgetGuide(Jsoup.parse("<title>연습장 천장</title><p>픽업 확정 교환</p>"+text),"연습장","보석");
  return e.guide;
 }
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String s="<p>1회 모집 = 보석 50개</p><p>천장 = 80회 모집 = 보석 4,000개</p>";
  check(parse(s).getInt("pulls")==80);
  check(parse(s.replace("4,000","5,000"))==null);
  check(parse(s+"<p>1회 모집 = 보석 75개</p>")==null);
  check(parse(s.replace("보석","금화"))==null);
  check(parse("연습장 2 "+s)==null);
  String line="천장 80회 뽑으면 픽업 확정 교환 가능합니다. 필요한 보석: 4,000개 (1연차=50개)";
  check(parse(line).getInt("unit")==50);
  check(parse(line.replace("80회","10080회"))==null);
  System.out.println("PASS pickup budget evidence");
 }
}
