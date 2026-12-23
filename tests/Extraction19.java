package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction19 {
 static JSONObject read(String text,String q)throws Exception{
  Evidence e=new Evidence();
  e.processGuide(Jsoup.parse("<title>게임 3 조각</title><p>"+text+"</p>"),"게임 3","조각",q);
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String rune="조각 룬 순서",cost="조각 진화 사탕";
  String order="①불룬 + ②물룬 + ③빛룬";
  if(!read(order,rune).toString().contains("불룬 → 물룬 → 빛룬")||read(order.replace("②","③"),rune)!=null)throw new AssertionError("order");
  String line="원석의 사탕 23개를 사용해 조각으로 진화";
  if(!read(line,cost).toString().contains("23개")||read(line.replace("조각","구슬"),cost)!=null||read(line+"</p><p>"+line.replace("23","32"),cost)!=null)throw new AssertionError("cost");
  System.out.println("PASS");
 }
}
