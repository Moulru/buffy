function photoURL(url){
 try{
  const u=new URL(url)
  return u.protocol==='https:'&&!u.username&&!u.password&&!u.port
 }catch(e){return false}
}
// Reuse decoded artwork. No image search or extra download for an illustrated answer.
let lastGameArt=null
function syncArtwork(){
 const on=localStorage.images5!=='off'
 if(!on)lastGameArt=null
 if(window.Device&&typeof Device.artwork==='function')Device.artwork(on)
}
syncArtwork()
function paintHeader(c,img,cover){
 const hero=$('hero')
 if(!c||hero._card!==c||localStorage.images5==='off'||!c.facts?.guide||img.naturalWidth<96||img.naturalHeight<80)return
 const layer=document.createElement('canvas')
 layer.className='backdrop';layer.setAttribute('aria-hidden','true')
 const offset=cover ? .53 : .37
 layer.width=640;layer.height=200
 const w=Math.min(img.naturalWidth,img.naturalHeight*3.2),h=Math.min(img.naturalHeight,w/3.2)
 layer.getContext('2d').drawImage(img,(img.naturalWidth-w)/2,(img.naturalHeight-h)*offset,w,h,0,0,640,200)
 hero.querySelector('.backdrop')?.remove()
 hero.prepend(layer)
 if(cover)lastGameArt={game:names[c.g],layer}
}
function gameArt(c){
 if(!c?.facts?.guide||localStorage.images5==='off')return
 if(lastGameArt&&lastGameArt.game===names[c.g])return $('hero').prepend(lastGameArt.layer)
 if(!photoURL(c.detail?.cover)||!photoURL(c.detail.url))return
 const img=new Image()
 img.referrerPolicy='no-referrer';img.decoding='async';img.fetchPriority='low'
 img.onload=()=>paintHeader(c,img,true)
 img.src=c.detail.cover
}
document.addEventListener('load',e=>{
 const img=e.target
 if(img instanceof HTMLImageElement&&img.matches('#results .fieldGuide > img'))paintHeader($('hero')._card,img,false)
},true)
function presentArt(c){
 const hero=$('hero')
 if(c&&hero._card===c&&hero._photos===localStorage.images5&&hero.querySelector('.art')){
  if(hero.querySelector('.art').naturalWidth){hero.classList.add('illustrated');hero.classList.toggle('subjectArt',hero.querySelector('.art').dataset.role==='대상 이미지');hero.classList.toggle('portrait',hero.querySelector('.art').naturalWidth/hero.querySelector('.art').naturalHeight<1.35)}
  return
 }
 hero._card=c;hero._photos=localStorage.images5
 hero.querySelector('.backdrop')?.remove()
 gameArt(c)
 showVisual(c)
 hero.querySelectorAll('.art,.photoBadge').forEach(el=>el.remove())
 hero.classList.remove('illustrated','portrait','subjectArt')
 if(localStorage.images5==='off'||c?.facts?.guide)return
 const pics=[...(c?.photos||[])].sort((a,b)=>Number(digest(b[1]||'')===digest(c.subject||c.q))-Number(digest(a[1]||'')===digest(c.subject||c.q))).filter(p=>photoURL(p[0])&&photoURL(p[2])&&!['서식지·위치 지도','장비 구성'].includes(p[3])).slice(0,5)
 
 if(!pics.length)return
 const img=document.createElement('img')
 img.className='art';img.referrerPolicy='no-referrer';img.alt=''
 const badge=document.createElement('button')
 badge.className='photoBadge';badge.hidden=true;badge.style.display='none'
 hero.prepend(img);hero.appendChild(badge)
 function load(){
  if(!img.isConnected||!pics.length)return
  img.src=pics[0][0]
 }
 img.onerror=()=>{if(!img.isConnected)return;pics.shift();load()}
 img.onload=()=>{
  if(!img.isConnected)return
  const [url,caption]=pics[0]
  if(img.naturalWidth<=64&&img.naturalHeight<=64)img.style.imageRendering="pixelated"
  const portrait=img.naturalWidth/img.naturalHeight<1.35
  hero.classList.add('illustrated');hero.classList.toggle('portrait',portrait)
  img.dataset.role=pics[0][3];hero.classList.toggle('subjectArt',pics[0][3]==='대상 이미지');img.alt=caption;badge.hidden=false;badge.style.display='flex'
  badge.innerHTML=I('search')+esc(pics[0][3]||'이미지 보기')
  badge.onclick=()=>gallery(pics.slice(),0)
 }
 load()
}
function gallery(pics,i){
 if(!pics.length){closeModal();toast('이미지를 불러올 수 없어요');return}
 const [url,name,source]=pics[i]
 modal('이미지 보기','<img class="lightbox" id="lightPic" referrerpolicy="no-referrer"><div class="row"><button id="before">‹</button><b>'+esc(name)+' · '+(i+1)+' / '+pics.length+'</b><button id="after">›</button></div><button class="choice" id="credit">'+I('external-link')+' '+esc(new URL(source).hostname)+' 원문</button>')
 $('credit').onclick=()=>Device.open(source)
 $('before').onclick=()=>gallery(pics,(i+pics.length-1)%pics.length)
 $('after').onclick=()=>gallery(pics,(i+1)%pics.length)
 $('lightPic').onerror=function(){if(this.isConnected){pics.splice(i,1);gallery(pics,i%pics.length||0)}}
 $('lightPic').src=url
}
function toggleImages(){
 localStorage.images5=localStorage.images5==='off'?'on':'off';syncArtwork();presentArt(current);if(current?.facts?.guide)showFacts(current);settings()
}

