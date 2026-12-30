// Stop at the first crossing, keeping full precision for strict vs inclusive targets.
function firstDrawCrossing(base,rule,target){
 if(!rule||!target||!Number.isInteger(target.percent)||target.percent<1||target.percent>99||
    !Number.isFinite(base)||base<0||base>100||!Number.isInteger(rule.after)||rule.after<0||
    !Number.isFinite(rule.step)||rule.step<0||rule.step>100)return null
 let miss=100
 for(let draws=1;draws<=999;draws++){
  const previous=100-miss
  const rate=Math.min(100,base+Math.max(0,draws-rule.after)*rule.step)
  miss*=1-rate/100
  const delta=100-miss-target.percent
  if(target.strict?delta>1e-10:delta>=-1e-10)
   return {draws,miss,previous,certain:rate===100,increasing:rule.step>0}
 }
 return null
}
function nextDraws(base,rule,{missed,draws}){
 if(!rule||!Number.isInteger(missed)||missed<0||missed>999||!Number.isInteger(draws)||draws<1||draws>999)return null
 const {after,step}=rule
 if(!(base>=0&&base<=100&&step>=0&&step<=100&&Number.isInteger(after)&&after>=0))return null
 const rate=i=>Math.min(100,base+Math.max(0,i-after)*step)
 if(missed&&rate(missed)>=100)return null
 let miss=1
 for(let i=1;i<=draws;i++)miss*=1-rate(missed+i)/100
 return {draws,miss:100*miss,certain:rate(missed+draws)===100,next:rate(missed+1),increasing:step>0}
}
function unitCapacity(rows,stock,goal=null,reserve=null){
 if(!Array.isArray(stock)||![2,3].includes(stock.length)||!stock.every(n=>Number.isSafeInteger(n)&&n>=0))return null
 const keys=['광물','가스','인구수'].slice(0,stock.length)
 const prices=keys.map(k=>rows.filter(r=>r[0]===k))
 if(prices.some(list=>list.length!==1||!/^\d{1,5}$/.test(list[0][1])))return null
 const costs=prices.map(list=>Number(list[0][1]))
 const available=stock.slice()
 if(reserve){
  const {index,amount}=reserve
  if(![0,1].includes(index)||!Number.isInteger(amount)||amount<1||amount>available[index]||goal)return null
  available[index]-=amount
 }
 const count=Math.min(...costs.map((v,i)=>v?Math.floor(available[i]/v):Infinity))
 if(!Number.isFinite(count))return null
 const left=stock.map((n,i)=>n-costs[i]*count)
 const missing=keys.map((k,i)=>costs[i]*(count+1)>available[i]?k+' '+(costs[i]*(count+1)-available[i]):'').filter(Boolean)
 const plan=goal?keys.map((key,i)=>({key,total:costs[i]*goal,held:stock[i],delta:stock[i]-costs[i]*goal})):null
 return {count,plan,remain:keys.map((k,i)=>k+' '+left[i]).join(' · '),need:missing.join(' · ')}
}
function elementFactor(data,name){
 const rows=data.filter(([label])=>label===name)
 if(rows.length!==1||!/^×\d+(?:\.\d+)?$/.test(rows[0][1]))return null
 return rows[0][1]
}
function compareElements(data,pair){
 if(pair.length!==2||pair[0]===pair[1])return null
 const rows=pair.map(name=>data.filter(row=>row[0]===name))
 if(rows.some(r=>r.length!==1))return null
 const values=rows.map(r=>r[0][1])
 const stars=values.every(v=>/^★+$/.test(v))
 if(!stars&&!values.every(v=>/^×\d+(?:\.\d+)?$/.test(v)))return null
 const scores=values.map(v=>stars?v.length:Number(v.slice(1)))
 if(!scores.every(v=>Number.isFinite(v)&&v>0))return null
 const i=scores[0]>=scores[1]?0:1
 const equal=scores[0]===scores[1]
 const label=j=>pair[j]+' '+values[j]
 const gain=Math.round((scores[i]/scores[1-i]-1)*1000)/10
 const detail=!stars&&gain>0?'같은 기본 피해 기준　·　'+pair[1-i]+'보다 '+gain+'% 높은 피해':''
 return {detail,text:label(i)+(equal?' = ':' > ')+label(1-i),winner:equal?'동일':pair[i]+' 우세'}
}
function admissionSummary(label,answer,entry){
 if(!entry||!Number.isInteger(entry.value))return null
 const kind=label==='입장 명성'?'명성':/^(최소 레벨|최소 입장|입장 레벨)$/.test(label)?'레벨':''
 if(!kind||kind!==entry.kind)return null
 const number=String(answer).replace(/레벨$/,'')
 if(!/^(?:[1-9]\d{0,5}|[1-9]\d{0,2},\d{3})$/.test(number))return null
 const need=Number(number.replace(',','')),delta=entry.value-need
 const fmt=n=>n.toLocaleString('ko-KR')
 const more=kind==='레벨'?fmt(-delta)+'레벨':'명성 '+fmt(-delta)
 return {ok:delta>=0,comparison:kind+'　'+fmt(entry.value)+' / 최소 '+fmt(need),
  verdict:delta<0?more+' 부족':kind+' 충족'+(delta>0?' (+'+fmt(delta)+')':'')}
}
function materialPlan(rows,ctx){
 if(!ctx?.material||!Number.isSafeInteger(ctx.owned))return null
 const key=s=>s.normalize('NFC').replace(/\s/g,'').toLowerCase()
 const matches=rows.filter(([name])=>key(name)===key(ctx.material))
 if(matches.length!==1){
  const tail=ctx.material.trim().split(/\s+/).pop()
  const similar=rows.filter(([name])=>tail.length>=2&&name.endsWith(' '+tail))
  return {missing:true,name:similar.length===1?similar[0][0]:null}
 }
 const [name,value]=matches[0],total=Number(String(value).replaceAll(',',''))
 if(!Number.isSafeInteger(total)||total<=0)return {missing:true}
 return {name,total,owned:ctx.owned,left:Math.max(0,total-ctx.owned)}
}
function catchWindow(rows,context){
 if(!context)return null
 const {month,region,minute,season,weather}=context
 if((month||season)&&Number.isInteger(minute)){
  const time=catchWindow(rows,{minute})
  const checks=Object.create(null)
  const date=month?catchWindow(rows,{month,region}):null
  if(date)checks[date.key]=date.inside
  if(time)checks[time.key]=time.inside
  const conditions=[]
  if(month)conditions.push(date?.inside)
  for(const [key,value] of [['계절',season],['날씨',weather]]){
   if(!value)continue
   const lines=rows.filter(row=>row[0]===key)
   if(lines.length===1){
    const areas=lines[0][1].split('│').map(s=>s.split(':').pop().split(/[•,·]/).map(x=>x.trim()))
    if(areas.every(list=>list.includes(value)))checks[key]=true
    else if(areas.length===1&&areas[0].every(x=>/^(봄|여름|가을|겨울|비|눈|맑음)$/.test(x)))checks[key]=false
   }
   conditions.push(checks[key])
  }
  const label=(month?region+' '+month+'월':season+(weather?' · '+weather:''))+' '+Math.floor(minute/60)+':'+String(minute%60).padStart(2,'0')
  const missing=conditions.some(x=>x===undefined)||!time
  const outside=conditions.includes(false)
  const status=outside?'출현 조건 불일치':time&&!time.inside?'출현 시간 밖':missing?'일부 조건 미확인':'조건 충족'
  const hint=outside?date?.hint||'계절·날씨 확인':!time?'시간 확인 필요':conditions.includes(undefined)?'추가 조건 확인 필요':time.hint
  if(context.span){
   const sites=rows.filter(([k])=>/^(위치|장소|서식지|출현장소)$/.test(k))
   const site=sites.length===1?sites[0]:null
   const placeOK=site&&site[1].split(/[,·•│]/).some(s=>s.trim()===context.place)
   if(placeOK)checks[site[0]]=true
   const wanted=context.span
   const unrestricted=time?.allDay
   const unknown=missing||!placeOK||minute+wanted>1440||
     rows.some(([k,v])=>/조건/.test(k)||k==='날씨'&&!weather&&!/^(무관|모든 날씨)$/.test(v))
   if(outside||!time?.inside||unknown){
    const reason=outside?'출현 조건 불일치':time&&!time.inside?'출현 시간 밖':!placeOK?'장소 미확인':'일부 조건 미확인'
    return {checks,text:reason,hint:label+'　·　'+hint}
   }
   const enough=unrestricted||time.wait>=wanted
   const text=enough?(wanted%60?wanted+'분':wanted/60+'시간')+' 더 낚시 가능':'종료까지 '+time.wait+'분　·　'+(wanted-time.wait)+'분 부족'
   const next=time.next?'　·　다음 '+time.next:''
   return {checks,text,hint:label+' 기준　·　'+time.hint+next}
  }
  const countdown=!outside&&!missing&&time.wait&&time.wait<=60?' ('+time.wait+'분 후 '+(time.inside?'종료':'시작')+')':''
  return {checks,text:label+'　·　'+status,hint:hint+countdown}
 }
 const matches=rows.filter(([k])=>region?k===region:/^(시간|시간대)$/.test(k))
 if(matches.length!==1)return null
 const range=matches[0][1].trim()
 if(month){
  const m=range.match(/^(1[0-2]|[1-9])월 *[-~–] *(1[0-2]|[1-9])월$/)
  if(!m)return null
  const start=Number(m[1]),end=Number(m[2])
  const inside=(month-start+12)%12<=(end-start+12)%12
  return {key:region,inside,text:region+' '+month+'월　·　'+(inside?'출현 기간':'비출현 기간'),hint:inside?end+'월까지 출현':start+'월부터 출현'}
 }
 if(!Number.isInteger(minute))return null
 if(range==='하루 종일')return {key:matches[0][0],inside:true,allDay:true,text:'하루 종일',hint:'시간 제한 없음'}
 if(range.includes('/')){
  const ranges=range.split(/ *\/ */)
  if(ranges.length>4)return null
  const slots=ranges.map(v=>catchWindow([[matches[0][0],v]],{minute}))
  if(slots.some(s=>!s||!s.wait))return null
  const active=slots.filter(s=>s.inside)
  if(active.length>1)return null
  const upcoming=slots.filter(s=>!s.inside).sort((a,b)=>a.wait-b.wait)[0]
  if(!active.length)return upcoming
  if(!upcoming||upcoming.wait<=active[0].wait)return null
  return {...active[0],next:upcoming.hint}
 }
 const m=range.match(/^([01]?\d|2[0-3]):([0-5]\d) *[-~–] *([01]?\d|2[0-3]):([0-5]\d)$/)
 if(!m)return null
 const start=+m[1]*60+Number(m[2]),end=+m[3]*60+Number(m[4])
 if(start===end||minute===end)return null
 const inside=(minute-start+1440)%1440<(end-start+1440)%1440
 const time=Math.floor(minute/60)+':'+String(minute%60).padStart(2,'0')
 return {key:matches[0][0],inside,text:time+'　·　'+(inside?'시간 조건 충족':'출현 시간 밖'),hint:inside?'게임 시각 '+m[3]+':'+m[4]+'까지':m[1]+':'+m[2]+'부터 출현',wait:inside?(end-minute+1440)%1440:(start-minute+1440)%1440}
}
function directHit(g,target){
 if(!target||!Number.isInteger(target.hp)||target.hp<1)return null
 const [first,second]=g.metrics||[]
 const damage=target.upgraded
  ?first?.[0]==='강화 피해'&&g.metrics.find(([k])=>k==='강화 후')?.[1].match(/^피해를 ([1-9][0-9]{0,3}) 줍니다[.]$/)?.[1]
  :g.cardPair&&second?.[0]==='피해'&&second[1]
 if(!damage||!/^[1-9][0-9]{0,3}$/.test(damage))return null
 const {armor=0,copies=1}=target
 if(!Number.isInteger(armor)||armor<0||armor>999||!Number.isInteger(copies)||copies<1||copies>10)return null
 const total=Number(damage)*copies,blocked=Math.min(total,armor)
 const cost=g.metrics.find(([k])=>k.endsWith('비용'))
 const costs=String(cost?.[1]??'').split(' → ')
 const unit=costs[target.upgraded?costs.length-1:0]
 const price=unit&&/^\d{1,3}$/.test(unit)?[cost[0]+' 합계',Number(unit)*copies]:null
 return {damage:Number(damage),copies,armor,total,price,left:target.hp-(total-blocked),shield:armor-blocked}
}
function terrainMap(c,panel,main){
 const f=c.facts,m=f.terrain
 if(!photoURL(m.base)||!(m.u>0&&m.v>0&&m.u<1&&m.v<1))return
 main.classList.add('visual')
 panel.innerHTML='<strong>'+I('map-pin')+'출현 위치 <span>'+esc(f.point)+'</span></strong><div class="atlas"><div class="plane"></div><div class="compass">▲<br>N</div><div class="pin"><b></b><span>'+esc(c.subject)+'</span></div></div><small>지도 · '+esc(new URL(m.url).hostname)+'　/　좌표 · '+esc(c.label)+'</small>'
 const plane=panel.querySelector('.plane')
 const load=z=>{
  if(!plane.isConnected)return
  plane.replaceChildren()
  const size=2**z,u=m.u*size,v=m.v*size
  let failed=false,loaded=0
  for(let x=Math.round(u)-1;x<=Math.round(u);x++)for(let y=Math.round(v)-1;y<=Math.round(v);y++){
   const img=new Image()
   img.referrerPolicy='no-referrer'
   img.style.left=(50+100*(x-u))+'%';img.style.top=(50+100*(y-v))+'%'
   img.onload=()=>{if(++loaded===4&&!failed)plane.parentNode?.classList.add('mapped')}
   img.onerror=()=>{
    if(failed||!img.isConnected)return
    failed=true
    if(z>m.zoom-1)load(z-1)
    else {panel.innerHTML='<strong>지도 로딩 실패</strong><p>출현 좌표　'+esc(f.point)+'</p>'}
   }
   plane.appendChild(img)
   img.src=m.base+'/'+z+'/'+x+'_'+y+'.webp'
  }
 }
 load(m.zoom)
}
function purchaseWait(price,gold,keep,income){
 if(![price,gold,keep,income].every(Number.isSafeInteger)||price<=0||gold<0||keep<0||income<=0)return null
 const seconds=Math.ceil(Math.max(0,price+keep-gold)*60/income)
 if(!seconds)return '지금 구매 가능'
 const minutes=Math.floor(seconds/60),rest=seconds%60
 return '약 '+(minutes?minutes+'분':'')+(minutes&&rest?' ':'')+(rest?rest+'초':'')+' 후'
}
function forecastStock(stock,minutes,cap,period){
 if(![stock,minutes,cap,period].every(Number.isSafeInteger)||stock<0||minutes<0||cap<=0||period<=0)return null
 const add=n=>Math.max(stock,Math.min(cap,stock+n))
 return [add(Math.floor(minutes/period)),add(Math.ceil(minutes/period))]
}
function rechargeWindow(stock,goal,cap,period){
 if(![stock,goal,cap,period].every(Number.isSafeInteger)||stock<0||goal<0||cap<=0||period<=0)return null
 if(stock>=goal)return [0,0]
 if(goal>cap)return null
 return [(goal-stock-1)*period,(goal-stock)*period]
}
function recoveryTime(at,minutes){
 const d=new Date(at+minutes*60000),start=new Date(at)
 const day=t=>Date.UTC(t.getFullYear(),t.getMonth(),t.getDate())
 const offset=(day(d)-day(start))/86400000
 return (offset===1?'내일 ':offset>1?offset+'일 후 ':'')+d.toTimeString().slice(0,5)
}
function remainingSeconds(base,elapsed,age){
 return Math.max(0,Math.ceil(base-elapsed-Math.max(0,age)/1000))
}
function pullPlan(pulls,unit,used,balance,count=0,size=1){
 if(![pulls,unit,used,balance].every(Number.isSafeInteger)||pulls<=0||unit<=0||used<0||used>pulls||balance<0)return null
 if(!Number.isSafeInteger(count)||count<0||count>999||![1,10].includes(size))return null
 const remaining=pulls-used
 const cards=Math.min(count,Math.ceil(remaining/size))
 const tickets=cards*size,paid=Math.max(0,remaining-tickets)
 const cost=paid*unit,available=Math.floor(balance/unit)+count*size
 return {remaining,cost,available,cards,tickets,paid,delta:balance-cost,short:Math.max(0,remaining-available)}
}
function remainingHits(value,strike){
 if(!strike||!/^([1-9]\d*|[1-9]\d{0,2}(,\d{3})+)$/.test(value))return null
 const {percent,damage}=strike,full=Number(value.replaceAll(',',''))
 if(!Number.isSafeInteger(full*100)||!Number.isInteger(percent)||percent<1||percent>100||!Number.isSafeInteger(damage)||damage<1)return null
 const hp=Math.ceil(full*percent/100),hits=Math.ceil(hp/damage)
 return {hp,hits,last:hp-(hits-1)*damage}
}
function frameVerdict(speed,windowSize){
 const delta=windowSize-speed
 return speed+'F '+(delta<0?'불가 · '+(-delta)+'F 부족':delta?'가능 · '+delta+'F 여유':'가능 · 여유 없음')
}
// Each input must have one unambiguous slot, and all slots need stock.
function maxCraft(g,items){
 if(!Number.isSafeInteger(g.yieldCount)||g.yieldCount<1||!g.catalog.length)return null
 const rows=g.catalog.map(([label,cost])=>({label,options:label.split(' 또는 ').map(digest),cost:/^[1-9]\d{0,5}개$/.test(cost)?parseInt(cost,10):0,held:null}))
 for(const {material,owned} of items){
  const hits=rows.filter(row=>row.options.includes(digest(material)))
  if(hits.length!==1||!Number.isInteger(owned)||owned<0||owned>999)return null
  hits[0].held=(hits[0].held||0)+owned
 }
 if(rows.some(row=>!row.cost||row.held===null))return null
 const runs=Math.min(...rows.map(row=>Math.floor(row.held/row.cost)))
 const total=runs*g.yieldCount
 return Number.isSafeInteger(total)?{runs,total,rows}:null
}
function showFacts(c){
 const f=c.facts,el=$('results')
 if(!f)return false
 if(f.guide){
  let g=f.guide
  const timed=typeof skillClock!=='undefined'&&skillClock?.request===seq
  if(timed&&g.category==='재사용 대기시간'&&g.metrics?.[0]?.[0]==='재사용'){
   const seconds=g.metrics[0][1].match(/^[1-9]\d*초/)?.[0]
   if(seconds)g={seconds,image:g.image,extras:g.metrics.slice(1)}
  }
  const picture=url=>localStorage.images5!=='off'&&photoURL(url)?'<img alt="" referrerpolicy="no-referrer" src="'+esc(url)+'">':''
  if(g.groups?.length&&g.expanded&&g.total){
   $('title').textContent=g.expanded+' · '+c.subject+' '+g.total+'개'
   $('desc').textContent=g.groups.length+'개 등급 · '+(g.edition?'패치 '+g.edition+' 기준':'패치 미확인')
   const peak=Math.max(...g.groups.map(row=>row[1]))
   el.innerHTML='<section class="fieldGuide catalog"><div class="fieldList">'+g.groups.map(([k,v])=>
    '<div class="ingredientAmount" style="--share:'+100*v/peak+'%"><span>'+esc(k)+'</span><b>'+esc(v)+'개</b></div>'
   ).join('')+(g.filters?'<section class="filterTags">'+g.filters.map(x=>'<span>'+esc(x)+'</span>').join('')+'</section>':'')+
    '<small>출처　'+esc(c.label)+' · 출처에 수록된 항목 기준</small></div></section>'
   return true
  }
  if(g.weaponOptions?.length){
   const [[name,tier],...others]=g.weaponOptions
   $('tag').innerHTML=I('swords')+esc(g.owner)+'　·　전용 장비'
   $('title').textContent=name+(tier?'　·　'+tier:'')
   $('desc').textContent='대체 후보　·　공략에 나온 순서'
   el.innerHTML='<section class="fieldGuide">'+picture(g.image)+'<div class="fieldList">'+
    others.map(([item,rank])=>'<div><span>'+esc(item)+'</span><b>'+esc(rank)+'</b></div>').join('')+
    '<small>출처　'+esc(c.label)+'　·　최신 패치 미확인</small></div></section>'
   const img=el.querySelector('img')
   if(img)img.onerror=()=>img.remove()
   return true
  }
  if(g.weakness){
   $('tag').innerHTML=I('swords')+'공략에 기록된 약점'
   $('title').textContent=c.subject+'　·　'+g.weakness
   $('desc').textContent=g.unranked?'두 속성 중 우선순위 미확인':g.roster?'대상별 취약 수치 · 원문 표기':'속성과 상태 이상 포함 · 순위 미표기'
   const rows=g.roster?{'취약':g.weakness}:g.defenses
   el.innerHTML='<section class="gameStats weakness"><div class="needed">'+Object.entries(rows).map(([k,v])=>'<div>'+esc(k)+'<b>'+esc(v)+'</b></div>').join('')+'</div><small>'+esc(c.label)+' 커뮤니티 공략 · 현재 패치 적용 여부 미확인</small></section>'
   return true
  }
  if(Number.isSafeInteger(g.recoveryMinutes)&&g.recoveryMinutes>0&&Number.isSafeInteger(g.capacity)&&g.capacity>0){
   const ctx=typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext:null
   const rate=g.recoveryMinutes,cap=g.capacity
   const span=m=>(m>=60?Math.floor(m/60)+'시간 ':'')+(m%60||!m?m%60+'분':'')
   const tile=(k,v)=>'<div>'+esc(k)+'<b>'+esc(String(v))+'</b></div>'
   $('tag').innerHTML=I('layers')+'자연 회복'
   $('title').textContent=c.subject+'　·　'+rate+'분마다 1 회복'
   $('desc').textContent='저장 상한 '+cap+'　·　추가 충전과 소비 제외'
   let detail=tile('저장 상한',cap)+tile('하루 회복량 · 상한 미도달 시',Math.floor(1440/rate))
   let bar=''
   if(Number.isInteger(ctx?.stock)&&Number.isInteger(ctx.ahead)){
    const {stock,ahead,at}=ctx
    const [low,high]=forecastStock(stock,ahead,cap,rate)
    const range=(a,b)=>a===b?String(a):a+' ~ '+b
    const pct=n=>Math.min(100,n*100/cap)
    const full=rechargeWindow(stock,cap,cap,rate)
    $('title').textContent=c.subject+'　·　'+span(ahead).trim()+' 뒤 '+range(low,high)+'개'
    $('desc').textContent=recoveryTime(at,ahead)+' 예상　·　'+(stock>=cap?'이미 상한 이상':low>=cap?'상한 도달':low===high?'자연 회복 기준':'다음 회복 시점에 따라 달라져요')+'　·　예비 재화 제외'
    bar='<div class="rechargeTrack"><div style="width:'+pct(high)+'%"></div><div style="width:'+pct(stock)+'%"></div></div>'
    detail=tile('현재 / 상한',stock+' / '+cap)+tile('예상 회복량','+'+range(low-stock,high-stock))+
     tile('상한 도달 예상',stock>=cap?'가득 참':recoveryTime(at,full[0])+' ~ '+recoveryTime(at,full[1]))
   }else if(Number.isInteger(ctx?.stock)&&(ctx.toCapacity||Number.isInteger(ctx.goal))){
    const {stock,at}=ctx,goal=ctx.toCapacity?cap:ctx.goal
    const reach=rechargeWindow(stock,goal,cap,rate),full=rechargeWindow(stock,cap,cap,rate)
    const times=range=>recoveryTime(at,range[0])+' ~ '+recoveryTime(at,range[1])
    const answer=!reach?'자연 회복 상한 초과':!reach[1]?'이미 달성':span(reach[0])+' ~ '+span(reach[1])
    $('title').textContent=c.subject+'　·　'+answer
    $('desc').textContent='질문 시점 기준　·　다음 회복까지 남은 시간에 따라 달라져요'
    const pct=n=>Math.min(100,n*100/cap)
    bar='<div class="rechargeTrack"><div style="width:'+pct(goal)+'%"></div><div style="width:'+pct(stock)+'%"></div></div>'
    if(ctx.toCapacity){
     $('desc').textContent='질문 시점 기준　·　예비 재화 제외'
     detail=tile('현재 / 상한',stock+' / '+cap)+tile('남은 회복량',Math.max(0,cap-stock)+'개')+
      tile('가득 차는 시각',full[1]?times(full):'이미 가득 참')
    }else detail=tile('보유 → 목표'+(goal>stock?'　+'+(goal-stock):''),stock+' → '+goal)+tile('목표 도달 예상',!reach?'상한보다 '+(goal-cap)+' 높음':reach[1]?times(reach):'충족')+
     tile('상한 '+cap+' 도달 예상',full[1]?times(full):'가득 참')
   }
   el.innerHTML='<section class="gameStats recharge">'+bar+'<div class="needed">'+detail+'</div><small>1 회복에 '+rate+'분　·　소비와 추가 충전 제외　·　'+esc(c.label)+' 원문 / '+esc(g.comparisonHost)+' 검색 요약　·　패치 미확인</small></section>'
   return true
  }
  if(g.mapRows){
   $('tag').innerHTML=I('layers')+'미니맵'
   $('title').textContent=c.subject+'　·　구역별 콜아웃'
   $('desc').textContent=g.inGame?'게임 내 지명 일부':'커뮤니티 명칭 · 게임 내 표기와 다를 수 있어요'
   $('desc').textContent+='　·　출처 '+c.label
   el.innerHTML='<div class="mapGuide">'+picture(g.mapImage)+'<div>'+g.mapRows.map(([area,names])=>'<section><b>'+esc(area)+'</b><div>'+esc(names)+'</div></section>').join('')+'</div></div>'
   const site=typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext.site:null
   const zone=site&&g.zones?.[site]
   if(site&&!zone)$('title').textContent=c.subject+' · '+site+' 미확인 · 전체 지도'
   const guide=el.querySelector('.mapGuide'),img=guide.querySelector('img')
   if(zone?.length){
    $('title').textContent=c.subject+'　·　'+site+' 콜아웃'
    const panel=guide.querySelector('div')
    panel.className=g.inGame?'zoneList bilingual':'zoneList'
    const limit=g.inGame?10:4
    panel.innerHTML=zone.slice(0,limit).map(([name,data])=>{
     const labels=g.inGame?data:(data.length>1?data.filter(label=>label!==name):data).join(' · ')
     return '<section><b>'+esc(name)+'</b><div>'+esc(labels)+'</div></section>'
    }).join('')
    if(zone.length>limit)$('desc').textContent+=' · 일부 표시'
    if(img&&g.inGame&&zone.length>=2&&zone.every(row=>row.length===4)){
     const box=document.createElement('span')
     box.className='zoneCrop'
     img.replaceWith(box);box.append(img)
     const zoom=()=>{
      if(!img.naturalWidth||img.naturalWidth!==img.naturalHeight)return
      const axis=i=>zone.map(row=>row[i])
      const bounds=i=>[Math.min(...axis(i)),Math.max(...axis(i))]
      const [l,r]=bounds(2),[t,b]=bounds(3)
      const scale=Math.min(2.5,100/(Math.max(r-l,b-t)+20))
      if(scale<=1||l===r&&t===b)return
      const pivot=center=>Math.max(0,Math.min(100,(center*scale-50)/(scale-1)))+'%'
      img.style.transformOrigin=pivot((l+r)/2)+' '+pivot((t+b)/2)
      img.style.transform='scale('+scale+')'
     }
     img.onload=zoom
     if(img.complete)zoom()
    }
   }
   if(img){
    img.onerror=()=>{(img.closest('.zoneCrop')||img).remove()}
    if(img.complete&&!img.naturalWidth)img.onerror()
   }
   return true
  }
  if(g.frameRows){
   $('tag').innerHTML=I('layers')+'프레임 데이터'
   $('title').textContent=c.subject+'　·　'+g.headline
   const keys=g.buttons?g.buttons.split(' ').map(k=>'<kbd>'+esc(k)+'</kbd>').join(' ')+'　':''
   $('desc').innerHTML=keys+'공격자 기준　·　+ 유리　/　− 불리'
   const block=/^가드 ([+-]?\d{1,3})F$/.exec(g.headline)
   if(block&&!g.startup){
    const n=Number(block[1]),normal=g.frameRows.some(([key])=>key.endsWith('상태'))
    $('title').textContent=c.subject+'　·　'+(normal?'일반 ':'')+(n===0?'가드 후 동시 행동':Math.abs(n)+'F '+(n<0?'불리':'유리'))
    $('desc').innerHTML=keys+'가드 후 공격자 기준'+(n<0?'　·　상대가 '+(-n)+'F 먼저 행동':'')
   }
   if(g.startup){
    const margin=g.window-g.startup
    $('tag').innerHTML=I('swords')+'가드 후 반격'
    $('title').textContent=c.subject+'　·　'+(g.frameRows.some(([k])=>k.endsWith('상태'))?'일반 ':'')+g.startup+'F '+(margin>=0?'반격 가능':'반격 불가')
    $('desc').innerHTML=keys+'상대 '+esc(g.headline)+'　·　'+(margin===0?'여유 없음':Math.abs(margin)+'F '+(margin>0?'여유':'부족'))+'　·　사거리 내 즉시 반격 기준'
   }
   if(g.expandedMove){
    $('tag').innerHTML=I('layers')+esc(g.expandedMove)+'　·　명칭 대조 '+esc(g.definitionHost)
    if(!block){
     $('title').textContent=c.subject+'　·　기술표 '+g.headline
     $('desc').innerHTML=keys+'커맨드 입력까지 걸리는 시간은 별도'
    }
   }
   const timing=typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext:null
   const delay=timing?.delay
   const other=delay?g.startup+delay:timing?.other
   let comparison=''
   if(g.startup&&other){
    const speeds=[g.startup,other],valid=speeds.filter(n=>n<=g.window)
    const verdict=valid.length===2?'둘 다 가능':valid.length?valid[0]+'F만 가능':'둘 다 불가'
    $('title').textContent=c.subject+'　·　'+(g.frameRows.some(([k])=>k.endsWith('상태'))?'일반 ':'')+verdict
    $('desc').innerHTML=keys+'상대 '+esc(g.headline)+'　·　사거리 내 즉시 반격 기준'
    comparison='<div class="frameCompare">'+speeds.map(n=>'<b class="'+(n<=g.window?'plus':'minus')+'">'+esc(frameVerdict(n,g.window))+'</b>').join('')+'</div>'
    if(delay){
     const margin=g.window-other
     const result=margin<0?(-margin)+'F 부족':margin?margin+'F 여유':'여유 없음'
     const mode=g.frameRows.some(([k])=>k.endsWith('상태'))?'일반 ':''
     $('title').textContent=c.subject+'　·　'+mode+(margin<0?'확정 불가':'반격 가능')+'　·　'+result
     $('desc').innerHTML=keys+'상대 '+esc(g.headline)+'　·　발동 '+g.startup+'F + 지연 '+delay+'F = '+other+'F　·　사거리 내 기준'
     comparison='<div class="frameCompare">'+speeds.map((n,i)=>'<b class="'+(n<=g.window?'plus':'minus')+'">'+(i?delay+'F 지연':'즉시 입력')+' · '+(n<=g.window?'가능':'불가')+'</b>').join('')+'</div>'
    }
   }
   const rows=g.frameRows.map(([k,v])=>{
    const state=other&&k.endsWith('상태')&&v.match(/^([+-]?\d+)F/)
    if(state){
     const limit=-Number(state[1])
     v=state[0]+' · '+[g.startup,other].map(n=>n+'F '+(n<=limit?'가능':'불가')).join(' / ')
    }
    return '<div><span>'+esc(k)+'</span><b class="'+(v.startsWith('-')?'minus':v.startsWith('+')?'plus':'')+'">'+esc(v)+'</b></div>'
   }).join('')
   el.innerHTML='<section class="fieldGuide frames">'+picture(g.image)+'<div class="fieldList">'+comparison+rows+'<small>출처　'+esc(c.label)+'　·　최신 패치 미확인</small></div></section>'
   el.querySelectorAll('img').forEach(img=>{img.onerror=()=>img.remove();if(img.complete&&!img.naturalWidth)img.remove()})
   return true
  }
  if(g.coinPrice){
   $('tag').innerHTML=I('layers')+'상점 구매가'
   $('title').textContent=c.subject+' · 금화 '+g.coinPrice+'개'
   $('desc').textContent=g.vendor?g.vendor+'에게 구매':'기본 구매가'
   const row=(label,value)=>'<div><span>'+label+'</span><b>금화 '+esc(value)+'개</b></div>'
   el.innerHTML='<section class="fieldGuide"><div class="fieldList">'+row('구매가',g.coinPrice)+
    (g.coinSale?row('판매가',g.coinSale):'')+'<small>출처　'+esc(c.label)+' · 구매가 표와 본문 일치 · 최신 패치 미확인</small></div></section>'
   return true
  }
  if(g.verifiedBy&&g.price&&g.stat){
   $('tag').innerHTML=I('layers')+'상점 아이템'
   const stat=g.power?'주문력 +'+g.stat:g.attack?'공격력 +'+g.stat:'쿨타임 '+g.stat+'초'
   $('title').textContent=c.subject+'　·　'+g.price+' 골드　·　'+stat
   $('desc').textContent=(g.patch?'자료 기준 패치 '+g.patch+'　·　':'')+'최신 패치 미확인'
   const gold=typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext.gold:null
   let budget=''
   const price=Number(String(g.price).replaceAll(',',''))
   if(Number.isInteger(gold)&&Number.isSafeInteger(price)&&price>0){
    const diff=gold-price,amount=Math.abs(diff).toLocaleString('ko-KR')
    $('tag').innerHTML=I('layers')+'보유 '+gold.toLocaleString('ko-KR')+' 골드　·　완성가 '+esc(g.price)+' 골드'
    $('title').textContent=c.subject+'　·　'+(diff<0?amount+' 골드 부족':'구매 후 '+amount+' 골드 남음')+'　·　'+stat
    if(queryContext.shopGap){
     const percent=Math.min(100,Math.floor(100*gold/price))
     budget='<div class="shopPlan earning '+(diff<0?'short':'enough')+'" style="--funded:'+percent+'%"><span>구매 자금 '+percent+'%</span><b>'+gold.toLocaleString('ko-KR')+' / '+price.toLocaleString('ko-KR')+' 골드</b></div>'
    }
    const keep=queryContext.keep
    if(Number.isSafeInteger(keep)&&keep>0){
     const fmt=n=>n.toLocaleString('ko-KR')
     const gap=price+keep-gold
     const result=gap>0?fmt(gap)+' 골드 더 필요':'구매 가능 · '+amount+' 골드 남음'
     $('title').textContent=c.subject+'　·　'+result+'　·　'+stat
     $('tag').innerHTML=I('layers')+'보유 '+fmt(gold)+'　·　남길 금액 '+fmt(keep)+' 골드'
     const detail=gap<=0?'목표보다 '+fmt(-gap)+' 여유':diff<0?'아이템만 사도 '+amount+' 부족':'지금 사면 '+amount+' 남음'
     budget='<div class="shopPlan '+(gap>0?'short':'enough')+'"><span>완성가 '+esc(g.price)+'</span><b>'+detail+'</b></div>'
    }
    const wait=purchaseWait(price,gold,keep,queryContext.income)
    if(wait){
     const gap=Math.max(0,price+keep-gold)
     $('title').textContent=c.subject+'　·　'+wait+'　·　'+stat
     $('tag').innerHTML=I('layers')+'보유 '+gold.toLocaleString('ko-KR')+'　·　완성가 '+esc(g.price)+(keep?'　·　남길 금액 '+keep:'')
     $('desc').textContent='질문 시점부터　·　'+$('desc').textContent
     const progress=Math.min(100,100*gold/(price+keep))
     budget='<div class="shopPlan earning '+(gap?'short':'enough')+'" style="--funded:'+progress+'%"><span>분당 '+queryContext.income+' 골드 유지 시</span><b>'+(gap?gap.toLocaleString('ko-KR')+' 골드 부족':'구매 후 '+amount+' 골드 남음')+'</b></div>'
    }
    $('desc').textContent='재료 미보유 기준　·　'+$('desc').textContent
   }
   const rows=g.bonus.map(([key,value])=>'<div><span>'+esc(key)+'</span><b>'+esc(value)+'</b></div>').join('')
   el.innerHTML='<section class="fieldGuide shopInfo">'+picture(g.image)+'<div class="fieldList">'+budget+rows+'<small>가격·수치 대조　'+esc(c.label)+'　·　'+esc(g.verifiedBy)+'</small></div></section>'
   return true
  }
  if(g.prices||g.catchName){
   const batch=queryContext?.request===seq?queryContext.batch:null
   const count=batch?.subject===c.subject?batch.count:1
   const fmt=v=>v.toLocaleString('ko-KR'),unit=g.unitName
   const base=g.saleValue||g.prices[0][0]
   $('tag').innerHTML=I('layers')+(g.tentative?'비슷한 이름 · 확인 필요':'한 마리 판매가')
   $('title').textContent=(g.catchName||c.subject)+'　·　'+fmt(g.saleValue||g.prices[0][0])+unit
   $('desc').textContent=g.tentative?'질문 속 이름은 ‘'+c.subject+'’　·　도감의 유사 항목입니다':g.prices?'일반 품질 기본가　·　품질과 직업별 판매 가격':unit?'도감 기준　·　마리당 가격':'도감 기준　·　판매 단위 미표기'
   if(count>1){
    $('tag').innerHTML=I('layers')+(g.tentative?'비슷한 이름 · 확인 필요':'판매 합계')
    $('title').textContent=(g.catchName||c.subject)+(g.tentative?' 기준':'')+'　'+count+'마리 · '+fmt(count*base)+unit
    $('desc').textContent=(g.tentative?'인식한 이름 ‘'+c.subject+'’ · ':'')+'한 마리 '+fmt(base)+unit+(g.prices?' · 일반 품질 기본가 기준 · 표는 같은 등급 '+count+'마리 합계':' · 도감 기준')
   }
   const line=(a,b)=>'<div><span>'+esc(a)+'</span><b>'+esc(b)+'</b></div>'
   const grid=g.prices?'<table><thead><tr><th>품질</th>'+g.columns.map(k=>'<th>'+esc(k)+'</th>').join('')+'</tr></thead><tbody>'+g.prices.map((row,i)=>'<tr><td>'+picture(g.icons[i])+(i?'등급 '+i:'일반')+'</td>'+row.map(v=>'<td>'+fmt(v*count)+esc(unit)+'</td>').join('')+'</tr>').join('')+'</tbody></table>':line('장소',g.place)+line('시간',g.hours)+(g.북반구&&g.남반구?line('북반구',g.북반구)+line('남반구',g.남반구):count>1?line('마리당 가격',fmt(base)+unit):line('두 마리 판매 시',fmt(2*g.saleValue)+unit))
   el.innerHTML='<section class="fieldGuide sale">'+picture(g.image||'')+'<div class="fieldList">'+grid+'<small>출처　'+esc(c.label)+'　·　최신 패치 미확인</small></div></section>'
   el.querySelectorAll('img').forEach(img=>{img.onerror=()=>img.remove();if(img.complete&&!img.naturalWidth)img.remove()})
   return true
  }
  if(g.phaseHP||g.removedGold){
   const hp=!!g.phaseHP
   $('tag').innerHTML=I('layers')+(hp?'페이즈별 체력':'클리어 보상 변경')
   $('title').textContent=g.mode+' '+c.subject+'　·　'+(hp?g.stage+' '+g.trillions+'조':'골드 보상 삭제')
   $('desc').textContent=hp?'보스 체력　'+g.phaseHP:g.removedGold+' 업데이트 기준　·　위키 기록'
   const rows=hp?[['최대 제한 시간',g.timer],['초당 평균 피해',g.perSecond?'약 '+g.perSecond.toLocaleString('ko-KR')+'억 이상':null],['물리 방어',g.armor]]:
    [['클리어 골드','0 골드'],['유지된 보상',g.kept]]
   el.innerHTML='<section class="fieldList pity">'+rows.filter(([,v])=>v).map(([k,v])=>'<div><span>'+esc(k)+'</span><b>'+esc(v)+'</b></div>').join('')+'<small>출처　'+esc(c.label)+'　·　'+(hp?'제한 시간 기준 · 지연과 회복 제외 · 최신 패치 미확인':'최신 공지 미확인')+'</small></section>'
   return true
  }
  if(g.guaranteed){
   const fmt=n=>n.toLocaleString('ko-KR'),count=g.guaranteed,cost=count*g.unit
   $('tag').innerHTML=I('layers')+'한정 캐릭터　/　픽업 확정'
   $('title').textContent='반천장 실패 후　'+g.currency+' 최대 '+fmt(cost)+'개'
   $('desc').textContent='실패 직후부터 최대 '+count+'회　·　보유 티켓과 무료 뽑기 제외'
   const bars=[['처음부터',2],['실패 후',1]].map(([label,x])=>'<div><b>'+label+'</b><span><i style="width:'+x*50+'%"></i></span><strong>'+fmt(cost*x)+'개</strong></div>').join('')
   const rows=[['1회 비용',fmt(g.unit)+'개'],['처음부터 보장까지',count*2+'회 이내'],['실패 후 남은 횟수',count+'회 이내']].map(([k,v])=>'<div><span>'+k+'</span><b>'+v+'</b></div>').join('')
   el.innerHTML='<section class="fieldGuide odds budget guarantee"><div class="rateBars">'+bars+'</div><div class="fieldList">'+rows+'<small>출처　'+esc(c.label)+'　·　최신 공지 미확인</small></div></section>'
   return true
  }
  if(c.q?.endsWith(' 단차 비용')&&g.unit&&g.currency){
   const funds=pullFunds?.request===seq&&pullFunds.capacity&&pullFunds.currency===g.currency?pullFunds:null
   const fmt=n=>n.toLocaleString('ko-KR')
   const count=funds?Math.floor(funds.balance/g.unit):0
   const left=funds?funds.balance%g.unit:0
   const rows=[['1회 비용',fmt(g.unit)+'개']]
   if(funds){
    const goal=count+10-count%10
    rows.push(['사용량',fmt(count*g.unit)+'개'],['남는 재화',fmt(left)+'개'],
     ['총 '+fmt(goal)+'회까지',fmt(goal*g.unit-funds.balance)+'개 필요'])
   }
   $('title').textContent=(g.edition?g.edition+' 기준 · ':'')+g.currency+(funds?' '+fmt(funds.balance)+'개로 '+fmt(count)+'회 가능':' · 1회 비용')
   $('desc').textContent=g.scope+' · 무료·할인·티켓 제외'
   const progress=funds?'<div class="pullProgress ticketPlan"><strong>다음 1회까지 '+fmt(g.unit-left)+'개 필요</strong><div><i style="width:'+left*100/g.unit+'%"></i></div><b>'+fmt(left)+' / '+fmt(g.unit)+'개</b></div>':''
   el.innerHTML='<section class="fieldGuide ticketBudget">'+progress+'<div class="fieldList">'+rows.map(([k,v])=>'<div><span>'+k+'</span><b>'+v+'</b></div>').join('')+'<small>출처　'+esc(c.label)+' · 최신 공지 미확인</small></div></section>'
   return true
  }
  if(g.pulls&&g.unit){
   const fmt=n=>n.toLocaleString('ko-KR')
   const funds=typeof pullFunds!=='undefined'&&pullFunds?.request===seq&&pullFunds.currency===g.currency?pullFunds:null
   if(funds){
    const income=funds.days?funds.days*funds.daily:0
    const keep=funds.keep||0
    if(keep>funds.balance){
     $('title').textContent='남겨둘 금액이 보유량보다 커요'
     el.textContent='보유 '+fmt(funds.balance)+'개　·　남겨둘 양 '+fmt(keep)+'개'
     return true
    }
    const plan=pullPlan(g.pulls,g.unit,funds.used,funds.balance-keep+income,funds.count,funds.size)
    $('tag').innerHTML=I('layers')+'픽업 천장　·　'+esc(g.currency)
    $('desc').textContent=g.scope+'　·　같은 모집 기준　·　무료·할인 제외'
    if(!plan){
     $('title').textContent='누적 횟수가 천장 기준을 초과했어요'
     el.textContent='자료 기준 '+fmt(g.pulls)+'회　·　초기화 여부 미확인　·　'+c.label
     return true
    }
    const {remaining,cost,available,delta,short}=plan
    if(income){
     const days=funds.days,need=Math.max(0,cost-funds.balance)
     const now=Math.min(remaining,Math.floor(funds.balance/g.unit))
     const added=Math.min(remaining,available)-now
     const segment=n=>'<i style="width:'+100*n/g.pulls+'%"></i>'
     $('title').textContent=!remaining?'이미 천장 도달':days+'일 후　·　'+(short?fmt(-delta)+'개 부족':'천장 가능　·　'+fmt(delta)+'개 남음')
     $('desc').textContent=g.scope+'　·　같은 픽업 유지 가정　·　입력한 수입만 반영'
     const rows=[['현재 보유',fmt(funds.balance)+'개'],
       ['예상 수입',fmt(funds.daily)+' × '+days+'일 = '+fmt(income)+'개'],
       ['예상 보유',fmt(funds.balance+income)+'개'],
       ['천장까지',remaining+'회 × '+fmt(g.unit)+' = '+fmt(cost)+'개'],
       ['하루 최소',fmt(Math.ceil(need/days))+'개']]
     const progress='<div class="pullProgress ticketPlan"><strong>누적 '+funds.used+' / '+g.pulls+'회</strong><div>'+segment(funds.used)+segment(now)+segment(added)+'</div><span>현재 재화 '+now+'회</span><b>추가 '+added+'회</b><strong>'+(short?short+'회 부족':need?Math.ceil(need/funds.daily)+'일째 도달 가능':'현재 재화로 충분')+'</strong></div>'
     el.innerHTML='<section class="fieldGuide ticketBudget">'+progress+'<div class="fieldList">'+rows.map(([k,v])=>'<div><span>'+esc(k)+'</span><b>'+esc(v)+'</b></div>').join('')+'<small>출처　'+esc(c.label)+'　·　종료일 및 최신 공지 미확인</small></div></section>'
     return true
    }
    if(funds.count){
     const {cards,tickets,paid}=plan
     const gap=remaining*g.unit-funds.balance
     const credited=Math.min(remaining,tickets),cash=Math.min(paid,Math.floor(funds.balance/g.unit))
     const segment=n=>'<i style="width:'+100*n/g.pulls+'%"></i>'
     $('title').textContent=!remaining?'이미 천장 도달':short?'천장까지 '+short+'회 부족　·　'+g.currency+' '+fmt(-delta)+'개 필요':'천장 가능　·　'+g.currency+' '+fmt(delta)+'개 남음'
     $('desc').textContent='같은 픽업에서 티켓이 누적될 때　·　할인 제외　·　'+g.scope
     const rows=[['보유 재화',fmt(funds.balance)+'개　·　1회 '+fmt(g.unit)+'개'],
       ['티켓 우선',funds.size+'회권 × '+cards+'장'+(tickets>remaining?'　·　'+(tickets-remaining)+'회 초과':'')],
       ['필요 재화',paid+'회　·　'+fmt(cost)+'개'],
       ['티켓 제외 시',gap>0?fmt(gap)+'개 부족':fmt(-gap)+'개 남음']]
     if(g.reset)rows.push(['초기화',g.reset])
     else if(g.carry)rows.push(['이월',g.carry])
     const progress='<div class="pullProgress ticketPlan"><strong>누적 '+funds.used+' / '+g.pulls+'회</strong><div>'+segment(funds.used)+segment(credited)+segment(cash)+'</div><span>티켓 '+credited+'회</span><b>재화 '+cash+'회</b><strong>합계 '+(funds.used+credited+cash)+'회</strong></div>'
     el.innerHTML='<section class="fieldGuide ticketBudget">'+progress+'<div class="fieldList">'+rows.map(([k,v])=>'<div><span>'+esc(k)+'</span><b>'+esc(v)+'</b></div>').join('')+'<small>출처　'+esc(c.label)+'　·　티켓 적용 및 최신 공지 미확인</small></div></section>'
     return true
    }
    $('title').textContent='추가 '+fmt(available)+'뽑 가능　·　'+(delta<0?fmt(-delta)+'개 부족':keep?'천장 후 총 '+fmt(delta+keep)+'개 남음':delta?'천장 후 '+fmt(delta)+'개 남음':'천장 비용과 일치')
    if(funds.showGap)$('title').textContent=delta<0?g.currency+' '+fmt(-delta)+'개 더 필요':'추가 재화 없이 천장 가능'
    const rows=[['보유량',fmt(funds.balance)+'개'],['1회 비용',fmt(g.unit)+'개'],['천장까지',fmt(remaining)+'회 · '+fmt(cost)+'개']]
    if(funds.showGap&&delta<0)rows.push(['부족분',fmt(cost)+' − '+fmt(funds.balance)+' = '+fmt(-delta)+'개'])
    if(keep)rows[0]=["사용 가능",fmt(funds.balance)+" − "+fmt(keep)+" (보관) = "+fmt(funds.balance-keep)+"개"]
    if(g.reset)rows.push(['초기화',g.reset])
    if(g.carry)rows.push(['이월',g.carry])
    const paid=Math.min(remaining,available)
    const progress='<div class="pullProgress"><strong>누적 '+fmt(funds.used)+' / '+fmt(g.pulls)+'회</strong>'+
      '<div><i style="width:'+100*funds.used/g.pulls+'%"></i><i style="width:'+100*paid/g.pulls+'%"></i></div>'+
      '<span>보유분으로 '+fmt(paid)+'회</span><b>'+(short?fmt(short)+'회 부족':remaining?'천장 도달 가능':'천장 도달')+'</b></div>'
    el.innerHTML='<section class="fieldGuide ticketBudget">'+progress+'<div class="fieldList">'+rows.map(([k,v])=>'<div><span>'+esc(k)+'</span><b>'+esc(v)+'</b></div>').join('')+'<small>출처　'+esc(c.label)+'　·　최신 공지 미확인</small></div></section>'
    return true
   }
   $('tag').innerHTML=I('layers')+'픽업 천장'
   $('title').textContent=g.currency+'　'+fmt(g.pulls*g.unit)+'개'
   $('desc').textContent=g.scope+'　·　무료 뽑기 및 할인 제외'
   const bars=[...new Set([g.pulls,Math.floor(g.pulls*.75),Math.floor(g.pulls/2),Math.floor(g.pulls/4)])].map(n=>'<div><b>'+n+'회</b><span><i style="width:'+100*n/g.pulls+'%"></i></span><strong>'+fmt(n*g.unit)+'</strong></div>').join('')
   const rows=[['1회 비용',fmt(g.unit)+'개'],['10회 환산',fmt(10*g.unit)+'개'],['천장까지',fmt(g.pulls)+'회'],...(g.reset?[['천장 초기화',esc(g.reset)]]:[])].map(([k,v])=>'<div><span>'+k+'</span><b>'+v+'</b></div>').join('')
   el.innerHTML='<section class="fieldGuide odds budget"><div class="rateBars">'+bars+'</div><div class="fieldList">'+rows+'<small>출처　'+esc(c.label)+'　·　최신 공지 미확인</small></div></section>'
   return true
  }
  if(g.distribution){
   const [rank,rate]=g.distribution[0]
   $('tag').innerHTML=I('layers')+'등급별 기본 확률'
   $('title').textContent=c.subject+'　·　'+rank+' '+rate
   $('desc').textContent='1회 기준　·　해당 등급 전체의 획득 확률'
   if(g.resetUnknown)$('desc').textContent='획득 후 초기화 조건 미확인 · 1회 기본 확률만 표시'
   const ctx=typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext:null
   const streak=ctx?.streak,target=ctx?.threshold
   const none=ctx?.noDrop
   const forecast=none?(none.rank===rank&&nextDraws(parseFloat(rate),g.drawRule,{missed:0,draws:none.draws})):
    target?(target.rank===rank&&firstDrawCrossing(parseFloat(rate),g.drawRule,target)):
    streak?nextDraws(parseFloat(rate),g.drawRule,streak):g.forecast
   if(none&&!forecast)$('desc').textContent='미획득 확률 계산 불가 · 1회 기본 확률만 표시'
   if(target&&!forecast)$('desc').textContent='999회 이내 목표 도달 여부 미확인 · 기본 확률만 표시'
   if(streak&&!forecast)$('desc').textContent='연속 미획득 횟수 또는 확률 규칙 확인 필요 · 기본 확률만 표시'
   let summary=''
   if(forecast){
    const goal=forecast.minimum||1,hit=goal+'회 이상',below=goal===1?'미획득':(goal-1)+'회 이하'
    const pct=n=>forecast.certain||parseFloat(rate)===0?(n?'100%':'0%'):n>=99.995?'>99.99%':n<0.005?'<0.01%':n.toFixed(2)+'%'
    $('tag').innerHTML=I('layers')+esc(c.subject)+'　·　누적 확률 추정'
    const primary=none?below:hit,other=none?hit:below
    const value=none?forecast.miss:100-forecast.miss
    $('title').textContent=(streak?'다음 ':'')+forecast.draws+'회 중 '+rank+' '+primary+'　'+pct(value)
    $('desc').textContent=(streak?'같은 모집 '+streak.missed+'회 미획득　·　다음 1회 '+Number(forecast.next.toFixed(6))+'%':'누적 0회부터')+'　·　'+(forecast.increasing?'확률 상승 반영':'매회 기본 확률 가정')+(goal>1?'　·　중복 포함 등급 전체':'　·　등급 전체 기준')
    summary='<div class="drawSplit"><b>'+primary+' '+esc(pct(value))+'</b><span>'+other+' '+esc(pct(none?100-forecast.miss:forecast.miss))+'</span><i style="--hit:'+value+'%"></i></div>'
   }
   if(target&&forecast){
    const threshold=target.percent+'% '+(target.strict?'초과':'이상')
    const percent=n=>Number(n.toFixed(4))+'%'
    $('tag').innerHTML=I('layers')+esc(c.subject)+'　·　누적 0회부터 추정'
    $('title').textContent=rank+' 1회 이상 획득 확률　·　'+threshold+'　최소 '+forecast.draws+'회'
    $('desc').textContent='해당 등급 전체 기준　·　'+(forecast.increasing?'확률 상승 반영':'매회 기본 확률 가정')+(forecast.certain?'　·　확정':'　·　획득 보장 아님')
    summary='<div class="drawSplit"><span>'+(forecast.draws-1)+'회　'+percent(forecast.previous)+'</span><b>'+
     forecast.draws+'회　'+percent(100-forecast.miss)+'</b><i style="--hit:'+(100-forecast.miss)+'%"></i></div>'
   }
   const bars=g.distribution.map(([key,val])=>'<div><b>'+esc(key)+'</b><span><i style="width:'+parseFloat(val)+'%"></i></span><strong>'+esc(val)+'</strong></div>').join('')
   const rules=g.rules.map(([k,v])=>'<div><span>'+esc(k)+'</span><b>'+esc(v)+'</b></div>').join('')
   el.innerHTML=summary+'<section class="fieldGuide odds"><div class="rateBars">'+(forecast?'<small>1회 기준 · 등급별 기본 확률</small>':'')+bars+'</div><div class="fieldList">'+rules+'<small>출처　'+esc(c.label)+'　·　최신 공지 미확인</small></div></section>'
   return true
  }
  if(g.gearInfo||(g.metrics&&!g.labels)){
   const metrics=g.metrics||g.gearInfo
   $('tag').innerHTML=I('layers')+esc(g.category)
   const [label,answer]=metrics[0]
   const prefix=g.foodStat||g.profile?label+' ':g.entrance?'입장 ':g.caption||label.endsWith(' 비용')?label.split(' ')[0]+' ':g.schedule?label+' ':label.endsWith(' 피해')?'피해 ':''
   const list=g.skillOwner&&label==='기술 1'
   $('title').textContent=list?g.skillOwner+'　·　고유 기술 '+metrics.length+'개':(g.skillOwner||c.subject)+'　·　'+prefix+answer
   $('desc').textContent=g.caption||g.condition||(g.edition?'확장팩　'+g.edition:label==='강화 피해'?'기본 → 강화 후':label)
   const entry=typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext.entry:null
   if(g.historical){
    $('title').textContent=c.subject+'　·　현재 입장 명성 미확인'
    $('desc').textContent='아래 수치는 해당 시즌 공지 기준입니다'
   }
   const admission=!g.historical&&admissionSummary(label,answer,entry)
   if(admission){
    $('tag').innerHTML=I('layers')+admission.comparison
    $('title').textContent=c.subject+'　·　'+admission.verdict
    const level=metrics.find(([key])=>key==='입장 레벨')?.[1]
    const note=admission.ok?(level?'레벨 '+level+'도 필요':'다른 입장 조건 확인'):'최소 수치 기준'
    $('desc').textContent=[g.condition||g.caption,note].filter(Boolean).join('　·　')
   }
   if(g.points&&g.points<=20){
    const meter=document.createElement('span')
    meter.style.cssText='color:#74efd2;letter-spacing:.3em;margin-left:1em'
    meter.textContent='◆'.repeat(g.points)
    $('desc').append(meter)
   }
   const calendar=g.schedule?'<section class="harvest"><strong>파종일별 수확 횟수</strong>'+g.schedule.map(([date,count])=>'<div><span>'+esc(date)+'</span><b>'+esc(count)+'</b></div>').join('')+'</section>':''
   if(g.paired)$('title').textContent=c.subject+'　·　'+answer+'  /  '+metrics[1][1]
   if(g.cardPair)$('title').textContent=c.subject+'　·　'+label.split(' ')[0]+' '+answer+' / 피해 '+metrics[1][1]
   const target=typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext:null
   const strike=target?.strike
   const fight=g.category==='보스 체력'&&label==='체력'&&remainingHits(answer,strike)
   if(fight){
    const fmt=n=>n.toLocaleString('ko-KR')
    $('tag').innerHTML=I('swords')+'남은 체력 기준 · 예상 타수'
    $('title').textContent=c.subject+'　·　약 '+fmt(fight.hits)+'대 더'
    $('desc').textContent=g.condition+'　·　매 타격 피해 동일, 회복 제외'
    const details=[['남은 체력 '+strike.percent+'%',fmt(fight.hp)+' / '+answer],['한 대당 피해',fmt(strike.damage)],['마지막 타격에 필요한 피해',fmt(fight.last)]]
    const tip=metrics.find(([key])=>key==='피해 감소율')
    if(tip)details.push(tip)
    el.innerHTML='<section class="fieldGuide">'+picture(g.image)+'<div class="fieldList bossHits">'+details.map(([k,v])=>'<div><span>'+esc(k)+'</span><b>'+esc(v)+'</b></div>').join('')+'<small>출처　'+esc(c.label)+'　·　체력 비율은 추정값 · 최신 패치 미확인</small></div></section>'
    el.querySelector('.bossHits>div').style.setProperty('--left',strike.percent+'%')
    return true
   }
   const hit=directHit(g,target)
   if(hit){
    const {damage,left,copies,armor,total,price,shield}=hit
    const count=copies===1?'한 장':copies+'장'
    const outcome=left>0?'체력 '+left+' 남음':count+'으로 처치 가능'
    $('title').textContent=(target.upgraded?'강화 ':'')+c.subject+'　·　'+outcome
    $('desc').textContent=(g.edition?g.edition+'　·　':'')+'방어도 우선 차감　·　피해 보정 없음　·　비용 충족 시'
    const info=[['체력 + 방어도',target.hp+' + '+armor+' = '+(target.hp+armor)],
      ['총 피해',damage+' × '+copies+'장 = '+total],
      shield?['남은 방어도',shield]:[left>0?'추가 피해 필요':'초과 피해',Math.abs(left)]]
    if(price)info.push(price)
    el.innerHTML='<section class="fieldGuide">'+picture(g.image)+'<div class="fieldList">'+info.map(([k,v])=>'<div><span>'+esc(k)+'</span><b>'+esc(String(v))+'</b></div>').join('')+'<small>출처　'+esc(c.label)+'　·　최신 패치 미확인</small></div></section>'
    return true
   }
   const rows=metrics.slice(g.cardPair?2:list||g.paired||g.historical?0:1).map(([k,v])=>'<div><span>'+esc(k)+'</span><b>'+esc(v)+'</b></div>').join('')
   const cycle=g.category==='보스 체력'&&metrics.find(([key])=>key==='다음 회차')
   const rate=g.spawnRate
   const visual=Number.isFinite(rate)&&rate>=0&&rate<=100?'<span class="chanceDial" style="--rate:'+rate+'%"><strong>'+rate+'%</strong></span>':picture(g.image)
   el.innerHTML='<section class="fieldGuide">'+calendar+visual+'<div class="fieldList">'+rows+'<small>출처　'+esc(c.label)+'　·　최신 패치 미확인</small></div></section>'
   if(g.category==='재장전 시간'&&metrics.length===2&&label==='전술 재장전'&&
      metrics[1][0]==='빈 탄창'&&metrics.every(([,v])=>/^[0-9]{1,2}(?:[.][0-9]{1,3})?초$/.test(v)&&parseFloat(v)>0)){
    const peak=Math.max(...metrics.map(([,v])=>parseFloat(v)))
    el.querySelector('.fieldList>div').innerHTML='<span>조건별 시간</span><section class="cycles">'+
     metrics.map(([k,v])=>'<div><i style="width:'+100*parseFloat(v)/peak+'%"></i>'+esc(k)+'　'+esc(v)+'</div>').join('')+'</section>'
   }
   if(cycle){
    const currentHP=Number(answer.replace(/,/g,'')),nextHP=Number(cycle[1].split('·').pop().replace(/,/g,''))
    if(currentHP>0&&nextHP>0){
     const panel=el.querySelector('.fieldList'),last=panel.querySelector('div:last-of-type')
     const max=Math.max(currentHP,nextHP)
     const bar=n=>'<i style="width:'+100*n/max+'%"></i>'
     last.innerHTML='<span>회차별 체력</span><section class="cycles"><div>'+bar(currentHP)+esc(g.condition.split(' ')[0])+'　'+esc(answer)+'</div><div>'+bar(nextHP)+esc(cycle[1].replace(/ *· */,'　'))+'</div></section>'
    }
   }
   if(g.points){
    const bars=Array.from(el.querySelectorAll('.fieldList>div')).slice(1)
    const values=bars.map(row=>Number(row.querySelector('b').textContent))
    const max=Math.max(...values)
    if(max>0)bars.forEach((row,i)=>{
     const width=100*values[i]/max+'%'
     row.style.backgroundImage='linear-gradient(90deg,#56ebc82e '+width+',transparent '+width+')'
    })
   }
   if(admission&&entry.weekly){
    for(const row of el.querySelectorAll('.fieldList>div')){
     if(row.firstElementChild?.textContent==='주간 제한')row.classList.add('weeklyLimit')
    }
   }
   if(g.entrance)el.querySelector('.fieldGuide').classList.add('entrance')
   el.querySelectorAll('img').forEach(img=>{img.onerror=()=>img.remove();if(img.complete&&!img.naturalWidth)img.remove()})
   showDetail(c)
   return true
  }
  if(g.combination||g.unlockText){
   const combo=g.combination
   $('tag').innerHTML=I('layers')+(g.breakthrough?'돌파 조합':combo?'진화 조합':'해금 조건')
   $('title').textContent=combo?combo[1][0]+' 선택　·　'+combo[2][0]:g.catalogCost?g.matchedName:c.subject
   $('desc').textContent=combo?combo[0][0]+' '+g.level+' · '+combo[1][0]+' 보유':g.catalogCost?'공략에 기재된 명칭 기준':'해금 전 확인 사항'
   const line=(k,v)=>v?'<div><span>'+esc(k)+'</span><b>'+esc(v)+'</b></div>':''
   const chain=combo?'<div class="chain">'+combo.map(([name,url],i)=>(i?'<em>'+(i===1?'+':'→')+'</em>':'')+'<div>'+picture(url)+'<strong>'+esc(name)+'</strong></div>').join('')+'</div>':''
   const rows=combo?line(g.breakthrough?'지원품 효과':'진화 방법',g.action)+line('예외',g.exception):line('해금',g.unlockText)+line('주의',g.warning)+line('효과',g.effect)
   el.innerHTML='<section class="discovery">'+chain+'<div class="fieldGuide">'+picture(g.image)+'<div class="fieldList">'+rows+'<small>출처　'+esc(c.label)+(g.artSource?'　·　효과 및 이미지　'+esc(g.artSource):'')+'　·　최신 패치 미확인</small></div></div></section>'
   el.querySelectorAll('img').forEach(img=>{img.onerror=()=>img.remove();if(img.complete&&!img.naturalWidth)img.remove()})
   return true
  }
  if(g.production){
   $('tag').innerHTML=I('layers')+'생산 비용'
   const budget=typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext:null
   const stock=budget?.resources,goal=budget?.unitGoal
   const cap=unitCapacity(g.production,stock,goal,budget?.reserve)
   const count=cap?.count??(Number(c.q?.match(/ ([1-9]\d{0,2})기 생산 비용$/)?.[1])||1)
   $('title').textContent=c.subject+'　·　'+count+'기'
   $('desc').textContent=count>1?(g.note.includes('원작')?g.note:'유닛 생산 합계 · 건물 비용 제외'):g.note
   const metric=([key,value])=>'<div><span>'+esc(key)+'</span><b>'+esc(value)+'</b></div>'
   const costs=g.production.filter(([k,v])=>['광물','가스','인구수'].includes(k)&&/^\d+$/.test(v))
   const totals=costs.map(([k,v])=>[k,(count*Number(v)).toLocaleString('ko-KR')])
   const details=g.production.filter(row=>!costs.includes(row)).map(([k,v])=>[k.startsWith('생산 시간')?'1기 '+k:k,v])
   if(cap){
    $('tag').innerHTML=I('layers')+(stock.length===3?'자원과 남은 인구수 기준 · 생산 건물 제외':'보유 자원 기준 · 건물 및 인구 제한 제외')
    $('title').textContent=c.subject+'　최대 '+count+'기　·　한 기 더 뽑으려면 '+cap.need+' 부족'
    $('desc').textContent='생산 후 남는 자원　'+cap.remain+(g.note.includes('원작')?'　·　원작 기준':'')
   }
   if(cap&&budget.reserve){
    const {index,amount}=budget.reserve
    $('title').textContent=c.subject+'　최대 '+count+'기　·　'+['광물','가스'][index]+' '+amount+' 확보'
    $('desc').textContent+='　·　1기 추가에 '+cap.need+' 부족'
   }
   if(cap?.plan){
    const short=cap.plan.filter(r=>r.delta<0)
    $('title').textContent=c.subject+' '+goal+'기　·　'+(short.length?short.map(r=>r.key+' '+(-r.delta)).join(' · ')+' 부족':'생산 가능')
    $('desc').textContent='현재 최대 '+cap.count+'기　·　생산 조건 충족 가정'+(g.note.includes('원작')?'　·　원작 기준':'')
   }
   if(stock&&!cap){
    $('title').textContent=c.subject+'　·　1기 생산 비용'
    $('desc').textContent='필요 자원 정보가 불완전해 최대 생산량을 계산할 수 없어요'
   }
   if(cap||count>1)details.unshift(['1기 기준',costs.map(([k,v])=>k+' '+v).join('　')])
   const cards=cap?.plan?cap.plan.map(({key,total,held,delta})=>
    '<div class="unitPlan"><span>'+key+'　'+(key==='인구수'?'여유 ':'보유 ')+held+' / 필요 '+total+'</span><b class="'+(delta<0?'minus':'plus')+'">'+(delta<0?-delta+' 부족':delta?delta+' 남음':'수량 일치')+'</b></div>').join(''):totals.map(metric).join('')
   el.innerHTML='<section class="unitCost"><div class="resources">'+cards+'</div><div class="unitDetails">'+picture(g.unitIcon)+'<div class="fieldList">'+details.map(metric).join('')+'</div></div><small>출처　'+esc(c.label)+'　·　최신 패치 미확인</small></section>'
   const icon=el.querySelector('img')
   if(icon)icon.onerror=()=>icon.remove()
   return true
  }
  if(g.pity){
   $('tag').innerHTML=I('layers')+'픽업 천장'
   $('title').textContent='한정 '+c.subject+' · 최대 '+g.worst+'회'
   $('desc').textContent='누적 0회 · 기존 픽업 보장 없음'
   const row=(name,value)=>'<div><span>'+esc(name)+'</span><b>'+esc(value)+'</b></div>'
   el.innerHTML='<section class="fieldList pity">'+row('최고 등급 확정','최대 '+g.pity+'회')+row('최고 등급이 나왔을 때 픽업 확률',g.rate+'%')+(g.rate<100?row('픽업 확정까지',g.pity+'회 + '+g.pity+'회 = 최대 '+g.worst+'회'):'')+(g.tip?row(g.rate<100?'보장 조건':'누적 횟수',g.tip):'')+'<small>출처　'+esc(c.label)+'　·　공략 기준 · 최신 공지 미확인</small></section>'
   return true
  }
  if(g.capacity&&g.tiers){
   const n=g.capacity[g.selected],base=g.capacity[0]
   $('tag').innerHTML=I('layers')+(g.tiers.length===1?'장탄수':'장탄수 비교')+(g.catalogName&&g.catalogName!==c.subject?' · '+esc(g.catalogName):'')
   $('title').textContent=c.subject+'　·　'+g.tiers[g.selected]+' 탄창 '+n+'발'
   $('desc').textContent=(g.selected===0?'탄창 부착물 없음':'기본 '+base+'발 대비 +'+(n-base)+'발')+(g.ammo?'　·　탄약 '+g.ammo:'')+(g.season?'　·　자료 기준 시즌 '+g.season:'')
   const request=typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext:null
   const rounds=request?.rounds
   const planning=Number.isInteger(rounds)&&rounds>=0&&g.capacity.every(v=>Number.isInteger(v)&&v>0)
   if(planning){
    const full=Math.floor(rounds/n),extra=rounds%n
    $('tag').innerHTML=I('layers')+'예비탄 '+rounds+'발　·　장전된 탄 제외'
    $('title').textContent=c.subject+'　·　'+full+'탄창'+(extra?' + '+extra+'발':'　·　잔여 0발')
    $('desc').textContent=g.tiers[g.selected]+' 탄창 '+n+'발　·　한 탄창 더 채우려면 '+(n-extra)+'발 필요'+(g.ammo?'　·　'+g.ammo:'')+(g.season?'　·　시즌 '+g.season:'')
   }
   const goal=planning&&Number.isInteger(request.goal)&&request.goal>0?request.goal:0
   if(goal){
    const total=n*goal,delta=rounds-total
    $('title').textContent=c.subject+'　·　'+goal+'탄창 '+(delta<0?Math.abs(delta)+'발 더 필요':delta?'충족 · '+delta+'발 남음':'정확히 충족')
    $('desc').textContent=g.tiers[g.selected]+' 탄창　'+n+'발 × '+goal+' = '+total+'발'+(g.ammo?'　·　'+g.ammo:'')+(g.season?'　·　시즌 '+g.season:'')
   }
   const rows=g.capacity.map((v,i)=>{
    const target=v*goal,diff=rounds-target
    const fill=goal?Math.min(100,100*rounds/target):100*v/Math.max(...g.capacity)
    const result=goal?(diff<0?-diff+'발 부족':diff?diff+'발 남음':'수량 일치'):planning?Math.floor(rounds/v)+'탄창 + '+rounds%v+'발':''
    return '<div class="'+(i===g.selected?'chosen':'')+'"><span>'+esc(g.tiers[i])+'</span><i style="--fill:'+fill+'%"></i><b>'+(goal?target:v)+'발</b>'+(planning?'<strong>'+result+'</strong>':'')+'</div>'
   }).join('')
   const caption=goal?'<section class="magCaption">등급별 '+goal+'탄창 필요량　·　막대는 예비탄 충족률</section>':''
   el.innerHTML='<section class="fieldGuide magazine">'+picture(g.image||'')+'<div class="fieldList">'+caption+rows+'<small>'+esc([c.label,g.verifiedBy].filter(Boolean).join(' · '))+'　·　최신 패치 미확인</small></div></section>'
   el.querySelectorAll('img').forEach(img=>{img.onerror=()=>img.remove();if(img.complete&&!img.naturalWidth)img.remove()})
   return true
  }
  if(g.passivePlan&&g.buildName){
   $('tag').innerHTML=I('layers')+esc(c.subject)+' · 공략 작성자 추천 1위'
   $('title').textContent=g.buildName
   $('desc').textContent='패시브 투자 우선순위　·　현재 시즌 및 실제 사용률 미확인'
   const stages=g.passivePlan.map(([stage,picks])=>'<div><span>'+esc(stage)+'</span><b>'+esc(picks)+'</b></div>').join('')
   el.innerHTML='<section class="fieldGuide"><div class="fieldList">'+stages+'<small>출처　'+esc(c.label)+'　·　단계별 상위 3개</small></div></section>'
   return true
  }
  if(g.runes&&g.catalog){
   $('tag').innerHTML=I('layers')+'룬 삽입 순서'
   $('title').textContent=c.subject
   $('desc').textContent=g.note
   if(queryContext?.request===seq&&queryContext.slots&&queryContext.slots!==g.runes.length)
    $('desc').textContent='수량 불일치 · 질문 '+queryContext.slots+'개 / 출처 '+g.runes.length+'개 · '+g.note
   if(g.edition)$('desc').textContent=g.edition+' · '+$('desc').textContent
   const steps=g.runes.map((name,i)=>'<div><span>'+String(i+1).padStart(2,'0')+'</span><strong>'+esc(name)+'</strong></div>').join('<em>→</em>')
   const base=g.catalog.map(([key,value])=>'<div><span>'+esc(key)+'</span><b>'+esc(value)+'</b></div>').join('')
   el.innerHTML='<section class="discovery"><div class="chain sockets">'+steps+'</div><div class="fieldGuide"><div class="fieldList">'+base+'<small>출처　'+esc(c.label)+'　·　최신 패치 미확인</small></div></div></section>'
   return true
  }
  if(g.catalog){
   $('tag').innerHTML=I('layers')+(g.label||(g.weapon?'무기 정보':'제작 재료'))
   const request=typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext:null
   const refill=g.yieldCount&&request?.refill
   const wanted=refill?Math.max(0,refill.goal-refill.owned):request?.goal||Number(c.q?.match(/ ([1-9]\d{0,2})개 제작법 재료$/)?.[1])
   const runs=wanted&&g.yieldCount?Math.ceil(wanted/g.yieldCount):0
   let amounts=runs||refill?g.catalog.map(([name,v])=>[name,parseInt(v,10)*runs+'개']):g.catalog
   const ingredient=request?.ingredient
   const matches=ingredient?amounts.filter(([name])=>name.split(' 또는 ').includes(ingredient)):[]
   const focus=matches.length===1?matches[0]:null
   $('title').textContent=c.subject+(runs?'　'+wanted+'개 목표'+(focus?'　·　'+ingredient+' '+focus[1]:''):'')
   // Show a unique possible contraction with its full source label.
   // Never use it for inventory arithmetic or persist as a recognised alias.
   if(runs&&ingredient&&!matches.length&&/^[가-힣]{2}$/.test(ingredient)){
    const near=amounts.filter(([name])=>/^[가-힣] [가-힣]{2}$/.test(name)&&name[0]+name[3]===ingredient)
    if(near.length===1)$('title').textContent+='　·　유사 재료 '+near[0].join(' ')
   }
   if(ingredient&&!runs&&!refill){
    $('title').textContent=c.subject+'　·　1회 기준 '+(focus?ingredient+' '+focus[1]:'재료 미확인')
   }
   const total=runs*g.yieldCount
   const split=(runs||refill)&&amounts.length<=3
   const extra=total-wanted
   const remainder=extra?extra+'개 남음':'목표 수량과 일치'
   $('desc').textContent=(runs?g.yieldCount+'개씩 × '+runs+'회 = '+total+'개　·　'+(split?'':remainder+'　·　'):'')+g.note
   if(ingredient&&!runs&&wanted>1)$('desc').textContent='생산량 미확인 · 목표 수량의 총재료는 계산할 수 없어요'
   if(refill){
    $('title').textContent=c.subject+'　'+refill.owned+'개 → 목표 '+refill.goal+'개　·　'+(runs?'추가 제작 '+runs+'회':'이미 충족')
    $('desc').textContent=(runs?g.yieldCount+'개씩 × '+runs+'회 = '+total+'개 제작':'추가 재료 없음')+'　·　최종 '+(total+refill.owned)+'개　·　'+g.note
   }
   if(runs&&request?.materials){
    const held=amounts.map(()=>null)
    const options=amounts.map(([name])=>name.split(' 또는 ').map(digest))
    for(const {material,owned} of request.materials){
     const hits=options.map(group=>group.includes(digest(material)))
     if(hits.filter(Boolean).length!==1)continue
     const index=hits.indexOf(true)
     held[index]=(held[index]||0)+owned
    }
    const missing=amounts.map(([,v],i)=>held[i]===null?null:Math.max(0,parseInt(v,10)-held[i]))
    const count=missing.filter(n=>n>0).length
    $('title').textContent=c.subject+' '+wanted+'개 목표　·　'+(count?'재료 '+count+'종 부족':missing.includes(null)?'일부 재고 미확인':'재료 충분')
    amounts.forEach((row,i)=>{
     row[1]='필요 '+row[1]+'　·　'+(held[i]===null?'보유량 미확인':'보유 '+held[i]+'개　·　'+(missing[i]?missing[i]+'개 부족':'충분'))
    })
   }
   const meter=split&&runs?'<section class="batchMeter" style="--needed:'+100*wanted/total+'%"><span>'+(refill?'부족분 ':'필요 ')+wanted+'개</span><strong>'+remainder+'</strong></section>':''
   if(!runs&&!refill&&g.yieldCount)$('title').textContent+='　·　한 번에 '+g.yieldCount+'개'
   const slots=Array.isArray(g.slotIds)&&g.slotIds.length===9&&g.slotIds.every(i=>Number.isInteger(i)&&i>=0&&i<=g.catalog.length)
     &&g.catalog.every(([,v],i)=>g.slotIds.filter(id=>id===i+1).length+'개'===v)
   const tile=i=>i?'<i class="matId id'+i+'">'+i+'</i>':'<i></i>'
   const pattern=slots?'<section class="craftPattern" aria-label="한 번 제작할 때의 재료 번호">'+g.slotIds.map(tile).join('')+'</section>':Array.isArray(g.grid)&&g.grid.length===9&&g.catalog.length===1?
    '<section class="craftPattern" aria-label="제작대 배치">'+g.grid.map(filled=>'<i class="'+(filled?'filled':'')+'"></i>').join('')+'</section>':''
   const peak=!request?.craftLimit&&!runs&&!refill&&amounts.length>1&&amounts.every(([,v])=>/^[1-9]\d*개$/.test(v))?
    Math.max(...amounts.map(([,v])=>parseInt(v,10))):0
   if(peak&&g.yieldCount&&!g.label)$('tag').innerHTML=I('layers')+'제작 재료 '+amounts.length+'종'
   const units=ingredient&&focus&&!runs&&amounts.length===1&&/^([1-9]|1[0-9]|20)개$/.test(focus[1])?
    '<div aria-hidden="true" class="unitTiles">'+'<i></i>'.repeat(parseInt(focus[1],10))+'</div>':''
   const stock=request?.craftLimit
   if(stock&&stock.subject===c.subject){
    const plan=maxCraft(g,stock.items)
    $('tag').innerHTML=I('layers')+'보유 재료로 제작'
    $('title').textContent=c.subject+(plan?'　·　최대 '+plan.total+'개':'　·　최대 수량 미확인')
    $('desc').textContent=plan?g.yieldCount+'개씩 × '+plan.runs+'회　·　막대는 재료별 사용 비율　·　'+g.note:'재료 이름·수량 또는 생산량 미확인　·　1회 기준'
    if(plan)amounts=plan.rows.map(({label,held,cost})=>{
     const left=held-plan.runs*cost
     return [label,'보유 '+held+'개 · 남음 '+left+'개'+(left<cost?' · 다음 회차 '+(cost-left)+'개 부족':''),held?100*(held-left)/held:0]
    })
   }
   const ingredientRow=([k,v,usage],index)=>{
    const style=stock&&Number.isFinite(usage)?' class="ingredientAmount" style="--share:'+usage+'%"':peak?' class="ingredientAmount" style="--share:'+100*parseInt(v,10)/peak+'%"':''
    return '<div'+style+'><span>'+(slots?tile(index+1):'')+esc(k)+'</span><b>'+esc(v)+'</b></div>'
   }
   el.innerHTML='<section class="fieldGuide catalog">'+pattern+picture(g.image)+'<div class="fieldList">'+amounts.map(ingredientRow).join('')+units+meter+'<small>출처　'+esc(c.label)+'　·　최신 패치 미확인</small></div></section>'
   const img=el.querySelector('img')
   if(img&&g.yieldCount){
    img.onload=()=>{if(img.naturalWidth<=64)img.style.imageRendering='pixelated'}
    if(img.complete)img.onload()
   }
   if(img){img.onerror=()=>img.remove();if(img.complete&&!img.naturalWidth)img.remove()}
   return true
  }
  if(g.unlock){
   $('tag').innerHTML=I('layers')+'진행 조건'
   $('title').textContent=c.subject+'　'+g.scope
   const hearts=g.unlock[0][0]==='필요 체력'?parseInt(g.unlock[0][1],10):0
   $('desc').textContent='공략 기준 · 최신 패치 미확인'
   const meter=hearts>0&&hearts<=24?'<i class="lifeMeter" aria-hidden="true">'+'♥'.repeat(hearts)+'</i>':''
   el.innerHTML='<section class="fieldList unlock">'+g.unlock.map(([k,v],i)=>'<div><span>'+esc(k)+'</span>'+(i?'':meter)+'<b>'+esc(v)+'</b></div>').join('')+'<small>출처　'+esc(c.label)+'</small></section>'
   return true
  }
  if(g.gates){
   $('tag').innerHTML=I('layers')+'관문별 보상'
   $('title').textContent=c.subject+'　'+g.mode
   const total=g.totals.find(([k])=>k.startsWith('1-'+g.gates.length+'관')||k.startsWith('1~'+g.gates.length+'관')||k.startsWith('1–'+g.gates.length+'관'))
   $('desc').textContent=total?total[0]+'　·　'+g.currency+' '+Number(total[1]).toLocaleString('ko-KR')+'　·　더보기 후 '+(total[1]-total[2]).toLocaleString('ko-KR'):g.currency+' 기준 · 더보기 비용 별도'
   if(g.asOf)$('desc').textContent=g.asOf+' 자료 · 귀속 50% 포함 · 최신 패치 미확인'
   const fmt=x=>Number(x).toLocaleString('ko-KR')
   const peak=Math.max(1,...g.gates.map(([,v,fee])=>v-fee))
   const bar=net=>' class="ingredientAmount" style="--share:'+Math.max(0,net/peak*100)+'%"'
   const line=([k,v,fee],sum)=>'<div class="'+(sum?'subtotal':'')+'"><span>'+esc(k)+'</span><b>'+fmt(v)+'</b><span>−'+fmt(fee)+'</span><b'+(sum?'':bar(v-fee))+'>'+fmt(v-fee)+'</b></div>'
   el.innerHTML='<section class="payout"><div><span>구간</span><span>'+esc(g.currency)+'</span><span>더보기 비용</span><span>더보기 후</span></div>'+g.gates.map(r=>line(r,false)).join('')+g.totals.map(r=>line(r,true)).join('')+'<small>출처　'+esc(c.label)+'　·　최신 패치 미확인</small></section>'
   return true
  }
  if(g.habitat){
   $('tag').innerHTML=I('map-pin')+'출현 조건'
   $('title').textContent=c.subject
   const hours=g.habitat.find(([k])=>/^(시간|시간대)$/.test(k))?.[1]
   const place=g.habitat.find(([k])=>/^(장소|위치)$/.test(k))?.[1]
   $('desc').textContent=(g.castRange?g.castRange:hours&&place&&hours.length+place.length<=42?hours+'　·　'+place:'장소와 시간 · 포획 조건')+'　·　최신 패치 미확인'
   if(g.suggestedCatch)$('title').textContent=g.suggestedCatch+' 기준　·　'+c.subject+'와 동일 여부 미확인'
   const check=!g.suggestedCatch&&catchWindow(g.habitat,typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext:null)
   if(check){
    $('title').textContent=(g.catalogName||c.subject)+'　·　'+check.text
    if(g.catalogName)$('tag').innerHTML=I('map-pin')+'도감 표기 · '+esc(g.catalogName)
    $('desc').textContent=check.hint+'　·　'+(g.habitat.find(([k])=>/^(장소|위치)$/.test(k))?.[1]||'포획 조건')+'　·　최신 패치 미확인'
   }
   const rowState=k=>check?.checks?.[k]??(check?.key===k?check.inside:undefined)
   el.innerHTML='<section class="fieldGuide catchInfo"><div class="fieldList">'+g.habitat.map(([k,v])=>'<div class="'+(rowState(k)===undefined?'':rowState(k)?'inRange':'outRange')+'"><span>'+esc(k)+'</span><b>'+esc(v)+'</b></div>').join('')+'<small>출처　'+esc(c.label)+'</small></div></section>'
   const box=el.querySelector('.catchInfo')
   const maps=[g.locationMap,g.secondMap].filter(m=>m&&photoURL(m.src))
   if(!maps.length||localStorage.images5==='off'){
    if(g.portrait)box.insertAdjacentHTML('afterbegin',picture(g.portrait))
    else showDetail(c)
    return true
   }
   const stack=document.createElement('div')
   stack.className=maps.length===2?'catchPair':'catchSingle'
   box.prepend(stack)
   for(const map of maps){
    const frame=document.createElement('figure'),img=new Image()
    frame.className='catchMap'
    img.referrerPolicy='no-referrer'
    img.alt=c.subject+' 출현 지도'
    img.onload=()=>{
     if(!frame.isConnected)return
     for(const [x,y] of map.pins){
      const pin=document.createElement('i')
      pin.style.left=x*100+'%';pin.style.top=y*100+'%'
      frame.append(pin)
     }
    }
    img.onerror=()=>{frame.remove();if(!stack.childElementCount)stack.remove()}
    frame.append(img)
    stack.append(frame)
    img.src=map.src
   }
   return true
  }
  if(g.requirements||g.seconds||g.effectTime){
   const skill=!!(g.seconds||g.effectTime)
   $('tag').innerHTML=I(skill?'swords':'layers')+(skill?'스킬 정보':'착용 조건')
   $('title').textContent=c.subject
   $('desc').textContent=skill?g.description:g.condition
   if(g.effectTime){
    $('title').textContent=c.subject+'　·　'+g.effectTime
    $('desc').textContent='효과 지속 시간　·　기본 기술 기준'
   }else if(skill&&typeof queryContext!=='undefined'&&queryContext?.request===seq&&queryContext.reuse){
    $('title').textContent=c.subject+'　·　기본 '+g.seconds
    $('desc').textContent='재사용 대기시간　·　감소 효과 제외'
   }
   const row=(k,v)=>v?'<div class="extraLine"><span>'+esc(k)+'</span><b>'+esc(v)+'</b></div>':''
   if(!skill&&typeof queryContext!=='undefined'&&queryContext?.request===seq&&queryContext.oneHand){
    $('title').textContent=c.subject+'　·　한 손 요구치'
    $('desc').textContent='기본 능력치 기준　·　양손 보정 제외'
   }
   const stats=!skill&&typeof gearStats!=='undefined'&&gearStats?.request===seq?gearStats.stats:null
   if(stats){
    const missing=g.requirements.filter(([k,v])=>stats[k]<Number(v))
    const unknown=g.requirements.some(([k])=>stats[k]===undefined)
    const total=missing.reduce((sum,[k,v])=>sum+Number(v)-stats[k],0)
    $('title').textContent=c.subject+'　·　'+(total?(unknown?'최소 ':'')+total+'포인트 부족':unknown?'일부 능력치 미확인':'요구치 충족')
    $('desc').textContent='한 손 기준　·　현재 → 필요'+(unknown?'　·　미확인 수치 제외':'')
   }
   let required=g.requirements
   if(!skill&&g.twoHand){
    const base=Number(required.find(([k])=>k==='근력')?.[1]),scale=Math.round(Number(g.gripFactor)*100)
    const estimate=base>0&&scale>100&&g.gripSource&&!/쌍|한 쌍/.test(g.weaponType)
    $('title').textContent=c.subject+'　·　'+(estimate?'양손 근력 '+Math.ceil(base*100/scale)+' 예상':'양손 보정 미확인')
    $('desc').textContent=estimate?'기본 근력 '+base+' ÷ '+g.gripFactor+' 올림　·　일반 무기 기준, 예외 미확인':'아래는 기본 요구치예요'
    if(estimate){
     const minimum=Math.ceil(base*100/scale)
     required=required.map(([k,v])=>k==='근력'?['근력 예상',minimum]:[k,v])
     if(minimum<base)$('desc').textContent='기본 '+base+' ÷ '+g.gripFactor+' 올림　·　근력 '+(base-minimum)+' 절약 예상　·　예외 미확인'
    }
   }
   const statCard=([k,v])=>{
    const current=stats?.[k],delta=Number(v)-current
    const hint=current===undefined?'현재 미확인':delta>0?'+'+delta+' 필요':'충족'
    return '<div>'+esc(k)+'<b>'+esc(current===undefined?v:current+' → '+v)+'</b>'+(stats?'<small>'+hint+'</small>':'')+'</div>'
   }
   const phases=g.effectTime&&/^시전 ([0-9]+(?:[.][0-9]+)?)초, 회복 ([0-9]+(?:[.][0-9]+)?)초$/.exec(g.cast)
   const times=phases&&[Number(phases[1]),parseFloat(g.effectTime),Number(phases[2])]
   const chart=times&&times.every(n=>Number.isFinite(n)&&n>0)?
    '<div class="phaseBars">'+times.map((v,i)=>'<div><span>'+['시전','효과 지속','회복'][i]+'</span><i style="width:'+v*100/Math.max(...times)+'%"></i><b>'+v+'초</b></div>').join('')+'</div>':''
   const content=g.effectTime?
    (chart||'<div class="timing"><span>효과 지속 시간</span><b>'+esc(g.effectTime)+'</b></div>'+row('시전과 회복',g.cast))+row('최대 공격 횟수',g.hitLimit):skill?
    '<div class="timing">'+picture(g.image)+'<span>재사용 대기시간</span><b>'+esc(g.seconds)+'</b></div>'+row('효과 지속',g.duration)+row('시전과 회복',g.cast)+(g.extras||[]).map(([k,v])=>row(k,v)).join(''):
    '<div class="needed">'+picture(g.image)+required.map(statCard).join('')+'</div>'+((g.weaponType||g.technique)?'<div class="weaponInfo">'+row('무기 유형',g.weaponType)+row('전투 기술',g.technique)+'</div>':'')+row('획득처',g.location)
   el.innerHTML='<section class="gameStats">'+content+'<small>출처　'+esc(c.label)+(g.twoHand&&g.gripSource?'　·　보정 '+esc(g.gripSource):'')+'　·　'+(skill?'기술 설명 기준 · 최신 패치 미확인':'공략 기준 · 최신 패치 미확인')+'</small></section>'
   if(skill&&!g.effectTime&&timed){
    const clock=skillClock,base=parseFloat(g.seconds),value=el.querySelector('.timing b')
    const initial=remainingSeconds(base,clock.seconds,0)
    $('desc').textContent='기본 '+g.seconds+'　·　질문 시 '+initial+'초 남음　·　가속·초기화 제외'
    value.parentElement.classList.add('countdown')
    el.querySelector('.timing span').textContent='예상 남은 시간'
    function tick(){
     if(!value.isConnected||skillClock!==clock||clock.request!==seq)return
     const left=remainingSeconds(base,clock.seconds,Date.now()-clock.at)
     value.textContent=left>=60?Math.floor(left/60)+'분 '+String(left%60).padStart(2,'0')+'초':left?left+'초':'사용 가능 예상'
     value.parentElement.style.setProperty('--ready',Math.max(0,100*(1-left/base))+'%')
     if(left)setTimeout(tick,1000)
    }
    tick()
   }
   const img=el.querySelector('img')
   if(img)img.onerror=()=>img.remove()
   return true
  }
  if(g.chart||g.supplies){
   const data=g.chart||g.supplies,weak=!!g.chart
   const dense=!weak&&data.length>6
   const label=weak?'약점 속성':g.category+' 재료'
   $('tag').innerHTML=I(weak?'swords':'layers')+label
   $('title').textContent=weak?c.subject+'　·　'+g.best.join(' · ')+(g.multiplier?' '+g.multiplier:' 속성'):c.subject
   const tip=!weak?'':g.part?'추천 부위　'+g.part:g.avoid?'피해가 적게 들어가는 타입　'+g.avoid:'가장 효과적인 속성　'+g.best.join(' · ')
   $('desc').textContent=weak?tip:label+'　'+data.length+'종'+(g.scope?'　·　'+g.scope:'')
   const context=weak&&typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext:null
   const pair=context?.elements,element=context?.element
   const factor=element&&elementFactor(data.concat(g.resistances||[]),element)
   if(element){
    $('tag').innerHTML=I('swords')+'타입별 피해 배율'
    $('title').textContent=c.subject+'　·　'+element+' '+(factor||'배율 미확인')
    $('desc').textContent=tip+'　·　최신 패치 미확인'
   }
   const result=pair&&compareElements(data,pair)
   if(pair){
    $('tag').innerHTML=I('swords')+'속성 비교 · '+esc(result?.winner||'자료 부족')
    if(result){
     $('title').textContent=c.subject+'　·　'+result.text
     if(result.detail)$('desc').textContent=result.detail
    }
    else $('desc').textContent=pair.join(' · ')+' 비교 불가　|　전체 약점 기준'
   }
   const stock=!weak&&typeof queryContext!=='undefined'&&queryContext?.request===seq?queryContext:null
   const plan=materialPlan(data,stock)
   const highlights=new Map()
   if(stock?.items){
    const plans=stock.items.map(item=>materialPlan(data,item))
    for(const item of plans){
     if(!item?.name||plans.filter(p=>p?.name===item.name).length!==1)continue
     highlights.set(item.name,item)
    }
    const missing=plans.filter(p=>!p||p.missing).length
    $('tag').innerHTML=I('layers')+label+'　·　'+(missing?'이름 불일치 '+missing+'종 계산 보류':'보유량 반영')
    const summary=plans.map((p,i)=>p?.missing?'유사 후보 '+(p.name||'없음'):p.name+' '+(p.left?p.left+'개 부족':'충족')).join('　·　')
    $('title').textContent=c.subject+'　·　'+(summary.length<=38?summary:'재료 '+plans.length+'종 비교')
   }
   if(plan){
    $('title').textContent=c.subject+'　·　'+(plan.missing?(plan.name?'유사 재료 · '+plan.name:'재료명 불일치 · 계산 보류'):plan.name+(plan.left?' '+plan.left+'개 부족':' 수량 충족'))
    if(plan.missing&&plan.name)$('tag').innerHTML=I('layers')+'재료명 불일치 · 계산 보류'
    if(!plan.missing)$('tag').innerHTML=I('layers')+label+'　·　보유 '+plan.owned+' / 필요 '+plan.total
   }
   function datum([key,value]){
    const item=highlights.get(key)
    const matched=factor&&key===element||result&&pair.includes(key)
    const state=matched?'compared':weak&&g.best.includes(key)?'top':item?.missing?'materialUncertain':item||plan?.name===key?'materialFocus':''
    const amount=item&&!item.missing?item.owned+' / '+value+' · '+(item.left?item.left+' 부족':'충족'):item?'후보 · '+value:value
    return '<div class="'+state+'"><span>'+esc(key)+'</span><b>'+esc(String(amount))+'</b></div>'
   }
   const feature=g.multiplier?'<div class="bestStat">공격 타입별 피해 배율</div>':weak?'<div class="bestStat">추천 속성 <b>'+esc(g.best.join(' · '))+'</b></div>':''
   const parts=weak&&Array.isArray(g.partScores)&&g.best.length===1?g.partScores.slice(0,5):[]
   const bars=parts.length>=2&&parts[0][1]>0&&parts.every(([name,v])=>typeof name==='string'&&Number.isInteger(v)&&v>=0&&v<=parts[0][1])
    ?'<section class="partScores"><strong>'+esc(g.best[0])+' 속성 육질</strong>'+parts.map(([name,v])=>
     '<div><span>'+esc(name)+'</span><b>'+v+'</b><i style="width:'+100*v/parts[0][1]+'%"></i></div>').join('')+'</section>':''
   el.innerHTML='<section class="fieldGuide '+(weak?'affinity':dense?'supplies dense':'supplies')+'">'+(bars||picture(g.image))+'<div>'+feature+
    '<div class="guideData" style="--cols:'+data.length+'">'+data.map(datum).join('')+'</div>'+
    '<small>출처　'+esc(c.label)+(weak?(g.multiplier?'　·　타입별 피해 배율':'　·　원문 별점 기준'):'　·　'+esc(label)+' 기준')+'</small></div></section>'
   const img=el.querySelector('img')
   if(img)img.onerror=()=>img.remove()
   showDetail(c)
   return true
  }
  if(g.metrics){
   const first=g.metrics[0],focus=g.target
   $('tag').innerHTML=I('layers')+(g.upgrade?'강화 확률':'거리별 피해량')
   $('title').textContent=c.subject+'　'+(g.upgrade?first[0]:g.labels[focus]+' 피해량')
   $('desc').textContent=(g.context||'출처 표 기준')+(g.secondPatch?.startsWith('패치')&&g.context?.startsWith('패치')&&g.context!==g.secondPatch?' · 출처별 패치 다름':'')
   const label=g.upgrade?'구간':'거리'
   const row=(items,tag)=>'<div>'+items.map((v,i)=>'<'+tag+(i===focus+1?' class="focus"':'')+'>'+esc(v)+'</'+tag+'>').join('')+'</div>'
   el.innerHTML='<section class="readings">'+
    '<div class="readout"><div>'+esc(g.labels[focus])+(g.upgrade?' 확률':' 피해량')+'<b>'+esc([...new Set(g.metrics.map(r=>r[focus+1]))].join(' / '))+'</b></div>'+picture(g.image)+'</div>'+
    '<div class="metricGrid">'+row([label,...g.labels],'span')+g.metrics.map(r=>row(r,'b')).join('')+'</div>'+
    (g.note?'<div class="metricNote">'+esc(g.note)+'</div>':'')+
    '<small>출처　'+esc(c.label)+(g.second?'　·　'+esc(g.second)+(g.secondPatch?.startsWith('패치')?' ('+esc(g.secondPatch)+')':'')+(g.agrees?' 수치 일치':' 표가 다름 · 첫 출처 기준'):'　·　공개 공략 자료')+'</small></section>'
   el.querySelectorAll('img').forEach(img=>{img.onerror=()=>img.remove()})
   return true
  }
  const credit='<small>출처　'+esc(c.label)+'　·　'+(g.steps?'첫 번째 빌드 기준':'공략 작성자 추천')+'</small>'
  $('tag').innerHTML=I('layers')+(g.steps?'스킬 성장 순서':'장비 세팅')
  $('desc').textContent=g.steps?g.title:'추천 '+g.field
  el.innerHTML='<section class="priority">'+(g.steps?
   '<div class="eyebrow">먼저 마스터할 순서</div><div class="keyline">'+g.steps.map(([k,name,img])=>'<div>'+picture(img)+'<b>'+esc(k)+'</b>'+esc(name)+'</div>').join(' → ')+'</div>'+
   (g.levels.length?'<div class="eyebrow">레벨별 스킬</div><div class="ranks">'+g.levels.map((k,i)=>'<div><small>'+(i+1)+'</small>'+esc(k)+'</div>').join('')+'</div>':''):
   '<div class="setPiece">'+picture(g.image)+'<div><b>'+esc(g.name)+'</b><strong>'+esc(g.count)+'세트</strong></div></div>')+credit+'</section>'
  el.querySelectorAll('img').forEach(img=>{img.onerror=()=>img.remove()})
  return true
 }
 const recipe=f.ingredients?.length
 const fields=recipe?f.ingredients:f.conditions
 if(fields?.length&&!f.point){
  const title=recipe?'제작 재료':'출현 조건'
  $('desc').textContent=title+' · '+fields.length+(recipe?'종':'개 항목')
  const time=v=>v.replace(/\b(1[0-2]|[1-9])\s*(am|pm)\b/gi,(_,h,ap)=>String(+h%12+(ap.toLowerCase()==='pm'?12:0)).padStart(2,'0')+':00')
  el.innerHTML='<div class="fieldList">'+fields.map(([name,v])=>'<div><span>'+esc(name)+'</span><b>'+esc(recipe?v+'개':time(v)).replaceAll(' │ ','<br>')+'</b></div>').join('')+'<small>출처　'+esc(c.label)+'</small></div>'
  return true
 }
 if(c.view==='map'&&f.point){
  const b=briefInput(c),raw=b?.first.part
  if(!c.brief&&raw&&/[가-힣]/.test(raw)&&raw.length<145){c.brief=raw;c.nativeText=true}
  $('desc').textContent=f.terrain?'공략과 지도 좌표 일치':'웹 공략 기준'
  const copy=c.brief||'출처에서 좌표를 확인했어요.'
  el.innerHTML='<div class="where"><div class="eyebrow">'+I('map-pin')+'출현 좌표</div><div class="point">'+f.point.split(', ').map((n,i)=>'<b><em>'+('XY'[i])+'</em>'+esc(n)+'</b>').join('')+'</div><p>'+esc(copy)+'</p><small>위치 정보 · '+esc(c.label)+'</small></div>'
  return true
 }
 if(c.view!=='loot'||!f.rates?.length)return false
 const list=f.rates,official=list.filter(row=>row[2]===1),unknown=list.filter(row=>row[2]===3)
 const additional=list.filter(row=>row[2]===2||row[2]===0)
 const count=list.length-unknown.length
 const domain=url=>url?new URL(url).hostname:''
 $('desc').textContent='아이템 '+list.length+'종 · 확률 확인 '+count+'종'
 const section=(text,rows)=>!rows.length?'':'<section class="drops"><div>'+text+'<span>확률</span></div>'+rows.map(([name,percent,group,original,icon])=>'<div class="'+(group===3?'missing':'')+'">'+(localStorage.images5!=='off'&&photoURL(icon)?'<img alt="" referrerpolicy="no-referrer" src="'+esc(icon)+'">':I('gem'))+'<span>'+esc(name)+'</span><b>'+esc(percent)+'</b></div>').join('')+'</section>'
 const split=Math.ceil(list.length/2)
 const left=official.length?section('고유 아이템 · 1종 확정',official)+section('확률 자료 없음',unknown):section('드롭 아이템',list.slice(0,split))
 const right=official.length?section('추가 드롭',additional):section('드롭 아이템',list.slice(split))
 const basis=f.rateUrl?'확률 · '+domain(f.rateUrl)+' 기준　/　비공식 자료로 패치에 따라 달라질 수 있어요.':'확률을 확인할 수 없어요.'
 el.innerHTML='<div class="loot"><div class="panes"><div>'+left+'</div><div>'+right+'</div></div><small>'+esc(basis)+(f.localUrl?'　목록 · '+esc(domain(f.localUrl)):'')+'</small></div>'
 el.querySelectorAll('img').forEach(img=>img.onerror=()=>{img.style.visibility='hidden'})
 const fit=()=>{
  if(current!==c||!el.firstChild)return
  const box=el.firstChild
  box.style.zoom=1
  for(let z=.98;z>.55&&el.scrollHeight>el.clientHeight+2;z-=.025)box.style.zoom=z
 }
 window.onresize=fit;requestAnimationFrame(fit)
 return true
}

