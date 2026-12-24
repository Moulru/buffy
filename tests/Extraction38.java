package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction38 {
 static JSONObject extract(String subject,String text)throws Exception{
  Evidence e=new Evidence();
  String html="<meta name='description' content='"+subject+"는 연습장에서 정찰대 소속, 속성은 바람 속성, 특성은 방어입니다.'><p>"+text+"</p>";
  e.profileGuide(Jsoup.parse(html),"연습생","연습생 캐릭터 특성 속성");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  JSONObject g=extract("연습생","바람 방어 정찰대");
  if(!g.getBoolean("paired")||g.getJSONArray("metrics").length()!=3||
    !g.getJSONArray("metrics").getJSONArray(0).getString(1).equals("방어")||
    extract("연습생장","바람 방어")!=null||extract("연습생","바람")!=null)
   throw new AssertionError("description verification");
  if(Extraction31.read("연습생","","속성 특성")!=null||
    !Extraction31.read("연습생","","속성 무기").getJSONArray("metrics").getJSONArray(1).getString(1).equals("활"))
   throw new AssertionError("incomplete or unordered profile");
  System.out.println("PASS paired profile fields and source checks");
 }
}
