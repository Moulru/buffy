package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction45 {
 static String table(String heading,int hp){
  return "<h3>"+heading+"</h3><table><tr><td>HP</td></tr><tr><td>1주차</td><td>2주차</td></tr>"
   +"<tr><td>"+hp+"</td><td>990</td></tr></table>";
 }
 static JSONObject read(String sections,String game,String name,String phase)throws Exception{
  Evidence e=new Evidence();
  e.bossGuide(Jsoup.parse("<title>옛 성의 수호자</title><meta property='og:description' content='흔히 철벽으로 불린다'>"
   +"<a href='/boss'>모험/보스</a>"+sections),game,name,name+" "+phase+"1회차 보스 체력");
  return e.guide;
 }
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String both=table("2.1. 1 페이즈[편집]",350)+table("2.2. 2 페이즈[편집]",800);
  check(read(both,"모험","철벽","2페이즈 ").toString().contains("800"));
  check(read(both,"모험","철벽","")==null);
  check(read(both,"모험","철벽","3페이즈 ")==null);
  check(read(both,"모험 2","철벽","2페이즈 ")==null);
  check(read(both,"모험","방패","2페이즈 ")==null);
  check(read(table("보스전",451)+table("외곽",700),"모험","수호자","").toString().contains("451"));
  System.out.println("PASS phase, alias, encounter, cycle and game isolation");
 }
}
