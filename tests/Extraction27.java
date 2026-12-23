package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction27 {
 static JSONObject parse(String heading,String row,String value)throws Exception{
  Evidence e=new Evidence();
  e.drawGuide(Jsoup.parse("<h1>"+heading+"</h1><table><tr><th>소환</th><th>UR</th><th>픽업</th><th>비고</th></tr>"
   +"<tr><td>특별 소환</td><td>8%</td><td>1%</td><td>R 92%</td></tr>"
   +"<tr><td>"+row+"</td><td>"+value+"</td><td>1%</td><td>R 97.5%</td></tr></table>"),
   "가상 세계","기본 소환","기본 소환 UR 등급 확률");
  return e.guide;
 }
 static JSONObject stars(String title,String extra)throws Exception{
  Evidence e=new Evidence();
  e.drawGuide(Jsoup.parse("<title>"+title+"</title><table><tr><th>희귀도</th><th>획득 확률</th></tr>"
   +"<tr><td>★★</td><td>12%</td></tr><tr><td>★</td><td>88%</td></tr>"+extra+"</table>"),
   "가상 세계","추첨","추첨 2성 등급 확률");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  JSONObject g=parse("가상 세계 — 확률 안내","기본 소환","2.5%");
  if(!g.getJSONArray("distribution").getJSONArray(0).getString(1).equals("2.5%")||
    parse("가상 세계: 속편","기본 소환","2.5%")!=null||parse("가상 세계","한정 소환","2.5%")!=null||
    parse("가상 세계","기본 소환","1.5%")!=null)throw new AssertionError();
  if(stars("가상 세계/추첨","")==null||stars("가상 세계 2/추첨","")!=null||
    stars("가상 세계/추첨","<tr><td>★★</td><td>12%</td></tr>")!=null)throw new AssertionError();
  System.out.println("PASS rates, fractional totals, pools, variants and duplicate tiers");
 }
}
