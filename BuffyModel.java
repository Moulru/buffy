package app.sidekick.guide;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Acoustic constraints generate spellings. The adapted LM can veto every edit. */
final class BuffyModel {
 interface Judge {
  double score(String name,boolean closed);
  default double compare(String candidate,String reference){
   return score(candidate,false)-score(reference,false);
  }
 }
 private static native double evaluate(String file,byte[] head,byte[] input,boolean closed);
 static double score(String file,byte[] head,String name,boolean closed){
  String line=closed?"추천 게임 목록: "+name+", ":"게임 제목: "+name;
  return evaluate(file,head,("게임: "+line).getBytes(StandardCharsets.UTF_8),closed);
 }
 private static int onset(char c){return (c-'가')/588;}
 private static int vowel(char c){return (c-'가')/28%21;}
 private static int tail(char c){return (c-'가')%28;}
 private static char last(String s){return s.charAt(s.length()-1);}
 private static String stem(String s){return s.substring(0,s.length()-1);}
 private static boolean close(int v,int w){
  int a=Math.min(v,w),b=Math.max(v,w);
  return a==4&&b==8||a==13&&b==18||a==1&&b==5;
 }
 private static final String TIME="(오늘|지금|요즘)";
 private static Matcher match(String pattern,String s){return Pattern.compile(pattern).matcher(s);}
 static String repair(String raw,String witness,Judge lm){
  if(raw.isEmpty()||witness.isEmpty()||raw.length()>80||witness.length()>100)return raw;
  if(raw.matches(".*[0-9].*"))return materials(raw,witness,lm);
  if((raw+" "+witness).matches(".*([0-9]|[영공일이삼사오육칠팔구십백천만]+ *(개|회|번|초|분|층|레벨|퍼센트)).*"))return raw;
  Matcher a=match(TIME+" +([가-힣]{4,10}) +하고 *있어[.?!]?",raw);
  Matcher b=match(TIME+" +([가-힣]{2,5}) +([가-힣]{2,6}) +하고 *있 *어[.?!]?",witness);
  if(a.matches()&&b.matches()&&a.group(1).equals(b.group(1))&&a.group(2).equals(b.group(2)+b.group(3))){
   // Nasal followed by an unaspirated stop at an independent word boundary.
   int c=tail(last(b.group(2)));
   char first=b.group(3).charAt(0);
   int o=onset(first),next=o==0?15:o==3?16:o==7?17:-1;
   if((c==4||c==16||c==21)&&next>0){
    String name=b.group(2)+(char)(first+(next-o)*588)+b.group(3).substring(1);
    if(lm.compare(name,a.group(2))>2)return raw.substring(0,a.start(2))+name+raw.substring(a.end(2));
   }
  }
  a=match(TIME+" +([가-힣]{2,6}) +([가-힣]{3,7}) +다고 *있어[.?!]?",raw);
  b=match(TIME+" +([가-힣]{2,6}) +([가-힣]{2,6}) +다 *있 *어[.?!]?",witness);
  if(a.matches()&&b.matches()&&a.group(1).equals(b.group(1))){
   String x=a.group(2),y=b.group(2),z=a.group(3),w=b.group(3);
   char end=last(z);
   // Transfer the audible liquid coda to the unclosed vowel. Verify both words jointly.
   if(!x.equals(y)&&x.substring(1).equals(y.substring(1))&&
      (x.charAt(0)-'가')/28==(y.charAt(0)-'가')/28&&z.startsWith(w.substring(0,2))&&
      tail(last(w))==8&&onset(end)==11&&tail(end)==0){
    String label=stem(z)+(char)(end+8);
    double margin=lm.compare(x+" "+label+" 공략",y+" "+label+" 공략");
    String head=margin>0?x:y;
    if(Math.abs(margin)>2&&lm.compare(head+" "+label+" 공략",x+" "+z+" 공략")>=-5)
     return a.group(1)+" "+head+" "+label+" 하고 있어";
   }
  }
  a=match(TIME+"(?:은|는) +([가-힣]{2,6}) +([가-힣]{2,6})하고 있어[.?!]?",raw);
  b=match(TIME+" +(?:에|은|는) +([가-힣]{2,6}) +([가-힣]{2,6}) +하고 *(?:있 *)?어[.?!]?",witness);
  if(a.matches()&&b.matches()&&a.group(1).equals(b.group(1))&&a.group(3).equals(b.group(3))){
   String x=a.group(2),y=b.group(2),z=a.group(3);
   char u=last(x),v=last(y);
   if(stem(x).equals(stem(y))&&onset(u)==onset(v)&&tail(u)==tail(v)&&close(vowel(u),vowel(v))&&
      lm.compare(y+z,x+z)>2)return a.group(1)+" "+y+z+" 하고 있어";
  }
  // A nasal from the time adverb may surface twice. Require matching prefix
  // and final onset before testing its removal against both original spans.
  a=match("([가-힣]{2}) +([가-힣]{2,5}) +([가-힣]{1,3})고 있어[.?!]?",raw);
  b=match("([지요][가-힣]) +([가-힣]{4,8}) +하고 *있 *어",witness);
  if(a.matches()&&b.matches()){
   char anchor=b.group(1).charAt(0),start=a.group(1).charAt(0);
   String x=b.group(2);
   char first=x.charAt(0);
   if(onset(anchor)==onset(start)&&vowel(anchor)==vowel(start)&&x.startsWith(a.group(2))&&
      onset(first)==6&&tail(first)==0&&onset(last(a.group(3)))==onset(last(x))){
    String option=(char)(first+(11-6)*588)+x.substring(1);
    if(lm.compare(option,x)>2&&lm.compare(option,a.group(2)+a.group(3))>2)
     return (anchor=='지'?"지금":"요즘")+" "+option+" 하고 있어";
   }
  }
  return boundary(raw,witness,lm);
 }
 private static char syllable(int onset,int vowel,int tail){
  return (char)('가'+588*onset+28*vowel+tail);
 }
 private static String winner(Judge lm,boolean closed,String... forms){
  double top=Double.NEGATIVE_INFINITY,next=top;
  String label=null;
  for(String name:new java.util.LinkedHashSet<String>(java.util.Arrays.asList(forms))){
   double score=lm.score(name,closed);
   if(!Double.isFinite(score))return null;
   if(score>top){next=top;top=score;label=name;}
   else if(score>next)next=score;
  }
  return Double.isFinite(next)&&top-next>(closed?.5:2)?label:null;
 }
 private static String boundary(String raw,String witness,Judge lm){
  // A lateral onset in one path supports an extra vowel before a final liquid.
  Matcher a=match(TIME+" +([가-힣]{3,8}) +하고 있어[.?!]?",raw);
  Matcher b=match(TIME+" +([가-힣]+) +([가-힣]+) +라고 *있 *어",witness);
  if(a.matches()&&b.matches()&&a.group(1).equals(b.group(1))&&a.group(2).equals(b.group(2)+b.group(3))){
   String word=a.group(2);
   char end=last(word);
   int v=vowel(end);
   if(tail(end)==8&&(v==8||v==13||v==4)){
    String base=stem(word)+syllable(onset(end),v,0);
    String name=winner(lm,true,word,base+syllable(11,8,8),base+syllable(11,13,8),base+syllable(11,4,8));
    if(name!=null&&!name.equals(word))return a.group(1)+" "+name+" 하고 있어";
   }
  }
  // Restore a collapsed pair of fricatives only when the second path separates them.
  a=match("([가-힣]{2}) +([가-힣]{4,9}) +하고 있어[.?!]?",raw);
  b=match(TIME+" +([가-힣]{2,5}) +([가-힣]{3,6}) +하고 *있 *어",witness);
  if(a.matches()&&b.matches()&&last(a.group(1))%588==last(b.group(1))%588&&a.group(2).endsWith(b.group(3))){
   String word=a.group(2),left=b.group(2),right=b.group(3);
   String lead=word.substring(0,word.length()-right.length());
   char u=last(left),v=right.charAt(0);
   if(lead.length()+1==left.length()&&stem(lead).equals(stem(stem(left)))&&
      onset(last(lead))==onset(last(stem(left)))&&onset(u)==onset(v)&&
      (onset(u)==9||onset(u)==10)&&tail(u)==0&&tail(v)==0){
    String name=winner(lm,true,word,left+right,lead+u+right,lead+v+right);
    if(name!=null&&!name.equals(word))return b.group(1)+" "+name+" 하고 있어";
   }
  }
  // A weak aspirate after a nasal may be silent or heard as another nasal.
  a=match(TIME+" +([가-힣]{2,4}) +([가-힣]{2,6})하고 있어[.?!]?",raw);
  b=match(TIME+" +([가-힣]{2,4}) +([가-힣]{2,6}) +나고 *있 *어",witness);
  if(a.matches()&&b.matches()&&a.group(1).equals(b.group(1))&&tail(last(a.group(1)))==16){
   String x=a.group(2),y=b.group(2),z=a.group(3),w=b.group(3);
   char u=x.charAt(0),v=y.charAt(0);
   if(stem(z).equals(stem(w))&&stem(x).substring(1).equals(stem(y).substring(1))&&
      onset(u)==11&&onset(v)==6&&vowel(u)==vowel(v)&&tail(u)==0&&tail(v)==19&&
      onset(x.charAt(1))==9&&onset(last(z))==onset(last(w))&&vowel(last(z))==vowel(last(w))){
    String[] forms=new String[6];
    int n=0;
    for(int i:new int[]{11,6,18})for(int c:new int[]{0,19})
     forms[n++]=syllable(i,vowel(u),c)+x.substring(1)+z;
    String name=winner(lm,false,forms);
    if(name!=null&&!name.equals(x+z))return a.group(1)+" "+name+" 하고 있어";
   }
  }
  return raw;
 }
 private static String materials(String raw,String witness,Judge lm){
  String prefix="([가-힣]{2,10}) *([1-9][0-9]{0,2}) *개 *(만들|제작하|조합하)";
  Matcher a=match(prefix+"려며 +([가-힣]{2}) +[가-힣 ]{1,10} +필요해[.?!]?",raw);
  Matcher b=match(prefix+"(?:려)?며(?:ㄴ)?(재료)몇[가-힣]{1,5}필요해",witness.replace(" ",""));
  if(!a.matches()||!b.matches())return raw;
  for(int k=1;k<=3;k++)if(!a.group(k).equals(b.group(k)))return raw;
  for(int j=0;j<2;j++)if(onset(a.group(4).charAt(j))!=onset(b.group(4).charAt(j)))return raw;
  String lead=a.group(1)+" "+a.group(3)+" ";
  return lm.compare(lead+b.group(4),lead+a.group(4))>2?
   raw.substring(0,a.end(3))+"려면 "+b.group(4)+" 몇 개 필요해?":raw;
 }
}
