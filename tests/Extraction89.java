package app.sidekick.guide;
class Extraction89 {
 public static void main(String[] args)throws Exception{
  String q="연습총 기본 탄창 장탄수";
  String html="<title>연습총(시험작)</title><h1>연습총(시험작)</h1><p>다른 총 기본 장탄수 60발</p>"+
    "<table><tr><td>장탄수 사용 탄약<td>21/35[다른 판](32 / 43) 9mm<tr><td>기본 장탄수가 21발</table>";
  org.json.JSONObject g=Extraction50.read(html,"a",q).facts.guide;
  if(g==null||g.getJSONArray("capacity").length()!=1||g.getJSONArray("capacity").getInt(0)!=21)
   throw new AssertionError("unmodified capacity");
  for(String other:new String[]{html.replace("21/","35/"),html.replace("기본","확장"),
      html.replace("시험작","시험작 2"),html.replace("21발","21발 기본 장탄수 24발")})
   if(Extraction50.read(other,"a",q).facts.guide!=null)throw new AssertionError("ambiguous");
  if(Extraction50.read(html,"a",q.replace("기본","대용량")).facts.guide!=null)
   throw new AssertionError("wrong tier");
  System.out.println("PASS base capacity cross-check");
 }
}
