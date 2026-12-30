package app.sidekick.guide;
public class BuffyCheck {
 static void check(String raw,String other,double evidence,String want){
  int[] index={0};
  String got=BuffyModel.repair(raw,other,(name,closed)->index[0]++%2==0?evidence:0);
  if(!got.equals(want))throw new AssertionError(got);
 }
 public static void main(String[] args){
  check("지금 하늘섬이 빛하고 있어.","지금 하늘섬에 빚 하고 있어",3,"지금 하늘섬의 빚 하고 있어");
  check("지금 하늘섬이 빛하고 있어.","지금 하늘섬에 빚 하고 있어",0,"지금 하늘섬이 빛하고 있어.");
  check("지금 하늘섬이 빛하고 있어.","지금 다른섬에 빚 하고 있어",3,"지금 하늘섬이 빛하고 있어.");
  String funds="갑정무 2,400개로 모집 몇 번 할까.";
  String independent="갑전호후 2400개로 모집준비 몇 번 할까";
  String kept=BuffyModel.titleCheck(funds,independent,rate->"갑적무 2000개로 모집준비 몇 번 할까",
    (name,closed)->{throw new AssertionError("conflicting counts");});
  if(!kept.equals(funds))throw new AssertionError(kept);
  check("하늘 로라 바린 달빛.","하늘 로라 마린 달빛",0,"하늘 로라 바린 달빛.");
  check("하늘 로라 바린 달빛.","하늘 로라 마린 달빛",3,"하늘 로라 마린 달빛.");
  check("하늘 로라 바린 달빛.","하늘 로라 파린 달빛",3,"하늘 로라 바린 달빛.");
  String raw="오늘 구름가든 하고 있어.",other="오늘 구름 가든 하고 있 어";
  check(raw,other,3,"오늘 구름카든 하고 있어.");
  check(raw,other,2,raw);
  check(raw,other,Double.NaN,raw);
  check(raw,"다른 게임",20,raw);
  check(raw,"",20,raw);
  String count="금속판 12개 만들려며 제로 여러 개 필요해.";
  check(count,"금속판 13개 만들며 재료 몇 가지 필요해",9,count);
  check(count,"금속판 12개 만들며 재료 몇 가지 필요해",9,"금속판 12개 만들려면 재료 몇 개 필요해?");
  check("오늘은 파버 구슬하고 있어","오늘 에 파보 구슬 하고 어",4,"오늘 파보구슬 하고 있어");
  check("지금 안개 바다이 다고 있어","지금 앙개 바늘 다 있 어",10,"지금 안개 바다이 다고 있어");
  check("직을 모래 도고 있어.","지을 모래길도 하고 있 어",8,"지금 오래길도 하고 있어");
  String dropped="문을 서사마루 하고 있어.";
  String split="오늘 서수 사마루 하고 있 어";
  if(!BuffyModel.repair(dropped,split,(name,closed)->closed&&name.equals("서수사마루")?1:0).equals("오늘 서수사마루 하고 있어"))throw new AssertionError();
  check("요즘 은하리 하고 있어","요즘 은하리 하고 어",2,"요즘 은하리아 하고 있어");
  check("요즘 은하리 하고 있어","요즘 은하리 하고 어",Double.NaN,"요즘 은하리 하고 있어");
  check("요즘 은하리 하고 있어","요즘 은하리 2 하고 어",9,"요즘 은하리 하고 있어");
  check("구름즈라 채운랑 소나기","구름즈라 채운랑 소나기",4,"구름지랑 채운랑 소나기");
  check("마마 섬광 재사용 대기시간 몇 초야","마마 얼음 재사용 대기시간 몇 초야",9,"마마 섬광 재사용 대기시간 몇 초야");
  String list="게으름, 다람쥐, 겨울 숲.";
  String partialList="에으르 다람지 겨울 숲";
  check(list,partialList,4,"케으름, 다람쥐, 겨울 숲.");
  check(list,partialList,0,list);
  check(list+" 50",partialList,4,list+" 50");
  check(list," ",4,list);
  check("여름 가을 겨울 봄날"," ",4,"여름 가을 겨울 봄날");
  System.out.println("Buffy acoustic constraints PASS");
 }
}
