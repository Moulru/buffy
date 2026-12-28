package app.sidekick.guide;
import org.jsoup.Jsoup;
public class Extraction78 {
 static boolean ok(String alias,String link){
  return Research.unitSubpage(Jsoup.parse("<table><tr><td>음역</td><td>"+alias+"</td></tr></table>"),
      "정찰선(연습장 시리즈)","연습장","스카우트",link);
 }
 public static void main(String[] args){
  String path="정찰선(연습장 시리즈)/연습장";
  if(!ok("스카우트[1]",path)||ok("스카우트",path+" 2")||ok("스카우트",path+"/다른 문서")
     ||ok("스카우트",path.replace("정찰선","수송선"))||ok("다른 이름",path))
   throw new AssertionError("edition");
  System.out.println("PASS alias and edition-specific unit article links");
 }
}
