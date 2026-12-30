"""Cold WebView interactions with an isolated device bridge and no microphone."""
from playwright.sync_api import sync_playwright

with sync_playwright() as p:
    browser = p.chromium.launch(executable_path='/usr/bin/chromium', args=['--no-sandbox'])
    t = browser.new_page(viewport={'width': 1024, 'height': 600})
    errors = []
    t.on('pageerror', lambda e: errors.append(str(e)))
    t.set_default_timeout(8000)
    t.add_init_script("""window.jobs=[];window.enabled=true
        window.Device={hasBuffy:()=>true,setBuffy:v=>window.head=v,speechReady:()=>true,ready:()=>false,heat:()=>0,dim(){},
          interrupt(){},lookup(...args){jobs.push(args)},senseReady:()=>true,
          senseActive:()=>enabled,setSense:v=>enabled=v}""")
    t.goto('http://127.0.0.1:8868/')
    E = t.evaluate
    click = t.click
    for question, expected in [
        ('안개 왕국 보석 800개면 워프 몇 번 돌릴 수 있어?', ['안개 왕국', '보석 단차 비용', '보석']),
        ('안개숲 망치 여섯 개 만들려면 재료 몇 개씩 필요해?', ['안개숲', '망치 묶음 제작법 재료', '망치']),
        ('하늘섬 문양 종류 뭐있지?', ['하늘섬', '문양 종류', '문양'])
    ]:
        t.reload()
        t.fill('#query', question)
        click('[aria-label="질문 보내기"]')
        assert E('!active && jobs.length===1')
        assert E('jobs[0].slice(1,4)') == expected
    for title,question,expected in [
        ('바다 왕국', '돌진 기본 재사용 대기시간 몇 초야', ['바다 왕국', '돌진 기본 재사용 시간', '돌진']),
        ('별나라', '얼음 검 사려면 금화 몇 개 필요해', ['별나라', '얼음 검 금화 구매가', '얼음 검']),
        ('안개 왕국 투', '전사 도약 재사용 대기시간 몇 초야', ['안개 왕국 2', '전사 도약 쿨타임', '전사 도약'])
    ]:
        t.reload()
        t.fill('#query', '오늘 '+title+' 하고 있어')
        t.press('#query', 'Enter')
        assert E('!active && !jobs.length') and not t.is_visible('#modal')
        t.fill('#query', question)
        click('[aria-label="질문 보내기"]')
        assert E('jobs[0].slice(1,4)') == expected
    E('localStorage.clear()')
    t.reload()
    E("voice('on');transcribed('보석 2,000일을 개로 소환 몇 번 가능해')")
    assert E("!jobs.length && $('title').textContent.includes('숫자 확인')")
    t.reload()
    E("voice('on');transcribed('오늘 달빛 왕국 하고 있어');transcribed('돌진 기본제 사용 대기시간 면초야')")
    assert E('jobs[0].slice(1,4)') == ['달빛 왕국','돌진 기본 재사용 시간','돌진']
    t.reload()
    E("voice('on');transcribed('오늘 달빛 왕국 하고 있어');transcribed('은색총 기본 탄창에 몇 발 들어봐.')")
    assert E('jobs[0].slice(1,4)') == ['달빛 왕국','은색총 기본 탄창 장탄수','은색총']
    t.reload()
    E("voice('on');transcribed('오늘은 달빛왕국하고 있어.');transcribed('은빛별 2,400개로, 헤덴팅 몇 번, 간에.')")
    assert E('jobs[0].slice(1,4)') == ['달빛 왕국','은빛별 단차 비용','은빛별']
    assert '2400' not in E('JSON.stringify(jobs)')
    E('localStorage.clear()')
    t.reload()
    t.fill('#query', '망치 제작법')
    t.press('#query', 'Enter')
    assert E("$('query').value==='망치 제작법' && !jobs.length")
    t.fill('#custom', '초록왕국')
    click('#modal .primary')
    assert E("jobs.length===1 && jobs[0][1]==='초록왕국' && !active")
    click('[aria-label="설정"]')
    for key in ['imageOption', 'dimOption']:
        btn=t.locator('#'+key)
        before=btn.locator('span').bounding_box()
        btn.click()
        assert btn.get_attribute('aria-checked')=='false'
        assert btn.locator('span').bounding_box()==before
    assert E("localStorage.images5==='off' && localStorage.dim==='no'")
    for i in [0,1,3,5,6,7]:
        t.locator('#options button').nth(i).click()
        assert t.is_visible('[aria-label="이전 설정"]')
        if i==0:
            t.fill('#terms','은빛바다')
            assert t.is_disabled('#buffyOption')
            E('installed=true;refreshModels()')
            assert E('window.head')
            click('#buffyOption')
            assert E('!window.head')
            click('#buffyOption')
            click('#qwenOption')
            assert t.is_disabled('#buffyOption') and E('!window.head')
            click('#qwenOption')
            assert E('window.head')
            click('#whisperOption')
            assert t.is_disabled('#senseOption') and E('!window.head')
            click('#whisperOption')
            click('#senseOption')
            assert E("!enabled && !window.head && $('terms').value==='은빛바다'")
            click('#modal .primary')
        elif i==1:
            t.locator('#tabs button').last.click()
            assert E('tab===2')
        elif i==7:
            t.get_by_text('취소',exact=True).click()
            assert E("localStorage.speechWords==='은빛바다'")
            continue
        E('back()') if i%2 else click('[aria-label="이전 설정"]')
    t.keyboard.press('Escape')
    assert not t.is_visible('#shade')
    t.reload()
    assert E("!dim && localStorage.images5==='off' && !active")
    click('[aria-label="설정"]')
    t.locator('#options button').last.click()
    click('.danger')
    assert E("!localStorage.speechWords && !cache.length")
    E("window.started=0;Device.install=Device.installSpeech=Device.installSense=()=>started++;Device.speechReady=Device.senseReady=()=>false")
    click("#agent")
    t.fill("#terms","마른나무")
    click("#qwenInstall")
    assert t.is_disabled("#speechInstall")
    E("downloadState(-1)")
    click("#qwenInstall")
    E("downloadState(101)")
    click("#qwenOption")
    assert E("!ready()")
    click("#qwenOption")
    assert E("ready()")
    assert t.is_disabled("#senseInstall")
    click("#speechInstall")
    E("Device.speechReady=()=>true;speechProgress(101)")
    click("#senseInstall")
    E("Device.senseReady=()=>true;senseProgress(101)")
    assert E("started===4 && $('terms').value==='마른나무' && !localStorage.speechWords")
    assert E("$('modal').scrollWidth===$('modal').clientWidth")
    assert not errors,errors
    browser.close()
    print('PASS cold keyboard, send, resume, settings, back, switches and deletion')
