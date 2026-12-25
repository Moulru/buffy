"""Run with assets served on 127.0.0.1:8868. Model and network callbacks are mocked."""
from playwright.sync_api import sync_playwright
import secrets

def open_app(p):
 b=p.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
 t=b.new_page(viewport={'width':1280,'height':800})
 errors=[]
 t.on('pageerror',lambda e:errors.append(str(e)))
 t.goto('http://127.0.0.1:8868/index.html')
 t.evaluate('window.Device={heat(){return 0},dim(){},lookup(...a){window.args=a},think(...a){window.ai=a},interrupt(){}}; installed=true; voice("on")')
 return t,errors

if __name__=='__main__':
 with sync_playwright() as p:
  t,errors=open_app(p)
  E=t.evaluate
  assert E('names.length===1&&names[0]===AUTO')
  title=''.join(secrets.choice('abcdefghijklmnopqrst') for _ in range(10))
  E("x=>{heard(x+'에서 별조각 어디서 나와',true); inferred(ai[0],'위치');inferred(ai[0],'별조각');inferred(ai[0],'Survival')}",title)
  assert E("args.slice(1,4)")==[title,'별조각 위치','별조각']
  E("heard('그럼 그거 재료는 뭐야',true);inferred(ai[0],'보상')")
  assert E("args[2]==='별조각 제작 재료' && current.view==='craft'")
  E("receive(args[0]-1,{rows:[['stale']]})")
  assert E('current.busy')
  E("receive(args[0],null);inferred(ai[0],'Star Fragment')")
  assert E('args[3]')=='Star Fragment'
  E("window.prev=args;heard('우리집 전화번호는 뭐야',true)")
  assert E("prev===args&&!routing")
  E("localStorage.removeItem('games6');localStorage.games2=JSON.stringify(['old']);localStorage.cache2=JSON.stringify([{g:0,q:'saved',star:true,rows:[]}])")
  t.reload()
  assert E("cache.length===1&&cache[0].legacy&&!stored('saved')")
  assert not errors,errors
  t,errors=open_app(p)
  E=t.evaluate
  assert E("remainingSeconds(20,4,2100)===14 && remainingSeconds(9,10,0)===0")
  E("""identify('연습장');remember('연습생 물의 장벽')
    lookup('연습생 물의 장벽 쿨타임',false,'guide',{at:Date.now(),seconds:5})
    receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['기술','설명']],facts:{guide:{seconds:'20초'}}})""")
  assert E("$('desc').textContent.includes('15초 남음')")
  assert E("!JSON.stringify(cache).includes('request')")
  E("lookup(current.q)")
  assert E("!skillClock&&document.querySelector('.timing b').textContent==='20초'")
  assert not errors,errors
  E("""remember('장검')
    lookup('장검 필요 능력치',false,'guide',null,{'근력':8,'민첩':13})
    receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['장검','조건']],facts:{guide:{requirements:[['근력','12'],['민첩','11']]}}})""")
  assert E("$('title').textContent.includes('4포인트 부족')&&$('results').textContent.includes('충족')")
  assert E("!JSON.stringify(args).includes('근력')&&!JSON.stringify(cache).includes('gearStats')")
  E("lookup(current.q,false,'guide',null,{'근력':14})")
  assert E("$('title').textContent.includes('미확인')")
  E("lookup(current.q)")
  assert E("!gearStats&&!$('results').textContent.includes('→')")
  assert not errors,errors
  t,errors=open_app(p)
  E=t.evaluate
  assert E("spokenAmount('만 이천 삼백')===12300 && spokenAmount('삼십만 오천')===305000")
  assert E("Number.isNaN(spokenAmount('백백')) && Number.isNaN(spokenAmount('1,2'))")
  assert E("pullPlan(100,30,50,1510).delta===10&&pullPlan(100,30,101,10)===null")
  assert E("pullPlan(100,30,50,1499).short===1&&pullPlan(100,30,50,1500).delta===0")
  E("identify('연습장');heard('픽업 오십 뽑 했고 보석 12,345개 있는데 천장까지 얼마나 모자라?',true)")
  assert E("!ai[1].includes('345')&&!ai[1].includes('오십')")
  E("inferred(ai[0],'보석')")
  assert E("args[2]==='보석 천장 재화'&&pullFunds.used===50&&pullFunds.balance===12345")
  E("""receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['보석','가격']],facts:{guide:{unit:300,pulls:100,currency:'보석',scope:'시험'}}})""")
  assert E("$('title').textContent.includes('2,655개 부족')&&!JSON.stringify(cache).includes('12345')")
  E("lookup(current.q)")
  assert E("!pullFunds&&!$('title').textContent.includes('부족')")
  E("window.prev=args;heard('픽업 20뽑 했고 계좌 12345개 있는데 천장까지 얼마나 모자라?',true)")
  assert E("prev===args&&!routing")
  assert not errors,errors
  print('PASS')
  t,errors=open_app(p)
  E=t.evaluate
  E("identify('연습장');heard('상대 피 십일 남았는데 돌팔매 한 장으로 킬각 나와?',true)")
  E("inferred(ai[0],'돌팔매')")
  assert E("args[2]==='돌팔매 비용 피해'&&queryContext.hp===11")
  E("""receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['돌팔매','효과']],facts:{guide:{category:'카드',cardPair:true,metrics:[['기력 비용','2'],['피해','9']]}}})""")
  assert E("$('title').textContent.includes('체력 2 남음')")
  E("heard('적 체력 9 남았는데 돌팔매 한 장으로 잡을 수 있어?',true);inferred(ai[0],'돌팔매')")
  assert E("$('title').textContent.includes('처치 가능')")
  E("lookup(current.q)")
  assert E("!queryContext&&!$('title').textContent.includes('처치 가능')")
  assert E("!directHit({metrics:[['강화 피해','4 → 8'],['강화 후','피해를 8 줍니다. 두 번 반복합니다.']]},{hp:10,upgraded:true})")
  assert not errors,errors
  t,errors=open_app(p)
  E=t.evaluate
  E("identify('연습장');heard('SM-2 파란 탄창으로 예비탄 칠십오 발이면 몇 탄창 나와?',true)")
  E("inferred(ai[0],'SM-2')")
  assert E("args[2]==='SM-2 파랑 탄창 장탄수'&&queryContext.rounds===75")
  E("""receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['SM-2','비교']],facts:{guide:{capacity:[15,18,20,25],tiers:['기본','흰','파랑','보라'],selected:2}}})""")
  assert E("$('title').textContent.includes('3탄창 + 15발')&&$('desc').textContent.includes('5발 필요')")
  assert E("$('results').textContent.includes('5탄창 + 0발')")
  E("heard('SM-2 파랑 탄창으로 예비탄 60발이면 몇 탄창 나와?',true);inferred(ai[0],'SM-2')")
  assert E("$('title').textContent.includes('잔여 0발')")
  E("heard('SM-2 파랑 탄창에 예비탄 57발인데 세 탄창 채우려면 몇 발 더 필요해?',true)")
  assert E("!ai[1].includes('57')&&!ai[1].includes('세 탄창')")
  E("inferred(ai[0],'SM-2')")
  assert E("queryContext.goal===3&&$('title').textContent.includes('3탄창 3발 더 필요')")
  assert E("$('results').scrollHeight<=$('results').clientHeight")
  assert E("document.querySelector('.magazine .chosen b').textContent==='60발'&&$('results').textContent.includes('12발 남음')")
  assert E("!JSON.stringify(cache).includes('57발')")
  E("heard('SM-2 파란 탄창으로 예비탄 60발인데 3탄창 채울 수 있어?',true);inferred(ai[0],'SM-2')")
  assert E("$('title').textContent.includes('정확히 충족')")
  E("heard('SM-2 파란 탄창으로 예비탄 61발인데 3탄창 채울 수 있어?',true);inferred(ai[0],'SM-2')")
  assert E("$('title').textContent.includes('1발 남음')")

  E("lookup(current.q)")
  assert E("!queryContext&&!$('title').textContent.includes('잔여')")
  assert not errors,errors
  t,errors=open_app(p)
  E=t.evaluate
  assert E("catchQuestion('은어 오전 열두 시 반에 잡혀?').minute===30")
  assert E("catchQuestion('은어 오후 열두 시에 낚여?').minute===720")
  assert E("!catchQuestion('은어 오후 13시에 낚여?')")
  assert E("catchQuestion('은어 봄에 비 오는데 밤 열한 시 반에도 잡혀?').minute===1410")
  assert E("catchQuestion('은어 북반구 팔월 오후 세 시 반이면 낚여?').subject==='은어'")
  assert E("catchWindow([['북반구','6월 - 9월'],['시간','16:00 - 09:00']],{region:'북반구',month:8,minute:930}).hint.includes('30분 후 시작')")
  assert E("catchWindow([['남반구','10월 - 3월'],['시간','하루 종일']],{region:'남반구',month:1,minute:0}).text.includes('조건 충족')")
  assert E("catchWindow([['북반구','6월 - 9월']],{region:'북반구',month:8,minute:930}).text.includes('미확인')")
  assert E("catchWindow([['계절','봄 │ 섬: 여름'],['시간대','06:00 - 00:00']],{season:'여름',minute:1410}).text.includes('미확인')")
  assert E("catchWindow([['계절','봄'],['날씨','비'],['시간대','06:00 - 00:00']],{season:'봄',weather:'비',minute:1410}).hint.includes('30분 후 종료')")
  assert E("catchWindow([['시간','21:30 – 05:00']],{minute:120}).inside")
  assert E("!catchWindow([['시간','21:30 – 05:00']],{minute:300})")
  assert E("!catchWindow([['시간','밤']],{minute:600})")
  assert E("!catchWindow([['북반구','10월 - 2월']],{region:'남반구',month:1})")
  E("identify('연습장');heard('은어 북반구 팔월에 잡을 수 있어?',true)")
  E("inferred(ai[0],'은어')")
  assert E("args[2]==='은어 월별 출현 시간 장소'&&queryContext.month===8")
  E("""receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['은어','장소']],facts:{guide:{habitat:[['장소','강'],['북반구','10월 - 2월'],['남반구','4월 - 8월']]}}})""")
  assert E("$('title').textContent.includes('비출현')&&$('desc').textContent.includes('10월부터')")
  E("heard('은어 남반구 8월에 잡혀?',true);inferred(ai[0],'은어')")
  assert E("$('title').textContent.includes('남반구 8월')&&$('desc').textContent.includes('8월까지')")
  E("lookup(current.q)")
  assert E("!queryContext&&$('title').textContent==='은어'")
  assert not errors,errors
  t,errors=open_app(p)
  E=t.evaluate
  assert E("!shopBalance('지금 1234원 있는데 연습검 사면 얼마 남아?')")
  assert E("!shopBalance('500골드 있는데 연습검 사려면 얼마 더 모아야 돼? 하위템 있어')")
  assert E("shopBalance('천 골드 있는데 연습검 사면 몇 골드 남아?').gold===1000")
  assert E("shopBalance('천이백 골드 있는데 연습검 살 수 있어?').gold===1200")
  E("identify('연습장');heard('지금 1,145골드 있는데 연습검 사면 얼마 남아? 공격력은?',true)")
  assert E("!ai[1].includes('145')")
  E("inferred(ai[0],'연습검')")
  assert E("args[2]==='연습검 상점 가격 공격력'&&queryContext.gold===1145&&!pullFunds")
  E("""receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['연습검','가격']],facts:{guide:{price:'1,200',verifiedBy:'other.example',stat:'20',attack:true,bonus:[]}}})""")
  assert E("$('title').textContent.includes('55 골드 부족')&&!JSON.stringify(cache).includes('1,145골드')")
  E("heard('지금 1250골드 있는데 연습검 사면 얼마 남아? 공격력은?',true);inferred(ai[0],'연습검')")
  assert E("$('title').textContent.includes('구매 후 50 골드 남음')")
  E("lookup(current.q)")
  assert E("!queryContext&&!$('title').textContent.includes('남음')")
  assert not errors,errors
  t,errors=open_app(p)
  E=t.evaluate
  assert E("materialPlan([['빛의 결정석','10']],{owned:3,material:'별의 결정석'}).missing")
  assert E("!materialPlan([['빛의 결정석','10'],['달의 결정석','8']],{owned:1,material:'별의 결정석'}).name")
  E("identify('연습장');heard('마법사 전체 돌파 재료 중에 은빛 조각 37개 있는데 몇 개 더 모아야 돼?',true)")
  assert E("!ai[1].includes('37')&&!ai[1].includes('조각')")
  E("inferred(ai[0],'마법사')")
  assert E("args[2]==='마법사 전체 돌파 재료'&&queryContext.owned===37")
  E("""receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['마법사','돌파']],facts:{guide:{supplies:[['은빛 조각','60'],['금화','5,000']],category:'돌파'}}})""")
  assert E("$('title').textContent.includes('23개 부족')")
  E("heard('마법사 최종 돌파까지 은빛 조각 육십개 있는데 몇 개 더 필요해?',true);inferred(ai[0],'마법사')")
  assert E("$('title').textContent.includes('수량 충족')")
  E("lookup(current.q)")
  assert E("!queryContext&&$('title').textContent==='마법사'")
  assert not errors,errors
  t,errors=open_app(p)
  E=t.evaluate
  assert E("entryCheck('내 레벨이 85인데 하드 안개 성 갈 수 있어?').query==='안개 성 하드 입장 레벨'")
  assert E("entryCheck('지금 팔십오렙인데 안개 성 입장 돼?').value===85")
  assert E("!entryCheck('내 번호 12345인데 안개 성 입장 가능해?')")
  assert E("!entryCheck('명성 12345인데 안개 성 하드 입장 가능해?')")
  assert E("!admissionSummary('최소 레벨','85',{kind:'명성',value:90})")
  assert E("!admissionSummary('입장 명성','12,345 → -',{kind:'명성',value:90})")
  assert E("admissionSummary('최소 입장','90레벨',{kind:'레벨',value:85}).verdict==='5레벨 부족'")
  E("identify('연습장');heard('지금 명성 12,345인데 안개 성 입장 가능해? 주에 몇 번 가?',true)")
  assert E("!ai[1].includes('345')")
  E("inferred(ai[0],'성')")
  assert E("args[2]==='안개 성 입장 명성'&&queryContext.entry.value===12345")
  E("""receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['안개 성','입장']],facts:{guide:{category:'입장 조건',metrics:[['입장 명성','12,000'],['입장 레벨','80'],['주간 제한','입장 2회']]}}})""")
  assert E("$('title').textContent.includes('명성 충족 (+345)')&&document.querySelector('.weeklyLimit')&&$('desc').textContent.includes('80')")
  assert E("!JSON.stringify(cache).includes('12345')")
  E("heard('명성 11900인데 안개 성 입장 가능해?',true);inferred(ai[0],'안개 성')")
  assert E("$('title').textContent.includes('명성 100 부족')&&!document.querySelector('.weeklyLimit')")
  E("lookup(current.q)")
  assert E("!queryContext&&!$('title').textContent.includes('부족')")
  assert not errors,errors
  E("heard('시험룡 상대로 물이랑 빛 중에 뭐가 더 세?',true);inferred(ai[0],'시험룡')")
  assert E("args[2]==='시험룡 약점 속성'&&queryContext.elements.join()==='물,빛'")
  assert E("compareElements([['빛','×2.4'],['물','×1.5']],queryContext.elements).detail.includes('60%')")
  assert E("compareElements([['빛','★★'],['물','★']],queryContext.elements).text==='빛 ★★ > 물 ★'")
  assert E("!compareElements([['빛','—'],['물','★']],queryContext.elements)")
  assert E("!compareElements([['물','×2']],queryContext.elements)")
  assert not errors,errors
  E("heard('연습 도구 13개 필요하면 가루 몇 개 써야 돼?',true);inferred(ai[0],'연습 도구')")
  assert E("args[2]==='연습 도구 13개 제작법 재료'&&queryContext.ingredient==='가루'")
  E("""receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['연습 도구','제작']],facts:{guide:{catalog:[['가루 또는 모래','2개'],['끈','1개']],yieldCount:4,note:'조합표'}}})""")
  assert E("$('title').textContent.includes('가루 8개')&&document.querySelector('.batchMeter').textContent.includes('3개 남음')")
  assert not errors,errors
  E("identify('연습장');heard('광물 1234에 가스 155이면 정찰선 몇 기까지 뽑아?',true)")
  assert E("!ai[1].includes('1234')")
  E("inferred(ai[0],'정찰선')")
  assert E("args[2]==='정찰선 생산 비용'&&queryContext.resources.join()==='1234,155'")
  E("""receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['정찰선','생산']],facts:{guide:{production:[['광물','200'],['가스','50'],['인구수','2']],note:'단가'}}})""")
  assert E("$('title').textContent.includes('최대 3기')&&$('title').textContent.includes('가스 45 부족')&&$('desc').textContent.includes('광물 634')")
  assert E("!JSON.stringify(cache).includes('1234,155')")
  assert E("unitCapacity([['광물','100'],['가스','0']],[50,0]).count===0")
  assert E("!unitCapacity([['광물','100']],[300,0])&&!unitCapacity([['광물','0'],['가스','0']],[0,0])")
  assert not errors,errors
  t,errors=open_app(p)
  E=t.evaluate
  assert E("pullBalance('한정 15뽑 했고 보석 40개랑 단차 티켓 일곱 장이면 천장 돼?').count===7")
  assert E("!pullBalance('픽업 30뽑 했는데 보석 500개랑 티켓 두 장이면 천장 돼?')")
  assert E("pullPlan(90,30,86,0,2,10).cards===1&&pullPlan(90,30,86,0,2,10).tickets===10")
  assert E("pullPlan(90,30,90,0,2,10).cards===0&&pullPlan(90,30,86,90,1,1).delta===0")
  assert E("!pullPlan(90,30,86,90,1,0)&&!pullPlan(90,30,86,90,-1,10)")
  E("identify('연습장');heard('픽업 50뽑 했는데 보석 5432개랑 10연차 티켓 두 장이면 천장 돼?',true)")
  assert E("!ai[1].includes('5432')&&!ai[1].includes('티켓')")
  E("inferred(ai[0],'보석')")
  assert E("args[2]==='보석 천장 재화'&&pullFunds.count===2&&pullFunds.size===10")
  E("""receive(args[0],{url:'https://example.org/',label:'example.org',photos:[],
      rows:[['보석','가격']],facts:{guide:{unit:300,pulls:100,currency:'보석',scope:'시험'}}})""")
  assert E("$('title').textContent==='천장까지 12회 부족　·　보석 3,568개 필요'&&!JSON.stringify(cache).includes('5432')")
  assert E("document.querySelector('.ticketPlan').textContent.includes('합계 88회')")
  E("lookup(current.q)")
  assert E("!pullFunds&&!document.querySelector('.ticketPlan')")
  assert not errors,errors
