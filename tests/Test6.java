package app.sidekick.guide;
import org.json.JSONObject;
class Test6{
 public static void main(String[] a)throws Exception{
  try{
   Research.Page p=Research.query(a[0],a[1],a[2],"");
   System.out.println(p==null?"null":p.result());
   if(p!=null&&a.length>3&&a[a.length-1].equals("--details")){
    JSONObject extra=null;try{extra=Followup.details(p,a[0],a[2]);}catch(Exception ignored){}
    System.out.println(extra==null?"null":extra);
    System.out.println(Followup.cover(p,a[0]));
   }
  }finally{System.exit(0);}
 }
}
