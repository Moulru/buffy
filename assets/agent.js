// Strip player stats before routing. Keep other numeric or personal speech filtered.
function entryCheck(q){
 const normalized=q.replace(/^(.*?)(?:레벨|렙)(?:이)? *([1-9]\d{0,2}|[일이삼사오육칠팔구십백 ]{1,10}) *(?=인데|이면|으로|됐는데|찍었는데)/,'$1$2렙')
 const m=normalized.match(/^(?:(?:나|지금|현재|내) +){0,3}(?:([1-9]\d{0,2}|[일이삼사오육칠팔구십백 ]{1,10}) *(?:레벨|렙)|명성(?:이)? *([1-9]\d{0,5}|[1-9]\d{0,2},\d{3}|[일이삼사오육칠팔구십백천만 ]{1,24})) *(?:인데|이면|으로|됐는데|찍었는데)[, ]+([가-힣A-Za-z0-9 '-]{2,34}?) +(?:입장 *(?:가능|할 *수|돼|되|할 *만)|들어갈 *수|갈 *수)/)
 if(!m)return null
 const kind=m[1]?'레벨':'명성',value=spokenAmount(m[1]||m[2])
 const name=m[3].trim().replace(/^(하드|노말|이지|익스트림|헬) +(.+)$/,'$2 $1')
 if(!safe(name)||!Number.isInteger(value)||value<1||value>(m[1]?999:999999))return null
 if(m[2]&&/(?:^| )(하드|노말|이지|익스트림|헬)(?: |$)/.test(name))return null
 const rest=normalized.slice(m[0].length)
 if(/[0-9.@:/]|명성|하드|이지|익스트림|노말/.test(rest))return null
 return {kind,value,weekly:/주간|주에|일주일|매주/.test(rest),query:name+' 입장 '+kind}
}
// An item-first question can contain both a balance and the unit of the answer.
function purchaseGap(q){
 const enough=/^([가-힣A-Za-z '-]{2,28}?) *(?:을|를)? +(?:구매하|사)려면[, .]+(?:지금 *)?([0-9,일이삼사오육칠팔구십백천만 ]{1,22}) *골드 *(?:로|면|로도) *(?:충분해|충분할까|되겠어|돼|될까)(?:요)?[?!. ]*$/.exec(q)
 const m=enough||/^([가-힣A-Za-z '-]{2,28}?) *(?:을|를)? +(?:사려는데|사려고 *하는데|구매하려는데)[, .]+(?:지금 *)?([0-9,일이삼사오육칠팔구십백천만 ]{1,22}) *골드 *(?:면|라면|있으면) *(?:얼마나|얼마|몇 *골드) *(?:더 *)?(?:부족해|모자라|필요해|더 *모아야 *돼)(?:요)?[?!. ,]*(?:(공격력|쿨타임|재사용 *대기시간)(?:도|은|는)? *(?:알려 *줘|얼마야|몇 *초야)?)?[?!. ]*$/.exec(q)
 if(!m||!safe(m[1])||/골드|분당|남겨|할인|조합비|하위템|재료|아레나|칼바람|(?:한|두|세|네|몇) *개/.test(m[1]))return null
 const value=m[2].trim(),scaled=/^([1-9]) *(천|만)$/.exec(value)
 if(/\d +\d/.test(value))return null
 const gold=scaled?Number(scaled[1])*(scaled[2]==='천'?1000:10000):spokenAmount(value)
 if(!Number.isInteger(gold)||gold<0||gold>999999)return null
 return {gold,query:m[1].trim()+' 가격 '+(!m[3]?'구매 가능':m[3]==='공격력'?'공격력':'쿨타임')}
}
function shopBalance(q){
 const earning=q.match(/[, ]+(?:분당|1 *분에|매분) +(\d{1,5}|\d{1,2},\d{3}|[일이삼사오육칠팔구십백천만 ]{1,18}) *골드 *(?:씩 *)?(?:벌면|모으면|들어오면) +/)
 let income=0
 if(earning){
  if(!/골드 *(?:있는데|있어|모았는데|인데|로)$/.test(q.slice(0,earning.index)))return null
  income=spokenAmount(earning[1])
  if(!Number.isInteger(income)||income<=0||income>99999)return null
  q=q.replace(earning[0],' ').replace(/ +언제 +(?=살 *수|구매)/,' ')
  if(/분당|매분|벌면|모으면/.test(q))return null
 }
 const m=q.match(/^(?:(?:지금|나|현재) +){0,2}(\d{1,6}|\d{1,3},\d{3}|[일이삼사오육칠팔구십백천만 ]{1,22}) *골드 *(?:있는데|있어|모았는데|인데|로)[, ]+(?:(\d{1,6}|\d{1,3},\d{3}|[일이삼사오육칠팔구십백천만 ]{1,22}) *골드(?:는|를|만)? *(?:남겨 *두고|남기고|남겨 *놓고|빼고|아껴 *두고) +)?([가-힣A-Za-z0-9 '-]{2,28}?) +(?:사려면|사면|살 수|살수|살 때|구매하면|구매하려면) *(?:얼마|몇 *골드|살 *수|있|돼|가능)[가-힣 ?!,]{0,40}$/)
 if(!m)return null
 const gold=spokenAmount(m[1]),keep=m[2]?spokenAmount(m[2]):0,item=m[3].trim()
 if(!Number.isInteger(keep)||keep<0||keep>999999||/골드|남겨|남기고|빼고/.test(item))return null
 if(!safe(item)||gold<0||gold>999999||!Number.isInteger(gold)||/(?:재료|하위템|조합비|팔고|할인|[두세네몇] *개|[0-9]+ *개|아레나|칼바람)/.test(q.slice(q.indexOf('골드')+2)))return null
 const suffix=q.slice(q.lastIndexOf(item)+item.length)
 const attack=suffix.includes('공격력'),cool=/쿨|재사용/.test(suffix)
 if(attack&&cool)return null
 return {gold,keep,income,query:item+' 가격 '+(attack?'공격력':cool?'쿨타임':'구매 가능')}
}
function craftLimit(text){
 const match=/^(?:지금 +)?(.{2,92}개) *(?:로|가지고|있으면|있는데) +([가-힣A-Za-z]{2,16}(?: +[가-힣A-Za-z]{1,10})?) +(?:최대 *)?몇 *개(?:까지)? *(?:만들|제작할) *수 *있(?:어|어요|지|을까)[?!.]*$/.exec(text)
 if(!match||!safe(match[2]))return null
 const inventory=growthInventory(match[1],true)
 if(!inventory)return null
 const items=inventory.items||[inventory]
 return items.every(x=>x.owned<=999&&!/남기|빼고|제외|또는|[0-9]/.test(x.material))?{subject:match[2],items}:null
}
function growthInventory(text,allowSingle=false){
 const entries=text.trim().split(/개 *(?:이?랑|하고|와|과|,|그리고) */)
 if(entries.length>3)return null
 const items=[]
 for(const entry of entries){
  const m=entry.match(/^([가-힣A-Za-z0-9 '-]{1,24}?) +([0-9]{1,3}|[일이삼사오육칠팔구십백]{1,5}|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|열한|열두) *개?$/)
  if(!m||(!allowSingle&&m[1].trim().length<2)||/\d *개/.test(m[1]))return null
  const owned=spokenCount(m[2])
  if(!Number.isInteger(owned))return null
  items.push({material:m[1].trim(),owned})
 }
 if(items.length===1)return items[0]
 const names=new Set(items.map(x=>x.material.replace(/\s/g,'').toLowerCase()))
 return names.size===items.length?{items}:null
}
function catchQuestion(q){
 const m=q.match(/^([가-힣A-Za-z0-9 '-]{2,24}?) +(?:(북반구|남반구)(?:에서|는)? *([0-9]{1,2}|[일이삼사오육칠팔구십]{1,2}) *월(?:에)? *|(봄|여름|가을|겨울)(?:에|인데)? *(?:(비|눈) *(?:가|이)? *(?:오는데|올 때|오는 날) *|맑은 *날 *)?)?(?:(오전|오후|밤|새벽) *([0-9]{1,2}|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|열한|열두) *시(?: *(반|[0-5]?[0-9] *분))?)? *(?:에도|에|엔|이면|면)? *(?:잡을 *수|낚을 *수|잡혀|낚여|나와|나오나|(?:인데요?|인데|부터|에) +([가-힣 ]{1,12}?)에서 +(한|두|세|네|[1-9][0-9]{0,2}) *(시간|분) *(?:더|동안)? *(?:잡을|낚을) *수)/)
 if(!m||!m[2]&&!m[6])return null
 const result={subject:m[1].trim()}
 if(m[2]){
  const month=spokenAmount(m[3])
  if(!(month>=1&&month<=12))return null
  Object.assign(result,{region:m[2],month})
 }
 if(m[4])Object.assign(result,{season:m[4],weather:m[5]||(/맑은 *날/.test(m[0])?'맑음':undefined)})
 if(m[9]){
  const span=spokenCount(m[10])*(m[11]==='시간'?60:1)
  if(!m[6]||!(result.month||result.season)||!(span>0&&span<=720))return null
  Object.assign(result,{place:m[9].trim(),span})
 }
 if(!m[6])return result
 const hour=spokenCount(m[7])
 if(!(hour>=1&&hour<=12)||m[6]==='밤'&&hour<6||m[6]==='새벽'&&hour>6&&hour!==12)return null
 const minutes=m[8]==='반'?30:parseInt(m[8])||0
 const pm=m[6]==='오후'||m[6]==='밤'&&hour!==12
 result.minute=(hour%12+(pm?12:0))*60+minutes
 return result
}
let taskId=0,callback=null,installing=false,installed=false,percent=0,held=false,lastAuto='',lastAt=0,previous='',pendingSubject='',subjectAt=0,autoRefresh=0,subjectTimer=0
const languageOn=()=>localStorage.languageOff!=='yes'
const ready=()=>installed&&languageOn()&&window.Device&&Device.heat()<3
function agentLabel(t){$('agent').textContent=t;$('agent').className=active?'on':''}
function idle(){agentLabel(installing?'AI 설치 '+percent+'%':held?'화면 고정':installed?(!languageOn()?'AI 꺼짐':ready()?'로컬 AI':'발열 조절 중'):'AI 준비')}
function downloadState(p){
 percent=p;installing=p>=0&&p<=100;installed=p===101
 if(p<0)toast(p===-2?'여유 공간이 1.5GB 이상 필요해요':'연결을 확인하고 AI 준비를 눌러 이어받으세요')
 if(installed)toast('로컬 AI 준비 완료')
 refreshModels()
 idle()
}
function installAI(){if(installing||installed||speechPct!==null||sensePct!==null)return;downloadState(0);Device.install()}
function packed(){return window.Device&&Device.bundled&&Device.bundled()}
function setup(){speechSettings()}
function toggleLanguage(){
 if(!installed)return
 localStorage.languageOff=languageOn()?'yes':'no'
 if(!languageOn()&&callback)inferred(taskId,'')
 refreshModels()
 idle()
}
function micStart(){
 if(!active&&Device.speechReady&&!Device.speechReady()&&!localStorage.speechOffer){
  localStorage.speechOffer='1'
  return speechSettings(true)
 }
 if(!active)syncSpeech()
 if(active||localStorage.consent4==='yes'){if(!active&&!installed&&!installing&&localStorage.autoAI==='yes')installAI();return Device.mic()}
 modal('자율 어시스턴트 시작','<p>마이크를 켜면 앱을 보는 동안 한국어 대화를 기기에서 인식해요. 질문과 대화에 나온 게임 대상의 사전 조회를 위해 게임명과 검색어를 공개 웹 검색·게임 위키·Steam에 자동 전송해요. 이미지 원본도 해당 사이트에서 불러와요. 오인식된 단어가 포함될 수 있어요.</p><p>녹음은 저장하지 않아요. 최근 검색어와 결과는 기기에 남아요. 앱을 벗어나면 듣기를 멈춰요.</p>'+(installed?'':packed()?'<small>내장 Qwen3 1.7B · 최초 준비에 기기 여유 공간 1.5GB가 필요해요.</small>':'<small>Qwen3 1.7B · 최초 1회 약 1.11GB · Wi-Fi 권장</small>')+'<button class="primary" onclick="allowVoice(true)">동의하고 '+(installed?'시작':'AI 설치 및 시작')+'</button>'+(installed?'':'<button class="choice" onclick="allowVoice(false)">기본 음성 검색만 시작</button>'))
}
function allowVoice(ai){syncSpeech();localStorage.consent4='yes';localStorage.autoAI=ai?'yes':'no';closeModal();if(ai)installAI();Device.mic()}
function discard(){
 taskId++;clearTimeout(subjectTimer);callback=null
 if(window.Device&&Device.interrupt)Device.interrupt()
}
function think(prompt,n,fn){
 discard()
 if(!ready())return fn('')
 callback=fn;let id=taskId
 subjectTimer=setTimeout(()=>{if(id===taskId){discard();fn('')}},n>64?65000:30000)
 Device.think(id,prompt,n)
}
function inferred(id,value){
 if(id!==taskId||!callback)return
 let run=callback;callback=null;clearTimeout(subjectTimer)
 run(value.split('\n')[0].replace(/["“”'\uFFFD]/g,'').trim())
}
function resetAgent(){
 gameHint=null
 cancelRoute();discard();warm=null;pendingSubject=lastAuto=previous='';held=false;autoRefresh=0;idle()
}
// In speech the difficulty can follow the name and a phase can be a
// spoken numeral. Accept the page homophone only inside an HP question.
function priceWithAttack(q){
 const ask=/^([가-힣A-Za-z0-9'-]{2,16}(?: +[가-힣A-Za-z0-9'-]{1,14}){0,2}) +(?:사려면|구매하려면) +몇 *골드(?:야|지|예요|인가요)?[?.,! ]+공격력(?:도|은)? *(?:알려줘|알려주세요|몇이야|얼마야)?[?!. ]*$/.exec(q)
 if(!ask||!safe(ask[1])||/(?:랑|하고|와|과|개|합쳐서|만|씩)(?: |$)/.test(ask[1]))return null
 return ask[1]
}
function priceOnly(q){
 const ask=/^([가-힣A-Za-z0-9'-]{2,16}(?: +[가-힣A-Za-z0-9'-]{1,14}){0,2}) +(?:사려면|구매하려면) +(?:골드 *(?:얼마|얼마나)|금화 *몇 *개) *필요해(?:요)?[?!.]*$/.exec(q)
 if(!ask||!safe(ask[1])||/(?:랑|하고|와|과|개|합쳐서|만|씩)(?: |$)/.test(ask[1]))return null
 return ask[1]
}
function spokenPhase(q){
 const tail=/^([가-힣A-Za-z0-9 '-]{2,36}?) +([1-9일이삼사오육칠팔구]) *페(?:이즈|이지)? *(?:체력|피통|HP)(?:이|은)? *(?:얼마|몇 *조|몇 *억)(?:야|지|예요|인가요|나 *돼)?[?!.]*$/i.exec(q)
 if(!tail)return null
 const prefix=/^(이지|노멀|노말|하드|익스트림|헬) +(.+)$/.exec(tail[1])
 const suffix=/^(.+?) +(이지|노멀|노말|하드|익스트림|헬)$/.exec(tail[1])
 if(!!prefix===!!suffix)return null
 const name=prefix?prefix[2]:suffix[1]
 if(name.length<2||name.length>25||!safe(name)||name.split(' ').length>3)return null
 return {name,mode:prefix?prefix[1]:suffix[2],stage:Number(tail[2])||' 일이삼사오육칠팔구'.indexOf(tail[2])}
}
function materialQuestion(text){
 const m=/^([가-힣A-Za-z0-9'-]{1,16}(?: +[가-힣A-Za-z0-9'-]{1,12}){0,2}?) +(?:(하나|(?:[1-9]\d{0,2}|[가-힣]{1,4}) *개) *)?(?:만들 *때|제작할 *때|만드는데|만드는 데|제작하는 *데|만들려면|제작하려면)[, ]+([가-힣A-Za-z0-9'-]{1,14}(?: +[가-힣A-Za-z0-9'-]{1,14}){0,2}) +몇 *개 *(?:들어가|필요해|들어|들지|들어가요|필요할까|들었고|들었어|들어갈까)[?!.]*$/.exec(text)
 if(!m||m[1].length<2||!safe(m[1])||!safe(m[3]))return null
 if(/(?:하고|이랑|랑|와|과|또는|및) +/.test(m[3])||/ +(?:각각|총|전부)$/.test(m[3]))return null
 if(!m[2]){
  // No output count specified. Keep the source's per-craft amounts.
  if(/(?:^| )(?:[0-9]+|[가-힣]+개|한|두|세|네|몇|여러|하나|둘|셋|넷)$/.test(m[1])||/\d+ *(?:개|장|자루|세트)$/.test(m[1]))return null
  return {subject:m[1],ingredient:m[3].replace(/ +/g,' ')}
 }
 const goal=m[2]==='하나'?1:spokenCount(m[2].slice(0,-1).trim())
 return goal>=1&&goal<=999?{subject:m[1],goal,ingredient:m[3].replace(/ +/g,' ')}:null
}
function reloadQuestion(q){
 const m=/^([가-힣A-Za-z0-9'-]{1,16}(?: +[가-힣A-Za-z0-9'-]{1,8}){0,4}?) +(?:(?:탄|탄창|총알)(?:을)? *(?:갈려면|갈면|가는 *데|갈아 *끼우면|바꾸면|교체하면)|(?:다시 +)?(?:재)?장전(?:하는 *데|하려면|하면)) *몇 *초 *(?:걸려|걸려요|걸리나요|걸리지|걸릴까|야|지)?[?!.]*$/.exec(q)
 if(!m||!safe(m[1])||m[1].length<2||m[1].length>24)return ''
 if(/^[A-Z]{1,3}(?: +[A-Z]{1,3})+$/.test(m[1])&&digest(m[1]).length<=5)return m[1].replaceAll(' ','')
 const acronym=spokenLetters(m[1])
 return acronym||m[1]
}
function attackQuestion(text){
 const hit=/^([가-힣A-Za-z0-9'-]{2,22}) *(?:한테|에게|상대로) *([가-힣]{1,8}?)(?: *속성| *타입)? *(?:을|를)? *(?:쓰면|쓰는데|때리면|공격하면) *(?:피해가|데미지가)? *몇 *배(?:로)? *(?:들어가|들어가요|야|지|나와)?[?!.]*$/.exec(text)
 if(hit)return {subject:hit[1],element:hit[2]}
 const skill=/^([가-힣A-Za-z0-9'-]{2,16} +[가-힣A-Za-z0-9'-]{2,16}(?: +(?!(?:한 *번|1 *번) )[가-힣A-Za-z0-9'-]{1,12})?) +(?:한 *번 *|1 *번 *)?(?:쓰면|사용하면) *몇 *초 *(?:뒤|후)(?:에)? *다시 *(?:쓸|사용할) *수 *있(?:어|어요|지|나요)[?!.]*$/.exec(text)
 return skill?{subject:skill[1]}:null
}
// Keep the two alternatives separate when speech repeats the predicate.
function spokenDuel(text){
 const m=/^([가-힣A-Za-z0-9 '-]{2,24}?) *(?:잡을 *때|상대로|상대할 *때|한테|에게) +([가-힣]{1,8}?)(?: *속성| *타입)? *(?:이|가) *더 *(아파|세|좋아|강해|유리해|잘 *들어가)[?？, ]*(?:아니면|혹은|또는) +([가-힣]{1,8}?)(?: *속성| *타입)? *(?:이|가) *더 *(아파|세|좋아|강해|유리해|잘 *들어가)[.?!？ ]*$/.exec(text.trim())
 if(!m||m[2]===m[4]||digest(m[3])!==digest(m[5]))return null
 return [m[0],m[1],m[2],m[4]]
}
const patterns=[
 [/에서.{1,6}(?:시간|분)(?:더|동안)?(?:잡을|낚을)수/,'출현 시간 장소'],
 [/까지(?:차려면|충전되려면|회복되려면)/,'자연 회복 주기'],
 [/미니맵|콜아웃/,'지도'],
 [/\d+개필요하면.{1,15}몇개(?:써|필요|들어)/,'제작 재료'],
 [/(?:잡을때|상대로|상대할때|잡으려면|한테).{3,24}중(?:에|에서)?(?:뭐|어느|어떤).*(?:세|강|좋|잘들어|유리)/,'약점 속성'],
 [/(?:승급|돌파).*개.*(?:더|필요|부족)/,'육성 재료'],
 [/가격구매가능/,'상점 가격'],
 [/(?:월|시(?:반|[0-9]+분)?)(?:에|에도|엔|이면|면)?(?:잡을수|낚을수|잡혀|낚여|나와|나오나)/,'출현 시간 장소'],
 [/(?:한|두|세|네|다섯|[1-9]|10)장으로(?:잡|킬각|처치|끝낼|죽일)/,'카드 피해'],
 [/(?:한|1)마리(?:를|당)?(?:팔면|팔때|판매하면|판매가|가격|얼마)/,"판매가"],
 [/(?:고유|특수)(?:능력|기술|스킬)/,'전용 기술'],
 [/(?:무슨|어떤)(?:등급|희귀도)|(?:희귀도|등급)(?:가|이)?뭐|몇(?:개)?(?:들어|드냐|드니)/,'기본 정보'],
 [/(?:무슨|어떤)(?:무기|속성)|(?:무기종류|속성뭐)|(?:무기|속성|특성)(?:이?랑|하고|과|와)(?:무기|속성|특성)/,'캐릭터 정보'],
 [/어디(?:에|다|다가)?(?:지어|지을|건설|배치)|배치조건|건설조건/,'배치 조건'],
 [/(?:잡으면|처치하면|잡고)[가-힣]{1,8}(?:얼마|몇)|(?:체력|피통|HP)(?:이|은)?(?:얼마야|얼마지|얼마나돼|몇이야|몇이지|몇조|몇억)/,'보스 정보'],
 [/(?:허기|포만감|체력|정신력)(?:를|을|가|이)?(?:얼마나|몇|회복량)/,'음식 회복량'],
 [/((?:막고|막으면|가드후|가드하면)[0-9]+(?:프레임|[fF])|(?:막히면|가드|발동|발생).*프레임)/,'프레임'],
 [/몇(?:렙|레벨)(?:부터|에).*(?:들어|입장|갈수)|입장(?:레벨|명성)/,'입장 레벨'],
 [/(?:[1-9]성|[a-z]{1,5})(?:기본)?확률/i,'등급 확률'],
 [/(무슨|어떤|뭔)탄|탄약종류|사용탄약/,'사용 탄약'],
 [/(강화|업그레이드).*방어도/,'강화 방어도'],
 [/몇코(?:스트)?.*(?:뎀|피해|데미지|대미지)/,'비용 피해'],
 [/(강화|업그레이드).*(피해|데미지|대미지)/,'강화 피해'],
 [/수확|며칠.*자라/,'성장 기간'],
 [/(에너지|마나|기력)(얼마|몇|소모|필요|비용)/,'소모량'],
 [/몇칸|누구한테|누구에게/,"조건"],
 [/(?:진화|업그레이드|강화).*(?:조합|합쳐|합치)|조합.*진화|해금조건|어떻게해금|잠금해제/,"조건"],
 [/(광물|미네랄).*가스|생산비용/,"생산 비용"],
 [/천장|몇뽑/,"천장 확률"],
 [/룬(?:을)?(?:[2-6두세네다섯여섯]+개(?:넣는|박는|끼우는)순서|뭐부터|어떤순|순서|넣는순서|박는순서|끼우는순서)|진화.*사탕/,"조건"],
 [/(?:재장전|장전)(?:시간|몇초)/,'재장전 시간'],
 [/대탄|탄창|장탄수/,"구매 가격 탄창"],
 [/하트몇|체력몇|어디까지깨|어디까지밀/,"획득 조건"],
 [/관문별|관문마다|각관문|더보기.*골드/,"관문별 골드"],
 [/궁(?:극기)?(?:이|은)?(?:몇포인트|포인트몇|몇구슬)/,'궁극기 포인트'],
 [/쿨다운|쿨타임|재사용대기시간|쿨몇초|쿨얼마나남/,'쿨타임'],
 [/능력치|스탯|스텟|한손으로.*(?:찍|부족|필요)/,'필요 능력치'],
 [/헤드샷|피해량|데미지|대미지|성공확률/,'능력치'],
 [/드[롭랍]|뭐줘|뭐주|확률|보상|뭘줘|떨구/,'드롭'],
 [/몇층|몇레벨|높이/,'출현 높이'],
 [/어디|서식|지도|좌표|위치|출현|스폰/,'위치'],
 [/약점|약하|상성/,'약점'],
 [/교배|배합/,'교배 조합'],
 [/패시|페시/,'패시브'],
 [/(승급|돌파|각성|진화|한계돌파|강화|승격|초월)소재/,'소재'],
 [/재료|제작|만드|만들|레시피/,'제작 재료'],
 [/시세|가격|얼마야/,'시세'],
 [/빌드|장비|편성|특성|세팅|세트추천/,'빌드 추천'],
 [/얻|구하|획득|파밍/,'획득 방법'],
 [/비교|더좋|뭐가좋/,'비교'],
 [/잡|깨|공략|패턴|기믹|어떻|어떡|무슨|뭐였|뭐야|알려|추천/,'공략']
]
function subjectText(s){
 return s.replace(/^(야|아|그럼|근데|그|저기|혹시|우리|이제|아니|저번에|진짜|일단|그거|저거|이거|좀|오늘|자) +/g,'').split(/서식|장비|세팅|편성|어디|어떻|어떡|몇|위치|드[랍롭]|약점|재료|패시브|뭐|공략|알려|만들|만드|잡으|가자|해볼|어떤|구하|얻는|얼마|보상|레시피|빌드/)[0].trim().replace(/(에서|으로|한테|이거|얘가|이나|부터|은|는|이|가|을|를|에|랑|좀)$/,'').trim().split(/ +/).slice(-2).join(' ')
}
function spokenAmount(text){
 const s=text.replaceAll(' ','')
 if(/^(?:\d{1,7}|\d{1,3}(?:,\d{3}){1,2})$/.test(s))return Number(s.replaceAll(',',''))
 if(!s||s.length>14||s.split('만').length>2)return NaN
 function group(chars){
  let sum=0,digit=0,last=10000
  for(const ch of chars){
   const value='영일이삼사오육칠팔구'.indexOf(ch)
   if(value>0){
    if(digit)return NaN
    digit=value
   }else{
    const unit={십:10,백:100,천:1000}[ch]
    if(!unit||unit>=last)return NaN
    sum+=(digit||1)*unit;last=unit;digit=0
   }
  }
  return sum+digit
 }
 const [high,low]=s.split('만')
 return low===undefined?group(high):(high?group(high):1)*10000+group(low)
}
// Keep balances out of prompts, history, web queries and persistent result cards.
function spokenCount(value){
 const index=['','한','두','세','네','다섯','여섯','일곱','여덟','아홉','열','열한','열두'].indexOf(value)
 return index>0?index:spokenAmount(value)
}
// Keep quantities local. Only a single type and one unambiguous count can share a price sheet.
function catchBatch(q){
 const m=/^([가-힣A-Za-z]{2,16}(?: +[가-힣A-Za-z]{2,10})?) +([1-9]\d{0,2}|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|열한|열두|[일이삼사오육칠팔구십백]{1,5}) *마리(?:를)? *(?:팔면|판매하면|팔 *때) *(?:총|모두|다|전부|합쳐서)? *얼마(?:야|지|예요|인가요| *받아| *나와| *받을 *수 *있어)?[?!. ]*$/.exec(q)
 if(!m||!safe(m[1])||/마리|제외|빼고|품질|등급|보너스|수수료/.test(m[1]))return null
 const count=spokenCount(m[2])
 return count>=1&&count<=999?{subject:m[1],count}:null
}
function pullBalance(q){
 // Keep an explicit action and balance together before parsing the amount.
 q=q.replace(/(개 *(?:면|로|있으면)) *(모집|소환|뽑기|헤드헌팅|기원|튜닝|워프|신호 *검색)(?:을|를)? *몇 *(?:번|회) *(?:가능(?:해|한가요|할까|해요)|돌려(?:요)?|(?:돌릴|할) *수 *있(?:어|어요|을까|나요))[?!. ]*$/, '$1 몇 번 뽑아?')
 const direct=/^(?:지금 +)?([가-힣]{1,7}의 +[가-힣]{2,6}|[가-힣A-Za-z]{2,12}) +([\d,]{1,9}|[일이삼사오육칠팔구십백천만 ]{1,16}|[1-9] *[천만]) *개 *(?:로|면|있으면) *(?:몇|여러) *(?:번|회)을? *(?:(?:뽑을|모집할|소환할) *수 *있(?:어|나|을까|어요)|뽑아(?:요)?)[?!. ]*$/.exec(q)
 if(direct){
  const balance=spokenAmount(direct[2].replace(/^([1-9]) *([천만])$/,(_,n,k)=>String(n*(k==='천'?1000:10000))))
  const currency=direct[1].replace(/ +/g,' ').replace(/[은는]$/,'')
  if(balance<=9999999&&currency.length>=2)return {currency,balance,capacity:true,showGap:true}
  return null
 }
 q=q.replace(/^(이번 *)?픽 +업/,'$1픽업').replace(/(있어|있는데|남았는데)\. +(?=\d|[일이삼사오육칠팔구십백천만])/,'$1 ')
 // A conditional balance is a snapshot, not daily income or a ticket count.
 const conditional=q.replace(/( +)([1-9]) *(천|만) *(?=개 *(?:라?면|있으면))/,(_,space,n,unit)=>space+Number(n)*(unit==='천'?1000:10000))
 const gap=/^(?:이번 *)?(?:픽업|한정) +(?:지금 *)?(\d{1,3}|[일이삼사오육칠팔구십백 ]{1,12}) *(?:뽑|회|연차) *(?:했고|했는데|돌렸고|돌렸는데)[, .]+([가-힣A-Za-z]{2,12}) +([\d,]{1,11}|[일이삼사오육칠팔구십백천만 ]{1,26}) *개 *(?:면|라면|있으면)[, ]*천 *장 *까지 *(?:얼마나|얼마|몇 *개) *더 *(?:필요해|필요할까|모아야 *(?:돼|해|될까))[?!. ]*$/.exec(conditional)
 if(gap){
  const used=spokenAmount(gap[1]),balance=spokenAmount(gap[3])
  return used<=999&&balance<=9999999?{used,currency:gap[2],balance,showGap:true}:null
 }
 const ticket=q.match(/^(?:이번 *)?(?:픽업|한정) +(?:지금 *)?(\d{1,3}|[일이삼사오육칠팔구십백 ]{1,12}) *(?:뽑|회|연차) *(?:했고|했는데|돌렸고|돌렸는데)[, ]+([가-힣A-Za-z]{2,12}) +([\d,]{1,11}|[일이삼사오육칠팔구십백천만 ]{1,26}) *개? *(?:이?랑|하고|와|,|에) *(10 *연차?|십 *연차?|단챠|단차|1 *회|단일) *(?:티켓|뽑기권|모집권) *(\d{1,3}|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|[일이삼사오육칠팔구십백]{1,6}) *장 *(?:이면|있으면|있는데) *천장 *(?:돼|되나|가능해|가능할까|갈 수 있어|찍을 수 있어)[?! ]*$/)
 if(ticket){
  const used=spokenAmount(ticket[1]),balance=spokenAmount(ticket[3])
  const count=spokenCount(ticket[5])
  const size=/^(10|십)/.test(ticket[4])?10:1
  return used<=999&&balance<=9999999&&count>0&&count<=999?{used,currency:ticket[2],balance,count,size}:null
 }
 const m=q.match(/^(?:이번 *)?(?:픽업|한정) +(?:지금 *)?(\d{1,3}|[일이삼사오육칠팔구십백 ]{1,12}) *(?:뽑|회|연차) *(?:했고|했는데|돌렸고|돌렸는데)[, ]+([가-힣A-Za-z]{2,12}) +([\d,]{1,11}|[일이삼사오육칠팔구십백천만 ]{1,26}) *개? *(?:있는데|있어|남았는데|모았는데)[, ?]*(.+)$/)
 if(!m)return null
 const used=spokenAmount(m[1]),balance=spokenAmount(m[3])
 if(!(used<=999&&balance<=9999999))return null
 const funds={used,currency:m[2],balance}
 if(/^(?:(?:몇 *뽑|몇 *번) *더 *(?:돼|가능해|할 수 있어)[? ]*)?천장까지 *(?:얼마나|얼마|몇 *개) *(?:모자라|남아|부족해|더 *필요해|필요해)[?! ]*$/.test(m[4]))return funds
 const reserve=m[4].match(/^([\d,]{1,11}|[일이삼사오육칠팔구십백천만 ]{1,26}) *개 *(?:는|를|만)? *(?:남겨 *(?:두면|두고|놓으면|놓고)|남기면|남기고|빼고) *천 *장 *(?:돼|되나|가능 *해|가능 *할까|갈 수 있어|찍을 수 있어)[?! ]*$/)
 if(reserve){
  const keep=spokenAmount(reserve[1])
  return keep<=9999999?{...funds,keep}:null
 }
 const income=m[4].match(/^(?:앞으로 *)?([1-9]\d{0,2}|[일이삼사오육칠팔구십백]{1,5}) *일 *(?:동안 *)?(?:하루에?|매일) *([\d,]{1,7}|[일이삼사오육칠팔구십백천만]{1,12}) *개씩 *(?:모으면|받으면|얻으면) *천장 *(?:돼|되나|가능해|가능할까|찍을 수 있어)[?! ]*$/)
 if(!income)return null
 const days=spokenAmount(income[1]),daily=spokenAmount(income[2])
 return days>0&&days<=366&&daily>0&&daily<=99999?{...funds,days,daily}:null
}
// Match all three amounts before removing them from the search request.
function reservedProduction(q){
 const m=/^(?:지금 *)?(?:미네랄|광물) *([0-9,일이삼사오육칠팔구십백천만]{1,12}) *(?:에|의|하고|이랑|,)? *가스 *([0-9,일이삼사오육칠팔구십백천만]{1,12}) *(?:인데|있는데|있어)[,.]? *(광물|미네랄|가스) *([0-9,일이삼사오육칠팔구십백천만]{1,12}) *(?:만|은|는)? *남(?:기고|기면|겨 *두고|겨 *두면)[,.]? +([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,2}?) +몇 *(?:기|대|마리|명)(?:까지|나)? *(?:뽑|생산|만들)(?:[을할] *수 *있(?:어|을까)|어|아|해)[?!. ]*$/.exec(q)
 if(!m||!safe(m[5])||/광물|미네랄|가스|인구|보급품|남기|제외/.test(m[5]))return null
 const resources=[spokenAmount(m[1]),spokenAmount(m[2])]
 const index=m[3]==='가스'?1:0,amount=spokenAmount(m[4])
 if(!resources.every(n=>n<=99999)||!(amount>0&&amount<=resources[index]))return null
 return {resources,reserve:{index,amount},unit:m[5]}
}
function unitBalance(q){
 const m=q.match(/^(?:지금 *)?(?:미네랄|광물) *(\d{1,5}) *(?:에|하고|,|이랑)? *가스 *(\d{1,5}) *(?:이면|인데|있으면|있는데|으로|에|,) +(?:(?:남은 *)?(?:인구수?|보급품)(?:가|는)? *(\d{1,3}|[일이삼사오육칠팔구십백]{1,5}) *(?:밖에 *)?(?:남았으면|남았는데|남으면|남아|남았을 *때|이면|남았어[.,]?) +)?([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,2}?) +(?:몇 *(?:기|대|마리|명)(?:까지|나)? *(?:뽑|생산|만들)|([1-9]\d{0,2}|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|[일이삼사오육칠팔구십백]{1,5}) *(?:기|대|마리|명)(?:를|을)? *(?:뽑으려면|생산하려면|만들려면) *(?:뭐가 *)?(?:얼마나 *)?(?:더 *)?(?:필요|부족|모자라))/)
 if(!m||!safe(m[4])||/^(인구|보급품)/.test(m[4]))return null
 const resources=[Number(m[1]),Number(m[2])]
 if(m[3]){
  const free=spokenAmount(m[3])
  if(!Number.isInteger(free)||free<0||free>999)return null
  resources.push(free)
 }
 const unitGoal=m[5]?spokenCount(m[5]):null
 if(m[5]&&(!Number.isInteger(unitGoal)||unitGoal<1||unitGoal>999))return null
 return {query:m[4]+' 생산 비용',resources,unitGoal}
}
function bossHits(q){
 if(!/몇 *대/.test(q))return null
 const parts=q.match(/^([가-힣A-Za-z0-9, '-]{2,28}?) +((?:한 *대에|한 *방에|체력|피통|피 |HP ).{5,90})$/i)
 if(!parts)return null
 const text=parts[2].replace(/[ ,?!]/g,'')
 const hp=text.match(/(?:체력|피통|피|HP)(?:이|가|는|은)?(절반|반|(?:100|[1-9]\d?)(?:퍼센트|퍼|%))남(?:았어|았는데|았으면|으면|은상태)/i)
 const hit=text.match(/한(?:대|방)에([1-9]\d{0,5})(?:씩)?(?:뜨는데|나오는데|넣으면|들어가면|들어가는데|뜨면)/)
 if(!hp||!hit)return null
 const rest=text.replace(hp[0],'').replace(hit[0],'')
 if(!/^(?:지금)?몇대(?:더)?(?:(?:때리면|치면)(?:잡아|돼|죽어)|(?:쳐야|때려야)(?:돼|해)|필요해)(?:지금)?$/.test(rest))return null
 const percent=hp[1].endsWith('반')?50:parseInt(hp[1],10)
 return {query:parts[1]+' 체력 몇이야',strike:{percent,damage:Number(hit[1])}}
}
const letterNames='에이 비 씨 디 이 에프 지 에이치 아이 제이 케이 엘 엠 엔 오 피 큐 알 에스 티 유 브이 더블유 엑스 와이 제트'.split(' ')
// Interpret spelled letters only within a recognized rank or equipment request.
function spokenRank(value){
 let s=value.replaceAll(' ','').toUpperCase()
 if(/^[A-Z]{1,5}$/.test(s))return s
 if(/^[1-9일이삼사오육칠팔구]성$/.test(s))return spokenAmount(s[0])+'성'
 return spokenLetters(s)
}
function spokenLetters(value){
 let s=value.replaceAll(' ','')
 const alphabet=letterNames
 let rank=''
 while(s&&rank.length<5){
  let index=-1
  for(let i=0;i<alphabet.length;i++)
   if(s.startsWith(alphabet[i])&&(index<0||alphabet[i].length>alphabet[index].length))index=i
  if(index<0)return ''
  rank+=String.fromCharCode(65+index)
  s=s.slice(alphabet[index].length)
 }
 return !s&&rank.length>=2?rank:''
}
// Native Korean counters are common in speech even when the rank is spelled out.
function drawCount(value){
 const s=value.replaceAll(' ','')
 const tens=['열','스물','서른','마흔','쉰','예순','일흔','여든','아흔']
 const units=['','한','두','세','네','다섯','여섯','일곱','여덟','아홉']
 if(s==='스무')return 20
 for(const [i,t] of tens.entries())if(s.startsWith(t)){
  const unit=units.indexOf(s.slice(t.length))
  return unit<0?NaN:10*(i+1)+unit
 }
 return spokenCount(s)
}
function noDropQuestion(q){
 const m=/^([가-힣a-zA-Z0-9 ]{2,32}?) *(?:번|회|뽑|연차) *(?:돌려도|뽑아도|해도|동안|돌렸을 *때) +([가-힣a-zA-Z1-9 ]{1,17}?)(?:이|가|을|를)? *(?:한 *(?:번|명|개)도|하나도|전혀) *(?:안 *(?:나올|뜰)|못 *(?:뽑을|얻을)) *확률(?:은|이|도)? *(?:얼마야|얼마지|얼마|몇 *퍼(?:센트)?야|알려 *줘)?[?!., ]*$/.exec(q.trim())
 if(!m)return null
 const rank=spokenRank(m[2]),parts=m[1].trim().split(/ +/)
 if(!rank)return null
 // Try a split spoken count before the last word alone.
 for(const width of [2,1]){
  if(parts.length<=width)continue
  const count=parts.slice(-width).join(' ')
  if(width===2&&/\d/.test(count))continue
  const draws=drawCount(count),pool=parts.slice(0,-width).join(' ')
  if(draws>=1&&draws<=999&&pool.length>=2&&pool.length<=22&&safe(pool))return {pool,rank,draws}
 }
 return null
}
function drawThreshold(q){
 const m=/^([가-힣A-Za-z0-9 ]{2,22}?) +몇 *(?:(?:뽑|회|연차) *(?:해야|하면|뽑으면)|뽑아야) +([가-힣a-zA-Z1-9 ]{1,17}?) *(?:하나라도|한 *명이라도|한 *번이라도|최소 *한 *번) *(?:나올|뜰|뽑을|얻을) *확률(?:이|은)? *([1-9]\d?|[일이삼사오육칠팔구십 ]{1,8}) *(?:%|퍼센트|퍼|프로)(?:를|가)? *(넘어|넘을까|이상|돼|될까)(?:이야|돼|될까|요)?[?.! ]*$/.exec(q)
 if(!m||!safe(m[1]))return null
 const rank=spokenRank(m[2]),percent=spokenAmount(m[3])
 if(!rank||!(percent>0&&percent<100))return null
 return {pool:m[1].trim(),rank,percent,strict:m[4].startsWith('넘')}
}
// No target amount was spoken. Resolve the limit only after web verification.
function fullRecharge(q){
 const m=/^(?:지금 +)?([가-힣A-Za-z][가-힣A-Za-z '-]{1,22}?) +(?:(?:지금|현재) +)?(\d{1,4}|영|[일이삼사오육칠팔구십백천 ]{1,14}) *(?:개|포인트)? *(?:인데|있는데|있어)[, .]*(?:언제 *(?:꽉|다|가득) *차(?:요|지|나요)?|(?:다|꽉|가득) *차(?:려면|는 *데) *(?:얼마나|몇 *시간|몇 *분) *걸(?:려요?|릴까|리나요))[?!.]*$/.exec(q)
 if(!m||!safe(m[1]))return null
 const stock=m[2]==='영'?0:spokenAmount(m[2])
 return stock>=0&&stock<=9999?{name:m[1].trim(),stock}:null
}
// Only accept a relative interval with explicit units, never a time of day.
function recoveryForecast(q){
 const m=/^(?:지금 +)?([가-힣A-Za-z][가-힣A-Za-z '-]{1,22}?) +(?:(?:지금|현재) +)?(\d{1,4}|[일이삼사오육칠팔구십백천 ]{1,14}) *(?:개|포인트)? *(?:인데|있는데|있어)[, .]+(.{1,24}?) *(?:후|뒤) *에? *(?:몇 *개|얼마(?:나)?) *(?:돼|되|차|모|있|남|야|일까)[가-힣 ?!.]*$/.exec(q)
 if(!m||!safe(m[1]))return null
 const duration=m[3].replace(/ /g,'').match(/^(?:(\d{1,2}|[가-힣]{1,4})시간)?(?:(반)|(\d{1,3}|[가-힣]{1,6})분)?$/)
 if(!duration||duration[2]&&!duration[1])return null
 const stock=spokenAmount(m[2]),hours=duration[1]?spokenCount(duration[1]):0
 const minutes=duration[2]?30:duration[3]?spokenCount(duration[3]):0
 const ahead=hours*60+minutes
 if(!(stock<=9999&&ahead>0&&ahead<=1440)||duration[1]&&minutes>=60)return null
 return {name:m[1].trim(),stock,ahead}
}
// Recognize elapsed time locally. Only the skill name goes to lookup.
function recentCast(s){
 const m=/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,3}?) +(?:(\d{1,2}|[일이삼사오육칠팔구십 ]{1,6}|한|두|세|네) *분 *)?(?:(\d{1,3}|[일이삼사오육칠팔구십백 ]{1,9}|한|두|세|네) *초 *)?전 *에? *(?:썼어|썼는데|사용했어|사용했는데|빠졌어|빠졌는데)[,.?! ]+다시 *(?:쓰려면|사용하려면) *(?:몇 *초|얼마나) *(?:기다려야|남았|걸려)[가-힣 ?!.]*$/.exec(s)
 if(!m||(!m[2]&&!m[3])||!safe(m[1]))return null
 const minutes=m[2]?spokenCount(m[2].trim()):0,seconds=m[3]?spokenCount(m[3].trim()):0
 if(!(minutes<60&&seconds<(m[2]?60:1000))||minutes+seconds===0)return null
 return {name:m[1],seconds:60*minutes+seconds}
}
function resolve(s,spoken,wallet=null,saidAt=Date.now()){
 let q=s.normalize('NFC').trim()
 // Only classify the timing intent. Preserve the subject and all quantities.
 if(spoken&&!wallet&&(gameHint||names[game]!==AUTO)){
  // A four-syllable draw action can lose its weak middle vowel.
  // Require both boundary syllables, a count and a short question suffix.
  q=q.replace(/^(\S{2,12} +[1-9]\d{2,6} *개로 +)([가-힣]{3}) +몇 +[번회] +(가[가-힣]|간[가-힣])$/, (all,prefix,verb,end)=>{
   const actions=['헤드헌팅','신호검색'].filter(a=>a[0]===verb[0]&&a[3]===verb[2]&&
    soundCost(verb[1],a[1])<=2&&soundCost(verb[1],a[2])<=2)
   return actions.length===1&&(soundCost(end,'가능')<=3||end.startsWith('간')&&soundCost(end,'가능')<=4)?prefix+actions[0]+' 몇 번 가능해':all
  })
  // Resolve only a short, phonetically close verb after an explicit unit.
  q=q.replace(/(개 *(?:로|면) *(?:소환|모집|뽑기|기원|워프) *몇 *[번회] +)(가[가-힣]{3})[.?!]*$/, (all,prefix,verb)=>
   soundCost(verb.slice(0,2),'가능')<=1&&soundCost(verb,'가능해요')<=5?prefix+'가능해요':all)
  q=q.replace(/(기본 *탄창에 *몇 *발 +)(들어[가-힣])[.?!]*$/, (all,prefix,verb)=>
   soundCost(verb,'들어가')<=2?prefix+'들어가':all)
  const timer=/^([가-힣]{2,12}) +([가-힣 ]{9,30})[?.!]*$/.exec(q)
  if(timer){
   const tail=timer[2].replaceAll(' ','')
   if(tail.includes('사용')&&tail.includes('시간')&&tail.includes('초')&&
      !/(감소|증가|단축|가속|남은|[일이삼사오육칠팔구십백천]초)/.test(tail)){
    for(const prefix of ['기본','']){
     const clock=prefix+'재사용대기시간몇초야'
     if(tail.length===clock.length&&tail[tail.length-2]==='초'&&soundCost(tail.slice(0,-1),clock.slice(0,-1))<=4){
      q=timer[1]+' '+(prefix?'기본 ':'')+'재사용 대기시간 몇 초야'
      break
     }
    }
   }
  }
 }
 // A numbered wave is ambiguous without a stage. Do not send it as a crafting recipe.
 if(spoken&&!held&&!wallet&&!intro(q)&&/^[가-힣 ]{2,20} +[0-9]+ *파 +재료 *(?:알려 *줘|뭐야)?[?!.]*$/.test(q)){
  speechBusy('재료 이름 확인 필요')
  return
 }
 // Require an identifiable stat before routing a damaged one-handed question.
 if(spoken&&!held&&!wallet&&!intro(q)&&/ +한 *손으로 *(?:들|쓰|착용).{1,16}몇/.test(q)&&
    !oneHandRequest(q)&&!/(?:근력|기량|민첩|지력|신앙|힘|능력치|피해|공격력|레벨|시간|초|분|강화|데미지)/.test(q)){
  speechBusy('무기명·능력치 확인 필요')
  return
 }
 // Do not send fragmentary stat questions to an unrelated boss or price lookup.
 if(spoken&&/(?:양|두) *손으로 *(?:잡으|들|쓰).{0,12}몇/.test(q)&&!twoHandRequest(q)&&!intro(q)&&
    !/(?:피해|데미지|강화|공격력|레벨|기량|민첩|지력|신앙)/.test(q)&&/(?:잡으며|들며|몇가지)/.test(q)){
  if(!held)speechBusy('무기명·능력치 확인 필요')
  return
 }
 // An incomplete negative question must not become a positive drop-rate search.
 if(spoken&&/(?:번|회|뽑|연차) *돌려도.*(?:안 *(?:나올|뜰)|못 *(?:얻을|뽑을)) *확률/.test(q)&&!noDropQuestion(q)&&!intro(q)){
  if(!held){speechBusy('횟수·등급 확인 필요');toast('뽑기 횟수와 등급을 구분하지 못했어요')}
  return
 }
 // A broken quantity must not fall through to free-form web search.
 if(spoken&&/(?:인데|있는데|있어)[, .]*(?:언제 *(?:꽉|가득) *차|(?:다|꽉|가득) *차려면)/.test(q)&&
    /(?:\d|십|백|천)/.test(q)&&!fullRecharge(q)){
  if(!held){speechBusy('회복량 확인 필요');toast('보유량과 회복 대상을 구분하지 못했어요')}
  return
 }
 if(recoveryForecast(q)||fullRecharge(q))q=q.replace(/(인데|있는데|있어)[.] +/,'$1 ')
 if(recentCast(q))q=q.replace(/[.?!]+ +(?=다시)/,' ')
 if(spoken&&/개 *(?:만들려는데|제작하려는데|만들건데|만들 건데) /.test(q))
  q=q.replace(/(개 *있어)\. +(?=(?:각각 *)?(?:몇 *개|얼마나) *더)/,'$1 ')
 if(!wallet&&/(?:미네랄|광물).*가스.*(?:남기|남겨)/.test(q)&&/(?:뽑|생산|만들)/.test(q)){
  wallet=reservedProduction(q)
  if(!wallet){
   if(spoken&&!held)speechBusy('자원·남길 수량 확인 필요')
   return toast('보유 자원과 남길 수량을 확인할 수 없어요')
  }
  q=wallet.unit+' 생산 비용'
 }
 // Damaged speech must not turn a quantity into a creature name or a reward query.
 if(spoken&&!wallet&&/마리(?:를)? *팔며(?: |$)/.test(q)&&!intro(q)){
  if(!held)speechBusy('판매 질문 확인 필요')
  return
 }
 if(!wallet&&/마리.*(?:팔면|판매하면|팔 *때).*얼마/.test(q)&&!intro(q)){
  const batch=catchBatch(q)
  if(batch){
   wallet={batch}
   q=batch.subject+' 한 마리 판매가'
  }else if(!/^(?:[^ ]+ +){1,2}(?:한|1) *마리/.test(q)){
   if(spoken&&!held)speechBusy('이름·마릿수 확인 필요')
   return toast('판매할 대상과 마릿수를 구분하지 못했어요')
  }
 }
 const fight=!wallet&&bossHits(q)
 if(fight){q=fight.query;wallet={strike:fight.strike}}
 if(!wallet){
  wallet=pullBalance(q)
  if(wallet?.capacity)q=wallet.currency+' 단차 비용'
  else if(wallet)q='픽업 천장까지 '+wallet.currency+' 몇 개'
  else if(/(?:[0-9]|천|백|십|만).*(?:개|이면|에면).*(?:몇|여러|[0-9]+) *(?:번|회).*(?:(?:뽑을|모집할|소환할) *수|뽑아)/.test(q)){
   if(spoken&&!held)speechBusy('재화·수량 확인 필요')
   return toast('재화 이름과 수량을 구분하지 못했어요')
  }
  else if(spoken&&/(?:[0-9]|백|십|뽑|연차).*개.*천 *장 *까(?:지|진).*(?:더|부족|필요|모아)/.test(q)){
   // Never send a damaged balance question to the generic search router.
   if(!held&&$('shade').style.display!=='flex'){
    $('editSpeech').textContent='수량 확인'
    toast('누적 뽑기 횟수와 보유량을 구분하지 못했어요')
   }
   return
  }
  else if(/^(?:이번 *)?(?:픽 *업|한정).*(?:뽑|회|연차).*개.*(?:남겨|남기|빼고).*천 *장/.test(q))return toast('누적 횟수와 보유량, 남겨둘 수량을 확인해 주세요')
  else if(/골드/.test(q)&&(/(?:사려는데|사려고 *하는데|구매하려는데)/.test(q)||/(?:구매하|사)려면.*골드 *(?:로|면)/.test(q))){
   const gap=purchaseGap(q)
   if(!gap){
    if(spoken&&!held)speechBusy('아이템·골드 확인 필요')
    return toast('아이템 이름과 보유 골드를 구분하지 못했어요')
   }
   q=gap.query
   wallet={gold:gap.gold,keep:0,income:0,shopGap:true}
  }
  else if(spoken){
   const purchase=shopBalance(q)
   if(purchase){q=purchase.query;wallet={gold:purchase.gold,keep:purchase.keep,income:purchase.income}}
   else{
    // Both mentions of the currency can lose their final syllable in speech.
    if(/(?:\d|백|천|만) *골(?!드).{0,24}몇 *골/.test(q)){
     speechBusy('보유 골드 확인 필요')
     return toast('금액 단위를 인식하지 못해 검색하지 않았어요')
    }
    // Don't forward ambiguous multi-amount purchase requests to search.
    if(/골드.*골드/.test(q)&&/살 *수|사려면|사면|구매|남겨|남기고/.test(q))return
    const entry=entryCheck(q)
    if(entry){q=entry.query;wallet={entry}}
    else{
     const stock=unitBalance(q)
     if(stock){q=stock.query;wallet={resources:stock.resources,unitGoal:stock.unitGoal}}
    }
   }
  }
 }
 const z=q.replace(/\s/g,'')
 if(!q)return
 if(spoken&&/마이크꺼|듣기중지/.test(z)){Device.mic();return}
 if(spoken&&$('shade').style.display==='flex')return
 if(/(화면|이거)(고정|그대로)/.test(z)){held=true;cancelRoute();discard();idle();return}
 if(/고정해제|고정풀어/.test(z)){held=false;idle();return}
 if(held&&spoken)return
 if(/아까.*(다시|보여)|이전(화면|공략)/.test(z)&&previous)return lookup(previous)
 if(/다시찾아|새로고침/.test(z)&&current)return lookup(current.q,true)
 if(/저장해/.test(z)&&current?.rows){if(!current.star)save();return}
 if(/다음페이지|아래로|더보여/.test(z)){$('results').scrollTop+=$('results').clientHeight*.8;wake();return}
 if(/위로올려|처음으로/.test(z)){$('results').scrollTop=0;wake();return}
 if(spoken&&(/연락처|전화|계좌|번호|비밀|비번|주소|우리집|주민|카톡|로그인|이메일|식사|점심|저녁|택배|출근|퇴근|친구집|학교|회사|밥먹|날씨|여행|택시|주문|병원|엄마|아빠|카드값|송금|약속|메시지|돈빌|배달|잠깐만|고마워|[0-9]{4,}|[.@:/]/.test(z)))return
 // Keep the inventory private, including during a queued turn.
 if(!wallet&&/개.*(?:만들|제작할) *수/.test(q)&&!intro(q)){
  const limit=craftLimit(q)
  if(limit){
   q=limit.subject+' 묶음 제작법 재료'
   wallet={craftLimit:limit}
  }else if(/개 *(?:랑|이랑|하고|로|가지고).*(?:몇 *개|만들 *수 *있었)/.test(q)){
   if(spoken)speechBusy('재료 수량 확인 필요')
   return toast('가지고 있는 재료와 수량을 구분하지 못했어요')
  }
 }
 if(routing&&spoken){voiceQueue.push([q,wallet,saidAt]);voiceQueue=voiceQueue.slice(-2);return}
 if(routing){cancelRoute();discard()}
 if(spoken&&!wallet&&checkSpokenPair(q,saidAt))return
 turn(q,spoken,wallet,saidAt)
}
const AUTO='게임 자동 인식'
let history4=[],voiceQueue=[],routing=false,runId=0,routeTimeout
function cancelRoute(){
 runId++;routing=false;voiceQueue=[];history4=[];clearTimeout(routeTimeout)
}
function digest(x){return x.toLowerCase().replace(/[^가-힣a-z0-9]/g,'')}
function safe(x){return x.length<=46&&/^[가-힣a-zA-Z0-9 :'-]+$/.test(x)&&!/\d{4,}/.test(x)}
function remember(term){
 if(!term)return
 history4.push({term,time:Date.now()})
 history4=history4.slice(-3)
 topic=pendingSubject=term;subjectAt=Date.now()
}
function nextTurn(){
 routing=false;clearTimeout(routeTimeout);idle();finishTyped()
 if(voiceQueue.length&&active&&!held)setTimeout(()=>{if(!routing&&voiceQueue.length&&active){const [q,wallet,at]=voiceQueue.shift();resolve(q,true,wallet,at)}},0)
}
function identify(title){
 let i=names.findIndex(x=>digest(x)===digest(title))
 if(i<0){i=names.length;names.push(title);ids.push('');localStorage.games6=JSON.stringify(names);localStorage.ids6=JSON.stringify(ids)}
 let queue=voiceQueue;switchGame(i);voiceQueue=queue
 toast(names[i]+' · 게임 전환')
}
function inferGenre(fn){
 const i=game
 if(profiles[i]||!ready()||names[i]===AUTO)return fn()
 agentLabel('장르 파악 중')
 think(genrePrompt(names[i],''),8,g=>{if(game!==i)return;updateGenre(i,g);fn()})
}
// Keep short-lived game hints locally. Never include the prior conversation in a web query.
let gameHint=null
function spokenAdmission(q){
 const level=/^(하드|노말|노멀|이지|익스트림|헬) +([가-힣A-Za-z0-9 ]{1,30}?) +몇 *(?:렙|레벨) *부터 *(?:갈 수|갈수|들어갈 수|입장할 수) *(?:있어|있지|있나요|있을까)[.?!]*$/.exec(q)
 if(level&&safe(level[2])&&!/하드|노말|노멀|이지|익스트림|헬/.test(level[2]))
  return [level[2],(level[1]==='노멀'?'노말':level[1])+' 입장 레벨']
 const fame=/^([가-힣A-Za-z0-9 ]{2,30}?) +(?:가려면|들어가려면|입장하려면) +명성(?:이)? *(?:얼마|몇) *(?:필요해|필요하지|필요한데|필요할까|필요한가요)[.?!]*$/.exec(q)
 if(fame&&safe(fame[1])&&!/하드|노말|이지|익스트림|헬/.test(fame[1]))return [fame[1],'입장 명성']
 return null
}
// Match the grip and stat question separately from the equipment name.
function twoHandRequest(q){
 const m=/^([가-힣A-Za-z0-9 '-]{2,26}?) *(?:을|를)? +(?:양|두) *손(?:으로)? *(?:잡으면|들면|쓰면|쓰려면|들려면|잡을 *때) +(?:최소 *)?근력(?:은|이|을)? *(?:몇|얼마)(?:만|까지)? *(?:낮춰도|찍으면|찍어야|필요해|필요|있으면|이야)? *(?:돼|돼요|해|해요|야)?[?!.]*$/.exec(q)
 return m&&safe(m[1])&&!/쌍수|양손으로|한 *손|비교|피해|강화/.test(m[1])?m[1].trim():''
}
function oneHandRequest(q){
 const m=/^([가-힣A-Za-z0-9 '-]{2,26}?) *(?:을|를)? +한 *손(?:으로)? *(?:들려면|쓰려면|사용하려면|끼려면|장착하려면|착용하려면) +([가-힣 ]{2,22}?) *(?:몇|얼마) *(?:필요|찍어|올려|요구|돼|되|이야)[가-힣 ?!.]*$/.exec(q)
 if(!m||!safe(m[1])||/양 *손|두 *손|비교|효율|데미지|대미지|피해|강화|가격|레벨/.test(q))return ''
 return /(?:근력|기량|민첩|지력|신앙|힘|스탯|스텟|능력치)/.test(m[2])?m[1].trim():''
}
// Keep the spoken site separate from the map and from the shared map cache.
function siteRequest(q){
 const m=/^([가-힣A-Za-z0-9 '-]{2,24}?)(?: +맵)?에서 +([A-Za-z]|[가-힣]{1,3}?) *(?:사이트|지점|site) *(?:쪽|주변|근처|내부)? *(?:콜아웃|(?:구역|지역|장소|위치) *(?:명칭|이름))/.exec(q)
 if(!m||!safe(m[1])||/층|지하|던전|(?:^| )맵$/.test(m[1])||/층|지하|던전/.test(q))return null
 const index=letterNames.indexOf(m[2]==='시'?'씨':m[2])
 const letter=index<0?m[2].toUpperCase():String.fromCharCode(65+index)
 return /^[A-Z]$/.test(letter)?{name:m[1].trim(),site:letter+' Site'}:null
}
// Only a separate, final spoken installment number in a game introduction.
function spokenEdition(name){
 if(speechLabels().includes(name))return name
 const part=/^([가-힣A-Za-z]{2,14}(?: +[가-힣A-Za-z]{2,12}){0,2}) +(투|쓰리|포|파이브|식스|세븐|에이트|나인|텐)( +[가-힣A-Za-z]{3,16})?$/.exec(name)
 return part&&digest(part[1]).length>=2?part[1]+' '+('투 쓰리 포 파이브 식스 세븐 에이트 나인 텐'.split(' ').indexOf(part[2])+2)+(part[3]||''):name
}
function durationRequest(q){
 const m=/^([가-힣A-Za-z]{2,14} +[가-힣A-Za-z]{2,16}(?: +[가-힣A-Za-z]{2,12})?) +지속 *시간(?:이|은)? *몇 *초(?:야|지|예요|인가요)?[?!.]*$/.exec(q)
 return m&&safe(m[1])?m[1].replace(/ +/g,' '):null
}
function intro(q){
 // A reload verb ending in 하는데 is part of a question, not a game title.
 if(reloadQuestion(q))return null
 const m=q.match(/^(?:(?:나|우리|요즘은?|어제|지금[은의]?|오늘은?|이번에|근데|혹시|다시)\s+)*(.{2,38}?)(?:을|를)?\s*(?:다시 +)?(?:하고\s?있|하는\s?중|하는\s?증이야$|하는데|해\s?봤|시작했|켰어|깔았|플레이하|복귀했|재밌|재미있|해\s?볼까|해\s?보자|할까|하자|하는\s?거)[가-힣]*[ ,.?!]*(.*)$/)
 return m&&safe(m[1].trim())&&m[1].trim().split(/ +/).length<=(/ (?:하는 ?중|플레이하|복귀했)/.test(q)?8:4)?{name:m[1].trim(),rest:m[2].trim()}:null
}
function splitRequest(q){
 const clean=q.replace(/^(?:(?:혹시|근데|야|그럼|우리|요즘|지금|오늘|저기|아니) +)+/,'').replace(/[?!.,]+$/,'')
 const m=clean.match(/^(.+?)\s+((?:장비|무기|빌드|세팅|셋팅|편성|위치|서식지|드랍|드롭|공략|약점|레시피|재료|제작|보상|스킬|추천|획득|어디|어떻게|어케|조합|지도|패턴|속성|확률|파밍|세트|출현).*)$/)
 if(!m)return null
 const words=m[1].trim().split(/ +/)
 if(words.length<2||words.length>5)return null
 const subject=words.pop().replace(/(?:한테|의|은|는|을|를)$/,'')
 const name=words.join(' ').replace(/(?:에서|에선|의)$/,'')
 if(!safe(name)||!safe(subject)||name.length<2||subject.length<2||/^(그거|얘|그|이거|다음|이|저|그냥|여기|그런데|아까|내가|무슨|어떤|그럼)$/.test(name))return null
 const suffix=m[2].replace(/\s*(좀|어떻게|어케|알려|뭐야|뭐지|뭐가|궁금|어디서|하면|하는법).*$/,'')
 if(!/^[가-힣a-zA-Z ]{2,16}$/.test(suffix))return null
 return {name,subject,query:subject+' '+suffix}
}
let unclearIntroUntil=0
function turn(q,spoken,wallet=null,saidAt=Date.now()){
 const unclearIntro=spoken&&Date.now()<unclearIntroUntil
 unclearIntroUntil=0
 const z=q.replace(/\s/g,''),now=Date.now()
 const title=names[game]===AUTO?'':names[game]
 const history=history4.filter(h=>now-h.time<180000).map(h=>h.term)
 const last=history[history.length-1]||''
 const follow=/^(그럼|그건|그거|그걸|그놈|걔|얘|저거|이거|이건|그쪽|그재료|거기|그다음|다른건|어디|얼마|뭘로|약점|패턴|재료|드롭|보상)/.test(z)
 // Treat an explicit mode + category question as a search, never as a
 // permanent dictionary entry or an instruction to install a speech hint.
 const categories=/^(?:([가-힣A-Za-z]{2,16}) +)?([가-힣A-Za-z]{2,14}) +(?:종류|등급)(?:는|가|이)? *(?:뭐 *있(?:지|어|나요|을까)|뭐가 *있(?:지|어|나요)|알려 *줘|보여 *줘)?[?!. ]*$/.exec(q)
 if(categories&&!wallet&&(categories[1]||title)&&!follow){
  const mode=categories[1]||title,subject=categories[2]
  if(!/^(어떤|모든|현재|지금|이번|전체|여기|이거|다른)$/.test(mode)&&(!title||digest(mode)===digest(title))){
   if(!title)identify(mode)
   remember(subject)
   lookup(subject+' 종류',false,'guide')
   return nextTurn()
  }
 }
 // A complete, terse equipment request can run even while the AI is busy.
 // A typed correction can include a spaced title. Keep the broader form out of ambient speech.
 const correction=!spoken&&!title&&/^([가-힣A-Za-z0-9]{2,16}(?: +[가-힣A-Za-z0-9]{1,12}){0,3}) +([가-힣A-Za-z]{2,16}) +(무기) *추천(?: *해 *줘)?[?!.]*$/.exec(q)
 const quickGear=!wallet&&!follow&&(correction||/^([가-힣a-zA-Z0-9]{4,30}) +([가-힣a-zA-Z0-9]{2,18}) +(장비|무기|세팅|빌드)[?!.,]*$/.exec(q))
 if(quickGear&&safe(q.replace(/[?!.,]+$/,''))&&!/^(추천|전용|종결|최고|최신|초반|초보|가성비|어떤|좋은|맞는|필요한)$/.test(quickGear[2])&&
    (!title||digest(quickGear[1])===digest(title)||!spoken&&quickGear[1].length>=6)&&
    (!gameHint||!spoken||digest(gameHint.name)===digest(quickGear[1]))){
  const [,name,subject,intent]=quickGear
  const query=subject+' '+intent+(correction?' 추천':'')
  if(spoken&&name===title&&query===lastAuto&&now-lastAt<12000)return nextTurn()
  gameHint=null
  if(digest(title)!==digest(name))identify(name)
  if(!spoken&&!correction)teachSpeech(name,subject)
  if(spoken){lastAuto=query;lastAt=now}
  remember(subject);lookup(query,false,correction?'guide':viewFrom(query))
  return nextTurn()
 }
 // A repeated action followed by a broken question is not a game switch.
 if(spoken&&(title||gameHint)&&/ +다시 +[가-힣]{1,10}하는데 +/.test(q)&&!reloadQuestion(q)&&!patterns.some(([r])=>r.test(z))){
  speechBusy('동작·시간 확인 필요')
  return
 }
 const hint=intro(q)
 // Explicit keyboard introductions should complete immediately, even without a microphone.
 if(!spoken&&hint&&!hint.rest&&!follow&&/^(?:지금|오늘은?|요즘은?) +.+ +하고 *있어(?:요)?[.!]*$/.test(q)
    &&!patterns.some(([r])=>r.test(hint.name))){
  gameHint=null
  identify(spokenEdition(hint.name))
  return
 }
 // Two short modifiers with repeated vowel sounds can come from a garbled lead-in.
 // Keep the original visible and avoid forwarding a guessed title to search.
 const modifiers=spoken&&!title&&hint&&!hint.rest&&/^([가-힣]{1,2}는) ([가-힣]{2}) .{3,}$/.exec(hint.name)
 if(modifiers&&[...modifiers[2]].every(ch=>Math.floor((ch.charCodeAt(0)-44032)/28)%21===18)&&
    (modifiers[2].charCodeAt(1)-44032)%28===4&&!speechLabels().some(n=>digest(n)===digest(hint.name))){
  unclearIntroUntil=Date.now()+30000
  gameHint=null
  syncSpeech()
  return speechBusy('게임명 확인 필요')
 }
 // A verb fragment fused to a start phrase can poison the next Whisper prompt.
 // Keep established names, but don't learn a new title from this ambiguous pattern.
 if(spoken&&hint&&!hint.rest&&(/^(?:오늘|지금|요즘|어제|이번)(?:으로|로) +/.test(hint.name)||
    (/^[가-힣]{1,3}[을를] +/.test(hint.name)&&/켰어[.?!]*$/.test(q))||
    (/ [가-힣]하고 *있어[.?!]*$/.test(q)&&hint.name.includes(' ')&&spokenEdition(hint.name)===hint.name)||
    (/ [가-힣]켰어[.?!]*$/.test(q)&&hint.name.includes(" ")&&spokenEdition(hint.name)===hint.name)||
    /(?:[을를] +[가-힣](?:에(?:는|서)?|엔)? *|[이가] +[가-힣])켰어[.?!]*$/.test(q))&&
    !speechLabels().some(n=>digest(n)===digest(hint.name))){
  gameHint=null
  syncSpeech()
  speechBusy('게임명 확인 필요')
  return
 }
 if(hint&&!follow&&!patterns.some(([r])=>r.test(hint.name))){
  gameHint={...hint,name:spoken?spokenEdition(hint.name):hint.name,time:now}
  primeSpeech(gameHint.name)
  if(!hint.rest&&!/해보자|하자|하는데/.test(z)){idle();return}
 }
 const weaponAsk=!wallet&&!follow&&/^([가-힣A-Za-z]{2,18}) +무기 *추천 *(?:해 *줘|해 *주세요|좀)?[?!.]*$/.exec(hint?.rest||q)
 const namedWeapon=weaponAsk&&!/^(?:내|좋은|전용|종결|가성비|초반|초보|최신|어떤|무슨|추천|무료|무과금)$/.test(weaponAsk[1])
 if(gameHint&&now-gameHint.time>150000)gameHint=null
 // Don't let the model discard a short fighter name and search for a verb fragment.
 if(spoken&&!hint&&/^[가-힣]{1,15} +[가-힣 ]{2,24}(?:막히면|가드하면|발동|발생) *몇 *프레임/.test(q)){
  if(!gameHint&&!title){
   speechBusy('게임명 확인 필요')
   return
  }
  if(/[가-힣](?:막히면|가드하면|발동|발생) *몇 *프레임/.test(q)){
   speechBusy('기술명 확인 필요')
   return
  }
 }
 if(gameHint&&(!hint||hint.rest)&&(namedWeapon||durationRequest(hint?.rest||q)||priceWithAttack(hint?.rest||q)||priceOnly(hint?.rest||q)||wallet?.showGap||wallet?.shopGap||patterns.some(([r])=>r.test(z))||fullRecharge(hint?.rest||q)||recoveryForecast(hint?.rest||q)||recentCast(hint?.rest||q)||twoHandRequest(hint?.rest||q)||oneHandRequest(hint?.rest||q)||siteRequest(hint?.rest||q)||spokenAdmission(hint?.rest||q)||reloadQuestion(hint?.rest||q)||materialQuestion(hint?.rest||q)||attackQuestion(hint?.rest||q)||spokenDuel(hint?.rest||q))){
  const h=gameHint;gameHint=null
  if(digest(title)!==digest(h.name))identify(h.name)
  if(hint||digest(title)!==digest(h.name))return turn(hint?h.rest:q,spoken,wallet,saidAt)
 }
 const heading=(!title&&q.match(/^(.{2,38}?)에서\s+(.{2,})$/))||q.match(/^(?:(?:야|나|우리|자|그럼|오늘은|지금|이제)\s*)*([가-힣a-zA-Z0-9 :'-]{2,40}?)\s*(?:해\s?보자|시작하자|하자|할\s?거야|하는데|[을를]?\s?하고\s?있는데|플레이\s?중|게임\s?시작|로\s?바꿔|로\s?전환)(.*)$/)
 const userTurn=++runId;routing=true
 routeTimeout=setTimeout(()=>{if(runId===userTurn){discard();nextTurn()}},65000)
 function submit(query,view,subject,clock=null,stats=null,target=null){
  if(userTurn!==runId||held||spoken&&!active)return nextTurn()
  if(!query||spoken&&!safe(query))return nextTurn()
  if(!target&&!stats&&!wallet&&spoken&&query===lastAuto&&Date.now()-lastAt<12000)return nextTurn()
  lastAt=Date.now();lastAuto=query
  remember(subject||query)
  lookup(query,false,view,clock,stats,wallet,target)
  nextTurn()
 }
 function selectGame(proposal,rest,decisionForTitle){
  if(!proposal||!digest(proposal)||!safe(proposal)||!digest(q).includes(digest(proposal))||proposal.length<2||proposal.length>38){
   const uncertain=spoken&&!title&&(gameHint&&labels[decisionForTitle]||decisionForTitle==='게임 시작')
   if(uncertain&&decisionForTitle==='게임 시작'){gameHint=null;syncSpeech()}
   nextTurn()
   if(uncertain)speechBusy(gameHint?'질문 확인 필요':'게임명 확인 필요')
   return
  }
  gameHint=null;identify(proposal)
  if(rest?.trim()){nextTurn();resolve(rest.trim(),spoken)}
  else {routing=true;inferGenre(nextTurn)}
 }
 if(heading&&heading[1].trim().length>=2&&(!title||/^(오늘은|지금|이제)/.test(z)||/해보자|게임시작|로전환|로바꿔/.test(z)))return selectGame(heading[1].trim(),heading[2])
 // A lone target and verb cannot establish a game. Keep an incomplete turn local.
 const catchOnly=spoken&&/^[가-힣]{2,14} +(?:낚|잡)(?:으려면|으려는데|고 *싶은데) *(?:몇|언제|어디)/.test(q)
 if(!title&&(namedWeapon||catchOnly)){
  nextTurn()
  if(spoken)speechBusy('게임명 확인 필요')
  return toast('게임명을 인식하지 못했어요')
 }
 if(wallet?.batch||wallet?.craftLimit){
  if(title)return submit(q,'guide',(wallet.batch||wallet.craftLimit).subject)
  nextTurn()
  if(spoken)speechBusy('게임명 확인 필요')
  return toast('게임명을 확인하지 못했어요')
 }
 if(wallet?.reserve){
  if(title)return submit(q,'guide',wallet.unit)
  nextTurn()
  return toast('게임명을 확인하지 못했어요')
 }
 if(wallet?.capacity){
  if(title)return submit(q,'guide',wallet.currency)
  nextTurn()
  return toast('게임명을 확인하지 못했어요')
 }
 const price=priceOnly(q)
 if(title&&price&&!follow)return submit(price+(/금화 *몇/.test(q)?' 금화 구매가':' 상점 가격 구매'),'guide',price)
 const paired=!follow&&twoHandRequest(q)
 if(paired){
  if(title)return submit(paired+' 양손 필요 능력치','guide',paired)
  nextTurn()
  return speechBusy('게임명 확인 필요')
 }
 if(title&&namedWeapon&&digest(weaponAsk[1])!==digest(title))
  return submit(weaponAsk[1]+' 무기 추천','guide',weaponAsk[1])
 // A complete cooldown question already supplies the exact name.
 // Do not let a second model shorten it or compete with the microphone.
 if(spoken&&!title&&!follow&&/^[가-힣A-Za-z]{2,16} +[가-힣A-Za-z] +쿨 *타임(?:이|은)? *몇 *초/.test(q)){
  nextTurn()
  return speechBusy('게임명·스킬명 확인 필요')
 }
 // A baseline qualifier belongs to the timer, not the skill name.
 const baseTimer=title&&!follow&&/^([가-힣A-Za-z]{2,16}) +기본 *(?:쿨 *타임|재사용 *대기 *시간)(?:이|은)? *몇 *초(?:야|지|예요|인가요)?[?!.]*$/.exec(q)
 if(baseTimer&&safe(baseTimer[1])&&digest(baseTimer[1])!==digest(title))
  return submit(baseTimer[1]+' 기본 재사용 시간','guide',baseTimer[1])
 const namedSkill=title&&!follow&&/^([가-힣A-Za-z]{2,15}) +([가-힣A-Za-z]{2,16}(?: +[가-힣A-Za-z]{2,12})?) +(?:쿨 *타임|재사용 *대기 *시간)(?:이|은)? *몇 *초(?:야|지|예요|인가요)?[?!.]*$/.exec(q)
 if(namedSkill&&!/^(?:이거|그거|지금|남은|현재|기본|방금|상대|내가|그냥)$/.test(namedSkill[1])&&digest(namedSkill[1])!==digest(title)){
  const skill=namedSkill[1]+' '+namedSkill[2]
  return submit(skill+' 쿨타임','guide',skill)
 }
 const ranked=title&&!follow&&/^([가-힣A-Za-z]{2,14} +[가-힣A-Za-z]{2,16}) +([1-6]) *(?:레벨|렙) *(?:기본 *)?(?:쿨타임|재사용 *대기 *시간)(?:이|은)? *몇 *초(?:야|지|예요|인가요)?[?!.]*$/.exec(q)
 if(ranked&&safe(ranked[1]))return submit(ranked[1]+' '+ranked[2]+'레벨 쿨타임','guide',ranked[1])
 const duration=title&&!follow&&durationRequest(q)
 if(duration)return submit(duration+" 지속 시간","guide",duration)
 const cooldown=spoken&&title&&!follow&&/^([가-힣A-Za-z]{2,16}) +(?:쿨타임|재사용 *대기 *시간)(?:이|은)? *몇 *초(?:야|지|예요|인가요)?[?!.]*$/.exec(q)
 if(cooldown&&!/^(?:이거|그거|스킬|기본|지금|남은|궁극기|현재)$/.test(cooldown[1])&&digest(cooldown[1])!==digest(title))
  return submit(cooldown[1]+' 기본 재사용 시간','guide',cooldown[1])
 // A fragmented question about changing a magazine may lose its time unit.
 if(spoken&&!title&&!follow&&/ +(?:탄|탄창|총알)(?:을)? *(?:가|갈|교체|바꾸).{0,12}몇 *(?:초|총)/.test(q)){
  nextTurn()
  return speechBusy('게임명 확인 필요')
 }
 const reload=reloadQuestion(q)
 if(reload&&!follow){
  if(!title){
   nextTurn()
   if(spoken)speechBusy('게임명 확인 필요')
   return toast('게임명을 확인하지 못했어요')
  }
  return submit(reload+' 재장전 시간','guide',reload)
 }
 // Keep the spoken subject intact for a single recipe. A quantity belongs
 // to the batch parser, never to a guessed item name.
 const spokenRecipe=spoken&&!wallet&&!follow&&/^([가-힣A-Za-z]{1,14}(?: +[가-힣A-Za-z]{1,12}){0,2}?) +(?:만들려면|제작하려면|조합하려면) +재료(?:가|는)? *(?:각각 *)?몇 *개(?:씩)?(?:을|이)? *필요(?:해|해요|하지|할까)[?!.]*$/.exec(q)
 if(spokenRecipe&&spokenRecipe[1].length>=2&&safe(spokenRecipe[1])&&!/(?:개|하나|몇|여러|이거|그거|저거|이걸|그걸|저걸|을|를)$/.test(spokenRecipe[1])){
  if(title&&digest(spokenRecipe[1])!==digest(title))return submit(spokenRecipe[1]+' 제작법 재료','guide',spokenRecipe[1])
  nextTurn()
  return speechBusy('게임명 확인 필요')
 }
 // A joint request must precede the single-stat match.
 const weaponBundle=/^([가-힣A-Za-z0-9'-]{2,16}(?: +[가-힣A-Za-z0-9'-]{1,12}){0,2}) +(?:가격|구매가)(?:이랑|하고|과|랑) +(?:탄창|장탄수)(?:에|은|는|이|가)? *몇 *발(?:인지|이야|인가요)?(?: +알려 *줘)?[.?!]*$/.exec(q)
 if(title&&!follow&&weaponBundle&&safe(weaponBundle[1]))
  return submit(weaponBundle[1]+' 구매 가격 탄창','guide',weaponBundle[1])
 // A bare, explicit capacity question already contains the search subject.
 const baseMagazine=q.trim().match(/^([가-힣A-Za-z0-9'-]{2,16}(?: +[가-힣A-Za-z0-9'-]{1,12}){0,2}) +기본 *탄창(?:에|은|는|이|가)? *몇 *발 *(?:이야|인가요|이지|이냐|들어가(?:요)?|들어가나요|들어가지)?[.?!]*$/)
 if(title&&!follow&&baseMagazine&&safe(baseMagazine[1])&&!/(?:대탄|확장|대용량|보라|파랑|예비탄|탄창)/.test(baseMagazine[1]))
  return submit(baseMagazine[1]+' 기본 탄창 장탄수','guide',baseMagazine[1])
 const capacity=q.trim().match(/^([가-힣A-Za-z0-9'-]{2,16}(?: +[가-힣A-Za-z0-9'-]{1,12}){0,2}) +(?:탄창|장탄수)(?:에|은|는|이|가)? *몇 *발(?:이야|인가요|이지|이냐)?[.?!]*$/)
 if(title&&!follow&&capacity&&safe(capacity[1])&&!/(?:은|는|이|가|대탄|확장|대용량|한|기본|보라|파랑|예비탄)$/.test(capacity[1]))
  return submit(capacity[1]+' 탄창 용량','guide',capacity[1])
 const material=materialQuestion(q)
 if(material&&!follow){
  if(!title){
   nextTurn()
   if(spoken)speechBusy('게임명 확인 필요')
   return toast('게임명을 인식하지 못했어요')
  }
  const {subject,goal,ingredient}=material
  return submit(subject+' 제작법 재료','guide',subject,null,null,{goal,ingredient})
 }
 const attack=attackQuestion(q)
 if(attack&&!follow&&safe(attack.subject)){
  if(!title){
   nextTurn()
   if(spoken)speechBusy('게임명 확인 필요')
   return toast('게임명을 인식하지 못했어요')
  }
  if(attack.element)return submit(attack.subject+' 약점 속성','boss',attack.subject,null,null,{element:attack.element})
  return submit(attack.subject+' 쿨타임','guide',attack.subject,null,null,{reuse:true})
 }
 if(spoken&&!attack&&/(?:한|1)번쓰(?:면|며)몇초(?:뒤|후)에?다시쓸수있(?:어|어요|지|나요)[?!.]*$/.test(z)){
  nextTurn()
  speechBusy('기술명 확인 필요')
  return toast('캐릭터와 기술 이름을 구분하지 못했어요')
 }
 const gateText=q.replace(/^([가-힣A-Za-z0-9'-]{2,22}) +(노말|노멀|하드|싱글|일반|어려움|헬|익스트림) +(?=관문별|관문마다|각 *관문)/,'$2 $1 ')
 const gateReward=gateText.match(/^(노말|노멀|하드|싱글|일반|어려움|헬|익스트림) +([가-힣A-Za-z0-9'-]{2,22}) +(관문별|관문마다|각 *관문) *(?:보상 *)?골드 *(?:얼마(?:나)?|몇 *) *(?:씩 *)?(?:줘|주나요|받아|나와|야)?[?!.]*$/)
 if(title&&!follow&&gateReward&&safe(gateReward[2]))
  return submit(gateReward[2]+' '+gateReward[1]+' 관문별 골드','guide',gateReward[2])
 // A count is a constraint, never an ingredient of the item name.
 if(spoken&&!title&&!follow&&(/ +[2-6] *개 *(?:넣는|박는|끼우는) *순서/.test(q)||
    /^[가-힣]{2,16} +진화(?:에|시키려면|하려면|할 *때) *사탕/.test(q))){
  nextTurn()
  return speechBusy('게임명 확인 필요')
 }
 const counted=/^([가-힣A-Za-z0-9'-]{2,22}) +(?:(?:만들|제작할) *때 +)?룬(?:을)? *(두|세|네|다섯|여섯|[2-6]) *개 *(?:(?:넣는|박는|끼우는) *순서(?: *알려 *줘| *뭐야)?|(?:무슨|어떤) *순서로 *(?:넣어|박아|끼워))[?!.]*$/.exec(q)
 if(counted&&title&&!follow&&safe(counted[1]))
  return submit(counted[1]+' 룬 순서','guide',counted[1],null,null,{slots:spokenCount(counted[2])})
 const fromSpecies=/^([가-힣A-Za-z]{2,16}) +진화(?:에|시키려면|하려면|할 *때) *사탕(?:이|은)? *몇 *개(?:나|가)? *(?:필요해|필요하지|들어|들어가)[?!.]*$/.exec(q)
 if(fromSpecies&&title&&!follow&&safe(fromSpecies[1]))
  return submit(fromSpecies[1]+' 진화에 필요한 사탕','guide',fromSpecies[1])
 const unlockAsk=q.trim().match(/^([가-힣A-Za-z0-9'-]{2,22}(?: +[가-힣A-Za-z0-9'-]{1,16}){0,2}) +어떻게 *해금(?:해요?|하죠|하나요|하는 *거야)[?!.]*$/)
 if(title&&!follow&&unlockAsk&&safe(unlockAsk[1])){
  const name=unlockAsk[1].replace(/([가-힣]{2,})([은는])$/, (all,word,particle)=>{
   const closed=(word.charCodeAt(word.length-1)-0xac00)%28!==0
   return closed===(particle==='은')?word:all
  })
  return submit(name+' 해금 조건','guide',name)
 }
 const runeOrder=q.match(/^([가-힣A-Za-z0-9'-]{2,22}) +(?:(?:만들|제작할) *건데|만드는데|제작하는데)[, .]+룬(?:을)? *(?:넣는|박는|끼우는) *순서(?:가|는)? *(?:뭐야|뭐예요|알려 *줘|어떻게 *돼)?[?!.]*$/)
 if(title&&!follow&&runeOrder&&safe(runeOrder[1]))
  return submit(runeOrder[1]+' 룬 순서','guide',runeOrder[1])
 const cast=title&&!follow&&recentCast(q)
 if(cast&&digest(cast.name)!==digest(title)){
  const clock={at:saidAt,seconds:cast.seconds}
  const search=name=>submit(name+(name.includes(' ')?' 쿨타임':' 기본 재사용 시간'),'guide',name,clock)
  if(!/[을를]$/.test(cast.name))return search(cast.name)
  return think(promptFor('Copy just the skill name without the final Korean object particle.',cast.name),14,raw=>{
   const name=raw.trim()
   search(safe(name)&&name.length>=2&&name===cast.name.slice(0,-1)?name:cast.name)
  })
 }
 // Explicit weakness questions already identify a target. Keep the CPU free for the next utterance.
 const effective=q.match(/^([가-힣A-Za-z0-9'-]{2,22}?)(?:한테|에게) +(?:(?:가장|제일) +)?잘 *먹히는 +(?:속성|원소)(?:은|는|이|가)? *(?:뭐야|뭐지|뭔가요|뭐예요|알려 *줘)[?!. ]*$/)
 const weakAsk=effective||q.match(/^([가-힣A-Za-z0-9'-]{2,22}) +약점 *(?:(?:이?랑|과|하고) *(?:어떤|무슨) *(?:속성|원소)(?:이|가)? *(?:잘 *먹|잘 *들어|좋|유리)|(?:속성|원소)(?:이|가|은|는)? *(?:뭐|알려|어떤|[?]|$))/)
 if(title&&weakAsk&&!follow&&safe(weakAsk[1])&&!weakAsk[1].endsWith('의')&&digest(title)!==digest(weakAsk[1]))
  return submit(weakAsk[1]+' 약점 속성','boss',weakAsk[1])
 // Short, explicit recipe requests need no separate intent or genre inference.
 // A requested output count belongs to the local recipe calculation.
 const batchNeed=q.match(/^([가-힣A-Za-z'-]{2,16}(?: +[가-힣A-Za-z'-]{2,12})?) +([1-9]\d{0,2}|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|열한|열두) *개(?:를)? *(?:만들려면|만들려며|제작하려면|조합하려면) *재료(?:가|는)? *몇 *개(?:씩)?(?:이|가)? *필요해(?:요)?[?!.]*$/)
 if(title&&batchNeed&&!follow&&safe(batchNeed[1])&&!/빼고|제외|랑 |하고 |말고/.test(batchNeed[1])&&digest(title)!==digest(batchNeed[1]))
  return submit(batchNeed[1]+' 묶음 제작법 재료','guide',batchNeed[1],null,null,{goal:spokenCount(batchNeed[2])})
 const single=q.match(/^([가-힣A-Za-z0-9'-]{2,22}?) *(?:을|를)? +(?:만들려면|제작하려면|조합하려면) *(?:뭐가|무엇이|재료가) *몇 *개(?:씩)? *필요해(?:요)?[?!.]*$/)
 const compound=/^([가-힣A-Za-z]{1,12}의 +[가-힣A-Za-z]{2,14}) +(?:제작|조합) *재료(?:가|는)? *(?:뭐야|뭐지|알려 *줘)[?!.]*$/.exec(q)
 const recipe=single||compound||q.match(/^([가-힣A-Za-z0-9'-]{2,22}) +(?:제작 *|조합 *)?(?:재료|조합법|레시피)(?:가|는)? *(?:뭐야|뭐지|뭐 *필요해|알려 *줘|보여 *줘)?[?!.]*$/)
 if(title&&recipe&&!follow&&safe(recipe[1])&&digest(title)!==digest(recipe[1])&&!/^(강화|돌파|승급|육성|진화|제작|조합)$/.test(recipe[1]))
  return submit(recipe[1]+' 제작법 재료','guide',recipe[1])
 if(spoken&&!title&&!follow&&/(?:\d|십|백) *(?:회|번|뽑|연차).*확률/.test(q)){
  nextTurn()
  return speechBusy('게임명 확인 필요')
 }
 const none=noDropQuestion(q)
 if(none&&!follow){
  if(!title||digest(none.pool)===digest(title)){
   nextTurn()
   if(spoken)speechBusy('게임명 확인 필요')
   return toast('게임명과 모집 종류를 확인하지 못했어요')
  }
  const {pool,rank,draws}=none
  return submit(pool+' '+rank+' 등급 확률','guide',pool,null,null,{noDrop:{draws,rank}})
 }
 const threshold=drawThreshold(q)
 if(title&&!follow&&threshold&&digest(threshold.pool)!==digest(title)){
  const {pool,rank,percent,strict}=threshold
  const search=name=>submit(name+' '+rank+' 등급 확률','guide',name,null,null,{threshold:{percent,strict,rank}})
  if(!/^(혹시|그) /.test(pool))return search(pool)
  return think(promptFor('Copy only the recruitment pool name, excluding introductory words.',pool),16,raw=>{
   const name=raw.trim()
   search(safe(name)&&name.length>=2&&['혹시 '+name,'그 '+name].includes(pool)?name:pool)
  })
 }
 const full=fullRecharge(q)
 if(full){
  if(!title){nextTurn();return toast('게임명을 인식하지 못했어요')}
  return submit(full.name+' 자연 회복 주기','guide',full.name,null,null,{stock:full.stock,toCapacity:true,at:saidAt})
 }
 const forecast=recoveryForecast(q)
 const fill=q.trim().match(/^(?:지금 +)?([가-힣A-Za-z][가-힣A-Za-z '-]{1,22}?) +(?:지금 +|현재 +)?(\d{1,4}) *(?:개|포인트|pt)? *(?:인데|에서|있는데)[, ]*(\d{1,4}) *(?:개|포인트|pt)?까지 *(?:차려면|충전되려면|회복되려면)/i)
 if(title&&!follow&&(forecast||fill&&safe(fill[1]))){
  agentLabel('대화 이해 중')
  const phrase=forecast?.name||fill[1].trim()
  return think(promptFor('Copy just the resource name without a Korean topic particle.',phrase),18,raw=>{
   const name=raw.trim()
   const target=safe(name)&&name.length>=2&&[name+'은',name+'는',name+'이',name+'가'].includes(phrase)?name:phrase
   const context=forecast?{stock:forecast.stock,ahead:forecast.ahead}:{stock:+fill[2],goal:+fill[3]}
   submit(target+' 자연 회복 주기','guide',target,null,null,{...context,at:saidAt})
  })
 }
 if(!ready()){
  if(!title&&splitRequest(q)){const a=splitRequest(q);identify(a.name);remember(a.subject);lookup(a.query,false,viewFrom(a.query));return nextTurn()}
  if(!title){nextTurn();if(spoken)return toast('게임 이름을 먼저 말하거나 상단에서 선택하세요');return}
  let subject=(follow&&last)||subjectText(q)
  let intent=(patterns.find(([r])=>r.test(z))||[])[1]
  if(!spoken)return submit(q,viewFrom(q),subject)
  if(subject&&intent)return submit(subject+' '+intent,viewFrom(intent),subject)
  return nextTurn()
 }
 agentLabel('대화 이해 중')
 const sale=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) +(?:한|1) *마리(?:를|당)? *(?:팔면|팔 *때|판매하면|판매가|가격|얼마)/)
 if(title&&sale&&!follow&&safe(sale[1])){
  const phrase=sale[1].trim()
  return think(promptFor('Extract only the creature name as written, without Korean object particles.',phrase),18,raw=>{
   const name=raw.trim()
   const target=name.length>=2&&safe(name)&&['','을','를','는','은'].some(p=>name+p===phrase)?name:phrase
   submit(target+' 한 마리 판매가','guide',target)
  })
 }
 const stageAsk=spoken&&!follow&&spokenPhase(q)
 if(stageAsk&&title&&digest(stageAsk.name)!==digest(title))
  return submit(stageAsk.name+' '+stageAsk.mode+' '+stageAsk.stage+'페이즈 체력','boss',stageAsk.name)
 // A bare phase is usable only if the source explicitly confirms the phase and cycle.
 const bare=spoken&&!follow&&title&&/^([가-힣]{3,14}) +([일이삼사오육칠팔구]) *페이즈 +(?:체력|피통)(?:이|은)? +(?:얼마야|얼마지|몇이야)[?.!]*$/.exec(q)
 if(bare&&!/(?:이지|노멀|노말|하드|헬|익스트림|회차)/.test(bare[1])&&digest(title)!==digest(bare[1]))
  return submit(bare[1]+' '+' 일이삼사오육칠팔구'.indexOf(bare[2])+'페이즈 1회차 보스 체력','guide',bare[1])
 // A lost difficulty or a fused boss name must not silently become a first-run HP query.
 if(spoken&&!follow&&/ +[일이삼사오육칠팔구] *페(?:이즈|이지) *(?:체력|피통|HP)/i.test(q)){
  nextTurn()
  return speechBusy('보스명·난이도 확인 필요')
 }
 const phase=q.trim().match(/^(이지|노멀|노말|하드|익스트림|헬) +([가-힣A-Za-z0-9 '-]{2,25}?) +([1-9]) *페(?:이즈)? *(?:피통|체력|HP)(?:이|은)? *(?:몇|얼마)/i)
 const gross=q.trim().match(/^(노멀|노말|하드|싱글|일반|어려움|헬|익스트림) +([가-힣A-Za-z0-9 '-]{2,25}?) +더보기 *(?:안 *하면|빼고|없이) *골드/)
 if(title&&!follow&&(phase||gross)){
  const [,mode,phrase]=(phase||gross)
  if(safe(phrase))return think(promptFor('Copy only the exact boss or raid name in Korean.',phrase),24,raw=>{
   const name=raw.trim()
   const target=safe(name)&&name.length>1&&['','은','는'].some(p=>name+p===phrase)?name:phrase
   submit(target+' '+mode+(phase?' '+phase[3]+'페이즈 체력':' 클리어 골드'),'boss',target)
  })
 }
 const guarantee=q.trim().match(/^(?:이번 *)?(?:한정|픽업) *캐릭터 *(?:반천장|반반|픽뚫|50\/50) *(?:에서 *)?(?:지면|졌으면|졌는데|실패하면|나면|하면|났는데) +([가-힣A-Za-z]{2,8}(?: +[가-힣A-Za-z]{1,6})?) +(?:최대 *|총 *)?(?:몇 *개|얼마)/)
 if(title&&!follow&&guarantee&&safe(guarantee[1])){
  const phrase=guarantee[1].replace(/ +(최대|총)$/,'')
  return think(promptFor('Copy the currency name exactly, preserving spaces. Omit Korean particles.',phrase),20,raw=>{
   const name=raw.trim()
   const currency=name.length>=2&&safe(name)&&['','는','은','가','이'].some(p=>name+p===phrase)?name:phrase
   submit('한정 캐릭터 천장 예산','guide',currency)
  })
 }
 const alternatives=spokenDuel(q)
 const duel=alternatives||q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) *(?:잡을 *때|상대로|상대할 *때|잡으려면|한테) +([가-힣]{1,8}?)(?: *속성| *타입)? *(?:이랑|랑|하고|과|와) +([가-힣]{1,8}?)(?: *속성| *타입)? *중(?:에서|에)? *(?:뭐|어느|어떤).{0,14}(?:세|강|좋|잘 *들어|유리)/)
 const matchup=duel||q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) *(?:잡을 *때|상대로|상대할 *때|잡으려면|한테) *(?:무슨|어떤|뭔) *(?:속성|타입|원소)(?:이|가|으로|로)? *(?:(?:제일|가장|더) *)?(?:잘 *들어|잘 *먹|좋|효과|유리|세|강|써|때리)/)
 if(title&&matchup&&!follow&&safe(matchup[1])){
  const phrase=matchup[1].trim()
  if(duel&&!/[을를]$/.test(phrase))
   return submit(phrase+' 약점 속성','boss',phrase,null,null,{elements:[duel[2],duel[3]]})
  return think(promptFor('Extract the exact enemy name. Remove only Korean object particles.',phrase),20,raw=>{
   const name=raw.trim()
   const target=safe(name)&&name.length>=2&&['','을','를'].some(p=>name+p===phrase)?name:phrase
   submit(target+' 약점 속성','boss',target,null,null,duel?{elements:[duel[2],duel[3]]}:null)
  })
 }
 const supplies=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,26}?) +([1-9]\d{0,2}|[일이삼사오육칠팔구십백]{1,5}) *개 *(?:만들려는데|제작하려는데|만들 *건데) +(?:지금 +)?([가-힣A-Za-z0-9 ',\-]{2,110}?개) *(?:있는데|있어|가지고 있는데)[., ]+(?:각각 *)?(?:몇 *개|얼마나) *더/)
 const refill=q.trim().match(/^(?:지금 +)?([가-힣A-Za-z0-9 '-]{2,26}?) +(?:지금 +)?([0-9]{1,4}|[일이삼사오육칠팔구십백천]{1,7}) *개 *(?:있는데|남았는데|가지고 *있는데|있어)[, ]+(?:총 *|전부 *)?([1-9]\d{0,3}|[일이삼사오육칠팔구십백천]{1,7}) *개(?:까지|로|를)? *(?:채우려면|맞추려면|만들려면|제작하려면) *(?:무슨 *|어떤 *)?재료/)
 if(title&&supplies&&!follow&&!safe(supplies[1]))return nextTurn()
 if(title&&(supplies||refill)&&!follow&&safe((supplies||refill)[1])){
  const stock=supplies&&growthInventory(supplies[3],true)
  if(supplies&&!stock)return nextTurn()
  const owned=supplies?0:spokenAmount(refill[2]),goal=spokenAmount(supplies?supplies[2]:refill[3])
  if(!Number.isInteger(owned)||!Number.isInteger(goal)||goal<1)return nextTurn()
  const item=(supplies||refill)[1].trim()
  return think(promptFor('Extract the item name without Korean particles.',item),24,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['','이','가','은','는','을','를'].some(p=>name+p===item)?name:item
   submit(subject+' 묶음 제작법 재료','guide',subject,null,null,stock?{goal,materials:stock.items||[stock]}:{refill:{owned,goal}})
  })
 }
 const loadout=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) +(대탄|대용량 *탄창|확장 *탄창|(?:보라|파랑|파란|흰)(?:색)? *탄창)(?:을|를)? *(.*)$/)
 const reserve=loadout?.[3].match(/^(?:으로|에|끼고|달고|끼면|쓰면|기준)? *예비 *탄(?:약)?(?:이|은)? *([0-9]{1,3}|[일이삼사오육칠팔구십백]{1,5}) *발(?:이면|로|인데|가지고|남았는데)? *(?:몇 *탄창|([1-9]\d?|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열한|열두|열|[일이삼사오육칠팔구십]{1,3}) *탄창(?:을)? *(?:채우려면|채울|분량|만들려면|확보하려면))/)
 if(title&&loadout&&!follow&&safe(loadout[1])&&(reserve||/^(?:끼면|달면|장착하면|쓰면|에)? *(?:한 *번에|최대)? *몇 *발/.test(loadout[3]))){
  const phrase=loadout[1].trim(),tier=loadout[2].replace(/^파란/,'파랑').match(/^(보라|흰|파랑)/)?.[1]||'대용량'
  const rounds=reserve?spokenAmount(reserve[1]):null
  const goal=reserve?.[2]?spokenCount(reserve[2]):null
  if(reserve&&(!Number.isInteger(rounds)||goal!==null&&!(goal>=1&&goal<=99)))return nextTurn()
  return think(promptFor('Copy only the exact item name, preserving digits and punctuation.',phrase),16,raw=>{
   const name=raw.trim()
   const target=safe(name)&&name.length>=2&&['','은','는'].some(p=>name+p===phrase)?name:phrase
   submit(target+' '+tier+' 탄창 장탄수','guide',target,null,null,reserve?{rounds,goal}:null)
  })
 }
 const seasonal=q.trim().match(/^(?:이번|최신|현재) *시즌 +([가-힣A-Za-z0-9'-]{2,18}(?: +[가-힣A-Za-z0-9'-]{1,12})?) +(?:인기|추천) *빌드.*패시브/)
 if(title&&seasonal&&!follow&&safe(seasonal[1])){
  const phrase=seasonal[1]
  return think(promptFor('Copy the class name without a trailing Korean particle.',phrase),12,raw=>{
   const name=raw.trim()
   const role=name.length>=2&&safe(name)&&['의','로','으로'].some(p=>name+p===phrase)?name:phrase
   submit(role+' 이번 시즌 인기 빌드 패시브','build',role)
  })
 }
 const socketOrder=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,22}?) +(?:(?:만들|제작할) *때 +)?룬(?:을)? *(?:뭐부터|어떤 *순서|어떤 *순으로|(?:넣는 *)?순서)/)
 const passive=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) +(진화|돌파|업그레이드)(?:시키려면|하려면|할 때|하려는데| 때) *(?:무슨|어떤|어느)? *(?:패시브|지원품|보조 *스킬|장신구)/)
 const combine=passive||q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) +(?:업그레이드|강화|진화)(?:하려면|할 때|하려는데) *(?:뭐랑|어떤 .{1,10}) *(?:합쳐|합치|조합)/)
 if(title&&!follow&&(socketOrder||combine)){
  const phrase=(socketOrder||combine)[1].trim()
  // The model may only strip an object particle. Skip it when that edit is impossible.
  const suffix=socketOrder?' 룬 순서':passive?.[2]==='돌파'?' 돌파 조합':' 진화 조합'
  if(passive&&safe(phrase)&&!/[을를]$/.test(phrase))return submit(phrase+suffix,'guide',phrase)
  if(safe(phrase))return think(promptFor('Copy only the item name exactly, without a trailing object particle.',phrase),16,raw=>{
   const name=raw.trim()
   const item=safe(name)&&name.length>=2&&['','을','를'].some(p=>name+p===phrase)?name:phrase
   submit(item+suffix,'guide',item)
  })
 }
 // A bare ascension request has no stage or inventory. Ask for labeled totals.
 const plainGrowth=/^([가-힣A-Za-z]{2,16}) +(승급|돌파) *(재료|소재|자료)(?:를|가)? *(?:알려 *줘|알려 *주세요|뭐야|뭐지)?[?!.]*$/.exec(q)
 if(title&&!follow&&plainGrowth&&!wallet&&
    (plainGrowth[3]!=='자료'||stored(plainGrowth[1]+' 전체 '+plainGrowth[2]+' 재료')?.facts?.guide?.supplies?.length)&&digest(title)!==digest(plainGrowth[1])&&
    !/^(?:전체|최종|다음|캐릭터|무기|장비|스킬|누구|이번|우리|지금|단계)$/.test(plainGrowth[1]))
  return submit(plainGrowth[1]+' 전체 '+plainGrowth[2]+' 재료','guide',plainGrowth[1])
 const stock=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,25}?) +(?:풀|최종|전체|끝까지) *(승급|돌파)(?:까지|에)? *(?:재료 *(?:중에|중)? *)?([가-힣A-Za-z0-9 ',\-]{2,110}?개) *(?:있는데|모았는데|있어|있으면)[, ]+(?:각각 *|각 *|둘 *다 *)?(?:몇 *개|얼마나) *(?:더|부족|필요)/)
 const inventory=stock?growthInventory(stock[3]):null
 if(stock&&!inventory)return nextTurn()
 const growth=stock||q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,25}?) +(?:(?:끝까지|전부|다|최대로) *(?:키우려면|키울 때)? *)?(승급|돌파)(?:하려면|하는데|할 때)? *(?:재료|소재) *(?:가|를)? *(?:얼마|몇|전부|총)/)
 if(title&&growth&&!follow&&safe(growth[1])){
  const phrase=growth[1].trim()
  return think(promptFor('Copy the character name exactly, omitting only a trailing object particle.',phrase),16,raw=>{
   const name=raw.trim()
   const target=safe(name)&&name.length>=2&&['','을','를'].some(p=>name+p===phrase)?name:phrase
   submit(target+' 전체 '+growth[2]+' 재료','guide',target,null,null,inventory)
  })
 }
 const pricedItem=priceWithAttack(q)
 if(title&&pricedItem&&!follow)return submit(pricedItem+' 상점 가격 공격력','guide',pricedItem)
 const shop=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,28}?) +(?:가격|골드|값) *(?:이랑|랑|하고|과|에|,)? *(구매 가능|공격력|쿨타임|쿨|재사용 *대기시간)/)
 if(title&&shop&&!follow&&safe(shop[1])){
  const phrase=shop[1].trim()
  const send=target=>submit(target+' 상점 가격 '+(shop[2]==='공격력'?'공격력':shop[2]==='구매 가능'?'구매':'재사용'),'guide',target)
  if(wallet?.shopGap)return send(phrase)
  return think(promptFor('Copy only the item name in Korean exactly as given.',phrase),16,raw=>{
   const name=raw.trim()
   const target=safe(name)&&name.length>=2&&['','은','는'].some(p=>name+p===phrase)?name:phrase
   send(target)
  })
 }
 const budget=q.trim().match(/^(?:이번 *)?(?:픽업|한정)? *천장(?:까지|을? *치려면| *찍으려면)? +([가-힣A-Za-z]{2,12}?) *(?:이|가|은|는)? *(?:몇 *개|얼마|얼마나)/)
 if(title&&(spoken||wallet)&&!follow&&budget&&safe(budget[1])){
  const currency=budget[1]
  // A validated budget already contains a single currency. Avoid a second model pass.
  if(wallet?.showGap&&wallet.currency===currency)return submit(currency+' 천장 재화','guide',currency)
  return think(promptFor('Copy just the currency name from this game question. Preserve original spelling.',wallet?currency:q),16,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['','이','가','은','는'].some(p=>name+p===currency)?name:currency
   submit(subject+' 천장 재화','guide',subject)
  })
 }
 const natural=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,26}?) +자연 *(?:스폰|생성|소환|출현) *조건/)
 const height=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,26}?) +([가-힣]{1,12})에서 *몇 *(?:층|블록|높이)/)
 if(title&&!follow&&(natural||height)){
  const phrase=(natural||height)[1].trim()
  return think(promptFor('Copy only the creature name in Korean. Preserve spelling and remove topic particles.',phrase),18,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['','은','는','이','가'].some(p=>name+p===phrase)?name:phrase
   submit(subject+(height?' '+height[2]+' 생성 고도':' 자연 생성 조건'),'guide',subject)
  })
 }
 const special=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,26}?) +(고유|특수) *(?:능력|기술|스킬)(?:이|은|가|는)? *뭐/)
 if(title&&!follow&&special){
  const phrase=special[1].trim()
  return think(promptFor('Copy the character name exactly as spoken in Korean, removing only topic particles.',phrase),14,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['','은','는','이','가'].some(p=>name+p===phrase)?name:phrase
   submit(subject+' '+special[2]+' 기술 목록','guide',subject)
  })
 }
 const bossHP=q.trim().match(/^([가-힣A-Za-z0-9, '-]{2,28}?) +(?:(\d{1,2}) *회차 +)?(?:([1-9]) *페(?:이즈)? +)?(?:체력|피통|HP)(?:이|은)? *(?:얼마야|얼마지|얼마나 *돼|몇이야|몇이지)/i)
 const bounty=q.trim().match(/^([가-힣A-Za-z0-9, '-]{2,28}?) +(?:잡으면|처치하면) +([가-힣]{1,8}?) *(?:얼마나|얼마|몇)/)
 if(title&&!follow&&(bossHP||bounty)){
  const phrase=(bossHP||bounty)[1].replace(/, */g,' ').trim()
  // Explicit count requests already separate the target from the currency.
  if(bounty&&safe(phrase)&&!/[을를은는]$/.test(phrase)&&/몇 *개 *(?:받아|줘|얻어)(?:요)?[?!. ]*$/.test(q))
   return submit(phrase+' '+bounty[2].replace(/(.+)[을를은는]$/,'$1')+' 처치 보상','guide',phrase)
  return think(promptFor('Copy the full boss name including titles, exactly as spoken. Keep Korean spelling.',phrase),24,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['','을','를','은','는'].some(p=>name+p===phrase)?name:phrase
   const field=bounty?bounty[2].replace(/(.+)[을를은는]$/,'$1')+' 처치 보상':(bossHP[3]?bossHP[3]+'페이즈 ':'')+(bossHP[2]||1)+'회차 보스 체력'
   submit(subject+' '+field,'guide',subject)
  })
 }
 const ultimate=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) +궁(?:극기)?(?:이|은)? *(?:몇 *(?:포인트|구슬)|포인트 *몇)/)
 const simpleTimer=q.trim().match(/^([가-힣A-Za-z0-9'-]{2,20}) +(?:쿨(?:타임|다운)?|재사용 *대기 *시간)(?:이|은)? *(?:몇|얼마)/)
 if(title&&!follow&&(ultimate||simpleTimer)){
  const phrase=(ultimate||simpleTimer)[1].trim()
  return think(promptFor('Copy just the original name without Korean particles. Do not translate.',phrase),14,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['','은','는','이','가'].some(p=>name+p===phrase)?name:phrase
   submit(subject+(ultimate?' 궁극기 포인트':' 기본 재사용 시간'),'guide',subject)
  })
 }
 const combined=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,26}?) +(특성|속성|무기) *(?:이?랑|하고|과|와) *(특성|속성|무기)(?:이|가|는|은)? *(?:뭐|어떤|알려|어떻)/)
 const profileQuery=combined&&combined[2]!==combined[3]?combined:q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,26}?) +(?:(?:무슨|어떤) *(무기|속성)|(무기) *종류|(속성) *뭐)/)
 if(title&&profileQuery&&!follow){
  const phrase=profileQuery[1].trim(),field=profileQuery.slice(2).filter(Boolean).join(" ")
  return think(promptFor('Copy only the character name, preserving spelling and removing Korean topic particles.',phrase),16,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['','은','는','이','가'].some(p=>name+p===phrase)?name:phrase
   submit(subject+' 캐릭터 '+field,'guide',subject)
  })
 }
 const site=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,26}?) +(?:어디(?:에|다|다가)? *(?:지어|지을|건설|배치)|(?:건설|배치) *조건)/)
 const food=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,26}?) +(허기|포만감|체력|정신력)(?:를|을|가|이)? *(?:회복량|(?:얼마나|몇).{0,8}(?:채워|회복|차[냐지]|올려))/)
 if(title&&spoken&&!follow&&(food||site)){
  const phrase=(food||site)[1].trim()
  return think(promptFor('Copy the item name without Korean particles or conversational filler. Keep the original language.',phrase),14,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['그 '+name,'혹시 '+name,name+'은',name+'는',name+'을',name+'를'].includes(phrase)?name:phrase
   submit(subject+(food?' '+food[2]+' 음식 회복량':' 배치 조건'),'guide',subject)
  })
 }
 const weapon=title&&!follow&&oneHandRequest(q)
 if(weapon)return submit(weapon+' 필요 능력치','guide',weapon,null,null,{oneHand:true})
 const siteMap=title&&!follow&&siteRequest(q)
 if(siteMap)return submit(siteMap.name+' 콜아웃 지도','guide',siteMap.name,null,null,{site:siteMap.site})
 const callout=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) +(?:맵 *)?(?:미니맵|콜아웃)/)
 if(title&&spoken&&!follow&&callout&&!/층|지하|던전/.test(q)&&/콜아웃|(?:구역|지역|장소|위치) *(?:명칭|이름)/.test(q)){
  const zone=callout[1].trim().match(/^(.+?) +([a-z]) *(?:사이트|지점|site) *(?:쪽|주변|근처|내부)?$/i)
  const phrase=(zone?zone[1]:callout[1]).trim()
  return think(promptFor('Copy only the map name verbatim, omitting introductory fillers.',phrase),18,raw=>{
   const name=raw.trim()
   const target=safe(name)&&['혹시 '+name,'그 '+name].includes(phrase)?name:phrase
   submit(target+' 콜아웃 지도','guide',target,null,null,zone?{site:zone[2].toUpperCase()+' Site'}:null)
  })
 }
 const punish=q.trim().match(/^([가-힣A-Za-z0-9'-]{1,15}) +([가-힣A-Za-z0-9 '-]{2,24}?) +(?:막고|막으면|가드 *후|가드하면) *([1-9][0-9]?) *(?:프레임|[fF]) *(?:(?:이?랑|하고|와|과|또는|,|대) *([1-9][0-9]?) *(?:프레임|[fF]) *(?:중(?:에|에서)? *)?(?:(?:뭐가|어느 *쪽이|어떤 *게|뭘로) *)?(?:딜캐|확정|반격|퍼니시|가능)|(?:으로 *)?(?:딜캐|확정 *반격|반격|퍼니시))/)
 if(title&&spoken&&!follow&&punish){
  const tail=q.trim().slice(punish[0].length)
  const late=tail.match(/^(?:을|를|이|가)? *(?:입력(?:을)? *)?([1-9]\d?) *(?:프레임|[fF]) *(?:정도 *)?(?:늦|지연|밀리)/)
  if((!late||punish[4])&&/늦|지연|밀리/.test(tail))return nextTurn()
  const phrase=punish[1]+' '+punish[2].trim()
  return think(promptFor('Copy the two Korean game labels verbatim. Return only the input text.',phrase),20,raw=>{
   const name=raw.trim()
   const target=safe(name)&&name.includes(' ')&&['혹시 '+name,'그 '+name].includes(phrase)?name:phrase
   const other=punish[4]&&punish[4]!==punish[3]?Number(punish[4]):null
   submit(target+' '+punish[3]+'F 반격 가드 프레임','guide',target,null,null,late?{delay:Number(late[1])}:other?{other}:null)
  })
 }
 const frames=q.trim().match(/^([가-힣A-Za-z0-9'-]{1,15}) +([가-힣A-Za-z0-9 '-]{2,24}?) +(막히면|가드(?: 시|하면)?|발동|발생) *(?:몇 *)?프레임/)
 if(title&&spoken&&!follow&&frames){
  const phrase=frames[1]+' '+frames[2].trim()
  const subject=phrase.replace(/^(?:혹시|그) (?=\S+ +\S)/,'')
  return submit(subject+(/막히면|가드/.test(frames[3])?' 가드 프레임':' 발동 프레임'),'guide',subject)
 }
 const admission=title&&!follow&&spokenAdmission(q)
 if(admission)return submit(admission.join(' '),'guide',admission[0])
 const raid=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,34}?) +(?:(하드|노말|이지|익스트림|헬) *(?:몇 *(?:렙|레벨) *(?:부터|에) *(?:갈|들어|입장)|입장 *레벨)|입장 *명성)/)
 if(title&&spoken&&!follow&&raid&&safe(raid[1])){
  const phrase=raid[1].trim()
  return think(promptFor('Copy the complete Korean name. Keep every word and space.',phrase),20,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['은','는','이','가'].some(p=>name+p===phrase)?name:phrase
   submit(subject+(raid[2]?' '+raid[2]+' 입장 레벨':' 입장 명성'),'guide',subject)
  })
 }
 const entry=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,34}?) +(?:몇 *(?:렙|레벨) *(?:부터|에) *(?:들어|입장|갈 *수)|입장 *레벨)/)
 if(title&&spoken&&!follow&&entry&&safe(entry[1])){
  return think(promptFor('Extract only the dungeon name and any stated difficulty. Remove only conversational fillers or a trailing topic particle.',entry[1]),16,raw=>{
   const name=raw.trim(),phrase=entry[1].trim()
   const subject=safe(name)&&name.length>=2&&[name+'은',name+'는','혹시 '+name,'그 '+name].includes(phrase)?name:phrase
   submit(subject+' 입장 레벨','guide',subject)
  })
 }
 const streak=q.trim().match(/^([가-힣A-Za-z0-9 ]{2,22}?) +([1-9]\d{0,2}) *(?:뽑|연차|회) *연속 +([1-9] *성|[a-z]{1,5})(?:이|가|을|를)? *(?:못 *먹었는데|안 *나왔는데|못 *뽑았는데|못 *얻었는데|안 *떴는데)[, ]+다음 *([1-9]\d{0,2}) *(?:뽑|연차|회)(?:에|에서| 안에| 동안)? *(?:하나라도|한 *명이라도|한 *번이라도|최소 *한 *번) *(?:나올|뜰|먹을|뽑을|얻을) *확률/i)
 const many=q.trim().match(/^([가-힣A-Za-z0-9 ]{2,22}?) +(?:처음 *|첫 *)?([1-9]\d{0,2}) *(?:뽑|연차|회)(?:에|에서| 안에| 동안)? +([1-9] *성|[a-z]{1,5})(?:이|가|을|를)? *(?:하나라도|한 *번이라도|한 *명이라도|최소 *한 *번|([1-9]|10|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열) *(?:명|번|회|개|장) *이상) *(?:나올|뜨는|뜰|뽑을|얻을|획득할)? *확률/i)
 const odds=streak||many||q.trim().match(/^([가-힣A-Za-z0-9 ]{2,22}?) +([1-9] *성|[a-z]{1,5}) *(?:기본 *)?확률(?:이|은|좀|[ ?]|$)/i)
 if(title&&spoken&&!follow&&odds&&safe(odds[1])){
  const goal=many?.[4]?spokenCount(many[4]):1
  if(many&&goal>Number(many[2]))return nextTurn()
  return think(promptFor('Copy only the recruitment banner name from the Korean question. Keep its original wording. Omit the rarity and probability. No explanation.',streak||many?odds[1]:q),16,raw=>{
   const phrase=odds[1].trim(),name=raw.trim()
   const pool=safe(name)&&name.length>=2&&['혹시 '+name,'그 '+name].includes(phrase)?name:phrase
   if(streak)return submit(pool+' '+streak[3].replace(' ','').toUpperCase()+' 등급 확률','guide',pool,null,null,
    {streak:{missed:Number(streak[2]),draws:Number(streak[4])}})
   submit(pool+(many?' '+many[2]+'회':'')+(goal>1?' '+goal+'회이상':'')+' '+(many?many[3]:odds[2]).replace(' ','').toUpperCase()+' 등급 확률','guide',pool)
  })
 }
 const ammo=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,25}?) +(?:(?:무슨|어떤|뭔) *탄(?:약|환)?|탄약 *종류|사용 *탄약)(?= |[?]|$|써|들어|이|은)/)
 if(title&&spoken&&!follow&&ammo&&safe(ammo[1])){
  return think(planPrompt(title,last,q),14,raw=>{
   const phrase=ammo[1].trim(),name=raw.trim()
   const subject=safe(name)&&name.length>=2&&[name+'은',name+'는','그 '+name,'혹시 '+name].includes(phrase)?name:phrase
   submit(subject+' 사용 탄약','guide',subject)
  })
 }
 const finish=q.trim().match(/^(?:적|상대|보스)(?:가|이)? *(?:체력|피|HP)(?:이|가)? *([1-9][0-9]{0,2}|[일이삼사오육칠팔구십백]{1,5}) *(?:(?:에|이고|,|하고) *방어도(?:가|는)? *([0-9]{1,3}|[일이삼사오육칠팔구십백]{1,5}) *)?(?:남았는데|남은데|인데|남았어)[, ]+(강화(?:된)? +)?([가-힣A-Za-z0-9 '-]{2,24}?) +(한|두|세|네|다섯|[1-9]|10) *장으로 *(?:잡|킬각|처치|끝낼|죽일)/i)
 if(title&&spoken&&!follow&&finish&&spokenAmount(finish[1])>0&&safe(finish[4])){
  const subject=finish[4].trim(),upgraded=!!finish[3]
  const armor=finish[2]?spokenAmount(finish[2]):0,copies=spokenCount(finish[5])
  if(!Number.isInteger(armor)||/장 *[+과와]|장이랑|장하고/.test(subject))return nextTurn()
  return think(promptFor('Copy the Korean card name only. Preserve spelling.',subject),12,raw=>{
   const name=raw.trim()
   const card=safe(name)&&name.length>=2&&['그 '+name,'혹시 '+name].includes(subject)?name:subject
   submit(card+(upgraded?' 강화 피해':' 비용 피해'),'guide',card,null,null,{hp:spokenAmount(finish[1]),upgraded,armor,copies})
  })
 }
 const upgrade=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,30}?) +(?:강화|업그레이드)(?:하면|했을 때| 후|시| 시)? *(피해|데미지|대미지|방어도)/)
 const pairedCost=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) +몇 *코(?:스트)?(?:에|고|로|짜리)? *(?:몇 *)?(?:뎀|피해|데미지|대미지)/)
 const singleCost=q.trim().match(/^([가-힣A-Za-z0-9'-]{2,20}(?: +[가-힣A-Za-z0-9'-]{1,16}){0,2}) +(에너지|마나|기력)(?:가|이|는|은)? *(?:얼마|몇|소모|필요|비용)/)
 const cardQuery=upgrade||pairedCost||singleCost
 if(!title&&unclearIntro&&singleCost){
  nextTurn()
  return speechBusy('게임명 확인 필요')
 }
 if(title&&spoken&&!follow&&cardQuery&&safe(cardQuery[1])){
  if(cardQuery===singleCost&&!/^(?:혹시|그) |[을를]$/.test(singleCost[1]))
   return submit(singleCost[1]+' '+singleCost[2]+' 소모량','guide',singleCost[1])
  return think(planPrompt(title,last,q),16,raw=>{
   const phrase=cardQuery[1].trim(),name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['혹시 '+name,'그 '+name,name+'을',name+'를'].includes(phrase)?name:phrase
   submit(subject+(upgrade?(upgrade[2]==='방어도'?' 강화 방어도':' 강화 피해'):pairedCost?' 비용 피해':' '+singleCost[2]+' 소모량'),'guide',subject)
  })
 }
 const crop=q.trim().match(/^(.{2,24}?) *(?:심으면|심고|파종하면|키우면).{0,12}(?:수확|자라)/)
 const cost=q.trim().match(/^(.{2,22}?) +([가-힣A-Za-z0-9]{2,14}) +(에너지|마나|기력)(?:가|이|는|은)? *(?:얼마|몇|소모|필요|비용)/)
 if(title&&spoken&&!follow&&(crop||cost)&&safe((crop||cost)[1])){
  return think(planPrompt(title,last,q),16,raw=>{
   const phrase=(crop||cost)[1].trim()
   const clean=raw.trim()
   const name=safe(clean)&&clean.length>=2&&[clean,clean+'를',clean+'을','혹시 '+clean,'그 '+clean].includes(phrase)?clean:phrase
   const subject=crop?name:name+' '+cost[2]
   submit(subject+(crop?' 성장 기간':' '+cost[3]+' 소모량'),'guide',subject)
  })
 }
 const grade=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,28}?) +(?:(?:무슨|어떤) *(?:등급|희귀도)|(?:희귀도|등급)(?:가|이)? *뭐)/)
 const unitCost=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,28}?) +([가-힣]{2,8}?) *(?:몇 *(?:개 *)?(?:들어|드냐|드니))/)
 if(title&&!follow&&(grade||unitCost)){
  const phrase=(grade||unitCost)[1].trim()
  const field=grade?'희귀도 정보':unitCost[2].replace(/(.{2,})[이가은는]$/,'$1')+' 배치 비용'
  const lookup=name=>submit(name+' '+field,'guide',name)
  // The model may only remove a trailing particle. Skip inference when none is present.
  if(!/[은는이가]$/.test(phrase))return lookup(phrase)
  return think(promptFor('Copy only the full name, keeping the original spelling and spaces. Remove topic particles.',phrase),18,raw=>{
   const name=raw.trim()
   return lookup(safe(name)&&name.length>=2&&name===phrase.slice(0,-1)?name:phrase)
  })
 }
 const gear=q.trim().match(/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,2}?) +([가-힣]{2,8}) +(몇 *칸|누구한테|누구에게)/)
 if(title&&spoken&&!follow&&gear&&safe(gear[1])){
  return think(planPrompt(title,last,q),16,raw=>{
   const proposed=raw.trim()
   const subject=safe(proposed)&&proposed.length>=2&&gear[1].endsWith(' '+proposed)&&/^(그|이|저|혹시) /.test(gear[1])?proposed:gear[1]
   submit(subject+' '+gear[2]+(gear[3].startsWith('몇')?' 칸 비용':' 제공자'),'guide',subject)
  })
 }
 const evolveItem=q.trim().match(/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,2}?) *(?:을|를)? +진화.{0,16}조합/)
 const unlockItem=q.trim().match(/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,2}?) +(?:해금 *조건|잠금 *해제)/)
 const item=evolveItem||unlockItem
 if(title&&spoken&&!follow&&item&&safe(item[1])&&!/레벨$/.test(item[1])){
  return think(planPrompt(title,last,q),18,raw=>{
   const subject=item[1].trim()
   const proposed=raw.trim()
   const grounded=safe(proposed)&&proposed.length>=2&&subject.endsWith(' '+proposed)
   const name=grounded&&evolveItem?proposed:subject
   submit(name+(evolveItem?' 진화 조합':' 해금 조건'),'guide',name)
  })
 }
 // Resolve one explicit unit count without including the counter in the name.
 const order=/^([가-힣A-Za-z0-9'-]{2,16}(?: +[가-힣A-Za-z0-9'-]{1,12}){0,2}?) +([1-9]\d{0,2}|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|열한|열두) *(?:기|대|마리|명)(?:를|을)? *(?:뽑으려면|생산하려면|뽑는 *데|생산할 *때|만드는 *데) +(?:미네랄|광물) *(?:이랑|하고|과|랑) *가스(?:가|는)? *(?:각각 *)?얼마(?:나)? *(?:들어|필요해|들지|들어가)[?!.]*$/.exec(q)
 if(title&&!follow&&order&&safe(order[1])&&!/(?:[0-9]|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열) *(기|대|마리|명)/.test(order[1])){
  const count=spokenCount(order[2])
  if(count>=1&&count<=999)return submit(order[1]+(count>1?' '+count+'기':'')+' 생산 비용','guide',order[1])
 }
 const squad=q.trim().match(/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,2}?) +([1-9]\d{0,2}) *(?:대|기|마리|명)(?:를|을)? *(?:뽑으려면|뽑는 *데|생산하려면|생산할 *때|생산 *비용)/)
 const unit=squad||q.trim().match(/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,2}?) *(?:을|를)? *(?:뽑는 *데|만드는 *데|생산하려면|생산할 *때|생산 *비용)/)
 if(title&&spoken&&!follow&&unit&&safe(unit[1])&&/(광물|미네랄).*가스|생산비용/.test(z)){
  return think(promptFor('Copy only the name of the unit to be produced at the beginning of this Korean question. Exclude resource names, particles and verbs.',squad||wallet?.resources?unit[1]:q),12,raw=>{
   const name=raw.trim()
   const grounded=safe(name)&&name.length>=2&&unit[1].split(' ').some((_,i,words)=>words.slice(i).join(' ')===name)
   if(!grounded&&!wallet?.resources&&!/(광물|미네랄).*가스/.test(z))return classify()
   const subject=grounded&&!wallet?.resources?name:unit[1]
   submit(subject+(squad?' '+squad[2]+'기':'')+' 생산 비용','guide',subject)
  })
 }
 const banner=q.trim().match(/^(?:이번 *)?(?:한정|픽업) *(무기|캐릭터|장비|동료|카드) *(?:배너 *)?(?:천장|확정)(?:은|이|까지)? *(?:몇|얼마|알려|어떻게)/)
 if(title&&spoken&&!follow&&/(한정|픽업)/.test(z)&&/천장|확정몇/.test(z)&&!/상시|말고|아니라|복각.*신규/.test(z)){
  const kinds=z.match(/무기|캐릭터|장비|동료|카드/g)||[]
  if(kinds.length===1)return think(planPrompt(title,last,q),16,raw=>{
   // Never use a predicted number. For a direct request the spoken category is sufficient.
   const kind=kinds.find(x=>digest(raw).includes(x))||banner?.[1]
   if(!kind)return classify()
   submit('한정 '+kind+' 천장 확률','guide',kind)
  })
 }
 const ordered=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,22}?) +룬 *(?:넣는 *)?순서/)
 const evolve=q.trim().match(/^([가-힣A-Za-z0-9'-]{2,18}?)(?:으로|로) *진화.{0,15}사탕 *(?:몇|얼마)/)
 const process=ordered||evolve
 if(title&&spoken&&!follow&&process&&safe(process[1])&&digest(process[1])!==digest(title)){
  const name=process[1]
  const resolveName=raw=>{
   if(!digest(raw).startsWith(digest(name)))return classify()
   submit(name+(ordered?' 룬 순서':' 진화 사탕'),'guide',name)
  }
  if(evolve)return think(planPrompt(title,last,q),24,resolveName)
  return think(promptFor('Copy only the Korean target name at the start of this game question. Remove grammatical particles. No explanation.',q),18,resolveName)
 }
 const payout=q.trim().match(/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,2}?) +(노말|노멀|하드|싱글|일반|어려움|헬|익스트림) +(관문별|관문마다|각 관문) *(?:보상 )?골드/)
 const catchNeeds=q.trim().match(/^([가-힣 ]{2,24}?) +(?:낚는|잡는) +조건(?:을)?(?: +알려 *줘)?[?!.]*$/)
 if(title&&!follow&&catchNeeds&&safe(catchNeeds[1])&&(/물고기$/.test(catchNeeds[1])||q.includes('낚는')))
  return submit(catchNeeds[1]+' 출현 시간 장소','guide',catchNeeds[1])
 const seasonTime=q.trim().match(/^([가-힣]{2,12}?)(?:은|는)? +(?:어느|무슨|어떤) *계절에? +몇 *시(?:부터|까지|에)? *(?:잡혀|낚여|나와|잡을 *수 *있어|낚을 *수 *있어)[?!.]*$/)
 if(title&&seasonTime&&!follow&&safe(seasonTime[1]))
  return submit(seasonTime[1]+' 출현 시간 장소','guide',seasonTime[1])
 const windowQuery=catchQuestion(q.trim())
 const fishing=windowQuery?[q,windowQuery.subject,windowQuery.month?'월':'시']:q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) *(?:을|를)? *(?:낚|잡)(?:으려면|으려는데|고 싶은데|을 때) *(?:몇 *(시|월)|언제|어디)/)
 if(title&&fishing&&!follow&&safe(fishing[1])){
  const subject=fishing[1].trim()
  if(!windowQuery&&/^[가-힣]{2,12}$/.test(subject)&&!/[을를]$/.test(subject))
   return submit(subject+(fishing[2]==='월'?' 월별':'')+' 출현 시간 장소','guide',subject)
  return think(promptFor('Copy the creature name exactly as given, removing only a final Korean object particle.',subject),12,raw=>{
   const name=raw.trim()
   const target=safe(name)&&name.length>=2&&['','을','를'].some(p=>name+p===subject)?name:subject
   submit(target+(fishing[2]==='월'?' 월별':'')+' 출현 시간 장소','guide',target,null,null,windowQuery)
  })
 }
 const habitat=q.trim().match(/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,2}?) +(?:언제 ?어디|어디서 ?언제).*(?:잡|낚|나와|출현|나오|찾)/)
 const levelGoal=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) +([1-9][0-9]?) *(?:레벨|렙|랭크|단계).{0,14}어디까지 *(?:깨|밀|클리어)/)
 const health=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) *(?:을|를)? *(?:뽑|얻|획득|장착|사용).{0,10}(?:체력|하트) *(?:몇|얼마)/)
 const demand=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,26}?) +([1-9]\d{0,2}) *개 *필요하면 +([가-힣A-Za-z0-9 -]{1,15}?) +몇 *개 *(?:써|필요|들어)/)
 if(title&&demand&&!follow&&safe(demand[1])){
  const item=demand[1].trim()
  return think(promptFor('Extract the exact item name. Remove only Korean object particles.',item),24,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['','을','를'].some(p=>name+p===item)?name:item
   submit(subject+' '+demand[2]+'개 제작법 재료','guide',subject,null,null,{ingredient:demand[3].trim()})
  })
 }
 const craftGoal=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,26}?) *(?:을|를)? *(?:만들려면|제작하려면|조합하려면).{0,14}(?:필요|재료|준비)/)
 const weaponStat=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,24}?) +(?:(?:한 *)?(탄창|장탄수)(?:에|은|이|는|가)? *(?:몇|얼마)|(?:재)?장전 *(?:시간|몇 *초))/)
 if(title&&weaponStat&&!follow){
  const phrase=weaponStat[1].trim()
  return think(promptFor('Copy the game item name exactly. Keep digits and hyphens. Remove only topic particles.',phrase),16,raw=>{
   const name=raw.trim()
   const subject=safe(name)&&name.length>=2&&['','은','는','이','가'].some(p=>name+p===phrase)?name:phrase
   submit(subject+(weaponStat[2]?' 탄창 용량':' 재장전 시간'),'guide',subject)
  })
 }
 const magazine=q.trim().match(/^([가-힣A-Za-z0-9 '-]{2,22}?) *(?:가격|얼마|구매가).{0,12}(?:탄창|장탄수|탄약)/)
 const batch=craftGoal?.[1].trim().match(/^(.+?)\s+(한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|[1-9]\d{0,2})\s*개$/)
 const count=batch&&(Number(batch[2])||' 한 두 세 네 다섯 여섯 일곱 여덟 아홉 열'.split(' ').indexOf(batch[2]))
 const request=batch||craftGoal||magazine||payout||habitat||levelGoal||health
 if(title&&spoken&&!follow&&request&&safe(request[1])&&!digest(request[1]).includes(digest(title))){
  const subject=request[1]
  return think(planPrompt(title,last,q),24,raw=>{
   if(!raw||raw==='0'||(!magazine&&!digest(q).includes(digest(raw)))||!digest(raw).startsWith(digest(subject)))return classify()
   submit(subject+(craftGoal?(batch?' '+count+'개':'')+' 제작법 재료':magazine?' 구매 가격 탄창':health?' 필요 체력':levelGoal?' '+levelGoal[2]+'레벨 해금 조건':payout?' '+payout[2]+' 관문별 골드':' 출현 시간 장소'),'guide',subject)
  })
 }
 const checkGear=q.trim().match(/^((?:[가-힣]{1,6} *\d{1,3}(?:에|,|이고|이랑|하고)? *){1,5})(?:인데|인데요|야|이야|이고) +([가-힣A-Za-z0-9 '-]{2,26}?) *(?:을|를)? +한 *손(?:으로)? *(?:쓰려면|끼려면|장착하려면|사용하려면).{0,20}(?:찍|부족|필요)/)
 if(title&&spoken&&!follow&&checkGear&&safe(checkGear[2])){
  const stats={}
  for(const [,key,val] of checkGear[1].matchAll(/([가-힣]{1,6}) *(\d{1,3})/g)){
   if(key in stats)return nextTurn()
   stats[key]=Number(val)
  }
  const item=checkGear[2].trim()
  return think(promptFor('Copy only the exact equipment name. Keep the original Korean spelling.',item),18,raw=>{
   if(!raw||raw==='0'||!digest(item).includes(digest(raw)))return nextTurn()
   submit(item+' 필요 능력치','guide',item,null,stats)
  })
 }
 const use=q.trim().match(/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,3}?) +(?:(?:쓰려면|사용하려면|장착하려면|끼려면|착용하려면) +)?(?:필요 |요구 )?(?:능력치|스탯|스텟)(?:가|는|이|은)? *(?:얼마|필요|몇|뭐|알려|[?]|$)/)
 const elapsed=q.trim().match(/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){1,3}?) +(?:쓴|사용한|빠진|던진) *지 *(\d{1,3}) *초 *(?:됐는데|지났는데|됐어|지났어)?[, ]*(?:쿨(?:타임|다운)?|재사용 *대기 *시간) *(?:몇 *초|얼마나) *남/)
 const timerQuery=elapsed||q.trim().match(/^([가-힣A-Za-z0-9'-]+ +[가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,2}?) +(?:쿨타임|재사용 *대기 *시간|쿨)(?:이|은|은요)? *(?:몇|얼마|뭐|알려|[?]|$)/)
 const focused=use||timerQuery
 if(title&&spoken&&!follow&&focused&&safe(focused[1])&&!digest(focused[1]).includes(digest(title))){
  const subject=focused[1]
  if(use&&/^[가-힣]{2,8}(?: +[가-힣]{2,8})? +(?:쓰려면|사용하려면|착용하려면) +(?:능력치|스탯|스텟)(?:가|이)? +얼마나 +필요해[?!. ]*$/.test(q.trim())){
   return submit(subject+' 필요 능력치','guide',subject)
  }
  return think(promptFor('Copy just the Korean name of the equipment or the character and skill from the question. Omit verbs and stats. If unrelated to a game return 0.',q),20,raw=>{
   if(!raw||raw==='0'||!digest(q).includes(digest(raw))||!(digest(raw).startsWith(digest(subject))||subject.split(/ +/).some(word=>digest(word)===digest(raw))||digest(subject).endsWith(digest(raw))))return classify()
   submit(subject+(use?' 필요 능력치':' 쿨타임'),'guide',subject,elapsed?{at:saidAt,seconds:+elapsed[2]}:null)
  })
 }
 const targeted=q.trim().match(/^([가-힣A-Za-z0-9'-]+(?: +[가-힣A-Za-z0-9'-]+){0,3}?) +((?:승급|돌파|각성|진화|한계돌파|강화|승격|초월)\s*(?:재료|소재)|약점(?:\s*(?:속성|원소))?|(?:속성|원소)\s*약점)(?:이|가|은|는|를|을)?\s*(?:뭐|어떤|얼마|알려|어떻|필요|몇|추천|[?]|$)/)
 if(title&&spoken&&!follow&&targeted&&safe(targeted[1])&&!digest(targeted[1]).includes(digest(title))){
  const [,name,field]=targeted
  return think(promptFor('Extract only the exact character or monster name from this Korean question, without stats or material categories. Copy it in Korean. Output 0 for unrelated speech.',q),20,raw=>{
   if(!digest(raw).startsWith(digest(name))||!digest(q).includes(digest(raw)))return classify()
   submit(name+' '+(field==='약점'?'약점 속성':field.replace(/ *(재료|소재)$/, ' $1')),field.includes('약점')?'boss':'guide',name)
  })
 }
 // Keep numeric endpoints and the requested body region out of the subject.
 const stage=q.match(/^(.{2,26}?) +(\d{1,3})(성|강|레벨|단계)\s*(?:에서|부터|→|->)\s*(\d{1,3})\3(?:으로|로|까지)?\s*(?:강화\s*)?성공\s*(?:확률|률)/)
 const impactText=q.replace(/^(.{2,26}?) +((?:한|1) *발)(?:에|당|의)? +(머리|헤드샷|헤드|몸통|몸샷|다리) *(피해량|데미지|대미지)/,'$1 $3 $2 $4')
 const impact=impactText.match(/^(.{2,26}?) +(머리|헤드샷|헤드|몸통|몸샷|다리)\s*((?:한|1) *발(?:당|의)? *)?(?:데미지|대미지|피해량)/)
 const stat=stage||impact
 if(title&&spoken&&!follow&&stat&&safe(stat[1])&&stat[1].split(/ +/).length<=3&&digest(stat[1])!==digest(title)){
  const part=impact&&(/헤드/.test(impact[2])?'머리':impact[2]==='몸샷'?'몸통':impact[2])
  const detail=stage?stage[2]+stage[3]+' '+stage[4]+stage[3]+' 성공 확률':part+' 피해량'
  if(impact?.[3]&&/^[가-힣A-Za-z0-9 -]+$/.test(stat[1])&&!/비교|이랑|하고|대신/.test(stat[1])&&/^(?:이|가)? *(?:얼마야|몇이야|알려 *줘)?[?!.]*$/.test(impactText.slice(impact[0].length)))
   return submit(stat[1]+' '+detail,'guide',stat[1])
  return think(promptFor('Extract only the name of the weapon or upgrade system in this Korean game question. Copy its name exactly, without levels or stats. Return 0 if unrelated.',q),16,raw=>{
   if(!digest(raw).startsWith(digest(stat[1]))||!digest(q).includes(digest(raw)))return classify()
   submit(stat[1]+' '+detail,'guide',stat[1])
  })
 }
  // Keep the requested field separate from the name when the router returns a broad intent.
  const specific=q.trim().match(/^([가-힣a-zA-Z0-9'-]+(?: +[가-힣a-zA-Z0-9'-]+){0,2}?) +((?:추천|종결|최적) +[가-힣]{2,8}?|(?:스킬|특성|능력) +(?:선마 |마스터 |강화 |레벨업 )?순서)(?:이|가|은|는|를|을)? *(?:뭐야|뭐지|어떻게|알려|추천해|궁금|뭐가|어떤).*$/)
  if(title&&spoken&&!follow&&specific&&safe(specific[1])&&digest(specific[1])!==digest(title)){
   const [,name,field]=specific
   if(!/^(내가|친구|우리|지금|아까|저기|내 |누가)/.test(name)&&!digest(name).includes(digest(title))){
    return think(planPrompt(title,last,q),24,raw=>{
     if(!digest(raw).startsWith(digest(name))||!digest(q).includes(digest(raw)))return classify()
     submit(name+' '+field,field.endsWith('순서')?'guide':'build',name)
    })
   }
  }
 return classify()
 function classify(){
 think(planner(title,history.join(' → '),q),9,decision=>{
  const split=splitRequest(q)
  const compact=q.trim().match(/^([가-힣a-zA-Z0-9'-]{2,25}) +([가-힣a-zA-Z]{2,14})$/)
  if(title&&!follow&&compact&&patterns.some(([r])=>r.test(compact[2]))&&labels[decision]&&
    digest(compact[1])!==digest(title)&&safe(q)){
   return submit(q,viewFrom(q)==='guide'?labels[decision]:viewFrom(q),compact[1])
  }
  if(split&&(!title||digest(title)===digest(split.name))&&!follow&&
    (labels[decision]||decision==='게임 시작'||!spoken)){
   if(!title){identify(split.name);routing=true}
   const view=viewFrom(split.query)
   remember(split.subject)
   lookup(split.query,false,view==='guide'?labels[decision]||view:view)
   return nextTurn()
  }
  if(!title||decision==='게임 시작'&&!follow&&spoken&&!patterns.some(([r])=>r.test(z))){
   if(spoken&&(decision==='잡담'||decision==='0')&&!patterns.some(([r])=>r.test(z)))return nextTurn()
   return think(titlePrompt(q),24,name=>{
    const at=q.toLowerCase().indexOf(name.toLowerCase())
    const rest=at<0?'':q.slice(at+name.length).replace(/^(?:에서|에선|은|는|의)?[ ,?]*/,'')
    selectGame(name,rest.length>1?rest:'',decision)
   })
  }
  let view=labels[decision]||'guide'
  if(spoken&&(!decision||decision==='0'||decision==='잡담')&&!follow&&!patterns.some(([r])=>r.test(z)) )return nextTurn()
  const strong=patterns.find(([r])=>r.test(z))?.[1]
  if(strong&&viewFrom(strong)!=='guide')view=viewFrom(strong)
  if(spoken&&!follow&&!strong&&decision==='잡담')return nextTurn()
  if(decision==='잡담'&&follow&&last&&!strong)return nextTurn()
  const hint=strong||({map:'위치',loot:'드롭',craft:'제작',compare:'비교',boss:'공략',build:'세팅',guide:''})[view]
  function finish(subject){
   if(!subject)return nextTurn()
   if(spoken&&!strong&&(decision==='화제'||/가자$|가볼까$|갈까$|찾으러가$/.test(z))){
    remember(subject);prepare(subject,view);return nextTurn()
   }
   let target=subject
   if(follow&&last&&/^(그럼)?(그거|그놈|걔|얘|저거|이거)/.test(z)&&!digest(target).includes(digest(last)))target=last+' '+target
   let query=spoken?[target,hint&&!target.includes(hint)?hint:''].join(' ').trim():(follow&&last&&subject===last?last+' '+q:q)
   inferGenre(()=>submit(query,view,subject))
  }

  if(follow&&last&&strong&&/^(그럼|그거|그건|그걸|걔|얘|이거|그놈|저거|그쪽|[은는이가]|어디|약점|보상|드[랍롭]|재료|뭐|야|줘|나와|위치|어떻게|얻어|[?])+$/ .test(z))return finish(last)
  if(!spoken&&!/[가-힣]/.test(q)&&!q.includes(' '))return finish(q)
  agentLabel('대상 파악 중')
  think(planPrompt(title,last,q),24,raw=>{
   const valid=x=>safe(x)&&digest(x).length>=1&&(digest(q).includes(digest(x))||last&&digest(last)===digest(x))&&digest(x)!==digest(title)
   let subject=raw.split(/[,，]/).map(x=>x.trim()).find(valid)
   if(!subject&&follow&&last)subject=last
   if(!subject&&(strong||raw!=='0')){
    const marked=q.match(/(?:^| )([가-힣A-Za-z0-9]{2,15})(?:으로|에서|이랑|하고|은|는|이|가|을|를) /)
    const compact=marked?marked[1]:subjectText(q)
    if(valid(compact))subject=compact
   }
   if(subject&&subject.length>5&&digest(subject)===digest(q)&&strong)subject=subjectText(q)||subject
   if(strong&&/장비|세팅|편성|서식지/.test(q)&&subjectText(q)&&(!subject||/장비|세팅|편성|서식지/.test(subject)))subject=subjectText(q)
   if(!spoken)return finish(subject||subjectText(q)||q)
   if(!subject||subject.length>25||subject.split(/ +/).length>4||digest(subject)===digest(q)&&q.length>12)return nextTurn()
   finish(subject)
  })
 })
 }
}
function viewFrom(q){
 return /서식|지도/.test(q)?'map':/비교|시너지/.test(q)?'compare':/세팅|편성|장비|빌드/.test(q)?'build':/잡|패턴|보스|약점/.test(q)?'boss':['map','loot','guide','craft','guide'][kind(q)]
}
function researchFallback(n){
 let q=current.q,gameName=names[game],target=current.subject||q
 const run=(alt,title=gameName)=>{
  if(seq!==n||!current)return
  clearTimeout(deadline)
  if(!/^[A-Za-z0-9][A-Za-z0-9 '()-]{1,55}$/.test(alt)||digest(alt)===digest(title))alt=target
  const intent=patterns.find(([r])=>r.test(q))?.[1]||''
  let search=alt+' '+(intent||'wiki')
  if(digest(search)===digest(q))search=alt+' wiki '+(intent||'guide')
  current.alternative=title+' '+search
  $('desc').textContent='다른 검색어로 출처를 확인하고 있어요.'
  deadline=setTimeout(()=>receive(n,null),31000)
  Device.lookup(n,title,search,alt,ids[game]||'')
 }
 function translate(title){
  if(seq!==n||!current)return
  if(/[가-힣]/.test(target)&&ready())think(retryPrompt(title,target),24,a=>run(a,title))
  else run(target,title)
 }
 if((current.view==='map'||current.view==='loot')&&target.trim().split(/ +/).length>1){
  const parts=target.trim().split(/ +/), mode=current.view
  const retry=raw=>{
   if(n!==seq||!current)return
   const term=parts.find(x=>digest(x)===digest(raw)&&x.length>=2)||parts[parts.length-1]
   if(!safe(term)||term.length<2)return run(target)
   const query=term+(mode==='loot'?' 드랍 확률':' 위치 좌표')
   current.alternative=query
   $('desc').textContent='대상 이름과 질문 유형으로 다시 찾고 있어요.'
   clearTimeout(deadline);deadline=setTimeout(()=>receive(n,null),31000)
   Device.lookup(n,gameName,query,term,ids[game]||'')
  }
  if(!routing&&ready())return think(promptFor('The first web search failed. Select the single most specific proper name of the boss, place or item. Copy one word from the supplied list, excluding categories or factions. No explanation.',parts.join(' / ')),16,retry)
  return retry('')
 }
 if(routing||!ready())return run(target)
 if(current.reserve?.rows?.length)return translate(gameName)
 if(/[가-힣]/.test(gameName))think(promptFor('Return only the official English name of this video game. If unknown return 0.',gameName),28,a=>{
  translate(/^[A-Za-z0-9][A-Za-z0-9 :()-]{1,48}$/.test(a)?a:gameName)
 })
 else translate(gameName)
}
function refine(c){
 const key='genreLock6_'+game
 if(!c.context||localStorage[key]||routing||!ready())return
 const i=game,n=seq
 agentLabel('게임 소개로 장르 확인 중')
 think(genrePrompt(names[i],c.context),8,g=>{
  if(game!==i||n!==seq||current!==c)return
  if(!localStorage[key]&&Object.hasOwnProperty.call(genres,g)&&g!=='General'){
   localStorage[key]='auto'
   updateGenre(i,g);c.genre=g;persist();render(c,'게임 소개와 질문에 맞춘 웹 자료')
  }
  idle()
 })
}
setInterval(()=>{
 if(!held&&!document.hidden&&current?.rows&&!current.failed&&!current.brief)summarize(current)
},1800)
setInterval(()=>{
 if(callback||!active||held||!current?.rows||document.hidden||$('shade').style.display==='flex'||Date.now()-autoRefresh<900000||Device.heat()>=2)return
 if(Date.now()-current.time>=1800000){autoRefresh=Date.now();lookup(current.q,true)}
},60000)
let warm=null,warmId=0,lastWarm=0
function prepare(entity,view='guide'){
 if(!active||held||current?.busy||!entity||!window.Device||Device.heat()>=2||Date.now()-lastWarm<45000)return
 let q=entity
 if(stored(q)&&Date.now()-stored(q).time<1800000)return
 lastWarm=Date.now();warm={g:game,q,view,id:--warmId}
 Device.lookup(warm.id,names[game],q,entity,ids[game]||'')
}
function prepared(n,page){
 if(!active||!warm||warm.id!==n||warm.g!==game||!page?.rows?.length)return
 let q=warm.q,view=warm.view;warm=null
 let hit=stored(q)
 if(hit?.star)return
 cache=cache.filter(c=>c!==hit);cache.unshift({...page,view,genre:profile(game),time:Date.now(),g:game,q,star:false})
 persist();list()
}
