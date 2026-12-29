package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

public class Extraction83 {
 static JSONObject extract(String html)throws Exception{
  Evidence e=new Evidence();
  e.skillDuration(Jsoup.parse(html),"대회 2","별빛 태풍");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String html="<title>별빛(대회)</title><h3>Q - 태풍(Wind)</h3>"
   +"<table><tr><td><b>재사용 대기시간</b>: 12초<br><b>시전 시간</b>: 시전 2초, 회복 1초<br>"
   +"<strong>지속 시간</strong>: 4초 (최대 공격 횟수 8회)</td></tr></table>"
   +"<div class=wiki-paragraph>대회 2 3시즌</div>";
  JSONObject g=extract(html);
  if(!"4초".equals(g.getString("effectTime"))||!"8회".equals(g.getString("hitLimit"))||
     g.has("seconds")||extract(html.replace("4초","4초에서 증가"))!=null||
     extract(html.replace("대회 2","대회 20"))!=null||extract(html.replace("태풍","태풍 강화"))!=null||
     extract(html.replace("<div","<h3>다른 기술</h3><div"))!=null)throw new AssertionError();
  System.out.println("PASS skill duration and edition boundaries");
 }
}
