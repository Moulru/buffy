package app.sidekick.guide;
import org.jsoup.Jsoup;

public class Extraction71 {
 static boolean price(String html)throws Exception{
  Evidence e=new Evidence();
  e.evolutionCost(Jsoup.parse(html),"연습 세계","작은새");
  return e.guide!=null&&e.guide.getJSONArray("catalog").getJSONArray(0).getString(1).equals("45개");
 }
 public static void main(String[] args)throws Exception{
  String doc="<title>[연습세계] 작은새 진화 방법 | 사탕 45개</title>작은새 진화에는 작은새의 사탕 45개가 필요합니다.";
  if(!price(doc))throw new AssertionError();
  for(String bad:new String[]{doc.replace("세계","세계2"),doc.replace("작은새의","다른새의"),
      doc+"작은새의 사탕 32개",doc.replace("45개가","32개가"),doc.replace("진화에는","포획에는")})
   if(price(bad))throw new AssertionError(bad);
  System.out.println("PASS evolution direction, edition and candy agreement");
 }
}
