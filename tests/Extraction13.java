package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;
class Extraction13{
 static JSONObject read(String body,String query)throws Exception{
  Evidence e=new Evidence();
  e.guide(Jsoup.parse("<title>테스트 장비</title><h1>테스트</h1>"+body),"테스트 "+query,"테스트");
  return e.guide;
 }
 public static void main(String[] args)throws Exception{
  String chart="<table><caption>테스트의 약점 속성</caption><thead><tr><th>가</th><th>나</th><th>다</th></tr></thead><tbody><tr><td>★★</td><td>—</td><td>★★</td></tr></tbody></table>";
  String q="약점 속성";
  if(read(chart,q).getJSONArray("best").length()!=2)throw new AssertionError("tied ratings");
  if(read(chart.replace("테스트의","테스트 변종의"),q)!=null||read(chart.replace("—","??"),q)!=null||read(chart.replace("★★","-"),q)!=null)throw new AssertionError("wrong target or malformed scores");
  String list="<p><strong>승급 재료</strong> 표본석 × 3, 가상 화폐 × 1,234,500</p><p><b>각성 재료</b> 표본석 × 40, 보석 × 8</p>";
  JSONObject a=read(list,"승급 재료");
  if(!"1,234,500".equals(a.getJSONArray("supplies").getJSONArray(1).getString(1)))throw new AssertionError("group separators");
  if(read(list.replace("가상 화폐","표본석"),"승급 재료")!=null||read(list,"돌파 재료")!=null||read(list.replace("1,234,500","???"),"승급 재료")!=null)throw new AssertionError("ambiguous amount");
  System.out.println("PASS");
 }
}
