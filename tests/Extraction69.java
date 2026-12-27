package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction69 {
 public static void main(String[] args)throws Exception{
  String item="<dd><div class='name'>별 룬</div></dd>";
  String html="<title>연습 도구 - 아이템 DB - 시험작 2 도감</title><dl class='runes-list'><dt>조합 룬</dt>"+
   item+item+item.replace("별","달")+"<dt>필요 아이템</dt><dd>3 소켓 검</dd><dt>최소 필요 레벨</dt><dd>12</dd></dl>";
  JSONObject g=Evidence.socketList(Jsoup.parse(html),"시험작 2","연습 도구");
  if(!g.getJSONArray("runes").join(",").equals("\"별 룬\",\"별 룬\",\"달 룬\""))throw new AssertionError(g);
  for(String game:new String[]{"시험작","시험작 3","다른작"})
   if(Evidence.socketList(Jsoup.parse(html),game,"연습 도구")!=null)throw new AssertionError(game);
  for(String bad:new String[]{html+html,html.replace("3 소켓","2 소켓"),html.replace("조합 룬","조합 룬</dt><dt>조합 룬"),html.replace("연습 도구","연습 도구함")})
   if(Evidence.socketList(Jsoup.parse(bad),"시험작 2","연습 도구")!=null)throw new AssertionError(bad);
  System.out.println("PASS socket list");
 }
}
