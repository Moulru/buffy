package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction33 {
 static JSONObject map(String topic,int x)throws Exception{
  String html="<title>물고기 - 도감</title><div class='mapcontainer' style='width:200px;height:120px;'>"
   +"<div class='maplocation' style='top:20px;left:"+x+"px'><img width=20 height=20></div>"
   +"<img width=200 height=120 src='https://example.org/pool.png'></div>";
  return Evidence.locationMap(Jsoup.parse(html),topic);
 }
 public static void main(String[] args)throws Exception{
  JSONObject m=map("물고기",40);
  if(m.getJSONArray("pins").getJSONArray(0).getDouble(0)!=0.25||
     m.getJSONArray("pins").getJSONArray(0).getDouble(1)!=0.25||
     map("물고기",190)!=null||map("물고기",-10)!=null||map("다른종",40)!=null)
   throw new AssertionError("map coordinates and page scope");
  if(!Evidence.clockRange("12pm - 12am").equals("12:00 - 00:00")||
     !Evidence.clockRange("1:30 PM").equals("13:30")||
     !Evidence.clockRange("오후 내내").equals("오후 내내"))throw new AssertionError("time conversion");
  if(Research.wikiHost(Jsoup.parse("<a href='https://other.example/'>Wiki</a>"),"example.org"))
   throw new AssertionError("wrong wiki");
  System.out.println("PASS time conversion, wiki identity and normalized map pins");
 }
}
