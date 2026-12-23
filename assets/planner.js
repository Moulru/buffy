function planner(title,history,input){
 return promptFor('Game intent router. 다음 문장을 분류하세요. 분류 목록: 게임 시작, 화제(검색 전 관심 대상), 위치, 보상, 제작, 세팅, 전투, 비교, 공략, 잡담. 한 단어만 답하세요.',(title?'게임: '+title+'\n':'')+(history?'앞 대화: '+history+'\n':'')+'문장: '+input)+'분류:'
}
function genrePrompt(title,context){
 return promptFor('What is the most specific video game genre? Choose from RPG, Action, Strategy (also automation and simulation), Shooter, Survival (also crafting), Cards, General.','Game title: '+title+'\nContext: '+context)+'Genre:'
}
function titlePrompt(input){
 return promptFor('Extract the video game title being played from the Korean sentence. Copy name exactly. If none output 0.',input)
}
const genres={
 Survival:['생존 · 제작','trees','blocks'],
 Strategy:['전략 · 시뮬레이션','layers','matrix'],
 RPG:['롤플레잉','gem','matrix'],
 Action:['액션','swords','steps'],
 Cards:['카드 · 덱빌딩','layers','blocks'],
 Shooter:['슈터','crosshair','blocks'],
 General:['종합 가이드','book-open','steps']
}
const views={map:['map-pin','위치','route'],loot:['gem','보상','matrix'],craft:['egg','제작','matrix'],build:['shield','세팅','blocks'],boss:['swords','전투','steps'],compare:['layers','비교','blocks'],guide:['book-open','자료','']}
const labels={위치:'map',보상:'loot',제작:'craft',세팅:'build',전투:'boss',비교:'compare',공략:'guide'}
let profiles=JSON.parse(localStorage.profiles6||'{}')
function profile(i){return profiles[i]||'General'}
function updateGenre(i,g){
 if(!Object.hasOwnProperty.call(genres,g))return
 profiles[i]=g;localStorage.profiles6=JSON.stringify(profiles)
 if(game===i){list();if(!current)$('tag').innerHTML=I(genres[g][1])+genres[g][0]}
}
function layout(c){
 const g=genres[c.genre]||genres.General,v=views[c.view]||views.guide
 const mode=v[2]||g[2]
 let el=$('results');el.dataset.mode=mode
 $('tag').innerHTML=I(v[0])+esc(g[0])+(g[0].split(' · ').includes(v[1])?'':' · '+v[1])
 if(!c.rows)return
}
function evidence(c,name,value,url,n,parent){
 let b=document.createElement('button');b.className='entry'
 let code=($('results').dataset.mode==='route'?I('map-pin'):String(n+1).padStart(2,'0'))
 b.innerHTML='<em>'+code+'</em><div><b>'+esc(name)+'</b><span>'+esc(value)+'</span>'+(c.domains>1?'<small>'+esc(new URL(url).hostname)+'</small>':'')+'</div>'+I('external-link')
 b.onclick=()=>{
  Device.open(url)
 };parent.appendChild(b)
}

function genreFromSources(p){
 if(p.facts?.point&&p.rows.some(r=>/생존|거점|포획|서바이벌/.test(r[1]))&&profile(game)==='Survival')return 'Survival'
 const text=[p.context,...p.rows.flatMap(r=>r.slice(0,2)),...(p.table||[]).flat(),...(p.photos||[]).map(a=>a[1])].join(' ')
 const clues={
 RPG:[/롤플레잉|\brpg\b/i,/캐릭터|character/i,/파티|party/i,/스킬|패시브|skill/i,/장비|무기|equipment/i,/레벨|강화|세트|level/i],
 Survival:[/생존|survival/i,/허기|hunger/i,/채집|harvest/i,/거점|base building/i,/제작|crafting/i],
 Strategy:[/전략|strategy/i,/생산량|production/i,/연구소|research tree/i,/건설|construction/i],
 Cards:[/덱|deck/i,/카드|card/i,/드로우|draw/i,/코스트|mana cost/i],
 Shooter:[/슈터|shooter/i,/총기|rifle/i,/반동|recoil/i,/탄약|ammo/i]}
 const ranks=Object.entries(clues).map(([k,a])=>[k,a.filter(r=>r.test(text)).length]).sort((a,b)=>b[1]-a[1])
 return ranks[0][1]>=3&&ranks[0][1]>ranks[1][1]?ranks[0][0]:''
}
