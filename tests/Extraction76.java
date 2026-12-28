package app.sidekick.guide;
import org.jsoup.Jsoup;

public class Extraction76 {
 static boolean phase(String html,String cycle)throws Exception{
  Evidence e=new Evidence();
  e.bossGuide(Jsoup.parse(html),"연습장","수정용","수정용 2페이즈 "+cycle+" 보스 체력");
  return e.guide!=null&&e.guide.getJSONArray("metrics").getJSONArray(0).getString(1).equals("2,730");
 }
 static boolean price(String first,String second)throws Exception{
  Research.Page a=new Research.Page("https://one.example.org/item"),b=new Research.Page("https://two.example.com/item");
  String query="새벽의 구슬 상점 가격 구매";
  a.facts.shopInfo(Jsoup.parse(first),"연습장","새벽의 구슬",query);
  b.facts.shopInfo(Jsoup.parse(second),"연습장","새벽의 구슬",query);
  return Research.confirmShop(a,b,"새벽의 구슬",query)&&a.facts.guide.getString("price").equals("1,500");
 }
 public static void main(String[] args)throws Exception{
  String boss="<title>수정용 - 기록</title><a href='/'>연습장/보스</a>"+
    "초회차 기준 1페이즈 체력은 4,000이지만 2페이즈 2,730의 체력이 더해져 도합 6,730의 체력";
  if(!phase(boss,"1회차")||phase(boss,"2회차")||phase(boss.replace("6,730","6,731"),"1회차")
     ||phase(boss.replace("초회차","11회차"),"1회차")||phase(boss.replace("연습장","훈련장"),"1회차"))throw new AssertionError("phase");
  String item="<title>새벽의 구슬 - 상점</title><h1>새벽의 구슬</h1>";
  String first=item+"연습장에서 새벽의 구슬 아이템 새벽의 구슬 제공 능력치: +80 주문력. 새벽의 구슬 가격은 1,500 골드";
  String second=item+"총 가격 1,500 조합 비용 530 판매 가격 710 주문력 능력치와 효과 주문력 80 기본";
  if(!price(first,second)||price(first,second.replace("80","81"))||price(first,second.replace("1,500","530"))
     ||price(first.replace("연습장","타게임"),second)||price(first,second.replace("상점","아레나")))throw new AssertionError("price");
  System.out.println("PASS phase totals and paired shop power checks");
 }
}
