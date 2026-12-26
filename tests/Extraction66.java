package app.sidekick.guide;
import org.jsoup.Jsoup;
class Extraction66 {
 static String table(String... rows){
  String html="<table>";
  for(String row:rows)html+="<tr><td>"+row.replace("|","</td><td>")+"</td></tr>";
  return html+"</table>";
 }
 public static void main(String[] args)throws Exception{
  String recipe="<title>연습세계 2 가면 룬워드</title>"+table("첫 번째|돌 룬","두 번째|빛 룬","필요 소켓|2소켓");
  if(Evidence.orderedRunes(Jsoup.parse(recipe),"연습세계 2","가면").getJSONArray("runes").length()!=2)throw new AssertionError();
  for(String s:new String[]{recipe+recipe,recipe.replace("두 번째","세 번째"),recipe.replace("2소켓","3소켓"),recipe.replace("세계 2","세계 20")})
   if(Evidence.orderedRunes(Jsoup.parse(s),"연습세계 2","가면")!=null)throw new AssertionError();
  String plan="<title>연습세계 도적 추천 빌드</title>"+table("순위|추천 빌드|추천 전직","1위|비수|척후병")+
   "<p>02. 비수 척후병 패시브 스킬트리</p><p>초반 성장 우선순위</p>"+
   table("우선순위|투자 방향","1순위|속도","2순위|피해","3순위|회피");
  if(!Evidence.passiveGuide(Jsoup.parse(plan),"연습세계","도적").getJSONArray("passivePlan").toString().contains("속도 → 피해 → 회피"))throw new AssertionError();
  for(String s:new String[]{plan.replace("2순위","3순위"),plan.replace("비수 척후병","화살 궁수"),plan.replace("연습세계","연습세계2")})
   if(Evidence.passiveGuide(Jsoup.parse(s),"연습세계","도적")!=null)throw new AssertionError();
  System.out.println("PASS rune order, socket counts, passive heading and sequel checks");
 }
}
