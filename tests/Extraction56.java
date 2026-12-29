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
  String variants=alt.replace("가루B","푸른 보석 종류").replace("가루","노란 보석 종류");
  variants=variants.replace("</span></span>", "</span>"+option.replace("가루","붉은 보석 종류")+"</span>");
  String row="<table><tr><td>아무 <a title='종류'>종류</a></td><td>"+grid.replace(slot+slot,variants)+"</td></tr></table>";
  check(e.craftingGrid(Jsoup.parse(row),"결과물")&&e.guide.toString().contains("종류"));
  check(!e.craftingGrid(Jsoup.parse(row.replace("아무","특정")),"결과물"));
  String mixed=row.replace("종류</a></td>","종류</a>&nbsp;+<br><a title='재료'>재료</a></td>").replace(variants,variants+slot);
  check(e.craftingGrid(Jsoup.parse(mixed),"결과물")&&e.guide.getJSONArray("catalog").length()==2);
  check(!e.craftingGrid(Jsoup.parse(mixed.replace(variants+slot,variants)),"결과물"));
  check(!e.craftingGrid(Jsoup.parse(mixed.replace("아무","지정")),"결과물"));
  String card="<title>도구 제작법 – 재료 | Demo</title><meta name=description content='Demo에서 도구 제작 방법: 3× 재료.'>"
   +"<h1>도구</h1><div>재료</div><div><a title=재료>재료 × 3</a></div>";
  check(Evidence.singleMaterial(Jsoup.parse(card),"가상","demo","도구")!=null);
  check(Evidence.singleMaterial(Jsoup.parse(card),"가상","demo2","도구")==null);
  check(Evidence.singleMaterial(Jsoup.parse(card.replace("× 3","× 4")),"가상","demo","도구")==null);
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
  String colored=layout.replaceFirst("재료","목재");
  check(e.craftingGrid(Jsoup.parse(colored),"결과물"));
  check("[1,0,2,0,2,0,2,0,2]".equals(e.guide.getJSONArray("slotIds").toString()));
  check(e.craftingGrid(Jsoup.parse(colored.replace("mcui-input","'mcui-input shapeless'")),"결과물"));
  check(!e.guide.has("slotIds"));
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
