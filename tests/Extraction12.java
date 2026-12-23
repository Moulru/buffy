package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction12{
 static JSONObject read(String html,String query)throws Exception{
  Evidence e=new Evidence();
  e.guide(Jsoup.parse("<title>연습용</title><h1>연습용</h1><table>"+html+"</table>"),"연습용 "+query,"연습용");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String col="<tr><th>단계</th><th>파괴</th><th>성공</th><th>유지</th></tr>";
  String stats="<tr><td>2 → 3강</td><td>3%</td><td>65%</td><td>32%</td></tr>";
  String q="2강 3강 성공 확률";
  if(!"65%".equals(read(col+stats,q).getJSONArray("metrics").getJSONArray(0).getString(1)))throw new AssertionError("column");
  if(read(col+stats,"3강 4강 성공 확률")!=null||read(col+stats+stats,q)!=null||read(col+stats.replace("32%","12%"),q)!=null)throw new AssertionError("invalid probability");
  String t="<tr><th>거리</th><th>다리</th><th>몸통</th><th>머리</th></tr><tr><td>0-20m</td><td>12</td><td>23</td><td>41</td></tr>";
  if(!"41".equals(read(t,"머리 피해량").getJSONArray("metrics").getJSONArray(0).getString(1)))throw new AssertionError("body part");
  if(read(t.replace("23","23%"),"몸통 피해량")!=null||read(t.replace("거리","확률"),"다리 피해량")!=null)throw new AssertionError("wrong units");
  String nested=t.replace("거리","거리(m)").replace("20m","20").replace("41","41<small>2발 · 330ms</small>");
  if(!"0~20m".equals(read(nested.replace("0-20","0–20"),"머리 피해량").getJSONArray("metrics").getJSONArray(0).getString(0)))throw new AssertionError("distance unit");
  System.out.println("PASS");
 }
}
