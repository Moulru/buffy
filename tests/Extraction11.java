package app.sidekick.guide;
import org.jsoup.Jsoup;
class Extraction11 {
 public static void main(String[] args)throws Exception {
  String item="<h3>추천 방어구</h3><figure><figcaption>달빛의 노래</figcaption></figure><p>달빛 3세트</p>";
  Evidence e=new Evidence();
  e.guide(Jsoup.parse(item),"시험 추천 장신구","시험");
  if(e.guide!=null)throw new AssertionError("wrong category");
  e.guide(Jsoup.parse(item.replace("달빛 3","별빛 3")),"시험 추천 방어구","시험");
  if(e.guide!=null)throw new AssertionError("different item");
  e.guide(Jsoup.parse(item),"시험 추천 방어구","시험");
  if(!"3".equals(e.guide.getString("count")))throw new AssertionError("count");
  String order="<table><thead><tr><th>스킬 순서</th></tr></thead><tbody><tr><td><img alt='빛'><strong>A</strong><img alt='그림자'><strong>B</strong><strong>B</strong><strong>A</strong></td></tr></tbody></table>";
  Evidence s=new Evidence();
  s.guide(Jsoup.parse(order.replace("스킬 순서","사용 빈도")),"시험 스킬 순서","시험");
  if(s.guide!=null)throw new AssertionError("wrong table");
  s.guide(Jsoup.parse(order),"시험 스킬 순서","시험");
  if(!"A".equals(s.guide.getJSONArray("steps").getJSONArray(0).getString(0))||!"B".equals(s.guide.getJSONArray("levels").getString(0)))throw new AssertionError("priority vs initial");
  System.out.println("PASS");
 }
}
