package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
import java.util.*;

class Extraction29 {
 static JSONObject read(String title,String body,String topic)throws Exception{
  Evidence facts=new Evidence();
  Set<String> names=new HashSet<>();
  names.add(Evidence.owner(topic));
  Evidence.fighterNames("연습장 루나 (Luna) 기술표",Evidence.owner(topic),names);
  facts.frameGuide(Jsoup.parse("<title>"+title+"</title>"+body,"https://guide.example/test"),
   "연습장",topic,topic+" 가드 프레임",names);
  return facts.guide;
 }
 static String stage(int n,String value){
  return "<li><p>월광"+n+"</p><ol><li>시작</li><li>9F</li><li>가드</li><li>"+value+"</li></ol></li>";
 }
 public static void main(String[] args)throws Exception{
  String title="연습장 프레임표 - Luna",a=stage(1,"+2"),b=stage(2,"-8");
  if(!read(title,a+b,"루나 월광").getString("headline").equals("2타 가드 -8F")||
    read(title,a+a,"루나 월광")!=null||read(title,a+stage(3,"0"),"루나 월광")!=null||
    read(title,a+b,"다른이 월광")!=null||read("연습장 2 프레임표 - Luna",a+b,"루나 월광")!=null)throw new AssertionError();
  String card="<article><a href='/move'>Standing Light Punch</a><span><img alt='LP'></span>"
   +"<span>발생</span><span>5</span><span>가드</span><span>−2</span><span>히트</span><span>+4</span></article>";
  JSONObject normal=read(title,card,"루나 서서 약손");
  if(!normal.getString("buttons").equals("LP")||!normal.getString("headline").equals("가드 -2F")||
    read(title,card,"루나 앉아 약손")!=null||read(title,card,"루나 서서 약발")!=null)throw new AssertionError();
  System.out.println("PASS fighter, game, hit order, button and frame sign checks");
 }
}
