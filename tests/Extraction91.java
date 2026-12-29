package app.sidekick.guide;
import org.jsoup.Jsoup;
class Extraction91 {
 static String row(String name,int n,int fee){
  return "<tr><td>"+name+"<td>재료<td>장비<td>"+n+" 귀속 골드<br>"+n+" 골드<td>"+fee+" 골드";
 }
 static org.json.JSONObject parse(String html)throws Exception{
  Evidence e=new Evidence();
  e.splitRewards(Jsoup.parse(html),"시험작","모래성","모래성 하드 관문별 골드");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String html="<title>시험작 모래성 더보기</title><meta property='article:published_time' content='2025-03-27T01:00:00Z'>"+
    "<p>귀속 골드 50%</p><h2>하드 난이도 보상</h2><table><tr><th>관문 클리어 보상 더보기 보상 클리어 골드 더보기 소모 골드"+
    row("1관문",60,20)+row("2관문 (2주마다 1번)",80,25)+row("합계 1~2관(2주)",140,45)+"</table>";
  org.json.JSONObject g=parse(html);
  if(!g.getString("asOf").equals("2025-03-27")||g.getJSONArray("totals").getJSONArray(0).getInt(1)!=280)
   throw new AssertionError();
  for(String bad:new String[]{html.replace("140","141"),html.replace("45 골드","46 골드"),html.replace("시험작","시험작2"),
     html.replace("하드","노말"),html.replace("50%","40%"),html.replace("<br>60","<br>50"),html.replace("2025","미확인")})
   if(parse(bad)!=null)throw new AssertionError(bad);
  System.out.println("PASS dated split rewards");
 }
}
