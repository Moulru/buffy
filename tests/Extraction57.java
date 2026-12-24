package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction57 {
 static JSONObject parse(String html,String game)throws Exception{
  Evidence e=new Evidence();
  e.skill(Jsoup.parse(html,"https://example.org/"),game,"연습생 물의 장벽");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String raw="<title>연습생(모험)</title><li>2024년 2월 1일(모험 2) 연습생 추가</li>"+
   "<h4>E - 물의 장벽[편집]</h4><div><img alt='기술 물의 장벽' src='/wall.png'>"+
   "<strong>재사용 대기시간 17초</strong></div>";
  if(!parse(raw,"모험 2").getString("seconds").equals("17초")
    ||parse(raw,"모험 3")!=null||parse(raw.replace("기술 물의","기술 불의"),"모험 2")!=null
    ||parse(raw.replace("17초","17초에서 12초로 변경"),"모험 2")!=null
    ||parse(raw.replace("(모험)","(모험 20)"),"모험 2")!=null)throw new AssertionError();
  System.out.println("PASS skill section, edition, icon and patch exclusion");
 }
}
