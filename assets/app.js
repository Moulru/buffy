const $=id=>document.getElementById(id), I=k=>icons[k]||'', names=JSON.parse(localStorage.games6||'[]'),colors=['#69eed0','#ff996c','#8bcaff','#c5a0ff','#fbd485','#ff94b4']
function toast(s){clearTimeout(msg);$('toast').textContent=s;$('toast').style.display='block';msg=setTimeout(()=>$('toast').style.display='none',3000)}
function closeModal(){$('shade').style.display='none'}
function back(){if($('shade').style.display==='flex')closeModal();else Device.exit()}
function modal(title,html){$('modal').innerHTML='<div class="row"><h2>'+title+'</h2><button aria-label="닫기" onclick="closeModal()">'+I('x')+'</button></div>'+html;$('shade').style.display='flex';$('modal').scrollTop=0}
function choice(icon,name,fn,last='chevron-right'){return '<button class="choice" onclick="'+fn+'">'+I(icon)+name+I(last)+'</button>'}
function web(q){Device.search(names[game]+' '+q)}
function toggleDim(){dim=!dim;localStorage.dim=dim?'yes':'no';wake();settings()}
function wake(){clearTimeout(timer);if(window.Device)Device.dim(false);if(dim)timer=setTimeout(()=>{if(window.Device)Device.dim(true)},180000)}
document.addEventListener('pointerdown',wake);document.addEventListener('keydown',wake)
function news(){if(names[game]===AUTO)return games();modal(esc(names[game])+' 소식','<p id="news">Steam에서 소식을 확인하고 있어요…</p>');Device.news(game,names[game],ids[game]||'')}
function newsResult(g,items){
 if(game!==g||!$('news'))return
 $('news').textContent=items.length?'Steam · 개발사 공지':'소식을 가져오지 못했어요.'
 for(let a of items){let p=document.createElement('p');p.textContent=new Date(a.date*1000).toISOString().slice(0,10)+'   '+a.title+'\n'+a.contents.replace(/<[^>]*>|\[[^\]]*\]/g,'').slice(0,210);$('modal').append(p)}
 $('modal').insertAdjacentHTML('beforeend',choice('external-link','패치 노트 웹 검색','web(\'패치 노트\')'))
}
function voice(s){
 active=s==='on';if(s==='off'){warm=null;cancelRoute();discard();pendingSubject='';subjectAt=0;if(current?.busy||current?.retry){seq++;clearTimeout(deadline);render(stored(current.q)||{q:current.q},'검색을 중지했어요.')}}idle();$('mic').className=active?'live':'';$('mic').innerHTML=I(active?'audio-lines':'mic')
 $('state').innerHTML='<b>'+({on:'듣는 중',loading:'음성 준비 중',off:'마이크 켜기'}[s]||'마이크 켜기')+'</b><small>'+(active?(usingWhisper?'Whisper':'기본 음성'):s==='loading'?'첫 실행은 잠시 대기':'오프라인 인식')+'</small>'
 if(s==='denied')toast('음성 질문에는 마이크 권한이 필요해요')
 if(s==='error')toast('마이크와 저장 공간을 확인해 주세요')
 clearTranscript()
 if(s==='off'){gameHint=null;syncSpeech()}
}
function heard(s,done,saidAt=Date.now()){
 if(!active||!s||document.activeElement===$('query')||$('query').value.trim())return
 showTranscript(s,done)
 if(done)resolve(joinSpeechNames(s),true,null,saidAt)
}
function ask(){let s=$('query').value.trim();if(!s)return;$('query').blur();$('query').value='';held=false;clearTranscript();resolve(s,false)}
let game=0,tab=1,dim=localStorage.dim!=='no',timer,msg,active=false,seq=0,current=null,deadline,topic='',recentVoice=0
let cache=JSON.parse(localStorage.cache6||'[]').map(c=>({...c,failed:false})),ids=JSON.parse(localStorage.ids6||'[]')
const esc=x=>String(x).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;')
const templates=[['map-pin','위치',0],['gem','드롭',3],['crown','패시브',4],['egg','제작',2],['swords','공략',1]]
const kind=q=>/위치|좌표|어디/.test(q)?0:/드[랍롭]|확률|보상/.test(q)?1:/패시브/.test(q)?2:/제작|조합|교배/.test(q)?3:4
const stored=q=>cache.find(c=>!c.legacy&&c.g===game&&c.q===q)
function persist(){
 cache=cache.filter(c=>c.star).slice(0,50).concat(cache.filter(c=>!c.star).slice(0,45)).sort((a,b)=>b.time-a.time)
 try{localStorage.cache6=JSON.stringify(cache)}catch(e){toast('저장 공간이 부족해요')}
}
document.querySelectorAll('[data-icon]').forEach(x=>x.insertAdjacentHTML('afterbegin',I(x.dataset.icon)))
function clock(){ $('time').textContent=new Date().toTimeString().slice(0,5) }
clock();setInterval(clock,15000)
function library(){
 modal('이 게임의 검색 기록','<div id="tabs"></div><div id="list"></div>');list()
}
function list(){
 document.querySelector('main').classList.toggle('answered',!!current)
 if(!$('tabs')||$('shade').style.display!=='flex')return
 $('tabs').innerHTML=['최근','저장'].map((x,i)=>'<button onclick="tab='+(i+1)+';list()" class="'+(tab===i+1?'on':'')+'">'+x+'</button>').join('')
 const entries=cache.filter(c=>c.g===game&&(tab===1||c.star))
 let qs=entries.map(c=>c.q)
 $('list').innerHTML=qs.map((q,index)=>{
 let [icon,label,n]=templates[kind(q)]
 let color=colors[n]
 return '<button><span class="tile" style="background:'+color+'17;color:'+color+'">'+I(icon)+'</span><div class="copy"><b>'+esc(q)+'</b><small>'+label+' · '+(tab&&entries[index]?.legacy?'이전 저장 자료':stored(q)?'기기 저장됨':'웹 검색')+'</small></div>'+I('chevron-right')+'</button>'
 }).join('')||'<p style="margin:auto;color:#98a8bb">아직 검색한 자료가 없어요.</p>'
 Array.from($('list').children).forEach((el,i)=>el.onclick=()=>{closeModal();entries[i].legacy?showOld(entries[i]):lookup(qs[i])})
}
function showOld(c){seq++;clearTimeout(deadline);resetAgent();render(c,'이전 버전 저장 자료 · 새로고침하면 다시 검색해요')}
function games(){
 modal('게임 선택',names.map((n,i)=>choice('gamepad-2',esc(n),'switchGame('+i+',true)',i===game?'check':'')).join('')+'<p>다른 게임 추가</p><input class="field" id="custom" maxlength="42" placeholder="게임 이름"><input class="field" id="appid" inputmode="numeric" maxlength="10" placeholder="Steam 앱 ID (선택)"><button class="primary" onclick="addGame()">게임 추가</button>')
}
function addGame(){
 let x=$('custom').value.trim(),id=$('appid').value.trim()
 if(!digest(x)||x===AUTO||!/^\d{0,10}$/.test(id))return toast('게임 이름과 숫자 ID를 확인해 주세요')
 let i=names.indexOf(x)
 if(i===-1){i=names.length;names.push(x);ids.push(id)}
 else if(id)ids[i]=id
 localStorage.games6=JSON.stringify(names);localStorage.ids6=JSON.stringify(ids);switchGame(i,true)
}
function switchGame(i,manual=false){
 selectedSpeechTitle=manual?names[i]:''
 if(manual)localStorage.manualGame=names[i]
 resetAgent();seq++;game=i;syncSpeech();tab=1;topic='';current=null;clearTimeout(deadline);closeModal()
 $('game').innerHTML=I('gamepad-2')+'<span>'+esc(names[i])+'</span>'+I('chevron-down')
 $('hero').className=['Action','RPG'].includes(profile(i))?'warm':''
 $('tag').innerHTML=I(genres[profile(i)][1])+genres[profile(i)][0]
 $('title').textContent='게임에 집중하세요'
 $('desc').textContent=names[i]===AUTO?'게임 이야기를 나누면 대화 속 질문에 맞춰 공략을 찾아요.':'마이크를 켜면 대화 속 질문을 듣고 공략을 찾아요.'
 $('stats').innerHTML=[['search','검색','공개 웹 자료'],['layers','분류','질문별 보기'],['history','이 게임의 기록',cache.filter(c=>c.g===game).length+'건']].map(([k,t,x],j)=>'<div class="stat"><span style="color:'+colors[j]+'">'+I(k)+'</span><div><small>'+t+'</small><b>'+x+'</b></div></div>').join('')
 $('source').textContent='검색 결과에 출처와 조회 시각을 표시해요'
 $('action').innerHTML='사용법 '+I('chevron-right');$('action').onclick=help
 $('save').style.display='none';$('results').style.display='none';$('stats').style.display='flex'
 presentArt(null);list();wake()
}
function save(){
 if(!current||!current.rows)return
 if(!current.star&&cache.filter(x=>x.star).length>=50)return toast('최대 50개까지 저장할 수 있어요')
 current.star=!current.star;persist();badge();list()
}
function badge(){
 $('save').style.display=current&&current.rows?'flex':'none';$('save').className=current&&current.star?'on':'';$('save').innerHTML=I('bookmark')
}
function render(c,status){
 document.querySelector('main').classList.toggle('lootMode',!!c.facts?.rates?.length&&c.view==='loot')
 current=c;document.querySelector('main').classList.add('answered');badge();let [icon,label]=templates[kind(c.q)]
 $('hero').className='compact'+(['Action','RPG'].includes(c.genre)?' warm':'')
 $('tag').innerHTML=I(icon)+label+' · '+esc(c.label||'웹 검색')
 $('title').textContent=c.q;$('desc').textContent=status
 $('stats').style.display='none';let el=$('results');el.style.display='block';el.scrollTop=0
 $('action').innerHTML='새로고침 '+I('refresh-cw');$('action').onclick=()=>lookup(c.q,true)
 $('source').textContent=c.time?'조회 '+new Date(c.time).toLocaleString('ko-KR'):'공개 자료 검색'
 el.innerHTML=c.note&&!c.rows?'<small>'+esc(c.note)+'</small>':''
 presentArt(c);layout(c)
 if(c.rows){
  if(showFacts(c))return
  summaryCard(c);$('desc').textContent=c.note?.startsWith('다른 검색어')?c.note.split('같은')[0]:(c.nativeText?'공략 요약 · '+c.label:c.brief?'AI 한국어 요약 · 원문 기준':c.legacy?'이전 저장 자료':'출처 확인 · '+c.label)
 }
 if(!c.rows&&c.busy)el.innerHTML='<div class="busy">웹 문서에서 관련 정보를 찾고 있어요…</div>'
 else if(!c.rows)el.insertAdjacentHTML('beforeend',choice('globe','브라우저에서 더 검색','web(current.q)'))
}
let skillClock=null,gearStats=null,pullFunds=null,queryContext=null
function lookup(q,force=false,view='',clock=null,stats=null,wallet=null,target=null){
 if(wallet?.craftLimit||wallet?.batch||wallet?.strike||wallet?.resources||wallet?.entry||Number.isInteger(wallet?.gold)){target=wallet;wallet=null}
 queryContext=target&&{...target,request:seq+1}
 pullFunds=wallet&&{...wallet,request:seq+1}
 gearStats=stats&&{stats,request:seq+1}
 skillClock=clock&&{...clock,request:seq+1}
 warm=null;discard();idle();if(current&&current.q!==q)previous=current.q
 clearTimeout(deadline);let n=++seq,hit=stored(q),stale=hit&&(target?.site&&!hit.facts?.guide?.zones||(target?.streak||target?.threshold||target?.noDrop)&&!hit.facts?.guide?.drawRule||!hit.version16||!hit.photos||Date.now()-hit.time>1800000)
 if(!view){view=hit?.view||viewFrom(q);remember(hit?.subject||subjectText(q)||q)}
 wake()
 if(hit&&!force&&!stale){render(hit,'');summarize(hit);return}
 render(hit?{...hit,busy:true,view,genre:profile(game)}:{q,subject:topic,busy:true,view,genre:profile(game)},hit?'저장된 내용을 표시하며 갱신 중이에요.':'선택한 게임과 질문으로 검색 중이에요.')
 deadline=setTimeout(()=>receive(n,null),31000)
 Device.lookup(n,names[game],q,current.subject||q,ids[game]||'')
}
function receive(n,page){
 if(n<0)return prepared(n,page)
 if(n!==seq||!current)return
 clearTimeout(deadline)
 if(!page&&current.q.endsWith(' 이번 시즌 인기 빌드 패시브'))
  return render({q:current.q,view:current.view,genre:current.genre},'직업과 패시브가 일치하는 추천 자료를 찾지 못했어요. 시즌 인기도 미확인')
 if(!page&&current.q.endsWith(' 기술 목록')&&!current.triedTitle&&current.subject&&ready()){
  current.triedTitle=true
  agentLabel('다른 이름으로 탐색')
  const request=current
  return think(promptFor('Translate the game title and character name to English. Only output English title / English name. No explanation.',names[game]+' / '+current.subject),24,raw=>{
   if(n!==seq||current!==request)return
   const translated=raw.trim().match(/^([A-Za-z0-9][A-Za-z0-9 ':.-]{1,44}) *\/ *([A-Za-z][A-Za-z '-]{1,28})$/)
   if(!translated)return receive(n,null)
   const title=translated[1].trim(),subject=translated[2].trim()
   deadline=setTimeout(()=>receive(n,null),20000)
   Device.lookup(n,title,subject+request.q.slice(request.subject.length),subject,'')
  })
 }
 if(!page&&/(?:단차 비용|자연 회복 주기|콜아웃 지도|마리 판매가|페이즈 체력|클리어 골드|천장 예산|탄창 장탄수|상점 가격 (?:공격력|재사용|구매)|생성 고도|자연 생성 조건|기술 목록|희귀도 정보|배치 비용|처치 보상|보스 체력|궁극기 포인트|기본 재사용 시간|캐릭터 (?:(?:무기|속성|특성) )?(?:무기|속성|특성)|음식 회복량|배치 조건|가드 프레임|발동 프레임|입장 명성|입장 레벨|등급 확률|사용 탄약|강화 방어도|비용 피해|강화 피해|성장 기간|소모량|칸 비용|제공자|돌파 조합|진화 조합|해금 조건|생산 비용|천장 재화|천장 확률|룬 순서|진화 사탕|제작법 재료|재장전 시간|탄창 용량|구매 가격 탄창|레벨 해금 조건|필요 체력|관문별 골드|출현 시간 장소|필요 능력치|쿨타임|약점\s*(?:속성|원소)|(?:속성|원소)\s*약점|(?:승급|돌파|각성|진화|한계돌파|강화|승격|초월)\s*(?:재료|소재))$/.test(current.q)){
  if(current.q.endsWith(' 상점 가격 구매'))
   return render({q:current.q,view:current.view,genre:current.genre},'게임명과 아이템에 맞는 가격을 두 출처에서 확인하지 못했어요.')
  const last=stored(current.q)
  if(last?.facts?.guide?.chart||last?.facts?.guide?.weakness||last?.facts?.guide?.supplies)return render(last,'저장된 자료')
  return render({q:current.q,view:current.view,genre:current.genre},'해당 대상과 조건이 일치하는 자료를 확인하지 못했어요.')
 }
 if(!page&&/(?:\d+(?:단계|성|강|레벨) 성공 확률|(?:머리|몸통|다리) 피해량)$/.test(current.q)){
  const last=stored(current.q)
  if(last?.facts?.guide?.metrics)return render(last,'최근 저장 자료')
  return render({q:current.q,view:current.view,genre:current.genre},'조건과 일치하는 수치 표를 확인하지 못했어요.')
 }
 if((!page||!page.rows.length||current.view==='loot'&&!page.facts?.rates?.some(r=>r[1].includes('%'))||current.view==='map'&&!page.facts?.conditions?.length&&!page.facts?.point&&!page.photos?.some(p=>p[3]==='서식지·위치 지도'))&&!current.retry&&current.busy){
  current.reserve=page
  deadline=setTimeout(()=>receive(n,null),62000);current.retry=true;agentLabel('다른 출처 탐색');return researchFallback(n)
 }
 if(current.reserve?.rows?.length&&(!page?.rows?.length||current.view==='loot'&&(page.facts?.rates?.length||0)<(current.reserve.facts?.rates?.length||0))){
  page=current.reserve;delete current.alternative
 }
 if(skillClock?.request===seq)skillClock.request++
 if(gearStats?.request===seq)gearStats.request++
 if(queryContext?.request===seq)queryContext.request++
 if(pullFunds?.request===seq)pullFunds.request++
 seq++;idle()
 let q=current.q,hit=stored(q)
 if(!page||!page.rows.length)return render(hit||{q,view:current.view,genre:current.genre},hit?'갱신 실패 · 마지막 저장 자료를 표시해요.':'검색 결과가 없거나 연결이 제한됐어요.')
 if(current.alternative)page.note='다른 검색어 ‘'+current.alternative+'’로 찾은 자료예요. 같은 대상인지 확인하세요. '+(page.note||'')
 const evidenceGenre=page.facts?.genre||genreFromSources(page)
 if(evidenceGenre&&localStorage['genreLock6_'+game]!=='yes'){
  updateGenre(game,evidenceGenre);current.genre=evidenceGenre;localStorage['genreLock6_'+game]='auto'
 }
 let c={...page,version16:true,g:game,q,subject:current.subject,genre:current.genre,view:current.view,time:Date.now(),star:!!(hit&&hit.star)}
 cache=cache.filter(x=>x!==hit);cache.unshift(c);persist()
 if(!gameHint&&precise()&&hasSubjectEvidence(c))syncSpeech()
 render(c,'웹에서 가져온 자료 · 항목을 눌러 원문 열기');list();summarize(c)
}
function settings(){modal('설정',choice('mic','음성 인식 · '+(precise()?'Whisper':'기본'),'speechSettings()')+choice('history','최근 검색과 저장 자료','library()')+choice('globe','웹 이미지 표시','toggleImages()',localStorage.images5==='off'?'':'check')+choice('sparkles',installed?'로컬 AI 사용법':'AI 모델 설치','setup()')+choice('layers','장르 · '+genres[profile(game)][0],'chooseGenre()')+choice('moon','3분 뒤 화면 어둡게','toggleDim()',dim?'check':'')+choice('book-open','사용법과 개인정보','help()')+choice('history','검색 기록과 저장 자료 삭제','confirmErase()')+choice('scroll-text','오픈소스 라이선스','license()')+'<p>Buffy 0.119.0 · 한국어 음성 인식</p>')}
function confirmErase(){modal('모든 게임의 기록 삭제','<p>저장한 웹 자료와 검색 기록이 함께 지워져요.</p><button class="primary" onclick="erase()">모두 삭제</button>')}
function erase(){delete localStorage.speechWords;cache=[];localStorage.removeItem("cache2");persist();switchGame(game)}
function help(){modal('자율 어시스턴트','<p>마이크를 켜고 게임명을 말하세요. 새 게임도 이름을 말한 뒤 질문하면 검색해요. 장르가 다르면 설정에서 바꿀 수 있어요.</p><p>“화면 고정”, “고정 해제”, “아까 다시 보여줘”, “아래로”, “새로고침”, “마이크 꺼”를 지원해요.</p><p>로컬 AI가 질문에 맞는 자료를 골라 한국어로 정리해요. 번역에 오류가 있을 수 있어요. 이미지와 요약은 공개 자료가 있을 때 표시해요. 일반 검색이 실패하면 검색어를 바꿔 재시도해요. 소스에 따라 검색이나 자동 해석이 실패할 수 있어요.</p><p>녹음은 저장하지 않아요. 관련 주제는 질문 전에 미리 조회할 수 있어요. 게임명과 검색어를 DuckDuckGo, Steam, 게임 DB와 위키에 전송해요. 최근 자료 45개와 저장한 자료 50개가 기기에 남아요. 검색 결과는 30분간 재사용해요.</p>')}
function license(){modal('오픈소스','<p>OkHttp 3.14.9 · Okio 1.17.5 · Apache 2.0<br>이미지 권리는 각 원작자에게 있어요.</p><p>Vosk Android 0.3.70 · Korean 0.22 · JNA 5.17.0 · Lucide 0.468.0 · jsoup 1.18.3 · whisper.cpp 1.8.3 · WebRTC VAD · llama.cpp b6000 · Qwen3 1.7B (Unsloth Q4_K_M, Apache 2.0)</p><p id="licenses"></p>');$('licenses').textContent=licenses+'\n'+jsoupLicense+'\n'+llamaLicense+"\n"+speechLicenses}
function chooseGenre(){modal('게임 장르',Object.entries(genres).map(([k,g])=>choice(g[1],g[0],"overrideGenre('"+k+"')",profile(game)===k?'check':'')).join(''))}
function overrideGenre(g){localStorage["genreLock6_"+game]="yes";updateGenre(game,g);closeModal();if(current){current.genre=g;render(current,'장르 설정 적용');persist()}}
if(!localStorage.games6){
 const old=JSON.parse(localStorage.games2||'[]')
 for(const c of JSON.parse(localStorage.cache2||'[]')){
  if(!c.star||!old[c.g])continue
  if(!names.includes(old[c.g])){names.push(old[c.g]);ids.push('')}
  cache.push({...c,g:names.indexOf(old[c.g]),legacy:true,photos:[]})
 }
 persist()
}
if(!names.includes(AUTO)){names.push(AUTO);ids.push('');localStorage.games6=JSON.stringify(names);localStorage.ids6=JSON.stringify(ids)}
// Never resume an automatic guess as a manual game selection.
game=names.indexOf(localStorage.manualGame)
if(game<0)game=names.indexOf(AUTO)
installed=!!(window.Device&&Device.ready());voice('off');switchGame(game,!!localStorage.manualGame)
