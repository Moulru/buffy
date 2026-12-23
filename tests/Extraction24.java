package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction24 {
 static JSONObject crop(String heading,String days)throws Exception{
  Evidence e=new Evidence();
  e.harvestGuide(Jsoup.parse("<title>달빛풀 농장</title><h2>"+heading+"</h2><table>"
   +"<tr><td>계절</td><td>봄</td></tr><tr><td>성장 시간</td><td>"+days+"</td></tr>"
   +"<tr><td>재수확 주기</td><td>2일</td></tr></table>"
   +"<h2>달빛풀 수확</h2><p>비료를 적용하지 않았을 때</p><table><tr><th>파종일</th><th>수확 횟수</th></tr>"
   +"<tr><td>봄 1~2일</td><td>3회</td></tr><tr><td>봄 3일</td><td>2회</td></tr></table>"),"달빛풀");
  return e.guide;
 }
 static JSONObject skill(String heading,String item)throws Exception{
  Evidence e=new Evidence();
  e.resourceGuide(Jsoup.parse("<title>바람 기사 스킬</title><h3>"+heading+"</h3><ul><li>"+item+"</li>"
   +"<li>재사용 대기시간: 7.5초</li></ul>"),"바람 기사 날개","바람 기사 날개 마나 소모량");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  JSONObject g=crop("달빛풀","6일");
  if(!g.getString("condition").equals("비료 미적용")||g.getJSONArray("schedule").length()!=2||
     !g.toString().contains("6일 후")||!g.toString().contains("2일마다"))throw new AssertionError();
  if(crop("다른 작물","6일")!=null||crop("달빛풀","5~7일")!=null)throw new AssertionError();
  if(!skill("날개","마나 소모량: 27").toString().contains("7.5초")||
     skill("날개","마나 충전 효율: 110%")!=null||skill("바람","마나 비용: 27")!=null||
     skill("날개","마나 소모량: 30%")!=null)throw new AssertionError();
  System.out.println("PASS crop schedule and skill resource scope");
 }
}
