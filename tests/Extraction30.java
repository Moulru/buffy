package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction30 {
 static JSONObject placement(String more,String topic)throws Exception{
  Evidence e=new Evidence();
  e.placementGuide(Jsoup.parse("<article><h1>정원</h1><dl><dt>배치 조건</dt><dd>평지</dd><dt>완공 효과</dt><dd>식량 증가</dd>"+more+"</dl></article>"),topic);
  return e.guide;
 }
 static JSONObject meal(String extra)throws Exception{
  Evidence e=new Evidence();
  e.foodGuide(Jsoup.parse("<h1>열매</h1><table><tr><th>허기</th><td>+5.5</td></tr><tr><th>체력</th><td>-2</td></tr><tr><th>조리 시간</th><td>5초</td></tr>"+extra+"</table><a href='/'>연습장 위키 Sample Land</a>"),"연습장","열매","열매 허기 음식 회복량");
  return e.guide;
 }
 static boolean art(String desc)throws Exception{
  String image="https://example.org/berry.png";
  return Followup.foodArt(Jsoup.parse("<meta property='og:description' content='"+desc+"'><meta property='og:image' content='"+image+"'><img alt='열매' src='"+image+"'>"),"열매",meal(""))!=null;
 }
 public static void main(String[] args)throws Exception{
  if(!placement("","정원").toString().contains("평지")||placement("","성벽")!=null||
   placement("<dt>배치 조건</dt><dd>산</dd>","정원")!=null)throw new AssertionError("placement");
  if(!meal("").toString().contains("체력 -2")||meal("<tr><th>허기</th><td>3</td></tr>")!=null)throw new AssertionError("stat");
  if(!art("Sample Land 열매 허기 +5.5")||art("Sample Land 열매 허기 +5.55")||art("Sample Land 2 열매 허기 +5.5"))throw new AssertionError("art");
  System.out.println("PASS placement, recovery and matching artwork");
 }
}
