package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction22 {
 static JSONObject read(String title,String topic,String q,String html)throws Exception {
  Evidence e=new Evidence();
  e.discoveryGuide(Jsoup.parse("<title>"+title+"</title>"+html),"시험작",topic,topic+" "+q);
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String rule="<p>도끼를 최대 레벨까지 올리고 수정 구슬을 보유한 상태에서, 3분 이후 상자를 열면 얼음 도끼로 진화한다.</p><p>일부 지역에서는 3분 이전에도 진화가 가능하다.</p><img alt='도끼' src='https://example.org/icon.png'>";
  JSONObject a=read("시험작 도끼","도끼","진화 조합",rule);
  if(!a.getJSONArray("combination").getJSONArray(1).getString(0).equals("수정 구슬")||!a.getString("exception").contains("이전")||!a.toString().contains("icon.png"))throw new AssertionError(a);
  if(read("시험작 2 도끼","도끼","진화 조합",rule)!=null||read("시험작 도끼","도끼","진화 조합",rule.replace("도끼를","망치를"))!=null)throw new AssertionError("wrong scope");
  String body="<p>보석은 전투에서 승리하면 해금합니다. 연습에서는 해금 진행이 기록되지 않습니다.</p>";
  JSONObject b=read("시험작 카드 목록","보석 카드","해금 조건",body);
  if(!b.getString("matchedName").equals("보석")||!b.getString("warning").contains("연습")||read("시험작 목록","보석 카드","해금 조건",body)!=null)throw new AssertionError("category");
  if(Evidence.unlockRule("목표 7레벨 해금 조건"))throw new AssertionError("milestone");
  String table="<table><tr><td><img src='https://example.org/p.png'></td><td>보석(Gem)</td><td>돈을 얻습니다. (전투 승리)</td></tr></table>";
  JSONObject art=read("시험작 카드 목록","보석 카드","해금 조건",table);
  if(art.has("unlockText")||!art.has("itemArt")||read("시험작 카드 목록","금화 카드","해금 조건",table)!=null)throw new AssertionError("row attribution");
  System.out.println("PASS");
 }
}
