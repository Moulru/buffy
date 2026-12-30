package app.sidekick.guide;
import org.jsoup.Jsoup;

class Extraction93 {
 static Research.Page read(String html)throws Exception{
  return Research.coinPrice(Jsoup.parse(html,"https://example.org/item"),"별나라","얼음 검");
 }
 public static void main(String[] args)throws Exception{
  String value="<span title='금화 17닢'>17 <a>금화</a></span>";
  String article="<title>얼음 검 - 공식 별나라 위키</title><table><tr><td>구매가 / 판매가</td><td>"+
   value+"&nbsp;/&nbsp;<span title='금화 3닢'>3 <a>금화</a></span></td></tr></table>"+
   "<p>얼음 검은 무기 상인으로부터 "+value+"으로 구매할 수 있다.</p>";
  Research.Page p=read(article);
  if(p==null||!p.facts.guide.getString("coinPrice").equals("17")||
     !p.facts.guide.getString("coinSale").equals("3"))throw new AssertionError();
  for(String bad:new String[]{article.replace("별나라","별나라 2"),article.replace("구매가 / 판매가","판매가 / 구매가"),
   article.replaceFirst("17","18"),article.replace("으로 구매","으로 판매"),article.replace("</td></tr>"," + 은화</td></tr>")})
   if(read(bad)!=null)throw new AssertionError(bad);
  System.out.println("PASS coin price, sale, edition and mixed currency");
 }
}
