package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction88 {
 static JSONObject read(String game,String roster,String value,String extra)throws Exception{
  Evidence e=new Evidence();
  String html="<title>얼음 거인 - 도감</title><a href='/list' title='"+roster+"/보스'>"+game+" 보스 목록</a>"
    +"<table><tr><th>얼음 거인 Giant</th></tr><tr><td>체력</td><td>500</td>"
    +"<td>보상</td><td>"+value+"</td></tr>"+extra+"</table>";
  e.bossGuide(Jsoup.parse(html),"연습장","얼음 거인","얼음 거인 금화 처치 보상");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String value="얼음 조각 1,200 금화";
  String g=read("연습장","Practice",value,"").toString();
  if(!g.contains("1,200 금화")||!g.contains("얼음 조각")||
    read("연습장 2","Practice",value,"")!=null||
    read("연습장","연습장 2",value,"")!=null||
    read("연습장","Practice",value,"<tr><td>보상</td><td>200금화</td></tr>")!=null)
    throw new AssertionError("roster or duplicate reward");
  for(String v:new String[]{"보석 20 금화 30 금화","얼음 2~3 금화","얼음 100 은화","얼음 2,50 금화"})
   if(read("연습장","Practice",v,"")!=null)throw new AssertionError(v);
  System.out.println("PASS localized roster and paired rewards");
 }
}
