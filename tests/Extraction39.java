package app.sidekick.guide;
import org.jsoup.Jsoup;
class Extraction39 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String doc="<p>To spawn naturally (6:00 PM)</p><ul><li>At least one player has at least 110 maximum health and at least 6 defense.</li><li>At least two town NPCs</li></ul><p>1/4 (25%) chance for the Wisp to spawn.</p>";
  Evidence e=new Evidence();
  e.naturalSpawn(Jsoup.parse(doc),"Moon");
  check(e.guide==null);
  e.naturalSpawn(Jsoup.parse(doc.replace("25%","20%")),"Wisp");
  check(e.guide==null);
  e.naturalSpawn(Jsoup.parse(doc),"Wisp");
  check(e.guide.getDouble("spawnRate")==25&&e.guide.getJSONArray("metrics").length()==3);
  e=new Evidence();
  String zone="<p>도깨비는 계곡에서 Y좌표 -20–10, 밝기 3 미만일 때 생성된다.</p>";
  e.altitude(Jsoup.parse(zone),"도깨비","도깨비 바다 생성 고도");
  check(e.guide==null);
  e.altitude(Jsoup.parse(zone),"도깨비","도깨비 계곡 생성 고도");
  check(e.guide.toString().contains("-20 ~ 10")&&e.guide.toString().contains("3 미만"));
  System.out.println("PASS spawn fraction, identity, region and height bounds");
 }
}
