package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction34 {
 static JSONObject read(String game,String levels,String request,String extra)throws Exception{
  String html="<title>거대 거미 - 도감</title><a href='/list'>"+game+"/보스</a>"
    +"<table><tr><th>거대 거미</th></tr><tr><td>보상</td><td>12345금화 거미줄</td></tr>"+extra+"</table>"
    +"<table><tr><th>HP</th></tr><tr><td>1회차</td><td>"+levels+"</td></tr>"
    +"<tr><td>800</td><td>1,550</td></tr></table>"
    +"<table><tr><th>은화 획득량</th></tr><tr><td>1회차</td><td>2회차</td></tr>"
    +"<tr><td>40</td><td>60</td></tr></table>";
  Evidence e=new Evidence();
  e.bossGuide(Jsoup.parse(html),"모험","거대 거미","거대 거미 "+request);
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String hp="2회차 보스 체력",loot="금화 처치 보상";
  JSONObject g=read("모험","2회차",hp,"");
  if(!g.toString().contains("1,550")||!g.toString().contains("60 은화")||
    read("모험","1회차",hp,"")!=null||read("모험 2","2회차",hp,"")!=null||
    read("모험","2회차","3회차 보스 체력","")!=null)throw new AssertionError("cycle");
  if(!read("모험","2회차",loot,"").toString().contains("12,345 금화")||
    read("모험","2회차","보석 처치 보상","")!=null||
    read("모험","2회차",loot,"<tr><td>보상</td><td>8금화</td></tr>")!=null||
    !Evidence.numberCell("1,23").isEmpty())throw new AssertionError("reward");
  System.out.println("PASS boss category, cycle columns and reward units");
 }
}