// A second result is valid only for the primary answer still on screen.
function addDetail(n,extra){
 if(n+1!==seq||!extra||!current?.facts?.guide||current.busy||current.g!==game)return
 current.detail=extra
 persist()
 showDetail(current)
}
function showDetail(c){
 const extra=c.detail,box=$('results').querySelector('.fieldGuide')
 if(!box||!extra||!photoURL(extra.url))return
 const g=c.facts.guide
 const source=box.querySelector('small')
 if(g.foodStat&&photoURL(extra.foodImage)&&localStorage.images5!=='off'&&!box.querySelector('img')){
  const img=new Image()
  img.referrerPolicy='no-referrer';img.alt=c.subject
  img.onload=()=>{
   if(!box.isConnected||box.querySelector('img'))return
   box.prepend(img)
   source.textContent+='　·　이미지　'+new URL(extra.url).hostname
  }
  img.src=extra.foodImage
  return
 }
 if(g.levelRange&&extra.synced){
  $('desc').textContent='참가 레벨 '+g.levelRange+'　·　상한 초과 시 자동 조율'
  source.textContent='공략　'+c.label+'　·　레벨　'+new URL(extra.url).hostname
  return
 }
 if(g.ammoSize&&extra.capacity){
  if(box.querySelector('.capacity'))return
  const row=document.createElement('div')
  row.className='capacity'
  row.innerHTML='<span>일반 → 대용량</span><b>'+esc(extra.capacity)+'</b>'
  source.before(row)
  source.textContent+='　·　장탄수　'+new URL(extra.url).hostname
  return
 }
 if(g.gearInfo&&photoURL(extra.map)&&localStorage.images5!=='off'){
  const img=new Image()
  img.referrerPolicy='no-referrer';img.alt=g.location
  img.onload=()=>{
   if(!box.isConnected)return
   box.querySelector('img')?.remove()
   img.style.width='44%'
   box.prepend(img)
   source.textContent+='　·　지도　'+new URL(extra.url).hostname
  }
  img.src=extra.map
  return
 }
 if(g.habitat&&photoURL(extra.portrait)){
  const cost=Number(extra.sale)
  if(Number.isSafeInteger(cost)&&cost>0)$('desc').textContent='판매가　'+cost.toLocaleString('ko-KR')
  source.textContent='조건　'+c.label+'　·　도감　'+new URL(extra.url).hostname
  if(localStorage.images5!=='off'&&!box.querySelector('img')){
   const img=new Image()
   img.referrerPolicy='no-referrer';img.alt=c.subject;img.onerror=()=>img.remove()
   img.src=extra.portrait;box.prepend(img)
  }
 }
 if(extra.farms&&g.supplies){
  box.classList.add('hasFarms')
  box.querySelectorAll('.guideData>div').forEach((row,i)=>{
   let cell=row.querySelector('em')
   if(!cell){cell=document.createElement('em');row.insertBefore(cell,row.lastElementChild)}
   cell.textContent=extra.farms[g.supplies[i][0]]||'획득처 미확인'
  })
  $('desc').textContent=g.category+' 재료 '+g.supplies.length+'종　·　'+(g.scope||'주요 획득처')
  source.textContent='수량　'+c.label+'　·　획득처　'+new URL(extra.url).hostname
 }
 if(extra.weapons?.length&&g.best?.includes(extra.element)){
  box.classList.add('hasWeapons')
  box.querySelector('.gearNext')?.remove()
  const section=document.createElement('div')
  section.className='gearNext'
  section.innerHTML='<strong>'+esc(extra.element)+' 무기 후보　<small>무기종별 속성치 우선</small></strong>'+extra.weapons.map(w=>'<div><span>'+esc(w.type)+'</span><b>'+esc(w.name)+'</b><span>공격 '+esc(String(w.attack))+'</span><em>'+esc(extra.element)+' '+esc(String(w.power))+'</em></div>').join('')
  source.before(section)
 }
}
