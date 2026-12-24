package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction32 {
 static JSONObject points(String game,String marks,String extra)throws Exception{
  String html="<title>용사("+game+")</title><h3>궁극기</h3><h4>R - 소나기</h4><div>"
   +marks+"<strong>소나기</strong><div><b>3 포인트</b>｜기본 피해 18 / 추가 피해 12</div>"+extra+"</div>";
  Evidence e=new Evidence();
  e.abilityGuide(Jsoup.parse(html),"모험","용사","용사 궁극기 포인트");
  return e.guide;
 }
 static JSONObject timer(String name,String time)throws Exception{
  Evidence e=new Evidence();
  e.abilityGuide(Jsoup.parse("<title>이동(모험)</title><table><tr><td><img alt='"+name+"'>도약</td></tr></table>"
   +"<table><tr><td><img alt='사거리'>200</td><td><img alt='재사용 대기시간'>"+time+"</td></tr></table>"),
   "모험","이동","이동 기본 재사용 시간");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  JSONObject skill=points("모험","◆◆◆","");
  if(skill.getInt("points")!=3||skill.getJSONArray("metrics").length()!=4||
     points("모험","◆◆","")!=null||points("모험 2","◆◆◆","")!=null||
     points("모험","◆◆◆","<b>4 포인트</b>")!=null)throw new AssertionError("point cost");
  if(!timer("이동","120/2분[1]").toString().contains("120초")||
     timer("이동","120/3분")!=null||timer("도약","120초")!=null)throw new AssertionError("timer");
  System.out.println("PASS charge symbols, sequel, conflicting costs and time units");
 }
}
