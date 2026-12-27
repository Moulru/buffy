package app.sidekick.guide;
import org.jsoup.Jsoup;

class Extraction60 {
 static boolean parse(String game,String body)throws Exception{
  Evidence e=new Evidence();
  boolean ok=e.itemRequirements(Jsoup.parse("<title>연습장 2/무기</title>"+body,"https://example.org/"),game,"장검");
  return ok&&e.guide.getJSONArray("requirements").length()==2&&e.guide.getString("image").endsWith("/blade.png");
 }
 public static void main(String[] args)throws Exception{
  String body="<h3>1. 장검[편집]</h3><img src='/blade.png'><table><tr><td>무기 착용 필요 능력치</td></tr>"
   +"<tr><td>근력</td><td>민첩</td><td>지혜</td></tr><tr><td>12</td><td>15</td><td>-</td></tr></table>";
  if(!parse("연습장 2",body)||parse("연습장",body)||parse("연습장 2",body.replace("민첩","근력"))
    ||parse("연습장 2",body.replace("15","15~18"))||parse("연습장 2",body.replace("<table>","<h3>다른 장검</h3><table>"))
    ||parse("연습장 2",body.replace("장검","장검 개량형")))throw new AssertionError();
  String rule="<title>연습장 2/장비/무기</title>양손으로 잡으면 근력 수치가 1.4배로 증가한다.";
  if(!Evidence.gripFactor(Jsoup.parse(rule),"연습장 2").equals("1.4")||
     !Evidence.gripFactor(Jsoup.parse(rule),"연습장").isEmpty()||
     !Evidence.gripFactor(Jsoup.parse(rule+" 양손으로 들면 근력이 1.3배로 증가한다."),"연습장 2").isEmpty()||
     !Evidence.gripFactor(Jsoup.parse(rule.replace("증가한다","증가하지 않는다")),"연습장 2").isEmpty())throw new AssertionError();
  System.out.println("PASS adjacent requirements, section boundaries and game identity");
 }
}
