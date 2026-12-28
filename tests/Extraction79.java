package app.sidekick.guide;
import org.jsoup.Jsoup;
public class Extraction79 {
 public static void main(String[] args)throws Exception{
  String page="<title>연습장 무기 진화 안내</title><h1>연습장 무기 진화 안내</h1>"
   +"<li>무기를 최대 레벨＋대응 패시브 소지＋12분 이후 보스의 보물상자</li>"
   +"<span>달빛창(나무창＋달조각)</span><p>나무창＋달조각=달빛창.</p>";
  if(!Evidence.formulaGuide(Jsoup.parse(page),"연습장","나무창").getString("action").startsWith("12분")
   ||Evidence.formulaGuide(Jsoup.parse(page),"연습장 2","나무창")!=null
   ||Evidence.formulaGuide(Jsoup.parse(page.replace("달조각)","별조각)")),"연습장","나무창")!=null
   ||Evidence.formulaGuide(Jsoup.parse(page+"<p>나무창＋별조각=달빛창.</p>"),"연습장","나무창")!=null
   ||!Research.numberedEdition("연습왕국 이 확장판").equals("연습왕국 2 확장판")
   ||!Research.numberedEdition("연습왕국 이").equals("연습왕국 이"))throw new AssertionError();
  System.out.println("Extraction79 PASS");
 }
}
