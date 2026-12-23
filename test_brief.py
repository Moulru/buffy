"""Simulate parsed source pages, image requests and native inference callbacks."""
import json
from pathlib import Path
from test import open_app, sync_playwright

with sync_playwright() as p:
    page,errors=open_app(p)
    page.route('https://demo.example.org/**',lambda r:r.fulfill(content_type='image/webp',body=Path('assets/ridge.webp').read_bytes()))
    for mode,title,q,ans,expected in [
        ('build','Lina','장비 세팅','X1에 X2와 X3을 장착하면 원거리 피해가 증가해요.',2),
        ('map','Flit','서식지','X1는 X2의 북쪽에서 밤에만 볼 수 있어요.',1)]:
        data=json.loads((Path(__file__).parent/'tests'/(mode+'.json')).read_text())
        run=page.evaluate
        run("([key,q,mode,data])=>{identify('Demo');remember(key);lookup(key+' '+q,false,mode);receive(args[0],data)}",[title,q,mode,data])
        assert not run("decodeBrief('X1은 987% 증가합니다.',briefInput(current))")
        run("a=>inferred(ai[0],a)",ans)
        page.wait_for_selector('main.visual')
        assert run("current.brief") and not run("document.querySelector('details').open")
        for w,h in [(1280,800),(1024,600),(1920,1200),(800,1280)]:
            page.set_viewport_size(dict(width=w,height=h))
            page.wait_for_timeout(100)
            assert run("$('results').scrollHeight-$('results').clientHeight")<=2
            assert run("document.body.scrollHeight-innerHeight")<=2
            assert run("document.querySelectorAll('#visual button:not([hidden])').length")==expected
    assert not errors,errors
    print("PASS")
