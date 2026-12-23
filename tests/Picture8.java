package app.sidekick.guide;
class Picture8{
 public static void main(String[] a){
  try{Web.Blob b=Web.load(a[0],true);System.out.println(b.mime);System.out.write(b.bytes);System.out.flush();System.exit(0);}catch(Exception ignored){System.exit(1);}
 }}
