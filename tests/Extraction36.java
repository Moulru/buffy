package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction36 {
 static JSONObject read(String game,String query,String extra)throws Exception{
  String table="<table><tr><th>희귀도</th><th>수정 비용</th><th>유형</th></tr>"
    +"<tr><td>일반</td><td>4</td><td>보병</td></tr></table>";
  String html="<title>정찰대 - 사전</title><a href='/index'>"+game+"/병종</a>"+table+extra;
  Evidence e=new Evidence();
  e.unitGuide(Jsoup.parse(html),"연습장","정찰대","정찰대 "+query);
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String q="수정 배치 비용";
  if(!read("연습장",q,"").toString().contains("수정 4")||
     read("연습장 2",q,"")!=null||read("연습장","유리 배치 비용","")!=null||
     read("연습장",q,"<table><tr><th>희귀도</th><th>수정 비용</th></tr><tr><td>일반</td><td>6</td></tr></table>")!=null)
    throw new AssertionError("game, resource or conflicting price");
  Evidence e=new Evidence();
  e.unitGuide(Jsoup.parse("<title>해적(연습장)</title><table><tr><td>해적</td></tr><tr><td>"
   +"<div><div>희귀도</div><div>역할군</div></div><div><div>희귀</div><div>방어</div></div>"
   +"</td></tr></table><h3>일반 공격 - 일격</h3>"),"연습장","해적","해적 희귀도 정보");
  if(!e.guide.toString().contains("일격")||!e.guide.toString().contains("방어"))
    throw new AssertionError("role and attacks");
  System.out.println("PASS unit cost, wrong game, conflict, rarity and attack labels");
 }
}
