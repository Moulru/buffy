package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction21 {
 static String section(String edition,int cost){
  return "<h2>"+edition+"[편집]</h2><table><tr><th>기본 정보</th></tr><tr><td>생산 비용</td><td>"
   +"<div><img alt='Q Mineral'>"+cost+"</div><div><a title='가스'><img alt='Q Fuel'></a>12</div>"
   +"<div><img alt='Q Fuel A'>12</div><div><img alt='Q Supply'>2</div>"
   +"<div><img alt='Q Time'>50 (아주 빠름 33)</div></td></tr><tr><td>생산 건물</td><td>기지</td></tr></table>";
 }
 static JSONObject read(String game,String body)throws Exception{
  Evidence e=new Evidence();
  e.productionGuide(Jsoup.parse("<title>비행선 - 자료</title>"+body),game,"비행선");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String a=section("모험",111),b=section("모험 2",222);
  if(!read("모험 2",a+b).toString().contains("222")||read("모험",b)!=null||read("모험 3",a+b)!=null)throw new AssertionError("edition");
  if(!read("모험 리마스터",a+b).getString("note").contains("원작"))throw new AssertionError("fallback");
  String exact=read("모험 리마스터",a+section("모험 리마스터",333)).toString();
  if(!exact.contains("333")||!exact.contains("아주 빠름")||exact.contains("111"))throw new AssertionError("remaster");
  if(read("모험",a.replace("A'>12","A'>15"))!=null||read("모험",a.replace("Mineral","unknown"))!=null)throw new AssertionError("ambiguous cost");
  System.out.println("PASS");
 }
}
