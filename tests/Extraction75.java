package app.sidekick.guide;
import org.jsoup.Jsoup;

public class Extraction75 {
 static boolean parses(String html)throws Exception{
  Evidence e=new Evidence();
  e.sectionRecipe(Jsoup.parse(html),"연습 2","은빛 창");
  return e.guide!=null&&!e.guide.has("yieldCount")&&
    e.guide.getJSONArray("catalog").getJSONArray(0).getString(1).equals("3개");
 }
 public static void main(String[] args)throws Exception{
  String row="<li><a href='/fragment'><img alt='은 조각 – 연습 2 아이템'>은 조각</a><span>×<!-- -->3</span></li>";
  String doc="<title>은빛 창 — 연습 2 제작법, 정보</title><h1>은빛 창</h1>"+
    "<section id='recipe'><h2>은빛 창 제작법</h2><ul>"+row+"</ul></section>";
  if(!parses(doc)||parses(doc.replace("연습 2","연습 3"))||parses(doc.replace(row,row+row))||
     parses(doc.replace("×","-"))||parses(doc.replace("창 제작법","칼 제작법"))||
     parses(doc.replace("은 조각 –","다른 재료 –")))throw new AssertionError();
  System.out.println("PASS localized recipe identity, amounts and duplicates");
 }
}
