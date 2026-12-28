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
