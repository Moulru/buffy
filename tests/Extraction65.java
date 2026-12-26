package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction65 {
 static JSONObject parse(String html)throws Exception{
  return Evidence.vulnerability(Jsoup.parse(html),"연습 세계","모래왕");
 }
 public static void main(String[] args)throws Exception{
  String title="<title>연습 세계 공략 - 모래왕</title>";
  String profile="<ul><li>약점: 물, 바람</li><li>내성: 번개</li><li>면역: 독</li></ul>";
  String roster="<meta name=keywords content='온라인,연습세계'><b>모래왕 (정령) -&nbsp;<font>물속성 취약(15%)</font></b>";
  if(!parse(title+profile).getString("weakness").equals("물, 바람")||
     !parse(roster).getString("weakness").equals("물속성 취약 15%"))throw new AssertionError();
  for(String bad:new String[]{title.replace("세계","세계 2")+profile,title+profile.replace("번개","물"),
     title.replace("모래왕","모래왕 부하")+profile,roster.replace("모래왕","거대 모래왕"),
     roster.replace("세계","세계2"),roster.replace("15%","15"),roster+roster.replace("15%","10%")})
   if(parse(bad)!=null)throw new AssertionError(bad);
  System.out.println("PASS weakness lists, conflict, exact roster and sequel checks");
 }
}
