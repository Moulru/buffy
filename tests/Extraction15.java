package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.*;
class Extraction15 {
 static JSONObject skill(String page,String game)throws Exception{
  Evidence e=new Evidence();
  e.skill(Jsoup.parse(page),game,"어둠 별빛");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String raw="<title>어둠(모험)</title><h3>Q - 별빛(Star)</h3><table><tr><td><strong>재사용 대기시간</strong>: 9초<br><strong>지속 시간</strong>: 2초</td></tr></table><ul><li>모험 2 패치</li></ul><h3>별빛 폭발</h3><table><tr><td><b>쿨타임</b>: 99초</td></tr></table>";
  JSONObject g=skill(raw,"모험 2");
  if(!"9초".equals(g.getString("seconds"))||!"2초".equals(g.getString("duration")))throw new AssertionError("duration");
  if(skill(raw,"모험 3")!=null||skill(raw.replace("9초<br>","9초에서 8초로 감소<br>"),"모험 2")!=null)throw new AssertionError("patch history");
  String item="<p>요구 능력치</p><p>착용 기준</p><table><thead><tr><th>무기</th><th>기량</th><th>민첩</th><th>방어</th></tr></thead><tbody><tr><td>무기 갑</td><td>3</td><td>4</td><td>요구 없음</td></tr><tr><td>무기 을</td><td>8</td><td>9</td><td>10</td></tr></tbody></table>";
  Evidence e=new Evidence();
  e.requirements(Jsoup.parse(item),"무기 갑");
  if(e.guide.getJSONArray("requirements").length()!=2||!e.guide.getJSONArray("requirements").getJSONArray(1).getString(1).equals("4"))throw new AssertionError("wrong row");
  System.out.println("PASS");
 }
}
