package app.sidekick.guide;
import org.jsoup.Jsoup;
class Scene7{
 public static void main(String[] args)throws Exception{
  boolean map=args[0].equals("map");
  String key=map?"Flit":"Lina";
  String doc="<title>"+key+" - Demo</title><article><h1>"+key+"</h1><img alt='"+key+"' src='/portrait.png'>"+(map?"<h2>Habitat</h2><p>Flit can only be found on the north shore of Lake Gray at night.</p><figure><img alt='Flit habitat map' src='/map.png'></figure>":"<h2>Recommended equipment</h2><p>Equip Lina with a silver bow and two storm rings for increased ranged damage.</p><img alt='Silver Bow' src='/bow.png'><img alt='Storm Ring' src='/ring.png'>")+"</article>";
  System.out.println(Research.article(Jsoup.parse(doc,"https://demo.example.org/"),"Demo",key,map?"서식지":"장비 세팅",false).result());
 }}
