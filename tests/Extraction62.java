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
  String spots=html.replace("West","A Site").replace("East","B Site")
   .replace("서문\"", "서문\",\"en\":\"West gate\",\"x\":45,\"y\":60");
  JSONObject zones=Research.mapData(Jsoup.parse(spots,url),"연습장","").getJSONObject("zones");
  if(zones.getJSONArray("A Site").length()!=1||zones.getJSONArray("A Site").getJSONArray(0).getInt(2)!=45||
     zones.getJSONArray("B Site").getJSONArray(0).length()!=2)throw new AssertionError();
  String groups=html.split("<script")[0]+"<h2>A Site 콜아웃</h2><h3>입구</h3><ul><li><b>Door:</b></li><li><b>Door:</b></li></ul>"+
    "<h3>안쪽</h3><ul><li><strong>Box:</strong></li></ul><h2>Mid 콜아웃</h2><ul><li><b>East</b></li><li><b>West</b></li></ul>";
  org.json.JSONArray parts=Research.mapData(Jsoup.parse(groups,url),"연습장","").getJSONObject("zones").getJSONArray("A Site");
  if(parts.length()!=2||parts.getJSONArray(0).getJSONArray(1).length()!=1||!parts.getJSONArray(1).getString(0).equals("안쪽"))throw new AssertionError();
  String hits="<div class=result><a>XY2 Arena 콜아웃</a>가상 게임 2</div>"+
   "<div class=result><a href='/xy2-arena-guide'>XY2 연습장 콜아웃</a></div>";
  if(!Research.pairedMap(Jsoup.parse(hits,url).select("a"),"xy2 arena","가상 게임 2","연습장")||
      Research.pairedMap(Jsoup.parse(hits,url).select("a"),"xy2 arena","가상 게임 3","연습장"))
   throw new AssertionError();
  String translated=groups.replace("A Site 콜아웃","A 사이트 콜아웃").replace("Box:","Box (1st):");
  parts=Research.mapData(Jsoup.parse(translated,url),"연습장","").getJSONObject("zones").getJSONArray("A Site");
  if(!parts.getJSONArray(1).getJSONArray(1).getString(0).equals("Box (1st)"))throw new AssertionError();
  String more=hits.replace("가상 게임 2","")+"<div class=result><a>XY2 맵 - Example 2 맵 가이드</a></div>";
  org.jsoup.select.Elements links=Jsoup.parse(more,url).select("a");
  if(!Research.pairedMap(links,"xy2 arena","가상 게임 2","연습장","example2")||
     Research.pairedMap(links,"xy2 arena","가상 게임 2","연습장","other2")||
     Research.pairedMap(links,"xy2 arena","가상 게임 3","연습장","example2")||
     Research.pairedMap(links,"xy2 arena","가상 게임 2","본부","example2"))throw new AssertionError();
  System.out.println("PASS map callouts");
 }
}
