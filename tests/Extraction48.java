package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction48 {
 static String stage(String name,String amount){
  return "<tr><td>"+name+"</td><td>돌파 단계 기준</td><td><div><a>금화 "+amount+"개</a><a>조각 3개</a></div></td></tr>";
 }
 static JSONObject parse(String html,String game)throws Exception{
  Evidence e=new Evidence();
  e.progression(Jsoup.parse("<title>모험 영웅 육성 재료</title><h1>영웅</h1>"+html),game,"영웅","영웅 전체 돌파 재료");
  return e.guide;
 }
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String hit="<a href='https://example.org/a'>모험 영웅 육성 재료</a>";
  check(Research.growthLinks(Jsoup.parse(hit+hit.replace("/a'","/b'").replace("모험","모험 2")
    +hit.replace("/a'","/c'").replace("영웅","전사")+hit.replace("https:","http:")),
    "모험","영웅").equals(java.util.Collections.singleton("https://example.org/a")));
  String t="각 단계의 추가 소모량<table><tr><th>단계</th><th>개방 조건</th><th>필요 재료</th></tr>"
    +stage("돌파 1단계","1,000")+stage("돌파 2단계","500")+stage("특성 1단계","800")+"</table>";
  JSONObject g=parse(t,"모험");
  check(g.getInt("stageCount")==2&&g.getJSONArray("supplies").getJSONArray(0).getString(1).equals("1,500"));
  check(parse(t.replace("돌파 2","돌파 3"),"모험")==null);
  check(parse(t.replace("추가","누적"),"모험")==null);
  check(parse(t.replace("1,000","1,00"),"모험")==null);
  check(parse(t,"모험 2")==null);
  String table="<h3>돌파 재료</h3><table><tr><th>재료</th><th>수량</th></tr>"
    +"<tr><td>광석</td><td>15개</td></tr><tr><td>조각</td><td>8개</td></tr></table>";
  check(parse(table,"모험").getJSONArray("supplies").length()==2);
  check(parse(table.replace("광석","조각"),"모험")==null);
  check(parse(table.replace("돌파","특성"),"모험")==null);
  String tiles="<div>Lv.1 → Lv.80 돌파 재료</div><div><ul>"
    +"<li><img alt='광석'>광석×120</li><li><img alt='조각'>조각×9</li></ul></div>";
  check(parse(tiles,"모험").getJSONArray("supplies").length()==2);
  check(parse(tiles.replace("돌파 재료","총 필요 재료"),"모험")==null);
  check(parse(tiles.replace("광석×","석재×"),"모험")==null);
  check(parse(tiles.replace("광석","조각"),"모험")==null);
  check(parse(tiles.replace("×9","×1,23"),"모험")==null);
  String image="https://example.org/AvatarIcon_test.png";
  check(!Visuals.usable(image)&&Visuals.usable(image,true)&&!Visuals.usable(image+"?logo",true));
  System.out.println("PASS stage totals, gaps, malformed counts, game and skill isolation");
 }
}
