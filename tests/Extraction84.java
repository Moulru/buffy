package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

public class Extraction84 {
 static JSONObject parse(String html,int rank)throws Exception{
  Evidence e=new Evidence();
  e.skillRank(Jsoup.parse(html),"결투","별빛 파도",rank);
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String row="<table><tr><td><img alt='자원-마나'>35</td><td><img alt='기술-재사용대기시간'>14/13/11</td></tr></table>";
  String html="<title>별빛(결투) - 위키</title><h3>Q - 파도</h3>"
   +"<table><tr><td><img alt='hero Q 2024' src='https://example.org/hero.png'></td></tr></table>"+row;
  if(!parse(html,2).getString("image").endsWith("hero.png")||!parse(html,2).getJSONArray("metrics").getJSONArray(0).getString(1).equals("13초")||
     parse(html,4)!=null||parse(html.replace("결투","결투 2"),1)!=null||
     parse(html.replace("파도","파도 강화"),1)!=null||parse(html+row,1)!=null||
     parse(html.replace("14/13/11","10"),2)!=null||parse(html.replace("재사용대기시간","사거리"),1)!=null)
   throw new AssertionError("rank or cooldown column");
  System.out.println("PASS skill rank and resource boundaries");
 }
}
