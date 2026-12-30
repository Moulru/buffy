package app.sidekick.guide;
import org.jsoup.Jsoup;

class Extraction50 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static final String query="연습총 보라 탄창 장탄수";
 static Research.Page read(String html,String host,String q)throws Exception{
  Research.Page page=new Research.Page("https://"+host+".example/");
  page.facts.attachmentGuide(Jsoup.parse(html,page.url),"시험작","연습총",q);
  return page;
 }
 public static void main(String[] args)throws Exception{
  String single="<title>연습총 - 시험작</title><table><tr><th>이름<td>연습총<th>장탄수<td>일반 : 8 대용량 : 12</table>";
  String extended="연습총 대용량 탄창 장탄수";
  check(read(single,"a",extended).facts.guide.getJSONArray("capacity").getInt(1)==12);
  check(read(single.replace("12","7"),"a",extended).facts.guide==null);
  check(read(single.replace("시험작","다른작"),"a",extended).facts.guide==null);
  check(read(single,"a",query).facts.guide==null);
  String model="<title>연습총 A42(시험작)</title><h1>연습총 A42(시험작)</h1>";
  check(read(model,"a",extended).facts.magazineModel.equals("A42"));
  check(read(model.replace("시험작","시험작 2"),"a",extended).facts.magazineModel.isEmpty());
  check(read(model.replace("<h1>연습총","<h1>다른총"),"a",extended).facts.magazineModel.isEmpty());
  check(Evidence.magazineHeading("AB-12 연습총 정보","연습총"));
  check(!Evidence.magazineHeading("다른 연습총 정보","연습총"));
  String title="<title>연습총 - 시험작 시즌 4</title><meta name=description content=시험작><h1>연습총</h1>";
  String colors=title+"기준 시즌 4 · 패치<h3>탄창</h3><ul><li>7없음<li>9흰<li>11파랑<li>13보라</ul>";
  String grades=title+"데이터 기준 · 시즌 4 패치 탄창 기본 · 파츠 없음7 발 1 · 일반9 발 2 · 희귀11 발 3 · 에픽13 발";
  check(read(colors.replace("연습총","AB-12 연습총"),"a",query).facts.magazineData!=null);
  check(read(colors.replace("<h1>연습총","<h1>AB-12 연습총"),"a",query).facts.magazineData==null);
  String qualified=grades.replace("연습총","연습총 (단일)")
    .replace("content=시험작","content='연습총 (단일)의 시험작 정보'");
  check(Research.confirmCapacity(read(colors,"a",query),read(qualified,"b",query),"연습총",query));
  check(read(qualified.replace("단일","쌍수"),"b",query).facts.magazineData==null);
  check(read(qualified.replace("단일)의","단일)과"),"b",query).facts.magazineData==null);
  Research.Page one=read(colors,"a",query);
  check(one.facts.guide==null);
  check(!Research.confirmCapacity(one,read(grades,"a",query),"연습총",query));
  check(!Research.confirmCapacity(one,read(grades.replace("시즌 4","시즌 6"),"b",query),"연습총",query));
  check(!Research.confirmCapacity(one,read(grades.replace("13","14"),"b",query),"연습총",query));
  check(Research.confirmCapacity(one,read(grades,"b",query),"연습총",query));
  String bare="연습총 기본 탄창 장탄수";
  Research.Page base=read(colors,"a",bare);
  check(Research.confirmCapacity(base,read(grades,"b",bare),"연습총",bare));
  check(base.facts.guide.getInt("selected")==0);
  check(one.facts.guide.getInt("selected")==3);
  String top="<div class=result><a class=result__a href=https://studio.example/>Studio: 시험작</a></div>";
  check(Followup.homeHit(Jsoup.parse(top),"시험작")!=null);
  check(Followup.homeHit(Jsoup.parse(top),"시험작 2")==null);
  String local=top.replace("Studio: 시험작","Demo 전설 홈");
  String wiki="<div class=result><a class=result__a href=https://wiki.example/>Demo 전설 - 위키</a><span class=result__snippet>데모 전설</span></div>";
  check(Followup.homeHit(Jsoup.parse(local),"데모 전설")==null);
  check(Followup.homeHit(Jsoup.parse(local+wiki),"데모 전설")!=null);
  System.out.println("PASS magazine comparison");
 }
}
