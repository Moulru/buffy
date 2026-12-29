package app.sidekick.guide;

import org.jsoup.Jsoup;

public class Extraction85 {
 static String lookup(String body,String game) throws Exception {
  Evidence facts=new Evidence();
  facts.discoveryGuide(Jsoup.parse("<title>"+game+" 장비 해금</title>"+body),
    "던전","달빛의 무구","달빛의 무구 해금 조건");
  return facts.guide==null?"":facts.guide.optString("unlockText");
 }
 public static void main(String[] args)throws Exception {
  String head="<p>활 - 달빛, 밤의 활</p><p>길드 주화로 해금합니다.</p>"
    +"<p>필요한 길드 주화 수량은 아래와 같습니다.</p>";
  String row="<p>밤의 활 - 12개</p>";
  if(!lookup(head+row,"던전").equals("길드 주화 12개"))throw new AssertionError();
  for(String input:new String[]{head+row+row,head+"<h2>이전</h2>"+row,
       head+row.replace("활","검"),head.replace("달빛","햇빛")+row,head+row.replace("12개","12개(추가 조건)")})
   if(!lookup(input,"던전").isEmpty())throw new AssertionError(input);
  if(!lookup(head+row,"던전 2").isEmpty())throw new AssertionError();
  System.out.println("PASS linked catalog costs");
 }
}
