package app.sidekick.guide;
import org.json.JSONObject;
import org.jsoup.Jsoup;

class Extraction58 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static JSONObject forecast(int attempts)throws Exception{
  Evidence e=new Evidence();
  e.drawGuide(Jsoup.parse("<title>연습장/모집</title><table><tr><th>등급</th><th>확률</th></tr>"
    +"<tr><td>UR</td><td>10%</td></tr><tr><td>R</td><td>90%</td></tr></table>"
    +"기본 UR 확률은 10%이며 2번째에도 UR이 나오지 않을 경우 1회마다 UR 등장확률이 30%p씩 증가"),
    "연습장","모집","모집 "+attempts+"회 UR 등급 확률");
  JSONObject rule=e.guide.getJSONObject("drawRule");
  check(rule.getInt("after")==2&&rule.getDouble("step")==30);
  return e.guide.optJSONObject("forecast");
 }
 public static void main(String[] args)throws Exception{
  check(Math.abs(forecast(2).getDouble("miss")-81)<0.00001);
  check(Math.abs(forecast(3).getDouble("miss")-48.6)<0.00001);
  check(forecast(5).getBoolean("certain")&&forecast(5).getDouble("miss")==0);
  check(forecast(0)==null&&forecast(1000)==null);
  check(!Evidence.drawForecast(999,90,0,0).getBoolean("certain"));
  check(Evidence.drawForecast(4,0,0,0).getDouble("miss")==100);
  check(Evidence.drawForecast(2,101,0,0)==null);
  check(Math.abs(Evidence.multipleDraws(4,2,10,2,30).getDouble("miss")-89.91)<1e-8);
  check(Math.abs(Evidence.multipleDraws(4,3,50,0,0).getDouble("miss")-68.75)<1e-8);
  check(Evidence.multipleDraws(10,2,10,2,30).getBoolean("certain"));
  check(!Evidence.multipleDraws(9,2,10,2,30).getBoolean("certain"));
  check(Evidence.multipleDraws(2,3,10,0,0)==null);
  check(Evidence.multipleDraws(30,11,10,0,0)==null);
  System.out.println("PASS cumulative draws, linear rate increase, certainty and precision limits");
 }
}
