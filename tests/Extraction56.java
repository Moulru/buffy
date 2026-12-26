package app.sidekick.guide;
import org.jsoup.Jsoup;

class Extraction56 {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String slot="<span class=invslot><a title='재료'><img></a></span>";
  String grid="<div class=mcui-Crafting_Table><div class=mcui-input>"+slot+slot+
   "</div><div class=mcui-output><span title='결과물'><img></span>4</div></div>";
  Evidence e=new Evidence();
  check(!e.craftingGrid(Jsoup.parse(grid),"다른 물건"));
  check(!e.craftingGrid(Jsoup.parse(grid.replace("<img>","<img><img>")),"결과물"));
  check(e.craftingGrid(Jsoup.parse(grid),"결과물"));
  check(e.guide.getInt("yieldCount")==4&&e.guide.toString().contains("2개"));
  String option="<span class=invslot-item><a title='가루'><img></a></span>";
  String alt="<span class='invslot animated'>"+option+option.replace("가루","가루B")+"</span>";
  check(e.craftingGrid(Jsoup.parse(grid.replace(slot+slot,alt+slot)),"결과물"));
  check(e.guide.toString().contains("가루 또는 가루B"));
  String eq="<table><tr><th>조합법</th></tr><tr><td>파일:가루.png 2개 + 끈 1개 = 결과물 3개</td></tr></table>";
  check(e.recipeEquation(Jsoup.parse(eq),"결과물")&&e.guide.getInt("yieldCount")==3);
  check(!e.recipeEquation(Jsoup.parse(eq+eq),"결과물"));
  check(!e.recipeEquation(Jsoup.parse(eq.replace("끈","가루")),"결과물"));
  check(!e.recipeEquation(Jsoup.parse(eq.replace("3개","0개")),"결과물"));
  check(!e.recipeEquation(Jsoup.parse(eq),"다른 물건"));
  String empty="<span class=invslot></span>";
  String layout=grid.replace(slot+slot,slot+empty+slot+empty+slot+empty+slot+empty+slot);
  check(e.craftingGrid(Jsoup.parse(layout),"결과물"));
  check(e.guide.getJSONArray("grid").length()==9&&!e.guide.getJSONArray("grid").getBoolean(1));
  String box="<table id=infoboxtable><tr><th id=infoboxheader>결과물<tr><td id=infoboxsection>제작"+
   "<tr><td id=infoboxsection>제작법 입수처<td id=infoboxdetail>상점"+
   "<tr><td id=infoboxsection>재료<td id=infoboxdetail><span class=nametemplate><a title='돌'>돌</a> (4)</span></table>";
  check(e.craftingBox(Jsoup.parse(box),"결과물")&&e.guide.toString().contains("4개")&&!e.guide.has("yieldCount"));
  check(!e.craftingBox(Jsoup.parse(box),"다른 물건"));
  check(!e.craftingBox(Jsoup.parse(box.replace(">제작<",">사용<")),"결과물"));
  check(!e.craftingBox(Jsoup.parse(box.replace("(4)","(4) 또는 (5)")),"결과물"));
  check(!e.craftingBox(Jsoup.parse(box+box),"결과물"));
  String html="<title>결과물 | 시험 Database</title><section class=recipe-contents>"+
   "<header><a class=recipe-part>결과물×3</a></header><div class=recipe-requirements><a>공방</a></div>"+
   "<ul class=recipe-ingredients><li>재료×2<details>대체품×2</details></li><li>목재×4</li></ul></section>";
  e=new Evidence();
  e.catalog(Jsoup.parse(html),"시험","","결과물",false);
  check(e.guide.getInt("yieldCount")==3&&!e.guide.toString().contains("대체품"));
  System.out.println("PASS crafting grids, output count and alternate materials");
 }
}
