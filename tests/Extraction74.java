package app.sidekick.guide;
import org.jsoup.Jsoup;
public class Extraction74 {
 static boolean ranks(String html)throws Exception{
  Evidence e=new Evidence();
  e.rankedCooldown(Jsoup.parse(html),"연습 3","여우 새벽의 별");
  return e.guide!=null&&e.guide.getJSONArray("metrics").getJSONArray(2).getString(1).equals("6초");
 }
 static boolean price(String html)throws Exception{
  Evidence e=new Evidence();
  e.plannerPrice(Jsoup.parse(html),"연습 세계","보석");
  return e.guide!=null&&e.guide.getInt("unit")==125;
 }
 public static void main(String[] args)throws Exception{
  String table="<table><tr><td>새벽의 별</td></tr><tr><td><img alt='Cooldown symbol'>9 / 6</td></tr></table>";
  String doc="<title>여우 - 위키</title><h1>여우</h1><a>연습 3/영웅</a>"+table;
  if(!ranks(doc)||ranks(doc+table)||ranks(doc.replace("연습 3","연습 4"))||
     ranks(doc.replace("Cooldown","Mana"))||ranks(doc.replace("별","달")))throw new AssertionError();
  String title="연습 세계 보석 수급 계산기",rule="재화 125개와 전용 티켓 1장은 각각 뽑기 1회로 계산";
  String text="<title>"+title+"</title><h1>"+title+"</h1>보유 보석 "+rule;
  if(!price(text)||price(text.replace("보유 보석","보유 골드"))||
     price(text+" "+rule.replace("125","130"))||price(text.replace("재화","할인 재화")))throw new AssertionError();
  System.out.println("PASS ranked cooldown and ticket equivalence");
 }
}
