import subprocess,sys,json,time
from playwright.sync_api import sync_playwright
tag=sys.argv.pop(1)
# Match Brain.java UTF-8 replacement when the last token ends mid-character.
model=subprocess.Popen(['/tmp/ai/host/sidekick-cli','/tmp/ai/q.gguf'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=open('/tmp/sidekick-live/'+tag+'.brainlog','w'),text=True,encoding='utf-8',errors='replace')
with sync_playwright() as p:
 b=p.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
 t=b.new_page(viewport={'width':1280,'height':800})
 t.on('pageerror',lambda e:print('error',e))
 t.add_init_script('window.jobs=[];window.Device={ready(){return true},heat(){return 0},dim(){},interrupt(){},think(...a){jobs.push(["ai",...a])},lookup(...a){jobs.push(["search",...a])}}')
 def loadpic(r):
  resp=subprocess.run(['bash','-c','source tests/host.sh; runhost Picture8 "$@"','--',r.request.url],capture_output=True)
  print('image',r.request.url,len(resp.stdout))
  if resp.returncode:return r.abort()
  m,data=resp.stdout.split(b'\n',1)
  r.fulfill(content_type=m.decode(),body=data)
 t.route('https://**/*',loadpic)
 t.goto('http://127.0.0.1:8868/')
 E=t.evaluate
 print('input',sys.argv[1:]);print('initial',E('[names,game,installed]'))
 E("voice('on')")
 for msg in sys.argv[1:]:
  E('msg=>heard(msg,true)',msg)
  t.wait_for_timeout(500)
 start=time.monotonic()
 while time.monotonic()-start<200:
  a=E('jobs.shift()')
  if not a:
   t.wait_for_timeout(2500)
   if E('jobs.length'):continue
   break
  kind,num,*data=a
  print(kind,num,data[0][:70] if kind=='ai' else data)
  if kind=='ai':
   model.stdin.write(str(data[1])+' '+data[0].replace('\n','\\n')+'\n');model.stdin.flush()
   ans=model.stdout.readline().strip()
   print('model',ans)
   E('v=>inferred(...v)',[num,ans])
  else:
   proc=subprocess.Popen(['bash','-c','source tests/host.sh; runhost Test6 "$@"','--']+data+['--details'],stdout=subprocess.PIPE,text=True)
   page=json.loads(proc.stdout.readline())
   json.dump(page,open('/tmp/sidekick-live/'+tag+str(num)+'.json','w'),ensure_ascii=False);print('page',page and page['url'])
   E('v=>receive(...v)',[num,page])
   print('receive_seconds',round(time.monotonic()-start,2))
   extra=json.loads(proc.stdout.readline() or 'null')
   if extra:
    print('detail_seconds',round(time.monotonic()-start,2),extra)
    E('v=>addDetail(...v)',[num,extra])
   art=json.loads(proc.stdout.readline() or 'null')
   proc.wait()
   if art:
    print('cover_seconds',round(time.monotonic()-start,2),art['url'])
    E('v=>addCover(...v)',[num,art])
 t.wait_for_function('Array.from(document.images).every(i=>i.complete)',timeout=150000);t.wait_for_load_state('networkidle',timeout=150000)
 print('final',E('[names,game,current?.subject,current?.genre,current?.brief,current?.table,routing,!!callback]'))
 print('screen',E('document.body.innerText'))
 print('layout',E("[$('results').scrollHeight-$('results').clientHeight,document.body.scrollHeight-innerHeight,Array.from(document.images).map(i=>[i.naturalWidth,i.naturalHeight])]"))
 t.screenshot(path='/workspace/shared/'+tag+'.png')
model.terminate()
model.wait()
