from test import open_app, sync_playwright
from pathlib import Path
with sync_playwright() as p:
 t,errors=open_app(p)
 t.route('https://example.org/**',lambda r:r.fulfill(content_type='image/webp',body=Path('tests/ridge.webp').read_bytes()) if r.request.url.endswith('valid') else r.abort())
 E=t.evaluate
 E("""identify('Demo');lookup('Query');receive(args[0],{rows:[['Topic','Fact','https://example.org/']],label:'source',photos:[['javascript:alert(1)'],['https://example.org/broken'],['https://example.org/valid','Caption','https://example.org/','문서 이미지']]})""")
 t.wait_for_selector('main.visual #visual button',timeout=3500)
 t.click('#visual button')
 assert E("document.querySelector('#lightPic').src.endsWith('/valid')")
 E('closeModal();switchGame(0)')
 assert not E("document.querySelector('#visual img')")
 E("""identify('Example');lookup('Panel');receive(args[0],{rows:[['X','Y','https://example.org/']],label:'demo',facts:{guide:{category:'Stats',metrics:[['HP','20'],['Level','3']],image:'https://example.org/valid'}}})""")
 t.wait_for_function("document.querySelector('#results .fieldGuide img')?.naturalWidth>0")
 assert not E("document.querySelector('#hero .backdrop')")
 E("addCover(args[0],{game:'Example',cover:'https://example.org/valid',url:'https://example.org/'})")
 E("addCover(args[0],{game:'Example 2',cover:'https://example.org/game-valid',url:'https://example.org/'})")
 t.wait_for_timeout(150)
 assert not E("document.querySelector('#hero .backdrop')")
 E("addCover(args[0],{game:'Example',cover:'https://example.org/game-valid',url:'https://example.org/'})")
 t.wait_for_selector('#hero .backdrop',timeout=3500)
 assert E("document.querySelector('#results .fieldGuide img').src.endsWith('/valid')")
 assert 'ridge' not in E("getComputedStyle($('hero')).backgroundImage")
 E("toggleImages()")
 assert not E("document.querySelector('#hero .backdrop')")
 E("addCover(args[0],{game:'Example',cover:'https://example.org/valid',url:'https://example.org/'})")
 assert not E("document.querySelector('#hero .backdrop')")
 assert not errors,errors
 print('PASS')