function showVisual(c){
 const panel=$('visual'),main=document.querySelector('main')
 panel.replaceChildren();main.classList.remove('visual')
 if(!c?.rows||localStorage.images5==='off')return
 if(c.view==='map'&&c.facts?.terrain)return terrainMap(c,panel,main)
 if(c.facts?.conditions?.length&&!c.facts?.point)return
 if(!['map','build'].includes(c.view))return
 const mode=c.view==='map'?'서식지·위치 지도':c.view==='build'?'장비 구성':'대상 이미지'
 const pics=(c.photos||[]).filter(p=>photoURL(p[0])&&photoURL(p[2])&&p[3]===mode).slice(0,mode==='장비 구성'?4:2)
 if(!pics.length)return
 const label=document.createElement('strong');label.innerHTML=I(c.view==='map'?'map-pin':'layers')+mode
 panel.appendChild(label)
 const grid=document.createElement('div');grid.className='pictures';panel.appendChild(grid)
 if(pics.length>1&&c.view==='build'&&pics[0][1].length>32){
  const pic=document.createElement('img'),box=document.createElement('button'),credit=document.createElement('small')
  box.appendChild(pic);grid.appendChild(box);panel.appendChild(credit)
  let at=0
  pic.referrerPolicy='no-referrer'
  pic.onload=()=>{
   if(!box.isConnected)return
   main.classList.add('visual')
   credit.textContent='이미지 출처 · '+new URL(pics[at][2]).hostname
   box.onclick=()=>gallery(pics.slice(),at)
  }
  const load=()=>{if(at<pics.length){pic.alt=pics[at][1];pic.src=pics[at][0]}}
  pic.onerror=()=>{at++;load()};load()
  return
 }
 for(const [i,p] of pics.entries()){
  const box=document.createElement('button'),img=new Image()
  img.alt=p[1];img.referrerPolicy='no-referrer'
  img.onload=()=>{
   if(!box.isConnected)return
   box.hidden=false;main.classList.add('visual')
   grid.dataset.count=grid.querySelectorAll('button:not([hidden])').length
  }
  img.onerror=()=>box.remove()
  box.hidden=true;box.appendChild(img)
  if(mode==='장비 구성'&&p[1].length<34){let b=document.createElement('b');b.textContent=p[1].replace(/\.(png|webp|jpg)$/i,'');box.appendChild(b)}
  box.onclick=()=>gallery(pics.slice(),i)
  grid.appendChild(box);img.src=p[0]
 }
}
