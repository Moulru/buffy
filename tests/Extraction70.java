package app.sidekick.guide;
import org.jsoup.Jsoup;

public class Extraction70 {
 static int price(String html)throws Exception{
  Evidence facts=new Evidence();
  facts.plannerPrice(Jsoup.parse(html),"연습장","은구슬");
  return facts.guide==null?0:facts.guide.getInt("unit");
 }
 public static void main(String[] args)throws Exception{
  String title="연습장 은구슬 모집 계산기";
  String doc="<title>"+title+"</title><h1>"+title+"</h1>한정 모집 1회당 은구슬 125개 기준";
  if(price(doc)!=125)throw new AssertionError();
  for(String bad:new String[]{doc.replace("연습장","연습장 2"),doc.replace("1회당","11회당"),
      doc.replace("1회당","할인 1회당"),doc+" 1회당 은구슬 130개",doc.replace("은구슬","금구슬"),
      doc.replace("<h1>"+title+"</h1>","")})
   if(price(bad)!=0)throw new AssertionError(bad);
  System.out.println("PASS draw planner identity, discounts and conflicting prices");
 }
}
