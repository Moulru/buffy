package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction25 {
 static JSONObject upgrade(String game,String name,String shown)throws Exception{
  JSONObject data=new JSONObject().put("name",name).put("canUpgrade",true).put("cost","3")
   .put("definition","피해를 4 줍니다. 중독을 1 부여합니다.")
   .put("upgradedDefinition","피해를 7 줍니다. 중독을 5 부여합니다.").put("art","http://invalid.example/art");
  return Research.article(Jsoup.parse("<title>찌르기 - "+game+"</title><h1>찌르기</h1><div data-card='"+data+"'>"+shown+"</div>",
   "https://guide.example/card"),"연습장","찌르기","찌르기 강화 피해",false).facts.guide;
 }
 static JSONObject cost(String title,String extra)throws Exception{
  Evidence e=new Evidence();
  e.cardCost(Jsoup.parse("<title>"+title+" - 카드 도감</title><table><tr><th>종류</th><td>주문</td><th>마나 비용</th><td>6</td></tr>"
   +extra+"</table><table><tr><th>효과</th><td>방어도 3</td></tr></table>"),"푸른 방패","푸른 방패 마나 소모량");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String base="피해를 4 줍니다. 중독을 1 부여합니다.";
  JSONObject g=upgrade("연습장","찌르기",base);
  if(!g.toString().contains("4 → 7")||!g.toString().contains("1 → 5")||!g.getString("image").isEmpty())throw new AssertionError();
  if(upgrade("연습장 2","찌르기",base)!=null||upgrade("연습장","베기",base)!=null||upgrade("연습장","찌르기","다른 효과")!=null)throw new AssertionError();
  if(!cost("푸른 방패","").toString().contains("방어도 3")||cost("푸른 방패병","")!=null||
     cost("푸른 방패","<tr><th>마나비용</th><td>5</td></tr>")!=null)throw new AssertionError();
  System.out.println("PASS card upgrades, costs, sequel and mismatched data");
 }
}
