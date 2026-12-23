package app.sidekick.guide;
import org.jsoup.Jsoup;
import org.json.JSONObject;

class Extraction17 {
 static JSONObject read(String name,String query,String body)throws Exception {
  Evidence e=new Evidence();
  e.unlockInfo(Jsoup.parse("<title>"+name+" 장치</title><p>"+body+"</p>"),"시험작","장치",query);
  return e.guide;
 }
 public static void main(String[] args)throws Exception {
  String q="장치 4레벨 해금 조건";
  String s="1호점 장치 2~3랭크 모듈 LV1은 Normal 1-2·2-2, 4~6랭크용 LV2는 3-2·4-2·5-2의 최초 클리어 보상";
  String result=read("시험작",q,s).toString();
  if(!result.contains("Normal 3-2")||!result.contains("Normal 4-2")||!result.contains("LV2"))throw new AssertionError(result);
  if(read("시험작",q,s.replace("·4-2",""))!=null||read("시험작 2",q,s)!=null||read("시험작",q,s.replace("Normal",""))!=null)throw new AssertionError("unverified stage");
  String h="장치 필요 체력",line="장치를 얻으려면 체력이 8칸 필요해요. 임시 하트는 포함되지 않습니다.";
  String info=read("시험작",h,line).toString();
  if(!info.contains("8칸")||!info.contains("임시 하트")||read("시험작",h,line+" 장치를 얻으려면 체력이 9칸 필요합니다.")!=null||read("시험작",h,line.replace("장치","도구"))!=null)throw new AssertionError(info);
  System.out.println("PASS");
 }
}
