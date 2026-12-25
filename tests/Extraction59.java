package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
import java.util.Collections;

class Extraction59 {
 static JSONObject read(String game,String topic,String label)throws Exception{
  String html="<title>고공 탐사선 - 도감</title><table><tr><td><a title='연습 2'>연습 II</a>의 유닛 목록"+
   "<a class=wiki-self-link title='고공 탐사선'><img src='/ship.png'>탐사선<br><em>정찰선</em></a></td></tr></table>"+
   Extraction21.section("성능",130).replace("<a title='가스'>","<a>").replace("생산 비용","비용")
    .replace("<tr><th>기본 정보</th></tr>","");
  Evidence e=new Evidence();
  e.productionGuide(Jsoup.parse(html,"https://example.org/"),game,topic,Collections.singletonMap("fuel",label));
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  JSONObject g=read("연습 2","정찰선","가스");
  if(g==null||!g.getString("unitIcon").endsWith("/ship.png")||!g.toString().contains("130")
    ||read("연습 2","탐사선","가스")==null||read("연습","정찰선","가스")!=null
    ||read("연습 2","다른 함선","가스")!=null||read("연습 2","정찰선","광물")!=null)
   throw new AssertionError();
  System.out.println("PASS roster identity, edition, linked labels and unit icon");
 }
}
