package app.sidekick.guide;

import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction62 {
 public static void main(String[] args)throws Exception{
  String url="https://example.org/arena";
  String html="<title>연습장 콜아웃</title><img alt='연습장 콜아웃' src='/arena-callouts.png'>"+
   "<script type='application/json'>{\"callouts\":["+
   "{\"name\":\"서문\",\"region\":\"West\",\"inGame\":true},"+
   "{\"name\":\"별칭\",\"region\":\"West\",\"inGame\":false},"+
   "{\"name\":\"동문\",\"region\":\"East\",\"inGame\":true}]}</script>";
  JSONObject data=Research.mapData(Jsoup.parse(html,url),"연습장","");
  if(data.getJSONArray("mapRows").length()!=2||data.toString().contains("별칭")||
     Research.mapData(Jsoup.parse(html,url),"주차장","")!=null||
     Research.mapData(Jsoup.parse(html.replace("/arena-","https://other.example/arena-"),url),"연습장","")!=null)
   throw new AssertionError();
  String hits="<div class=result><a>XY2 Arena 콜아웃</a>가상 게임 2</div>"+
   "<div class=result><a href='/xy2-arena-guide'>XY2 연습장 콜아웃</a></div>";
  if(!Research.pairedMap(Jsoup.parse(hits,url).select("a"),"xy2 arena","가상 게임 2","연습장")||
      Research.pairedMap(Jsoup.parse(hits,url).select("a"),"xy2 arena","가상 게임 3","연습장"))
   throw new AssertionError();
  System.out.println("PASS map callouts");
 }
}
