package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
import java.util.Collections;

class Extraction59 {
 static JSONObject read(String game,String topic,String label)throws Exception{
  String html="<title>고공 탐사선 - 도감</title><table><tr><td><a title='연습 2'>연습 II</a>의 유닛 목록"+
   "<a class=wiki-self-link title='고공 탐사선'><img src='/ship.png'>탐사선<br><em>정찰선</em></a></td></tr></table>"+
   Extraction21.section("성능",130).replace("<a title='가스'>","<a>").replace("생산 비용","비용")
    .replace("<tr><th>기본 정보</th></tr>","");
  Evidence e=new Evidence();
  e.productionGuide(Jsoup.parse(html,"https://example.org/"),game,topic,Collections.singletonMap("fuel",label));
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String page="<title>정식 명칭 - 자료</title><table><tr><td>음역</td><td>전투기[2]</td></tr></table>"
    +Extraction21.section("연습",110).replace("기본 정보","생산 정보");
  Evidence alias=new Evidence();
  alias.productionGuide(Jsoup.parse(page),"연습 리마스터","전투기");
  if(alias.guide==null||!alias.guide.getString("note").contains("원작"))throw new AssertionError();
  alias=new Evidence();
  alias.productionGuide(Jsoup.parse(page),"연습 2","전투기");
  if(alias.guide!=null)throw new AssertionError();
  String sheet="<title>정찰선(연습 2) - 도감</title>"+Extraction21.section("캠페인",200)+Extraction21.section("성능",140);
  Evidence scoped=new Evidence();
  scoped.productionGuide(Jsoup.parse(sheet),"연습 2","정찰선");
  if(scoped.guide==null||!scoped.guide.toString().contains("140"))throw new AssertionError();
  Evidence wrong=new Evidence();
  wrong.productionGuide(Jsoup.parse(sheet),"연습","정찰선");
  if(wrong.guide!=null)throw new AssertionError();
  String grid="<title>고공 기체 - 도감</title><div><a title='연습 2'>연습 II</a> 유닛 · 건물 목록"
    +"<div><a class=wiki-self-link title='고공 기체'><strong>기체</strong><br>시험 기체</a></div></div>"
    +Extraction21.section("능력치",130);
  Evidence responsive=new Evidence();
  responsive.productionGuide(Jsoup.parse(grid),"연습 2","시험 기체");
  if(responsive.guide==null)throw new AssertionError();
  Evidence different=new Evidence();
  different.productionGuide(Jsoup.parse(grid),"연습","시험 기체");
  if(different.guide!=null)throw new AssertionError();
  JSONObject g=read("연습 2","정찰선","가스");
  if(g==null||!g.getString("unitIcon").endsWith("/ship.png")||!g.toString().contains("130")
    ||read("연습 2","탐사선","가스")==null||read("연습","정찰선","가스")!=null
    ||read("연습 2","다른 함선","가스")!=null||read("연습 2","정찰선","광물")!=null)
   throw new AssertionError();
  String variants="<table><tr><td><img><img></td></tr><tr><td>기본<img alt='btn-unit-base' src='https://example.org/base.png'></td><td>강화<img alt='btn-unit-plus' src='https://example.org/plus.png'></td></tr></table>";
  if(!Evidence.defaultUnitIcon(Jsoup.parse(variants)).endsWith("/base.png")||
     !Evidence.defaultUnitIcon(Jsoup.parse(variants.replace("기본","한정"))).isEmpty()||
     !Evidence.defaultUnitIcon(Jsoup.parse(variants+variants.replace("base.png","other.png"))).isEmpty())
   throw new AssertionError();
  System.out.println("PASS roster identity, edition, linked labels and unit icon");
 }
}
