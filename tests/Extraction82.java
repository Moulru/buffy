package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONArray;
public class Extraction82 {
 static String zone(String html){
  return Evidence.sharedEntry(Jsoup.parse(html),"훈련장","구름","노말","70","서쪽 은하");
 }
 public static void main(String[] args)throws Exception{
  String page="<title>가이드 | 훈련장</title><h1>구름</h1><div><table><thead><tr><th>선행 퀘스트</th><th>난이도</th>"
   +"<th>처치 가능 횟수</th><th>입장 가능 레벨</th></tr></thead><tbody><tr><td rowspan=2>[은하]</td><td>이지</td>"
   +"<td rowspan=2>주간</td><td rowspan=2>Lv. 70 ~ Lv.100</td></tr><tr><td>노멀</td></tr></tbody></table></div>";
  if(!zone(page).equals("은하")||!zone(page.replace("70","71")).isEmpty()||!zone(page.replace("노멀","하드")).isEmpty()||
    !zone(page.replace("훈련장","훈련장 2")).isEmpty()||!zone(page.replaceFirst("rowspan=2","rowspan=3")).isEmpty())
   throw new AssertionError("shared entry identity");
  String table="<table><caption>별룡의 부위별 육질</caption><thead><tr><th>부위</th><th>별</th></tr></thead>"
   +"<tbody><tr><td>발</td><td>11</td></tr><tr><td>등</td><td>20</td></tr></tbody></table>";
  JSONArray scores=new JSONArray();
  if(!Evidence.targetPart(Jsoup.parse(table),"별룡","별",scores).startsWith("등 ")||scores.length()!=2||
    scores.getJSONArray(0).getInt(1)!=20||!Evidence.targetPart(Jsoup.parse(table.replace("발","등")),"별룡","별").isEmpty())
   throw new AssertionError("part ranking");
  System.out.println("PASS shared level rows and ranked hit zones");
 }
}
