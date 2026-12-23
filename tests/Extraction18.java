package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.*;
class Extraction18 {
 static JSONObject parse(String html,boolean weapon)throws Exception{
  Evidence e=new Evidence();
  e.catalog(Jsoup.parse(html,"https://example.org/"),"시험 2","test2","도구",weapon);
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String html="<title>도구 제작법 | Test 2 Database</title><section class=recipe-contents><header><a class=recipe-part>도구×1</a></header><div class=recipe-requirements><a>작업대</a></div><ul class=recipe-ingredients><li>나무×1</li><li>돌×1</li></ul><nav><a aria-label='대체 재료 1, 금속 + 돌'></a></nav></section>";
  if(!parse(html,false).toString().contains("나무 또는 금속")||parse(html.replace("도구×","다른×"),false)!=null||parse(html.replace("Test 2","Test 3"),false)!=null)throw new AssertionError("recipe");
  String data="<script type='application/ld+json'>{\"@type\":\"Product\",\"name\":\"도구\",\"additionalProperty\":[{\"name\":\"Game\",\"value\":\"Test 2\"},{\"name\":\"In-Game Price\",\"value\":\"$700\"},{\"name\":\"Magazine\",\"value\":\"8 / 16\"}]}</script>";
  if(!parse(data,true).toString().contains("16발")||parse(data.replace("In-Game Price","Price"),true)!=null||parse(data.replace("Test 2","Test 3"),true)!=null||parse(data.replace("8 / 16","8"),true)!=null)throw new AssertionError("stats");
  System.out.println("PASS");
 }
}
