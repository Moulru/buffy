package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction68 {
 public static void main(String[] args)throws Exception{
  String html="<title>백야 기사 - 도감</title><h1>백야 기사</h1><a title='연습 세계/목록'>게임</a>"+
   "<h3>3. 무기</h3><h4>5성</h4><ul><li><strong>은빛검</strong> 기사의 전용 무기. 설명</li>"+
   "<li><strong>별빛검</strong> 대체</li></ul><h3>방어구</h3><ul><li><strong>장갑</strong></li></ul>";
  JSONObject g=Evidence.weaponOptions(Jsoup.parse(html),"연습 세계","기사");
  if(g==null||g.getJSONArray("weaponOptions").length()!=2||
     !g.getJSONArray("weaponOptions").getJSONArray(0).getString(1).equals("5성"))throw new AssertionError();
  for(String bad:new String[]{html.replace("세계","세계 2"),html.replace("기사의","다른 사람의"),
    html.replace("백야 기사","백야 전사"),html.replace("3. 무기","3. 방어구")})
   if(Evidence.weaponOptions(Jsoup.parse(bad),"연습 세계","기사")!=null)throw new AssertionError();
  System.out.println("PASS weapon ownership, game identity, rarity and adjacent section");
 }
}
