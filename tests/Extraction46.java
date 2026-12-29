package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction46 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static JSONObject season(String rows,String topic)throws Exception{
  Evidence e=new Evidence();
  e.seasonalGuide(Jsoup.parse("<title>물고기 | 도감 | 모험</title>"+rows),"모험",topic);
  return e.guide;
 }
 static String map(int x,String path){
  return "<div class='mapcontainer' style='width:200px;height:120px;'>"
   +"<div class='maplocation' style='top:20px;left:"+x+"px'><img width=20 height=20></div>"
   +"<img width=200 height=120 src='https://example.org/"+path+".png'></div>";
 }
 public static void main(String[] args)throws Exception{
  if(Research.namedCatch("용암물고기 잡는 법","물고기")||!Research.namedCatch("물고기 - 도감","물고기"))throw new AssertionError();
  check(Evidence.dailyRanges("8am / 6pm","1pm / 2am").equals("08:00 - 13:00 / 18:00 - 02:00"));
  check(Evidence.dailyRanges("8am / 6pm","1pm").isEmpty());
  check(Evidence.dailyRanges("8am / 6pm","1pm / 13pm").isEmpty());
  check(Evidence.contractedLabel("가시니아","가시냐"));
  check(!Evidence.contractedLabel("가시니아","가시나")&&!Evidence.contractedLabel("가시니아 2","가시냐"));
  String loc="<div><div>입수</div><div>해안</div></div>";
  String rows="<section><div><div>북반구</div><div>11월 - 2월</div></div>"
   +"<div><div>남반구</div><div>5월 - 8월</div></div></section>";
  check(season(loc+rows,"물고기").getJSONArray("habitat").length()==3);
  String times="<div><div>시작 시간</div><div>4pm</div></div><div><div>종료 시간</div><div>9am</div></div>";
  check(season(loc+rows.replace("</section>",times+"</section>"),"물고기").toString().contains("16:00 - 09:00"));
  check(Evidence.hasHours(season(loc+rows.replace("</section>",times+"</section>"),"물고기")));
  check(!Evidence.hasHours(season(loc+rows+"<span>판매가 300</span>","물고기")));
  check(Evidence.clock24("12am").equals("00:00")&&Evidence.clock24("12:30 PM").equals("12:30"));
  check(Evidence.clock24("13pm").isEmpty()&&Evidence.clock24("9am, 2pm").isEmpty());
  check(season(loc+rows,"새우")==null&&season(loc+rows+rows,"물고기")==null);
  check(season(loc+rows.replace("11월","13월"),"물고기")==null);
  check(season(rows,"물고기")==null&&season(loc+loc+rows,"물고기")==null);
  Evidence e=new Evidence();
  e.conditions.put(Evidence.pair("위치","해안"));
  String title="<title>물고기 - 도감</title>";
  e.guide(Jsoup.parse(title+map(5,"one")+map(60,"two")),"물고기 출현 시간 장소","물고기");
  check(e.guide.has("locationMap")&&e.guide.has("secondMap"));
  e.guide(Jsoup.parse(title+map(5,"one")+map(210,"two")),"물고기 출현 시간 장소","물고기");
  check(!e.guide.has("secondMap"));
  System.out.println("PASS hemisphere ranges, conflicting locations and paired maps");
 }
}
