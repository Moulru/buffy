package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction31 {
 static JSONObject read(String name,String extra,String query)throws Exception{
  String html="<meta property='article:published_time' content='2022-06-13T10:00:00Z'>"
   +"<h2>캐릭터 소개</h2><figure><img src='https://example.org/unit.png'></figure>"
   +"<table><tr><th>이름</th><td>"+name+"</td><th>무기</th><td>활</td></tr>"
   +"<tr><th>속성</th><td>바람</td></tr>"+extra+"</table>"
   +"<h3>다른이 추천 무기</h3><p>1위. 바위검 ★★★</p>"
   +"<h3>연습생 추천 무기</h3><p>1위. 나무활 ★★★</p>";
  Evidence e=new Evidence();
  e.profileGuide(Jsoup.parse(html),"연습생","연습생 캐릭터 "+query);
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  JSONObject g=read("연습생 (별명: 새싹)","","무기");
  if(!g.getJSONArray("metrics").getJSONArray(0).getString(1).equals("활")||
    !g.getString("condition").contains("2022-06-13")||!g.getString("image").endsWith("unit.png")||
    !g.toString().contains("나무활")||g.toString().contains("바위검"))throw new AssertionError("profile");
  if(!read("연습생","","속성").getJSONArray("metrics").getJSONArray(0).getString(1).equals("바람")||
    read("연습생장","","무기")!=null||read("연습생","<tr><td>속성</td><td>물</td></tr>","속성")!=null)
    throw new AssertionError("identity or conflicting field");
  System.out.println("PASS character identity, equipment recommendation, date and element");
 }
}
