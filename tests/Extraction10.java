package app.sidekick.guide;
import org.jsoup.Jsoup;

class Extraction10 {
 public static void main(String[] args) throws Exception {
  String list="<h3>재료</h3><ul><li>가루 × 3</li><li>물 2개</li>";
  Evidence e=new Evidence();
  e.fields(Jsoup.parse(list+"<li>미확인</li></ul>"),"제작");
  if(e.ingredients.length()!=0)throw new AssertionError("partial list");
  e.fields(Jsoup.parse(list+"</ul>"),"제작");
  if(e.ingredients.length()!=2||!"2".equals(e.ingredients.getJSONArray(1).getString(1)))throw new AssertionError("counts");
  String where="<table><tr><td>위치</td><td>산</td></tr>";
  String time="<tr><td>시간대</td><td>10am</td></tr><tr><td>계절</td><td>여름</td></tr></table>";
  e.fields(Jsoup.parse(where+"</table><table>"+time),"위치");
  if(e.conditions.length()!=0)throw new AssertionError("mixed tables");
  e.fields(Jsoup.parse(where+time),"위치");
  if(e.conditions.length()!=3)throw new AssertionError("conditions");
  System.out.println("PASS");
 }
}
