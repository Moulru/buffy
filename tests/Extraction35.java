package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction35 {
 public static void main(String[] args)throws Exception{
  String base="https://example.org/guide";
  Research.Page page=new Research.Page(base);
  page.facts.guide=new JSONObject().put("image","https://example.org/item.png");
  Followup.findArtwork(page,Jsoup.parse("<a href='https://other.example/' title='모험'></a>"
   +"<a href='/next' title='모험 2'></a><a href='/game' title='모험'></a>",base),"모험");
  if(!page.artworkPage.equals("https://example.org/game"))throw new AssertionError("game link");
  String meta="<meta property='og:image' content='/cover.webp'>";
  if(Followup.artwork(Jsoup.parse("<title>모험 2</title>"+meta,base),"모험","example.org")!=null||
     Followup.artwork(Jsoup.parse("<title>모험</title>"+meta,base),"모험","other.example")!=null||
     Followup.artwork(Jsoup.parse("<title>모험</title>"+meta,base),"모험","example.org")==null)
   throw new AssertionError("cover identity");
  String cover="<title>모험</title>"+meta+"<table><tr><td><img width='100%' src='/wide.webp' alt='모험'></td></tr>"
   +"<tr><td>개발사</td><td>Example</td></tr></table>";
  if(!Followup.artwork(Jsoup.parse(cover,base),"모험","example.org").getString("cover").endsWith("/wide.webp")||
     !Followup.artwork(Jsoup.parse(cover.replace("alt='모험'","alt='모험 아이콘'"),base),"모험","example.org").getString("cover").endsWith("/cover.webp"))
   throw new AssertionError("game art selection");
  System.out.println("PASS same-site game artwork and sequel checks");
 }
}
