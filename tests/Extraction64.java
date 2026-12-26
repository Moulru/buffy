package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction64 {
 static JSONObject parse(String text)throws Exception{
  Evidence e=new Evidence();
  e.discoveryGuide(Jsoup.parse(text),"연습장","나무 창","나무 창 돌파 조합");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String header="<title>연습장 스킬</title><table><tr><th>무기[1]</th><th>1단계</th><th>2단계</th><th>파이널</th></tr>"+
    "<tr><td>나무 창 (바람 창)[A]</td><td>1</td><td>2</td><td>3</td></tr></table>"+
    "<table><tr><th>이름</th><th>설명</th><th>돌파 조합</th></tr>";
  String row="<tr><td>날개</td><td>속도 +5%</td><td>도끼, 나무 창</td></tr>";
  String html=header+row+"</table>";
  JSONObject g=parse(html);
  if(!g.getString("level").equals("2단계")||!g.getString("action").equals("속도 +5%")||
     !g.getJSONArray("combination").getJSONArray(1).getString(0).equals("날개")||
     parse(html.replace("연습장","연습장 2"))!=null||parse(html.replace("2단계","4단계"))!=null||
     parse(html.replace("도끼, 나무 창","긴 나무 창"))!=null||
     parse(html.replace(row,row+row.replace("날개","날개 조각")))!=null)throw new AssertionError();
  String hits="<div class=result><a class=result__a href='https://wiki.example.org/title'>Test Field - Wiki</a></div>"+
    "<div class=result><a class=result__a href='https://play.google.com/store/apps/details?id=org.example.test'>Test Field (연습장) - Store</a></div>";
  if(!Followup.localizedWikiTitle(Jsoup.parse(hits),"연습장").equals("testfield")||
     !Followup.localizedWikiTitle(Jsoup.parse(hits),"연습장 2").isEmpty()||
     !Followup.localizedWikiTitle(Jsoup.parse(hits.replace("play.google.com","example.org")),"연습장").isEmpty()||
     !Followup.localizedWikiTitle(Jsoup.parse(hits.replace("Field -","Field II -")),"연습장").isEmpty())throw new AssertionError();
  System.out.println("PASS weapon support joins, ambiguous rows and bilingual title checks");
 }
}
