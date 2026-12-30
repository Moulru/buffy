package app.sidekick.guide;
final class Cross {
 // A weak aspirate on a short introduction can make Whisper attach
 // a stop to the title. Avoid both domain priming and intro padding.
 static String prompt(String prompt,String heard){
  if(Utterance.generic(prompt)&&phrase(heard))return "";
  return heard.matches("(?:오늘|요즘|지금) +[가-힣]{3,16} *[가-힣]혔어[.?!]?")?"":prompt;
 }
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
 static boolean phrase(String heard){
  return !heard.isEmpty()&&!heard.matches("^(지금|오늘|요즘).*");
 }
 // A generic prompt can echo on a list. Slow only this unhinted path,
 // leaving hinted audio, fallback retries and warm devices untouched.
 static short[] input(Utterance.Clip audio,String original,String terms,int heat,String heard){
  if(heat==0&&terms.isEmpty()&&Utterance.generic(original)&&phrase(heard)&&audio.pcm.length<=64000)
   return audio.slower();
  return audio.input(terms,heat);
 }
 static int context(Utterance.Clip audio,String prompt,int heat,String heard){
  if(heat==0&&phrase(heard)&&prompt.isEmpty()&&audio.pcm.length<=64000)return 288;
  int original=audio.minContext(prompt,heat);
  if(original==640&&key(heard).matches("[가-힣]{2,12}[0-9]{2,7}개면몇번.*"))return 384;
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
 // Compare just the title. A recognizer may attach the verb to the name
 // or include a different topic particle on the introductory adverb.
 private static final java.util.regex.Pattern INTRO=java.util.regex.Pattern.compile(
   "^((?:지금|오늘|요즘)(?:은)? +)([가-힣 ]{4,32}?)( *(?:하고 *있어|켰어|하는 *중이야)[.?!]?)$");
 // Restrict to close vowel pairs with a glide or rounding difference.
 private static boolean closeVowels(int x,int y){
  int a=x/28%21,b=y/28%21,lo=Math.min(a,b),hi=Math.max(a,b);
  return ((lo==0||lo==1||lo==4||lo==5)&&hi==lo+2)||(lo==8&&hi==12)||(lo==13&&hi==17)||
    (lo==17&&hi==18)||backVowels(x,y);
 }
 private static String introRepair(String text,String heard,java.util.function.Supplier<String> secondView){
  java.util.regex.Matcher w=INTRO.matcher(text),s=INTRO.matcher(heard);
  if(!w.matches()||!s.matches()||!key(w.group(3)).equals(key(s.group(3))))return text;
  String a=key(w.group(2)),b=key(s.group(2));
  if(a.length()<4||a.length()!=b.length()||a.equals(b))return text;
  int mismatch=-1;
  for(int i=0;i<a.length();i++){
   int x=a.charAt(i)-'가',y=b.charAt(i)-'가';
   if(x==y)continue;
   if(mismatch>=0||x/588!=y/588||x%28!=y%28||!closeVowels(x,y))return text;
   mismatch=i;
  }
  java.util.regex.Matcher check=INTRO.matcher(secondView.get());
  if(!check.matches()||!key(check.group(3)).equals(key(w.group(3)))||!key(check.group(2)).equals(b))return text;
  String title=w.group(2);
  int pos=0;
  for(int i=0;i<title.length();i++){
   if(title.charAt(i)==' ')continue;
   if(pos++!=mismatch)continue;
   return w.group(1)+title.substring(0,i)+b.charAt(mismatch)+title.substring(i+1)+" "+w.group(3).trim();
  }
  return text;
 }
 static boolean fusedLead(String text,String heard){
  return text.matches("(?:오늘|요즘|지금)[가-힣] +[가-힣]{2,12} *하고 *있어[.?!]?")&&
     "은는이가의".indexOf(text.charAt(2))<0&&key(text).equals(key(heard))&&heard.startsWith(text.substring(0,2)+" ");
 }
 static String select(String text,String heard,java.util.function.Supplier<String> secondView){
  if(heard.isEmpty()||text.isEmpty()||Utterance.broken(heard)||!near(text,heard))return text;
  // Only reconstruct the launch verb if both readings agree on every
  // preceding syllable and the raised-pitch pass confirms the boundary.
  if(text.matches("(?:오늘|지금|요즘) +[가-힣 ]{4,24}켓어[.?!]?")&&
     key(text).replaceFirst("켓어$","혔어").equals(key(heard))&&
     key(heard).equals(key(secondView.get())))
   return text.replaceFirst(" *켓어([.?!]?)$"," 켰어$1");
  // A syllable attached to an adverb may be the first syllable of
  // a short title. Require identical phonemes and two boundary votes.
  if(fusedLead(text,heard)){
   String check=secondView.get();
   if(check.startsWith(text.substring(0,2)+" ")&&key(text).equals(key(check)))
    return text.substring(0,2)+" "+text.substring(2,3)+text.substring(3).trim();
  }
  if(INTRO.matcher(text).matches())return introRepair(text,heard,secondView);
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
 static boolean mixedCount(String text){
  return text.matches("[가-힣]{2,8} +[1-9][0-9]?,000일(?:을|이|에)? +개로 +[가-힣]{2,8} +몇 *[번회].*");
 }
 static String confirmCount(String raw,String witness,String first,String second){
  if(!mixedCount(raw))return raw;
  java.util.regex.Pattern p=java.util.regex.Pattern.compile("([가-힣]{2,8}) +([1-9][0-9]{3,4}) *개로 +([가-힣]{2,8}) +몇 *[번회].*");
  java.util.regex.Matcher a=p.matcher(first),b=p.matcher(second);
  if(!a.matches()||!b.matches()||!a.group(2).equals(b.group(2)))return raw;
  String count=a.group(2),scale=raw.split(",")[0].split(" +")[1];
  if(!count.substring(0,count.length()-3).equals(scale))return raw;
  java.util.regex.Matcher w=java.util.regex.Pattern.compile("([가-힣]{2,8}) +([1-9][0-9]+)[가-힣 ]+").matcher(witness);
  if(!w.matches()||!count.startsWith(w.group(2))||w.group(2).length()<=scale.length())return raw;
  String action=raw.substring(raw.indexOf("개로 ")+3).trim().split(" ")[0];
  if(!action.equals(a.group(3))&&!action.equals(b.group(3)))return raw;
  String x=a.group(1).replaceFirst("[을를]$",""),y=b.group(1).replaceFirst("[을를]$","");
  String z=w.group(1);
  if(x.length()!=z.length()||y.length()!=z.length()||!near(x,z)||!near(y,z)||!near(z,raw.split(" ")[0]))return raw;
  // Keep the stop heard on the primary stream. Require its open form
  // on both retries, and an independently observed initial glide.
  String open=z.substring(0,z.length()-1)+(char)(z.charAt(z.length()-1)-(z.charAt(z.length()-1)-'가')%28);
  if(open.equals(z)||!x.substring(1).equals(open.substring(1))||!y.substring(1).equals(open.substring(1)))return raw;
  char u=z.charAt(0),v=x.charAt(0)==u?y.charAt(0):x.charAt(0);
  if(x.charAt(0)!=u&&y.charAt(0)!=u||u%28!=v%28||(u-'가')/588!=(v-'가')/588||
     (u-'가')/28%21!=4||(v-'가')/28%21!=14)return raw;
  return v+z.substring(1)+" "+count+raw.substring(raw.indexOf("개로 "));
 }
 // Require the other recognizer to agree on the question, including
 // every digit. Repetition alone never establishes a transcription.
 static String supportedCycle(String text,String heard){
  if(text.length()<24||text.length()>512||heard.length()>96||heard.isEmpty()||
     !Utterance.broken(text)||Utterance.broken(heard))return text;
  int n=text.indexOf(". ")+2;
  if(n<10||n>72||!text.regionMatches(0,text,n,n-1))return text;
  String part=text.substring(0,n-1),a=key(part),b=key(heard);
  if(!a.contains("몇")||!b.contains("몇")||Math.abs(a.length()-b.length())>2||
     !part.replaceAll("[^0-9]","").equals(heard.replaceAll("[^0-9]",""))||
     Utterance.broken(part)||!near(a,b))return text;
  int end=text.endsWith("\ufffd")?text.length()-1:text.length();
  for(int j=n;j<end;j++)if(text.charAt(j)!=text.charAt(j%n))return text;
  return part;
 }
}
