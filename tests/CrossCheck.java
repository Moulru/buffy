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
  String first="사나묵 가이드",second="사나므 가이드";
  if(!second.equals(Cross.select(first,second,()->second)))throw new AssertionError("confirmed");
  if(!first.equals(Cross.select(first,second,()->first)))throw new AssertionError("veto");
  System.out.println("PASS independent acoustic boundary checks");
 }
}
