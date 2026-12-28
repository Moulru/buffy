package app.sidekick.guide;
import org.jsoup.Jsoup;
public class Extraction80 {
 public static void main(String[] args){
  String def="<title>월광 - 사전</title><h1>월광</h1><p>월광(月光, 기술)</p>";
  String card="<article data-ml-search='h moon 強 月光 44hp'><a href='/move'>H Moon</a></article>";
  String script=Evidence.moveScript(Jsoup.parse(def),"월광");
  if(!script.equals("月光")||!Evidence.moveScript(Jsoup.parse(def+"월광(月廣)"),"월광").isEmpty()
    ||!Evidence.moveScript(Jsoup.parse(def),"월광검").isEmpty()
    ||!Evidence.strengthLabel(Jsoup.parse(card),"강",script).equals("H Moon")
    ||!Evidence.strengthLabel(Jsoup.parse(card+card),"강",script).isEmpty()
    ||!Evidence.strengthLabel(Jsoup.parse(card),"약",script).isEmpty()
    ||!Evidence.strengthLabel(Jsoup.parse(card.replace("H Moon","L Moon")),"강",script).isEmpty())
   throw new AssertionError();
  System.out.println("PASS strength and move identity");
 }
}
