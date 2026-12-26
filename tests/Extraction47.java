package app.sidekick.guide;
import org.jsoup.Jsoup;
class Extraction47 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static Research.Page parse(String domain,String html,String q)throws Exception{
  Research.Page page=new Research.Page("https://"+domain+".example.org/item");
  page.facts.shopInfo(Jsoup.parse(html,page.url),"모험","연습검",q);
  return page;
 }
 public static void main(String[] args)throws Exception{
  String q="연습검 상점 가격 공격력";
  String main="<title>연습검 아이템</title><meta name=description content='1.2 패치 연습검 가격 1,200 골드'>"
   +"모험에서 연습검 아이템 설명. 연습검의 능력치는 +40 공격력. 연습검 가격은 1,200 골드.";
  String other="<title>연습검: 정보</title><meta name=description content='연습검 효과와 조합법 (게임): 40 공격력. 가격 1200골드'>";
  String variant=main.replace("1.2 패치","효과 설명. 1.2 패치").replace("의 능력치는 +40 공격력."," 제공 능력치: +40 공격력, +12% 생명력 흡수.");
  Research.Page alternate=parse("a",variant,q);
  check(alternate.facts.listing.getString("patch").equals("1.2"));
  check(alternate.facts.listing.getJSONArray("bonus").toString().contains("12%"));
  Research.Page p=parse("a",main,q);
  check(p.facts.listing!=null&&p.facts.guide==null);
  check(parse("a",main.replace("모험에서","다른게임에서"),q).facts.listing==null);
  check(parse("a",main.replace("아이템","Arena"),q).facts.listing==null);
  check(!Research.confirmShop(p,parse("a",other,q),"연습검",q));
  check(!Research.confirmShop(p,parse("b",other.replace("40","41"),q),"연습검",q));
  check(!Research.confirmShop(p,parse("b",other.replace("1200","1000"),q),"연습검",q));
  check(Research.confirmShop(p,parse("b",other,q),"연습검",q));
  check(p.facts.guide.getString("price").equals("1,200")&&p.rows.size()==2);
  q="연습검 상점 가격 재사용";
  String icon="<img src='/cooldown.png'>8";
  String html="<title>연습검 - 정보</title><meta name=description content='모험 자료'>"
   +"<section><h1>연습검</h1><div><img alt=Gold>1234</div><div>"+icon+"</div></section>";
  check(parse("a",html,q).facts.listing.getString("stat").equals("8"));
  check(parse("a",html+icon,q).facts.listing==null);
  String paid="<title>연습검 - 정보</title>연습검 재사용 대기시간: 17초 · 마나: 55 가격 가격: 1,230골드";
  check(parse("b",paid,q).facts.listing.getString("stat").equals("17"));
  check(parse("b",paid.replace("마나","피해"),q).facts.listing==null);
  q="연습검 상점 가격 구매";
  check(Research.confirmShop(parse("a",main,q),parse("b",other,q),"연습검",q));
  check(!parse("a",html,q).facts.listing.getBoolean("attack"));
  System.out.println("PASS shop identity, mode, paired price and stat, ambiguous cooldown");
 }
}
