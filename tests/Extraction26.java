package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction26 {
 static JSONObject guide(String title,String value){
  String html="<title>별빛("+title+") - 도감</title><a title='Sandbox'>PC판 연습장</a><table>"
   +"<tr><td>장탄수 사용 탄약</td><td>"+value+"</td></tr><tr><td>발사 모드</td><td>단발/연사</td></tr></table>";
  return Research.article(Jsoup.parse(html,"https://guide.example/entry"),"연습장","별빛","별빛 사용 탄약",false).facts.guide;
 }
 static JSONObject capacity(String value)throws Exception{
  return Followup.capacity(Jsoup.parse("<title>Nova - 연습장 아이템 DB</title><table><tr><th>이름</th><td>Nova</td>"
   +"<th>탄약</th><td>"+value+"</td></tr><tr><th>장탄수</th><td>일반 : 4 대용량 : 6</td></tr></table>","https://guide.example/entry"),
   "연습장",new JSONObject().put("ammoSize","3mm").put("catalogName","Nova"));
 }
 static JSONObject inventory(String heading){
  String html="<title>"+heading+" | 가상경기</title><h1>"+heading+"</h1><div><section>"
   +"<span data-item-size='2x1'></span><p>XR-8 전용 3x22mm</p></section></div>";
  return Research.article(Jsoup.parse(html,"https://guide.example/entry"),"모의 가상경기","XR-8","XR-8 사용 탄약",false).facts.guide;
 }
 public static void main(String[] args)throws Exception{
  if(!guide("Sandbox","12 / 16 3mm").getString("ammoSize").equals("3mm")||guide("Elsewhere","3mm")!=null||guide("Sandbox II","3mm")!=null||
    guide("Sandbox","3mm / 4mm")!=null||guide("Sandbox","12 / 16")!=null)throw new AssertionError();
  if(!inventory("XR-8 3x22").toString().contains("3×22mm")||inventory("XR-8 13x22")!=null||inventory("XR-8S 3x22")!=null)throw new AssertionError();
  if(!Evidence.itemName("모형 XR-8 3mm","XR-8")||Evidence.itemName("XR-8S","XR-8")||Evidence.itemName("AXR-8","XR-8"))throw new AssertionError();
  if(!capacity("3mm").getString("capacity").equals("4발 → 6발")||capacity("4mm")!=null)throw new AssertionError();
  System.out.println("PASS item model boundaries, localized references and independent capacity cross-check");
 }
}
