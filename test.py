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
  print('PASS')
