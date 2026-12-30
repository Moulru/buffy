// Only short local labels enter the recognizer. Never use a search result as a transcript.
let usingWhisper=false,speechPct=null,sensePct=null
function precise(){return !!(window.Device&&Device.speechReady&&Device.speechReady()&&localStorage.speechLight!=='1')}
function speechWords(s=localStorage.speechWords||''){
 return [...new Set(s.split(/[,，\n]/).map(x=>x.trim()).filter(x=>x.length>=2&&x.length<=24&&safe(x)))].slice(0,5)
}
// Only an explicit selection or typed name can anchor decoder bias.
// A successful search alone does not verify an automatically heard title.
let selectedSpeechTitle=''
function trustedTitle(title){
 return !!title&&title!==AUTO&&(title===selectedSpeechTitle||speechWords().includes(title))
}
function speechLabels(){
 const title=names[game]
 return [...new Set([trustedTitle(title)&&safe(title)?title:'',...speechWords()].filter(Boolean))]
}
// Only bias decoding with a short local subject from the same game.
// Never import page text, prior questions or quantities into speech labels.
function hasSubjectEvidence(card){
 const guide=card.facts?.guide
 if(guide){
  if(!card.subject)return false
  return guide.owner===card.subject||frameLabel(card)||multiwordLabel(card)||
   card.rows?.some(row=>typeof row?.[0]==='string'&&digest(row[0])===digest(card.subject))
 }
 // A gear table may be parsed independently of the structured guide.
 // Require the literal local subject and request in the source heading.
 return card.table?.length>=2&&typeof card.rows?.[0]?.[0]==='string'&&
  /^(장비|무기|세팅|빌드)$/.test(card.q?.slice(card.subject?.length+1))&&
  card.rows[0][0].includes(card.q)
}
// Only local requests backed by a frame table can contribute a fighter and move.
function frameLabel(card){
 const name=card.subject,g=card.facts?.guide
 return typeof name==='string'&&name.length<=24&&/^[가-힣A-Za-z]{1,12}(?: [가-힣A-Za-z]{1,12}){1,3}$/.test(name)&&
  (card.q===name+' 가드 프레임'||card.q===name+' 발동 프레임')&&
  g?.frameRows?.length>=2&&/^(?:가드|발동) [+-]?\d{1,3}F$/.test(g.headline)
}
function multiwordLabel(card){
 if(frameLabel(card))return true
 const name=card.subject
 return typeof name==='string'&&name.length<=24&&/^[가-힣A-Za-z]{2,12} [가-힣A-Za-z]{2,12}(?: [가-힣A-Za-z]{1,10})?$/.test(name)&&
  ((card.q===name+' 생산 비용'&&['광물','가스','생산 건물'].every(k=>
     card.facts?.guide?.production?.some(([key,value])=>key===k&&value)))||
   (card.q===name+' 쿨타임'&&!!card.facts?.guide?.seconds)||
   (['구매','공격력','재사용'].some(kind=>card.q===name+' 상점 가격 '+kind)&&
    !!card.facts?.guide?.price&&!!card.facts.guide.verifiedBy&&card.facts.guide.verifiedBy!==card.label))
}
function addRecentSubject(terms,title,limit=1){
 if(!trustedTitle(title)||!safe(title))return
 const now=Date.now()
 for(const card of cache){
  const subject=card.subject
  if(names[card.g]!==title||!card.version16||card.legacy||!card.rows?.length||!hasSubjectEvidence(card)||
     !Number.isFinite(card.time)||card.time>now||now-card.time>86400000||
     typeof subject!=='string'||(!/^[가-힣A-Za-z]{2,16}$/.test(subject)&&!multiwordLabel(card))||!card.q?.startsWith(subject+' '))continue
  if(terms.has(subject)||[...terms,subject].join(', ').length>160)continue
  terms.add(subject)
  if(--limit===0)break
 }
}
// Keep the category out of name matching and never copy a page or a quantity into the decoder.
function speechPrompt(terms,title){
 const base=[...terms].join(', ').slice(0,160)
 if(!title||title===AUTO||!precise())return base
 const now=Date.now()
 for(const card of cache){
  if(names[card.g]!==title||!terms.has(card.subject)||card.legacy||!card.version16||
     !card.rows?.length||!Number.isFinite(card.time)||card.time>now||now-card.time>86400000)continue
  const guide=card.facts?.guide
  if(frameLabel(card)){
   const context=base+', 가드, 발동, 프레임'
   return context.length<=160?context:base
  }
  if(!guide?.supplies?.length||!['돌파','승급'].includes(guide.category)||
     card.q!==card.subject+' 전체 '+guide.category+' 재료')return base
  const context=base+', '+guide.category+' 재료'
  return context.length<=160?context:base
 }
 return base
}
let hintTimer,transcriptTimer
function primeSpeech(name){
 if(!window.Device||!Device.speechMode||!precise()||!safe(name))return
 clearTimeout(hintTimer)
 const terms=new Set(trustedTitle(name)?[name,...speechWords()]:speechWords())
 addRecentSubject(terms,name,2)
 Device.speechMode(true,speechPrompt(terms,name))
 hintTimer=setTimeout(syncSpeech,150000)
}
function syncSpeech(){
 clearTimeout(hintTimer)
 if(!window.Device||!Device.speechMode)return
 if(!active)usingWhisper=precise()
 const terms=new Set(speechLabels())
 if(precise())addRecentSubject(terms,names[game],2)
 Device.speechMode(precise(),speechPrompt(terms,names[game]))
}
function teachSpeech(name,subject){
 if(!window.Device||!Device.speechMode)return
 localStorage.speechWords=speechWords([name,subject,...speechWords()].join(',')).join(', ')
 syncSpeech()
}
function joinSpeechNames(s){
 // Only restore spacing for an exact sequence of Korean syllables.
 const known=new Set(speechLabels())
 if(precise())addRecentSubject(known,gameHint?.name||names[game],2)
 const labels=[...known].filter(name=>/^[가-힣 ]+$/.test(name)).sort((a,b)=>b.length-a.length)
 // Require an exact, unique reading. Preserve the original transcript in the input.
 const frame=s.match(/^([가-힣 ]+?),? *((?:막히면|가드(?:하면| 시)?|발동|발생) *(?:몇 *)?프레임.*)$/)
 if(frame){
  const matches=labels.filter(name=>name.includes(' ')&&digest(name)===digest(frame[1]))
  if(matches.length===1)return matches[0]+' '+frame[2]
 }
 // Separate a learned name even when speech joins it to the entire request.
 const growth=s.replaceAll(' ','').match(/^([가-힣]{2,16}),?(승급|돌파)(재료|소재|자료)(알려줘|알려주세요|뭐야|뭐지)?([?!.]*)$/)
 if(growth&&known.has(growth[1]))return growth[1]+' '+growth[2]+' '+growth[3]+(growth[4]?' '+growth[4]:'')+growth[5]
 // A counter often fuses to a short Korean name. Restore only a unique,
 // already known boundary and leave all spoken syllables intact.
 if(/마리.*(?:팔면|판매하면|팔 *때)/.test(s)){
  const compact=s.replaceAll(' ','')
  const matches=new Set()
  for(const label of labels){
   const key=label.replaceAll(' ','')
   if(!compact.startsWith(key))continue
   const candidate=label+' '+compact.slice(key.length)
   if(catchBatch(candidate)?.subject===label)matches.add(candidate)
  }
  if(matches.size===1)return [...matches][0]
 }
 // Preserve the exact subject when the recognizer joins it to a weapon request.
 const request=s.replaceAll(' ','').match(/^([가-힣]{2,16})(무기추천(?:해줘|해주세요|좀)?)$/)
 if(request&&known.has(request[1]))return request[1]+' '+request[2]
 // A recognizer can join both learned names and the final intent into one word.
 // Recover boundaries only when all syllables match a unique pair.
 const gear=s.replaceAll(' ','').match(/^([가-힣]{6,48})(장비|무기|세팅|빌드)$/)
 if(gear){
  const pairs=new Set()
  for(const game of labels)for(const item of labels){
   if(game!==item&&game.length>=4&&(game+item).replaceAll(' ','')===gear[1])pairs.add(game+' '+item+' '+gear[2])
  }
  if(pairs.size===1)return [...pairs][0]
 }
 for(const name of labels){
  const letters=name.replace(/ /g,'')
  if(letters.length>=3)s=s.replace(new RegExp('(^| )'+letters.split('').join(' *')+'(?= |$)','g'),'$1'+name)
 }
 return s
}
// Compare Korean onset, vowel and final consonant separately. Count a missing
// final syllable as two edits. Never infer a number or a new proper noun.
function soundCost(a,b){
 if(!a||!b||a.length>b.length||b.length-a.length>1)return Infinity
 let cost=2*(b.length-a.length)
 for(let i=0;i<a.length;i++){
  const x=a.charCodeAt(i)-44032,y=b.charCodeAt(i)-44032
  cost+=Number(Math.floor(x/588)!==Math.floor(y/588))+
   Number(Math.floor(x/28)%21!==Math.floor(y/28)%21)+Number(x%28!==y%28)
 }
 return cost
}
function speechPair(s){
 const words=speechWords().filter(w=>/^[가-힣]{3,18}$/.test(w))
 if(words.length<2||!/^([가-힣]+ ){1,7}[가-힣]{2}$/.test(s))return ''
 const head=s.slice(0,-3).replaceAll(' ',''),end=s.slice(-2)
 const intents=['장비','무기','세팅','빌드']
 const matches=new Set()
 for(const title of words){
  if(title.length<4||(names[game]!==AUTO&&title!==names[game])||
     (gameHint&&Date.now()-gameHint.time<=150000&&title!==gameHint.name))continue
  const cost=soundCost(head.slice(0,title.length),title)
  if(cost>1)continue
  const rest=head.slice(title.length)
  if(rest.length<3)continue
  for(const subject of words){
   if(subject===title)continue
   const nameCost=soundCost(rest,subject)
   if(nameCost>3||cost+nameCost>4)continue
   for(const intent of intents.includes(end)?[end]:intents){
    const tail=soundCost(end,intent)
    if(!tail&&!cost&&!nameCost)return ''
    if(tail>2||tail+cost+nameCost>6)continue
    matches.add(title+' '+subject+' '+intent)
   }
  }
 }
 return matches.size>1?null:([...matches][0]||'')
}
// Let the local model veto a candidate. Generated prose never reaches search.
function checkSpokenPair(q,saidAt){
 if(!localStorage.speechWords||!precise())return false
 const candidate=speechPair(q)
 if(candidate==='')return false
 if(candidate===null||callback||current?.busy||!ready()||Device.heat()!==0){
  speechBusy('발음 확인 필요')
  return true
 }
 const request=seq
 routing=true
 agentLabel('음성 후보 확인 중')
 think(promptFor('Korean game dictation. Is B a likely phonetic repair of A using saved names? Output 1 if likely, 0 if uncertain.', 'A '+q+'\nB '+candidate),3,value=>{
  if(!active||held||request!==seq||document.activeElement===$('query')||$('query').value.trim()||
     value!=='1'||speechPair(q)!==candidate){
   nextTurn()
   if(active&&request===seq&&!held)speechBusy('발음 확인 필요')
   return
  }
  routing=false
  toast('이름 보정 · '+candidate)
  turn(candidate,true,null,saidAt)
 })
 return true
}
function transcribed(text,ageMs=0){
 if(!active)return
 if(!text.trim()&&precise()&&!held&&!$('query').value&&document.activeElement!==$('query')){
  clearTranscript()
  speechBusy('음성 확인 필요')
  if(!current){
   speechNotice={gameId:game,request:seq,title:$('title').textContent,desc:$('desc').textContent}
   $('title').textContent='음성 확인 필요'
   $('desc').textContent='소리는 들렸지만 문장을 인식하지 못했어요.'
  }
  return
 }
 // Never split a malformed thousands group into unrelated names and amounts.
 // Mixed day and item counters are ambiguous even with valid digit grouping.
 const mixedUnits=/\d+ *일(?:을|이|에)? +개(?:로|면|가|를)/.test(text)&&/몇 *(?:번|회)/.test(text)
 if(text.length<=120&&(mixedUnits||/(뽑|연차|모집|천장|워프|신호 *검색|기원|소환)/.test(text)&&
    (text.match(/\d+(?:[,，]\d+)+/g)||[]).some(n=>!/^\d{1,3}(?:[,，]\d{3}){1,2}$/.test(n)))){
  if(!held&&!$('query').value&&document.activeElement!==$('query')){
   showTranscript(text,true)
   speechBusy('재화·숫자 확인 필요')
   if(!current)$('desc').textContent='숫자 구분이 불분명해 계산을 보류했어요. 아래에 들은 문장을 표시했어요.'
  }
  return
 }
 // Restore a pause inside an already known title, never arbitrary sentences or URLs.
 const splitTitle=text.match(/^(지금|오늘은?|요즘은?) +([가-힣 ]{2,16})[.。] +([가-힣 ]{1,16}?) *(하고 *있어|하는 *중이야|켰어)[.。]?$/)
 if(splitTitle&&precise()){
  const [,prefix,a,b,verb]=splitTitle
  const matches=speechLabels().filter(n=>/^[가-힣 ]{4,24}$/.test(n)&&digest(n)===digest(a+b))
  if(matches.length===1)text=prefix+' '+matches[0]+' '+verb
  else if(!held&&!$('query').value&&document.activeElement!==$('query')){
   showTranscript(text,true)
   toast('게임 이름 중간에 문장이 끊겨 검색을 보류했어요')
   return
  }
 }
 // A single recording can contain both an introduction and a question.
 // Preserve embedded dots (URLs, decimals) for the privacy filter.
 const s=text.replace(/^([^.!?]{2,60})(?:[.!?]+ +|[。？！]+ *)(?=[가-힣])/, (all,first)=>{
  const h=intro(first)
  return h&&!h.rest?first+' ':all
 }).replace(/[.?!。？！]+$/,'').replace(/，/g,',')
 .replace(/(^|[^0-9,])(\d{1,3}(?:,\d{3}){1,2})(?![0-9,])/g,(_,prefix,n)=>prefix+n.replaceAll(',',''))
 .replace(/,+/g,' ').replace(/ +/g,' ').trim()
 if(s.length>120||/(.{4,})\1\1/.test(s.replace(/ /g,'')))return
 if(!s||/^[(\[].*[)\]]$/.test(s))return
 heard(s,true,Date.now()-Math.max(0,ageMs))
}
let speechNotice=null
function resetSpeechNotice(){
 if(!speechNotice)return
 const {gameId,request,title,desc}=speechNotice
 speechNotice=null
 if(!current&&game===gameId&&seq===request){
  $('title').textContent=title
  $('desc').textContent=desc
 }
}
function speechBusy(label){
 if(!active)return
 $('state').querySelector('b').textContent=label
 // Explain skipped lookups on the idle screen, never cover the last result.
 if(!current&&label.endsWith('확인 필요')&&!$('editSpeech').hidden){
  if(!speechNotice)speechNotice={gameId:game,request:seq,title:$('title').textContent,desc:$('desc').textContent}
  $('title').textContent=label
  $('desc').textContent=gameHint&&label==='질문 확인 필요'
   ?'앞서 들은 게임은 '+gameHint.name+'입니다. 질문을 정확히 듣지 못해 검색을 보류했어요.'
   :'인식이 불확실해 검색을 보류했어요. 아래에 들은 문장을 표시했어요.'
 }
}
function speechSettings(offer=false){
 modal('로컬 AI','<section id="modelHub">'+
  '<div id="models"><h3>모델 관리</h3><div id="languageRow"></div><div id="voiceRow"></div><div id="checkRow"></div>'+
  '<div id="buffyRow"></div></div>'+
  '<div id="vocabulary"><h3>음성 인식 이름</h3><label for="terms">게임명과 캐릭터명 · 쉼표로 최대 5개</label>'+
  '<input id="terms" class="field" maxlength="130" placeholder="자주 쓰는 이름" value="'+esc(localStorage.speechWords||'')+'">'+
  '<button class="primary" id="saveNames" onclick="saveSpeechWords()">이름 저장</button>'+
  '<small>기기에 저장하며 검색 기록과 함께 지울 수 있어요. 직접 입력한 짧은 장비 질문도 이름을 기억할 수 있어요.</small>'+
  '<small>Wi-Fi 권장 · 설치 중에는 앱을 열어 두세요. 음성 모델을 바꾸면 마이크를 다시 켜 주세요.</small>'+
  (offer?'<button class="primary" onclick="closeModal();micStart()">기본 음성 인식으로 시작</button>':'')+
  '</div></section>')
 refreshModels()
}
function syncBuffy(){
 const available=!!(window.Device?.hasBuffy?.()&&installed&&languageOn()&&precise()&&Device.senseReady?.()&&Device.senseActive?.())
 window.Device?.setBuffy?.(available&&localStorage.buffyOff!=='yes')
 return available
}
function toggleBuffy(){
 if(!syncBuffy())return
 localStorage.buffyOff=localStorage.buffyOff==='yes'?'no':'yes'
 refreshModels()
}
function refreshModels(){
 const available=syncBuffy()
 if(!$('modelHub'))return
 const voiceReady=!!window.Device?.speechReady?.()
 const checking=!!window.Device?.senseReady?.()
 const busy=installing||speechPct!==null||sensePct!==null
 const row=(id,html)=>{
  const el=$(id)
  if(el._html!==html){el.innerHTML=html;el._html=html}
 }
 function download(id,label,fn,pct,lock=false){
  return '<button class="modelDownload" id="'+id+'" onclick="'+fn+'" '+(lock||busy?'disabled':'')+'><span>'+label+'</span><b>'+
   (pct!==null?'설치 '+pct+'%':lock?'Whisper 필요':'설치')+'</b></button>'
 }
 row('languageRow',(installed?option('qwenOption','sparkles','Qwen3 1.7B','toggleLanguage()',languageOn()):
  download('qwenInstall','Qwen3 1.7B · 1.11 GB','installAI()',installing?percent:null))+
  '<small>질문 해석 · 한국어 요약'+(installed?' · 설치됨':' · 여유 공간 1.5 GB')+'</small>')
 row('voiceRow',(voiceReady?option('whisperOption','mic','Whisper','toggleSpeech()',precise()):
  download('speechInstall','Whisper · 574 MB','installSpeech()',speechPct))+
  '<small>한국어 받아쓰기 · '+(voiceReady?'끄면 기본 음성 인식 사용':'여유 공간 900 MB')+'</small>')
 row('checkRow',(checking?option('senseOption','layers','SenseVoiceSmall','toggleSense()',precise()&&Device.senseActive()):
  download('senseInstall','SenseVoiceSmall · 240 MB','installWitness()',sensePct,!voiceReady))+
  '<small>음성 교차검증 · '+(precise()?'빈 힌트 및 저발열 상태에서 사용':'Whisper 사용 시 적용')+'</small>')
 row('buffyRow',window.Device?.hasBuffy?.()?
  option('buffyOption','sparkles','Buffy 전용 모델','toggleBuffy()',available&&localStorage.buffyOff!=='yes')+
  '<small>앱 내장 · '+(available?'이름 힌트가 없을 때 음성 표기 검증':'Qwen3 · Whisper · SenseVoice를 모두 켜 주세요')+'</small>':
  '<small>이 빌드에는 Buffy 전용 모델이 없어요.</small>')
 if($('buffyOption'))$('buffyOption').disabled=!available
 if($('senseOption'))$('senseOption').disabled=!precise()
}
function installWitness(){
 if(installing||speechPct!==null||sensePct!==null||!Device.speechReady())return
 senseProgress(0)
 Device.installSense()
}
function saveSpeechWords(){
 localStorage.speechWords=speechWords($('terms').value).join(', ')
 $('terms').value=localStorage.speechWords
 syncSpeech();toast('음성 인식 이름 '+speechWords().length+'개 저장')
}
function toggleSpeech(){
 localStorage.speechLight=precise()?'1':'0'
 syncSpeech();refreshModels();if(active)toast('마이크를 다시 켜면 적용돼요')
}
function toggleSense(){
 Device.setSense(!Device.senseActive())
 refreshModels()
}
function installSpeech(){
 if(installing||speechPct!==null||sensePct!==null)return
 speechProgress(0)
 Device.installSpeech()
}
function speechProgress(n){
 speechPct=n>=0&&n<=100?n:null
 if(n===101){localStorage.speechLight='0';syncSpeech()}
 refreshModels()
 if(n===101)toast('Whisper 설치 완료 · 마이크를 다시 켜세요')
 if(n<0)toast(n===-2?'여유 공간을 확인해 주세요':'음성 모델 설치 실패 · 다시 시도해 주세요')
}

function clearTranscript(){
 resetSpeechNotice()
 clearTimeout(transcriptTimer)
 $('editSpeech').textContent='수정'
 $('editSpeech').hidden=true
 $('query').placeholder='게임에 대해 물어보세요'
}
function showTranscript(s,done){
 resetSpeechNotice()
 clearTimeout(transcriptTimer)
 $('editSpeech').textContent='수정'
 $('query').placeholder=s
 $('editSpeech').hidden=!done||s.length>120
 transcriptTimer=setTimeout(clearTranscript,20000)
}
function reviseTranscript(){
 const q=$('query')
 if(!active||q.value||$('editSpeech').hidden)return
 q.value=q.placeholder
 clearTranscript()
 q.focus()
}

function senseProgress(n){
 sensePct=n>=0&&n<=100?n:null
 refreshModels()
 if(n===101)toast('SenseVoiceSmall 설치 완료')
 if(n<0)toast(n===-2?'여유 공간을 확인해 주세요':'교차검증 설치 실패')
}
