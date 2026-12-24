package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction35 {
 public static void main(String[] args)throws Exception{
  String base="https://example.org/guide";
  Research.Page page=new Research.Page(base);
  page.facts.guide=new JSONObject();
  Followup.findArtwork(page,Jsoup.parse("<a href='https://other.example/' title='모험'></a>"
   +"<a href='/next' title='모험 2'></a><a href='/game' title='모험'></a>",base),"모험");
  if(!page.artworkPage.equals("https://example.org/game"))throw new AssertionError("game link");
  String meta="<meta property='og:image' content='/cover.webp'>";
  if(Followup.artwork(Jsoup.parse("<title>모험 2</title>"+meta,base),"모험","example.org")!=null||
     Followup.artwork(Jsoup.parse("<title>모험</title>"+meta,base),"모험","other.example")!=null||
     Followup.artwork(Jsoup.parse("<title>모험</title>"+meta,base),"모험","example.org")==null)
   throw new AssertionError("cover identity");
  System.out.println("PASS same-site game artwork and sequel checks");
 }
}
