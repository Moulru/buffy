package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.*;
class Extraction9{
 public static void main(String[] args)throws Exception{
  String subject="N"+System.nanoTime();
  String start="<title>"+subject+"</title><h1>"+subject+"</h1><h2>Additional drops</h2>";
  Evidence a=new Evidence();
  a.readRates(Jsoup.parse(start+"<table><tr><th>Item</th><th>Attack</th></tr><tr><td>test</td><td>9%</td></tr></table>"),subject);
  if(a.rates.length()!=0)throw new AssertionError();
  String doc=start+"<table><tr><th>Item</th><th>Drop rate</th></tr><tr><td>Moonstone</td><td>2.25%</td></tr><tr><td>Bad</td><td>112%</td></tr></table>";
  a.readRates(Jsoup.parse(doc),subject+"other");
  if(a.rates.length()!=0)throw new AssertionError();
  a.readRates(Jsoup.parse(doc),subject);
  if(a.rates.length()!=1||!"2.25%".equals(a.rates.getJSONArray(0).getString(1)))throw new AssertionError();
  String world=start+"<main><p>"+subject+" 위치 좌표 -41, 81</p></main>";
  Evidence b=new Evidence();
  b.inspect(Jsoup.parse(world),"Sample",subject,"위치");
  if(!"-41, 81".equals(b.json().getString("point")))throw new AssertionError();
  System.out.println("PASS");
 }
}
