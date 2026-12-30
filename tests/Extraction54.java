package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction54 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static JSONObject prices(String html)throws Exception{
  Evidence e=new Evidence();
  e.qualityPrices(Jsoup.parse(html),"시험어");
  return e.guide;
 }
 static JSONObject fish(String rows,String name)throws Exception{
  Evidence e=new Evidence();
  String start="<title>물고기 도감</title><table><tr><th>이름<th>판매 가격(화폐)<th>최초 등장<th>출현 시간<th>출현 장소<th>출현 기간 (북반구)</tr>";
  e.catchPrice(Jsoup.parse(start+rows+"</table>"),"시험작",name);
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String card="<title>시험어 | 여름 아이템 검색 | 시험작</title><meta property='og:title' content='시험어'>"+
    "<span class=t-main>시험어</span><a href='/fish'>물고기</a><span class=price-pill--sell>판매가 <b>1200</b></span>";
  for(String row:new String[]{"입수:강","시작 시간:1pm","종료 시간:9am","북반구:2월 - 4월","남반구:8월 - 10월"})
   card+="<div class=cute-key>"+row.split(":")[0]+"</div><div class=cute-val>"+row.split(":")[1]+"</div>";
  Evidence item=new Evidence();
  item.catalogSale(Jsoup.parse(card),"시험작","시험어");
  check(item.guide.getInt("saleValue")==1200&&item.guide.getString("unitName").isEmpty());
  for(String invalid:new String[]{card.replace("시험작","시험작 2"),card.replace("1200","12.5"),card+card,
                                 card.replace("1pm","18pm"),card.replace("content='시험어'","content='다른어'")}){
   Evidence rejected=new Evidence();
   rejected.catalogSale(Jsoup.parse(invalid),"시험작","시험어");
   check(rejected.guide==null);
  }
  String col="<td><table><tr><td><td>12화폐<tr><td><span class=foreimage><img src=https://data.example/rank.png></span><td>24화폐</table></td>";
  String matrix="<title>시험어 - Guide</title><table><tr><td>판매가격<tr><td>기본 가격<td>장인<tr>"+col+col+"</tr></table>";
  check(prices(matrix).getJSONArray("prices").getJSONArray(1).getInt(1)==24);
  check(prices(matrix.replaceFirst("rank","other"))==null);
  check(prices(matrix.replaceFirst("24화폐","24재화"))==null);
  check(prices(matrix.replace("24화폐","11화폐"))==null);
  String row="<tr><td>시험어<td>1,234<td>시험작<td>오후<td>연못<td>1월~2월 4월~6월</tr>";
  JSONObject result=fish(row,"시험어");
  check(!result.getBoolean("tentative")&&result.getInt("saleValue")==1234);
  check(result.getString("북반구").equals("1월~2월 · 4월~6월"));
  check(fish(row,"큰시험어").getBoolean("tentative"));
  check(fish(row+row,"큰시험어")==null);
  check(fish(row.replace("시험작","시험작 2"),"시험어")==null);
  check(fish(row.replace("1,234","12,34"),"시험어")==null);
  check(fish(row,"시험어종")==null);
  System.out.println("PASS sale matrix alignment, unit consistency, edition and tentative names");
 }
}
