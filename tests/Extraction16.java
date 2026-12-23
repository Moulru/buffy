package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.*;
class Extraction16{
 static JSONObject read(String src,String q)throws Exception{
  Evidence e=new Evidence();e.gates(Jsoup.parse(src),q);return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String q="시험 하드 관문별 골드";
  String table="<table><tr><td>하드 난이도 보상</td></tr><tr><td>구분</td><td>보상</td><td>더보기 소모 골드</td></tr><tr><td>1관문</td><td>100 귀속 골드</td><td>-30 골드</td></tr><tr><td>2관문</td><td>250 귀속 골드</td><td>-40 골드</td></tr><tr><td>합계</td><td>1-2관(3주)</td><td>350 귀속 골드</td><td>-70 골드</td></tr></table>";
  JSONObject result=read(table,q);
  if(result==null||result.getJSONArray("gates").length()!=2||!result.getString("currency").equals("귀속 골드"))throw new AssertionError("missing payout");
  if(read(table.replace("350","360"),q)!=null||read(table.replace("70 골드","90 골드"),q)!=null||read(table.replace("250 귀속","250"),q)!=null||read(table,"시험 노말 관문별 골드")!=null)throw new AssertionError("wrong sums or mode");
  if(Evidence.raidPage(Jsoup.parse("<title>전투/시험</title><li><a href='/a'>게임2/전투</a></li>"),"게임","시험"))throw new AssertionError("sequel");
  Evidence h=new Evidence();
  h.fields(Jsoup.parse("<table><tr><td>장소</td><td>산</td></tr><tr><td>시간대</td><td>새벽</td></tr><tr><td>선행 조건</td><td>10회</td></tr><tr><td>그림자</td><td>작음</td></tr></table>"),"대상 출현 시간 장소");
  if(h.conditions.length()!=4)throw new AssertionError("prerequisites");
  System.out.println("PASS");
 }
}
