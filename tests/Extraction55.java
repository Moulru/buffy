package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import java.util.Collections;
import org.json.JSONObject;

class Extraction55 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static String move(String name,String guard){
  return "<li><p>"+name+"</p><div><img src='/buttons/test' alt='K'></div>"
    +"<ol><li>시작<li>11F<li>가드<li>"+guard+"</ol></li>";
 }
 static JSONObject read(String html,int speed)throws Exception{
  Document d=Jsoup.parse("<title>시험작 프레임표 - 샘</title><ul>"+html+"</ul>");
  Evidence e=new Evidence();
  String topic="샘 섬광",q=topic+" "+speed+"F 반격 가드 프레임";
  e.frameGuide(d,"시험작",topic,q,Collections.singleton("샘"));
  e.punishWindow(q);
  e.stateGuards(d,topic);
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  Document table=Jsoup.parse("<ul>"+move("섬광 차기","-4")+"</ul>");
  String definition="섬차라고 하면 이 섬광차기를 말한다.";
  check(Evidence.definedMove(Jsoup.parse(definition),table,"섬차").equals("섬광 차기"));
  for(String bad:new String[]{"섬차와 섬광차기","큰"+definition,definition+" 섬차라고 하면 섬멸차기를 말한다.",definition.replace("섬광","다른")})
   check(Evidence.definedMove(Jsoup.parse(bad),table,"섬차").isEmpty());
  String base=move("섬광","-12"),other=move("섬광(강화 상태)","-6");
  check(Evidence.profileLabel("달 하늘","달")&&Evidence.profileLabel("하늘 달","달"));
  check(!Evidence.profileLabel("달빛 하늘","달")&&!Evidence.profileLabel("달 하늘 기술","달"));
  Document doc=Jsoup.parse("<title>시험작 프레임표 - 샘</title><ul>"+base+other+"</ul>");
  JSONObject plain=Research.framePage(doc,"시험작","샘 섬광","샘 섬광 가드 프레임",Collections.singleton("샘")).facts.guide;
  check(!plain.has("startup")&&plain.getJSONArray("frameRows").getJSONArray(2).getString(1).equals("-6F"));
  check(Research.framePage(doc,"시험작","샘 섬광","샘 섬광 발동 프레임",Collections.singleton("샘"))
    .facts.guide.getJSONArray("frameRows").length()==2);
  JSONObject g=read(base+other,12);
  check(g.getInt("startup")==g.getInt("window"));
  check(g.getJSONArray("frameRows").getJSONArray(2).getString(1).endsWith("불가"));
  check(read(base,13).getInt("window")==12);
  check(read(move("섬광","+3"),5).getInt("window")==0);
  check(read(base+move("섬광","-9"),11)==null);
  check(read(other,8)==null);
  check(read(base+other+move("섬광(강화 상태)","-8"),8).getJSONArray("frameRows").length()==2);
  String bio="<title>샘 도</title><table><tr><td>샘 도 | Sam Doe</table>시험작 섬광";
  check(Evidence.profileName(Jsoup.parse(bio),"시험작","샘 섬광").equals("Sam"));
  check(Evidence.profileName(Jsoup.parse(bio),"시험작","샘 유성").isEmpty());
  String reversed=bio.replace("샘 도","도 샘");
  check(Evidence.profileName(Jsoup.parse(reversed),"시험작","샘 섬광").equals("Sam"));
  check(Evidence.profileName(Jsoup.parse(reversed),"시험작","샘 유성").isEmpty());
  check(Evidence.profileName(Jsoup.parse(reversed),"시험작 2","샘 섬광").isEmpty());
  System.out.println("PASS punish window, state differences and profile evidence");
 }
}
