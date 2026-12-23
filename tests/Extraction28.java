package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction28 {
 static JSONObject guide(String title,String level,String quest){
  String html="<title>"+title+" - 임무 - 연습장</title><table><tr><th>레벨</th><td>"+level+"</td></tr>"
   +"<tr><th>정보</th><td>동부 바람 동굴</td></tr></table><h3>개방 조건</h3><div>["+quest+"] 첫 모험</div>";
  return Research.article(Jsoup.parse(html,"https://game.example/test"),"연습장","바람 동굴","바람 동굴 입장 레벨",false).facts.guide;
 }
 static JSONObject minimum(String caption)throws Exception{
  Evidence e=new Evidence();
  e.entryGuide(Jsoup.parse("<title>연습장 바람 동굴 공략 (22-29)</title><h2>바람 동굴 (입장 가능한 최소 레벨: 12 레벨)</h2>"
   +"<p>- 귀환석 사용 가능 레벨 : 20-33</p><figure><img src='/path.png'><figcaption>"+caption+"</figcaption></figure>",
   "https://game.example/test"),"바람 동굴");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  if(guide("바람 동굴","21~25","21")==null||guide("바람 동굴(어려움)","21~25","21")!=null||
     guide("바람 동굴","21~25","25")!=null||guide("바람 동굴","25~21","25")!=null)throw new AssertionError();
  JSONObject g=minimum("바람 동굴 입구 지도");
  if(!g.getJSONArray("metrics").getJSONArray(0).getString(1).equals("12레벨")||!g.toString().contains("20~33레벨")||
     !g.toString().contains("22~29레벨")||g.getString("image").isEmpty()||
     !minimum("바람 동굴 내부 지도").getString("image").isEmpty())throw new AssertionError();
  System.out.println("PASS dungeon difficulty, entrance map and separate access requirements");
 }
}
