from playwright.sync_api import sync_playwright
import base64
with sync_playwright() as p:
 b=p.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
 t=b.new_page()
 open('assets/ridge.webp','wb').write(base64.b64decode(t.evaluate(open('art.js').read(),0)))
