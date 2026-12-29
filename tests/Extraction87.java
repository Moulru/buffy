package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction87 {
 static JSONObject read(String name,String section)throws Exception{
  Evidence data=new Evidence();
  data.productionGuide(Jsoup.parse("<title>"+name+" - 자료</title>"+section),"은빛전쟁","정찰선");
  return data.guide;
 }
 public static void main(String[] args)throws Exception{
  String title="정찰선/은빛전쟁";
  String body=Extraction21.section("성능",120).replace("생산 건물","생산 유닛");
  JSONObject guide=read(title,body);
  if(guide==null||!guide.toString().contains("생산 유닛"))throw new AssertionError(guide);
  if(read(title+" 2",body)!=null||read("다른배/은빛전쟁",body)!=null||
     read(title,body.replace("</table>","<tr><td>생산 유닛</td><td>다른 기지</td></tr></table>"))!=null)
    throw new AssertionError("edition or producer mismatch");
  System.out.println("PASS producer and edition");
 }
}
