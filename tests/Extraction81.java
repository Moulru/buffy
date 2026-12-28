package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
public class Extraction81 {
 static boolean accepts(String html)throws Exception{
  Evidence facts=new Evidence();
  facts.recruitmentPrice(Jsoup.parse(html),"연습장 2","은화");
  return facts.guide!=null&&facts.guide.getInt("unit")==46;
 }
 public static void main(String[] args)throws Exception{
  String cost="<title>연습장 2/대원 모집 - 문서</title>가챠 시스템이다. 1명 모집 시 46은화, 10명 모집 시 460은화가 소모된다.";
  if(!accepts(cost)||accepts(cost.replace("460","459"))||accepts(cost.replace("2/","3/"))||
     accepts(cost.replace("가챠","할인 가챠"))||accepts(cost.replace("은화","금화")))
   throw new AssertionError("recruitment scope");
  Document table=Jsoup.parse("<li><p>변형 회전차</p></li>");
  String def="<title>회전차</title>별회전차 설명. 변형회전차(별회전, 별회)";
  if(!Evidence.variantMove(Jsoup.parse(def),table,"별회전차").equals("변형회전차")||
     !Evidence.variantMove(Jsoup.parse(def.replace("별회전,","달회전,")),table,"별회전차").isEmpty()||
     !Evidence.variantMove(Jsoup.parse(def.replace("별회전차","달회전차")),table,"별회전차").isEmpty())
   throw new AssertionError("variant identity");
  String input="<div><img alt=6><img alt=4><img alt=lk><p>(동시에)</p></div>";
  if(!Evidence.command(Jsoup.parse(input).selectFirst("div")).equals("6 4+LK")||
     !Evidence.command(Jsoup.parse(input.replace("(동시에)","")).selectFirst("div")).equals("6 4 LK"))
   throw new AssertionError("button timing");
  System.out.println("PASS variant evidence and recruitment price");
 }
}
