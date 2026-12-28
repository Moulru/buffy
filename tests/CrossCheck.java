package app.sidekick.guide;

public class CrossCheck {
 static void keep(String first,String second){
  if(!first.equals(Cross.select(first,second,()->second)))throw new AssertionError(first);
 }
 public static void main(String[] args){
  keep("붉은색 가면","붉은새 가면");
  keep("마법석 강화","마법서 강화");
  keep("별바람 2층","별바람 3층");
  keep("새로운 이름","");
  keep("","새로운 이름");
  keep("북두성 가방","전혀 다른 말");
  String joined="지금 구름나라켓어.", weak="지금 구름나라혔어";
  if(!Cross.prompt("목록",weak).isEmpty()||!Cross.prompt("목록","").equals("목록"))
   throw new AssertionError("unbiased launch");
  if(!Cross.select(joined,weak,()->weak).equals("지금 구름나라 켰어."))throw new AssertionError("launch");
  if(!Cross.select(joined,weak,()->joined).equals(joined))throw new AssertionError("launch veto");
  keep(joined,"지금 구름나비혔어");
  keep("오늘 노을나라 2켓어","오늘 노을나라 2혔어");
  keep("오늘 열쇠가 박혔어","오늘 열쇠가 박혔어");
  String lead="지금도 구별하고 있어.",split="지금 도구별하고 있어";
  if(!Cross.select(lead,split,()->split).equals("지금 도구별하고 있어."))throw new AssertionError("boundary");
  if(!Cross.select(lead,split,()->lead).equals(lead))throw new AssertionError("veto");
  keep("오늘은 구별하고 있어","오늘 은구별하고 있어");
  keep("지금도 구별하고 있어","지금 도구벌하고 있어");
  Utterance.Clip clip=new Utterance.Clip(new short[61000],0);
  String domain=clip.prompt("");
  if(Cross.context(clip,domain,0,"구슬 700개면 몇 번 가능해")!=384||
     Cross.context(clip,domain,0,"")!=640||Cross.context(clip,domain,2,"구슬 700개면 몇 번 가능해")!=320)
   throw new AssertionError("numeric context");
  String raw="지금 하늘 도로하고 있어.";
  String other="지금은 하늘됴로 하고 있어";
  String checked="지금 하늘됴로 하고 있어";
  if(!"지금 하늘 됴로 하고 있어.".equals(Cross.select(raw,other,()->checked)))throw new AssertionError("intro");
  if(!raw.equals(Cross.select(raw,other,()->raw)))throw new AssertionError("unstable");
  if(!raw.equals(Cross.select(raw,other,()->"지금 하늘됴로 켰어")))throw new AssertionError("verb");
  keep(raw,"지금 하늘다로 하고 있어");
  keep("오늘 푸른 야산 켰어","오늘 푸른 어산 켰어");
  keep(raw,"지금 하늘툐로 하고 있어");
  keep("오늘 새별 2 켰어","오늘 새별 3 켰어");
  String first="사나묵 가이드",second="사나므 가이드";
  if(!second.equals(Cross.select(first,second,()->second)))throw new AssertionError("confirmed");
  if(!first.equals(Cross.select(first,second,()->first)))throw new AssertionError("veto");
  System.out.println("PASS independent acoustic boundary checks");
 }
}
