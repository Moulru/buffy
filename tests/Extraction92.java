package app.sidekick.guide;

import org.jsoup.Jsoup;
import java.util.Base64;

class Extraction92 {
 static Research.Page parse(String html)throws Exception{
  return Research.categoryIndex(Jsoup.parse(html,"https://example.org/catalog"),"섬길","문양");
 }
 public static void main(String[] args)throws Exception{
  String html="<title>섬길(작은 섬) 문양 도감  문양 12개 패치 2.3</title>"+
    "<ul><li>보통 문양 7개<li>희귀 문양 5개</ul>"+
    "<div role=group aria-label=분류><button aria-pressed=true>전체</button>"+
    "<button aria-pressed=false>바다</button><button aria-pressed=false>하늘</button></div>";
  org.json.JSONObject guide=parse(html).facts.guide;
  if(guide.getInt("total")!=12||guide.getJSONArray("filters").length()!=2||
     !"2.3".equals(guide.getString("edition")))throw new AssertionError();
  for(String bad:new String[]{html.replace("12개","15개"),html.replace("희귀","보통"),
    html.replace("섬길","섬길2"),html.replace("문양 7","모양 7")})
   if(parse(bad)!=null)throw new AssertionError();
  String prefix="<li class=b_algo><h2><a href='https://www.bing.com/ck/a?u=a1";
  String links="";
  for(String url:new String[]{"https://example.org/info","http://localhost/","javascript:void(0)"})
   links+=prefix+Base64.getUrlEncoder().encodeToString(url.getBytes("UTF-8"))+"'>결과</a></h2></li>";
  if(Research.unpackResults(Jsoup.parse(links)).size()!=1)throw new AssertionError();
  System.out.println("PASS mode expansion, group totals, filters and safe index links");
 }
}
