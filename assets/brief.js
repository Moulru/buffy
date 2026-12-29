const intents={
 map:/서식|위치|지역|출현|발견|분포|habitat|location|found|spawn|appears|located|where|生息|分布|出现/i,
 build:/장비|세팅|무기|추천|편성|armor|weapon|equipment|loadout|equip|gear|build|relic|artifact|装備|配装/i,
 craft:/제작|재료|recipe|ingredient|craft|material|製作/i,
 loot:/드[롭랍]|확률|보상|loot|reward|drop|%|掉落/i,
 boss:/약점|공략|패턴|weak|attack|phase|strategy/i
}
function excerpts(c){
 const r=intents[c.view], lines=[]
 for(const [index,[label,value,url]] of c.rows.entries()){
  const parts=value.split(/(?<=[.!?。])\s+/)
  for(const part of parts.slice(0,5)){
   if(/이번 글|알아보겠|살펴보겠|참고하|보시기 바랍니다|바로가기|포스팅|in this (guide|article)|read more/i.test(part))continue
   const matches=(c.table||[]).slice(1).some(row=>row.slice(1).some(x=>x.length>=3&&part.includes(x)))
   const priority=(matches?14:0)+(c.view==='build'&&/\d+\s*세트|장착|착용|equipped/i.test(part)?5:0)+(/추천합니다|권장합니다|recommend/i.test(part)?4:0)
   const score=priority+(c.pick===index?15:0)+(r?.test(label)?3:0)+(r?.test(part)?6:0)+(digest(part).includes(digest(c.subject||c.q))?1:0)
   lines.push({label,part,url,score})
  }
 }
 return lines.sort((a,b)=>b.score-a.score).filter((l,i,a)=>i===0||l.score>=3&&l.score>=a[0].score-3)
}
function briefInput(c){
 const lines=excerpts(c), first=lines[0]
 if(!first)return null
 let fields=[],tokens=[]
 const field=(key,val)=>{if(val&&val.length<=50&&!fields.some(f=>f[1]===val)&&fields.length<3)fields.push([key,val])}
 const short={map:'위치',build:'장비',craft:'재료',loot:'보상',boss:'전투'}[c.view]||'핵심'
 const selected=lines.slice(0,4)
 for(const l of selected){
  if(l.part.length<45&&l.score>=3&&!/[.!?]$/.test(l.part)){
   if(c.view==='loot'&&l.part.includes('%'))field(l.label,l.part)
   else if(c.view==='build'||c.view==='map'||c.view==='craft')field(short,l.part)
  }
 }
 let src=first.part
 if(src.length<50&&selected.length>1)src=selected.map(l=>l.label+': '+l.part).join(' / ')
 else if(src.length<50)src=first.label+': '+src
 if(c.view==='map'){
  const loc=src.match(/\b(?:found|located|spawns?)\s+(?:primarily |mainly )?(?:around|in|near|at) (?:the )?([A-Z][\w'-]*(?: [A-Z][\w'-]*){0,4})/)
  if(loc)field('주요 지역',loc[1])
 }
 const token=x=>{let i=tokens.indexOf(x);if(i<0)i=tokens.push(x)-1;return 'X'+(i+1)}
 src=src.slice(0,420)
 if(c.view==='build'&&c.subject&&src.includes(c.subject))src=src.replace(c.subject,token(c.subject))
 if(c.view==='build')src=src.replace(/\b(with|equip|use) ([^.,;]{2,90}?)(?= for | to |[.,;]|$)/ig,(all,verb,items)=>{
   if(verb.toLowerCase()==='equip'&&/ with /i.test(items))return all
   return verb+' '+items.split(/ and /i).map(x=>{x=x.replace(/^(a|an|the) /i,'');field('장비',x);return token(x)}).join(' and ')
 })
 if(c.view==='build')src=src.replace(/\bwith ([^.,;]{2,90}?)(?= for | to |[.,;]|$)/ig,(a,x)=>'with '+x.split(/ and /i).map(v=>{if(/^X\d+$/.test(v))return v;v=v.replace(/^(a|an|the) /i,'');field('장비',v);return token(v)}).join(' and '))
 src=src.replace(/\b[A-Z][a-zA-Z'-]+(?: [A-Z][a-zA-Z'-]+){0,4}\b/g,x=>{
  if(/^(The|In|Equip|Use|Location|Habitat|Recommended|Weapon|This|It|They|When|You|Can|Found|Build|At|For|From|Only|To|On|After|Best|Each)$/.test(x))return x
  if(/^(Equip|Use|The) /.test(x))return x.split(' ')[0]+' '+token(x.slice(x.indexOf(' ')+1))
  if(x.includes(' ')||digest(x).startsWith(digest(c.subject||c.q)))return token(x)
  return x
 })
 return {src,fields,tokens,first}
}
function decodeBrief(a,b){
 let invalid=false
 let out=a.replace(/X\s*(\d+)/gi,(_,i)=>{if(!b.tokens[i-1])invalid=true;return b.tokens[i-1]||''}).replace(/^(한국어 번역|위치|서식지|답변|번역)\s*[:：]\s*/,'').trim()
 const nums=x=>x.match(/\d+(?:[.,]\d+)*%?/g)||[]
 if(invalid||!/[가-힣]{2}/.test(out)||/[\u4e00-\u9fff]|https?:|[<>]|�/.test(out)||out.length>185||nums(out).some(n=>!nums(b.src.replace(/X\d+/g,'')+' '+b.tokens.join(' ')).includes(n)))return ''
 if(b.tokens.length&&!b.tokens.some(t=>out.includes(t)))return ''
 if(!/[.!?。다요임음]$/.test(out)&&out.length>75)return ''
 if(b.fields.some(([,v])=>b.tokens.includes(v)&&!out.includes(v)))return ''
 if(b.first.score>=3&&b.tokens.length>1&&b.tokens.slice(1).every(t=>!out.includes(t)))return ''
 return out
}
function summarize(c){
 if(c?.facts?.guide||c?.facts?.ingredients?.length||c?.facts?.conditions?.length||c?.facts?.rates?.length||!c?.rows?.length||c.busy||c.legacy||c.brief||c.failed||routing||callback||!ready()||current!==c)return
 const b=briefInput(c);if(!b)return
 const n=seq
 if(c.pick==null&&b.first.score<3&&c.rows.length>1){
  agentLabel('질문에 맞는 근거 선별 중')
  return think(rankPrompt(names[game],c.q,c.rows),10,answer=>{
   if(n!==seq||current!==c)return
   const pick=Number(answer.match(/^[1-6](?=\s*(?:,|$))/)?.[0])-1
   c.pick=pick>=0&&pick<c.rows.length?pick:-1
   if(c.pick<0&&intents[c.view]){c.failed=true;idle();render(c,'');return}
   summarize(c)
  })
 }
 if(/[가-힣]{2}/.test(b.first.part)&&!/[a-zA-Z]{3,} [a-zA-Z]{3,} [a-zA-Z]{3,}/.test(b.first.part)&&b.first.part.length<=130){
  c.brief=b.first.part;c.nativeText=true;persist();render(c,'');idle();refine(c);return
 }
 agentLabel('한국어로 정리 중')
 think(briefPrompt(c,b.src),92,answer=>{
  if(n!==seq||current!==c)return
  const text=decodeBrief(answer,b)
  if(text)c.brief=text
  else c.failed=true
  persist();idle();render(c,'');refine(c)
 })
}
function summaryCard(c){
 const b=briefInput(c),el=$('results')
 if(!b){el.textContent='질문에 맞는 근거를 찾지 못했어요.';return}
 const fields=b.fields
 const title=({map:'어디에서 찾나요?',build:'장비 세팅',craft:'제작 방법',loot:'획득 보상',boss:'전투 요령',compare:'차이점'})[c.view]||'핵심 공략'
 const fallback=/[가-힣]/.test(b.first.part)&&b.first.part.length<=145?b.first.part:''
 const pending=!c.failed&&!c.brief&&ready()
 const message=c.brief||fallback||(pending?'질문에 필요한 내용을 한국어로 정리하고 있어요…':!installed?'한국어 요약에는 로컬 AI 설치가 필요해요.':!languageOn()?'로컬 AI 설정에서 한국어 요약을 켤 수 있어요.':!ready()?'기기가 식으면 한국어 요약을 재개해요.':'한국어 요약을 확인하지 못했어요.')
 let card=document.createElement('section');card.className='brief'
 card.innerHTML='<div class="eyebrow">'+I('sparkles')+title+'</div><p>'+esc(message)+'</p><div class="chips">'+fields.map(([k,v])=>'<div><small>'+esc(k)+'</small><b>'+esc(v)+'</b></div>').join('')+'</div>'
 if(c.view==='build'&&c.table?.length>2){
  card.classList.add('hasKit')
  const [head,...rows]=c.table
  const stop=Math.min(head.length,3)
  const table=document.createElement('table')
  table.className='kit'
  table.innerHTML=[head,...rows].map((row,j)=>'<tr>'+row.slice(0,stop).map(x=>'<td>'+esc(x)+'</td>').join('')+'</tr>').join('')
  card.querySelector('.chips').replaceWith(table)
 }
 el.appendChild(card)
 const details=document.createElement('details')
 details.innerHTML='<summary>출처와 원문 보기 · '+esc(new URL(b.first.url).hostname)+'</summary><small>'+esc(c.note||'')+'</small>'
 el.appendChild(details)
 c.rows.forEach(([name,value,url],i)=>evidence(c,name,value,url,i,details))
 const fit=()=>{
  if(!card.isConnected||details.open)return
  card.querySelector('p').style.fontSize=''
  if(current!==c)return
  let size=1.32
  card.style.zoom='1'
  while(el.scrollHeight>el.clientHeight+2&&!details.open&&size>.83){size-=.05;card.querySelector('p').style.fontSize=size+'em'}
  for(let z=.97;z>.64&&el.scrollHeight>el.clientHeight+2;z-=.04)card.style.zoom=z
 }
 requestAnimationFrame(fit)
 window.onresize=fit
 if(window.ResizeObserver){window.fitObserver?.disconnect();window.fitObserver=new ResizeObserver(fit);window.fitObserver.observe(el)}
}
