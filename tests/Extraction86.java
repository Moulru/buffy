package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

public class Extraction86 {
 static JSONObject check(String body)throws Exception{
  return Evidence.vulnerability(Jsoup.parse("<title>빙룡 공략</title>"+body),"눈의 나라","빙룡");
 }
 public static void main(String[] args)throws Exception{
  String intro="<p>오늘은 눈의 나라의 대표 보스 빙룡을 공략합니다.</p>";
  String line="<p>빙룡은 뿔, 날개가 약점이며 불과 바람 속성에 약합니다.</p>";
  String web="https://www.example.org/guide/9";
  if(!Research.sameArticleHost(web,"https://m.example.org/guide/9")
    ||Research.sameArticleHost(web,"https://m.example.org/guide/8")
    ||Research.sameArticleHost(web,"https://m.example.org.other.net/guide/9"))throw new AssertionError();
  JSONObject hit=check(intro+line);
  if(hit==null||!hit.getBoolean("unranked")||!"불 · 바람".equals(hit.getString("weakness"))
    ||!"뿔, 날개".equals(hit.getJSONObject("defenses").getString("약점 부위")))throw new AssertionError(hit);
  for(String body:new String[]{line,intro.replace("나라","나라 2")+line,intro+line+line.replace("불","물"),
    intro+line.replace("빙룡","화룡"),intro+line.replace("약합니다","강합니다")})
   if(check(body)!=null)throw new AssertionError(body);
  System.out.println("PASS unranked weakness and edition checks");
 }
}
