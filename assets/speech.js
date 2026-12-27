// Only short local labels enter the recognizer. Never use a search result as a transcript.
let usingWhisper=false,speechPct=null
function precise(){return !!(window.Device&&Device.speechReady&&Device.speechReady()&&localStorage.speechLight!=='1')}
function speechWords(s=localStorage.speechWords||''){
 return [...new Set(s.split(/[,，\n]/).map(x=>x.trim()).filter(x=>x.length>=2&&x.length<=24&&safe(x)))].slice(0,5)
}
function speechLabels(){
 const title=names[game]
 return [...new Set([title&&title!==AUTO&&safe(title)?title:'',...speechWords()].filter(Boolean))]
}
// Only bias decoding with a short local subject from the same game.
// Never import page text, prior questions or quantities into speech labels.
function hasSubjectEvidence(card){
 if(card.facts?.guide)return true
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
 if(!title||title===AUTO||!safe(title))return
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
 const terms=new Set([name,...speechWords()])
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
 // In automatic mode bias only the decoder. Never replace text with a past title.
 if(precise()&&names[game]===AUTO){
  let added=0,latest
  for(const card of cache){
   const title=names[card.g]
   if(card.legacy||!card.rows?.length||!title||title===AUTO||terms.has(title)||
      title.length>30||!safe(title)||!Number.isFinite(card.time)||card.time>Date.now()||Date.now()-card.time>7*86400000)continue
   if([...terms,title].join(', ').length>160)continue
   terms.add(title)
   if(!latest)latest=title
   if(++added===2)break
  }
  // Leave explicit vocabulary in control. Reuse at most one recent subject in AUTO.
  if(latest&&!speechWords().length)addRecentSubject(terms,latest)
 }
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
 const frame=s.match(/^([가-힣 ]+?),? *((?:막히면|가드|발동|발생) *(?:몇 *)?프레임.*)$/)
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
function transcribed(text,ageMs=0){
 if(!active)return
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
  $('desc').textContent='인식이 불확실해 검색을 보류했어요. 아래에 들은 문장을 표시했어요.'
 }
}
function speechSettings(offer=false){
 const present=!!(window.Device&&Device.speechReady&&Device.speechReady())
 const installing=speechPct!==null
 modal('한국어 음성 인식','<p>Whisper large-v3 turbo · 기기에서 발화가 끝난 뒤 받아써요. 긴 대화는 지연되거나 일부 빠질 수 있어요.</p>'+
 '<label for="terms">게임명과 캐릭터명 · 쉼표로 최대 5개</label>'+
 '<input id="terms" maxlength="130" style="width:100%;margin:.6em 0;padding:.7em;background:#202d39;color:white;border:1px solid #526577;border-radius:.6em" placeholder="자주 쓰는 이름" value="'+esc(localStorage.speechWords||'')+'">'+
 '<small>자동 인식 시 최근 7일간 조회한 게임명 최대 2개와 지난 하루의 검색 대상 1개를 기기에서 참고해요. 짧은 장비 질문을 직접 입력하면 이름을 기기에 기억해요. 검색 기록 삭제 시 함께 지워져요.</small>'+
 '<button class="choice" onclick="saveSpeechWords()">이름 저장</button>'+
 (present?choice('mic',precise()?'Whisper 사용 중 · 기본으로 전환':'Whisper 사용하기','toggleSpeech()'):
 '<p>Wi-Fi 권장 · 여유 공간 900MB 이상 · 설치 후 마이크를 다시 켜세요.</p><button id="speechInstall" class="primary" onclick="installSpeech()" '+(installing?'disabled':'')+'>'+(installing?'설치 중 '+speechPct+'%':'Whisper 설치 · 574 MB')+'</button>')+
 (offer?choice('mic','기본 음성 인식으로 시작','closeModal();micStart()'):''))
}
function saveSpeechWords(){
 localStorage.speechWords=speechWords($('terms').value).join(', ')
 $('terms').value=localStorage.speechWords
 syncSpeech();toast('음성 인식 이름 '+speechWords().length+'개 저장')
}
function toggleSpeech(){
 localStorage.speechLight=precise()?'1':'0'
 syncSpeech();speechSettings();if(active)toast('마이크를 다시 켜면 적용돼요')
}
function installSpeech(){
 saveSpeechWords()
 speechProgress(0);Device.installSpeech()
}
function speechProgress(n){
 speechPct=n>=0&&n<=100?n:null
 if(n===101){localStorage.speechLight='0';syncSpeech()}
 const button=$('speechInstall')
 if(button){
  button.disabled=speechPct!==null
  button.textContent=speechPct!==null?'설치 중 '+n+'%':'다시 설치'
  if(n===101)speechSettings()
 }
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
