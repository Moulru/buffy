package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.*;
class Extraction14{
 public static void main(String[] args)throws Exception{
  String base="https://example.com";
  String table="<title>검사</title><table><tr><th>재료</th><th>획득처</th><th>수량</th></tr><tr><td>가루</td><td rowspan=2>동굴<br>상점</td><td>500</td></tr><tr><td>원석</td><td>77</td></tr><tr><td>금화</td><td>수로</td><td>99</td></tr></table>";
  JSONArray req=new JSONArray("[['가루','1'],['원석','2'],['금화','3']]");
  JSONObject found=Followup.farms(Jsoup.parse(table,base),req,"검사").getJSONObject("farms");
  if(!found.getString("원석").equals("동굴 · 상점")||!found.getString("금화").equals("수로")||found.toString().contains("500"))throw new AssertionError("merged groups");
  if(Followup.farms(Jsoup.parse(table,base),req,"다른 대상")!=null)throw new AssertionError("wrong topic");
  String list="<h1>검 목록</h1><table><thead><tr><th>무기명</th><th>공격력</th><th>속성</th></tr></thead><tbody><tr><td>첫째</td><td>25</td><td>물 7</td></tr><tr><td>둘째</td><td>40</td><td>물 7</td></tr><tr><td>셋째</td><td>90</td><td>빛 20</td></tr></tbody></table>";
  if(!Followup.weapon(Jsoup.parse(list,base),"물").getString("name").equals("둘째")||Followup.weapon(Jsoup.parse(list,base),"바람")!=null)throw new AssertionError("wrong element");
  System.out.println("PASS");
 }
}
