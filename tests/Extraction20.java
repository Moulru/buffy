package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction20 {
 static JSONObject read(String title,String kind,String body)throws Exception{
  Evidence e=new Evidence();
  e.pityGuide(Jsoup.parse("<title>"+title+" 천장</title><p>"+body+"</p>"),"시험작","한정 "+kind+" 천장 확률");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String direct="무기 배너는 항상 픽업 무기이며, 늦어도 37회 안에 나옵니다. 다음 배너로 이월됩니다.";
  JSONObject a=read("시험작","무기",direct);
  if(a.getInt("worst")!=37||a.getInt("rate")!=100||a.getString("tip").isEmpty())throw new AssertionError(a);
  for(String bad:new String[]{direct.replace("항상","가끔"),"유출 "+direct,direct.replace("나옵니다","나오지 않습니다"),direct+"</p><p>"+direct.replace("37","39")})
   if(read("시험작","무기",bad)!=null)throw new AssertionError("invalid guarantee");
  if(read("시험작 2","무기",direct)!=null||read("시험작","캐릭터",direct)!=null)throw new AssertionError("wrong scope");
  String two="한정 채널에서 최고 등급의 65%는 픽업 캐릭터, 실패하면 다음 최고 등급은 반드시 픽업 캐릭터입니다. 43회(실패) + 43회(보장) = 86회";
  JSONObject b=read("시험작","캐릭터",two);
  if(b.getInt("pity")!=43||b.getInt("worst")!=86||b.getInt("rate")!=65)throw new AssertionError(b);
  if(read("시험작","캐릭터",two.replace("86","85"))!=null||read("시험작","캐릭터",two.replace("반드시","아마"))!=null)throw new AssertionError("bad sum or missing guarantee");
  System.out.println("PASS");
 }
}
