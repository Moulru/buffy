package app.sidekick.guide;
final class Cross {
 static String key(String s){return s.replaceAll("[^가-힣A-Za-z0-9]","");}
 static boolean near(String a,String b){
  a=java.text.Normalizer.normalize(key(a),java.text.Normalizer.Form.NFD);
  b=java.text.Normalizer.normalize(key(b),java.text.Normalizer.Form.NFD);
  int[] d=new int[b.length()+1];
  for(int j=0;j<d.length;j++)d[j]=j;
  for(int i=1;i<=a.length();i++){
   int prev=d[0]++;
   for(int j=1;j<d.length;j++){
    int old=d[j];
    d[j]=Math.min(prev+(a.charAt(i-1)==b.charAt(j-1)?0:1),1+Math.min(old,d[j-1]));
    prev=old;
   }
  }
  return d[b.length()]*2<=Math.max(a.length(),b.length());
 }
 static int context(Utterance.Clip audio,String prompt,int heat,String heard){
  int original=audio.minContext(prompt,heat);
  // Keep the full lead-in and window for brief introductions.
  return heard.isEmpty()||original!=512?original:320;
 }
 static boolean stop(char c){
  if(c<'가'||c>'힣')return false;
  int onset=(c-'가')/588;
  return onset==0||onset==1||onset==3||onset==4||onset==7||onset==8||(onset>=15&&onset<=17);
 }
 // A coda disagreement alone is weak evidence. Require a rounded vs
 // unrounded high back vowel discrepancy and confirmation after resampling.
 static boolean backVowels(int x,int y){
  int a=x/28%21,b=y/28%21;
  return (a==13&&b==18)||(a==18&&b==13);
 }
 static String select(String text,String heard,java.util.function.Supplier<String> secondView){
  if(heard.isEmpty()||text.isEmpty()||Utterance.broken(heard)||!near(text,heard))return text;
  // At a word boundary a following stop can be decoded as a coda.
  // Only use a full syllable emitted by the other model, anchored
  // on both sides. Do not change numbers or multiple boundaries.
  String[] w=text.split(" "),s=heard.split(" +");
  int fix=-1;
  String replacement="";
  for(int i=0;i+1<Math.min(w.length,s.length);i++){
   int n=w[i].length();
   if(n<3||n!=s[i].length()||!w[i].matches("[가-힣]+")||!s[i].matches("[가-힣]+"))break;
   if(w[i].equals(s[i]))continue;
   if(w[i+1].length()<2||!s[i+1].startsWith(w[i+1].substring(0,2)))break;
   int a=w[i].charAt(n-1)-44032,b=s[i].charAt(n-1)-44032;
   if(w[i].charAt(0)!=s[i].charAt(0)||a/588!=b/588||b%28!=0||!backVowels(a,b)||
      (a%28!=1&&a%28!=7&&a%28!=17)||!stop(w[i+1].charAt(0)))break;
   for(int j=1;j<n-1;j++){
    int x=w[i].charAt(j)-'가',y=s[i].charAt(j)-'가';
    if(x/588!=y/588||x%28!=y%28)return text;
   }
   if(fix>=0)return text;
   fix=i;
   replacement=w[i].substring(0,n-1)+s[i].charAt(n-1);
  }
  if(fix<0)return text;
  String check=secondView.get();
  if(Utterance.broken(check)||!near(check,heard))return text;
  String anchor=s[fix]+s[fix+1].substring(0,2);
  if(!key(check).contains(anchor))return text;
  w[fix]=replacement;
  return String.join(" ",w);
 }
}
