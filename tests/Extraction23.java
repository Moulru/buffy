package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction23 {
 static JSONObject parse(String title,String header,String value,String q)throws Exception{
  Evidence e=new Evidence();
  e.equipmentGuide(Jsoup.parse("<title>"+title+" 장식품</title><p>장식품은 NPC들에게 꽃을 선물하면 받는다.</p>"
   +"<table><tr><th>장식품</th><th>"+header+"</th><th>설명</th></tr>"
   +"<tr><td>푸른 별빛</td><td>오류</td><td>다른 효과</td></tr>"
   +"<tr><td>푸른 별</td><td>"+value+"</td><td><p>[획득법] 북쪽 숲</p></td></tr></table>"),
   "연습장","푸른 별","푸른 별 장식품 "+q);
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  JSONObject slots=parse("연습장","칸","🔘🔘","칸 비용");
  if(!slots.getString("location").equals("북쪽 숲")||!slots.getJSONArray("gearInfo").getJSONArray(0).getString(1).equals("2칸"))throw new AssertionError();
  JSONObject gift=parse("연습장","NPC","상인","제공자");
  if(!gift.toString().contains("꽃 선물")||!gift.toString().contains("상인"))throw new AssertionError();
  if(parse("연습장 II","NPC","상인","제공자")!=null||parse("연습장 2","칸","1","칸 비용")!=null||
     parse("연습장","비용","2","칸 비용")!=null||parse("연습장","칸","🔘?","칸 비용")!=null||
     parse("타작품","NPC","상인","제공자")!=null)throw new AssertionError();
  System.out.println("PASS item columns, gift, exact subject and sequel checks");
 }
}
