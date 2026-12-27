package app.sidekick.guide;

class Extraction63 {
 static void check(String text,String expected){
  if(!Research.recoveryRule(text,"연습 기력").equals(expected))throw new AssertionError(text);
 }
 public static void main(String[] args){
  check("연습 기력은 7분마다 1씩 회복되며, 최대 150개까지 저장됩니다.","7:150");
  check("연습 기력은 9분마다 1, 하루 160이 회복됩니다. 최대치는 90에서 120을 거쳐 2.1 버전부터 220입니다.","9:220");
  check("연습 기력은 최대 250, 5분마다 1씩 회복됩니다.","5:250");
  check("예비 연습 기력은 7분마다 1씩 회복되며, 최대 150개까지 저장됩니다.","");
  check("연습 기력은 7분마다 1씩 회복되며, 하루 최대 205개를 얻습니다.","");
  check("연습 기력은 7분마다 10씩 회복되며, 최대 150입니다.","");
  check("연습 기력은 7분마다 1씩 회복되며, 최대 150에서 증가합니다.","");
  String current="연습 기력은 최대 250, 5분마다 1씩 회복됩니다.";
  check(current+current,"5:250");
  check(current+current.replace("250","230"),"");
  check(current+current.replace("5분","8분"),"");
  System.out.println("PASS resource intervals, historic limits and overflow exclusions");
 }
}
