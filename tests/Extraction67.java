package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction67 {
 public static void main(String[] args)throws Exception{
  String html="<title>연습장 도구 조합법 · 만드는 법</title><header><h1>도구 조합법</h1>"+
   "<p class=answer-line><span>나무 2 + 끈 1 · 공방</span></p></header>"+
   "<h2 id=how>만드는 법</h2><ol><li><div>나무 ×2 + 끈 ×1 → 도구 ×3</div><p>제작대: 공방</p></li></ol>";
  JSONObject g=Evidence.listedRecipe(Jsoup.parse(html),"연습장","도구");
  if(g==null||g.getInt("yieldCount")!=3||!g.getJSONArray("catalog").getJSONArray(0).getString(1).equals("2개"))throw new AssertionError();
  for(String bad:new String[]{html.replace("연습장","연습장 2"),html.replace("도구 ×","다른도구 ×"),
   html.replace("×2","×9"),html.replace("끈","나무"),html.replace("· 공방","· 마을"),
   html.replace("</ol>","<li>다른 조합</li></ol>"),html.replace("×1","×0")})
   if(Evidence.listedRecipe(Jsoup.parse(bad),"연습장","도구")!=null)throw new AssertionError();
  System.out.println("PASS crafting steps, amounts, station and title isolation");
 }
}
