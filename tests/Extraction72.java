package app.sidekick.guide;
import org.jsoup.Jsoup;

public class Extraction72 {
 static boolean found(String html)throws Exception{
  Evidence e=new Evidence();
  e.discoveryGuide(Jsoup.parse(html),"연습세계","달빛 기사","달빛 기사 해금 조건");
  return e.guide!=null&&e.guide.getString("unlockText").equals("탑 3층 오르기");
 }
 public static void main(String[] args)throws Exception{
  String rule="<dt>해금 조건</dt><dd>탑 3층 오르기</dd>";
  String doc="<title>연습세계 기사 달빛</title><h1>달빛</h1><dl>"+rule+"</dl>";
  if(!found(doc))throw new AssertionError();
  for(String bad:new String[]{doc.replace("세계","세계2"),doc.replace("기사","무기"),
      doc.replace(">달빛<",">별빛<"),doc.replace(rule,rule+rule),doc.replace("해금 조건","효과")})
   if(found(bad))throw new AssertionError(bad);
  System.out.println("PASS exact unlock heading, category, edition and unique requirement");
 }
}
