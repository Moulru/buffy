(mode)=>{
let c=document.createElement('canvas');c.width=1920;c.height=960;let g=c.getContext('2d');g.scale(2,2)
let seed=517, R=()=>((seed=seed*16807%2147483647)/2147483647),{sin,cos,abs,pow}=Math
function poly(col,...p){g.beginPath();for(let i=0;i<p.length;i+=2)g.lineTo(p[i],p[i+1]);g.closePath();g.fillStyle=col;g.fill()}
function dot(col,x,y,r){g.fillStyle=col;g.beginPath();g.arc(x,y,r,0,7);g.fill()}
function grad(y,h,...l){let m=g.createLinearGradient(0,y,0,h);l.forEach((k,i)=>m.addColorStop(i/(l.length-1),k));return m}
g.fillStyle=grad(0,365,'#101937','#275987','#81cbd9','#ffcebc');g.fillRect(0,0,960,480)
for(let i=0;i<2400;i++)dot('#e7ffff'+(10+~~(R()*80)),960*R(),260*R(),pow(R(),6)*1.2+.24)
for(let j=0;j<2;j++)for(let x=0;x<960;x++){
let y=70+j*42+sin(x*.009+j)*42+sin(x*.022)*9-x*.06,h=100+R()*24+52*sin(x*.016)
g.globalAlpha=(.25+.5*R())*(.6+.4*sin(x*.013));poly(grad(y-h,y+28,'#50f9c800','#4cfcda28','#64ffcdcc','#76fff000'),x,y+25,x+1,y+25,x+45,y-h,x+44,y-h)
}
g.globalAlpha=1
let a=g.createRadialGradient(716,108,22,716,108,123);a.addColorStop(0,'#caffff88');a.addColorStop(1,'#97ffff00');dot(a,716,108,123);dot('#dcfff8',716,108,31)
for(let i=0;i<100;i++){let x=960*R(),y=146+120*R();poly('#fff7ef1a',x-100,y,x,y-R()*7,x+R()*120,y,x-20,y+2)}
function ridge(x,y,X,Y,k){if(X-x<2)return [[x,y]];let a=(x+X)/2,b=(y+Y)/2+(R()-.5)*k;return ridge(x,y,a,b,k*.58).concat(ridge(a,b,X,Y,k*.58))}
function peak(x,y,w,base,shadow,snow,blue){
let m=ridge(x-w,y+w*.84,x,y,w*.21).concat(ridge(x,y,x+w,y+w*.78,w*.23))
g.save();poly(base,...m.flat(),x+w,480,x-w,480);g.clip()
for(let [u,v] of m.filter((_,i)=>i%7==0)){
let s=(u-x)/w,t=(1-abs(s))*w,d=t*(.12+R()*.5),dx=(-.32+sin(u*.17)*.24)*d
poly(s>0?blue:shadow,u-9,v-9,u+9,v,u+dx*2,v+d*2,u+dx-8,v+d*.61)
if(s>0||R()<.2)poly(s>0?snow:blue,u-5,v-3,u+5,v-6,u+dx*.55+6,v+d*.48,u+dx*.4,v+d*.42,u+dx,v+d)
}
g.restore()
}
for(let x=0;x<1130;x+=125)peak(x,165+R()*69,162,'#547da4','#416891','#ffedda','#b2dce9')
peak(870,118,255,'#315983','#214472','#ffdfca','#8dcce0')
peak(367,104,270,'#264c77','#16395f','#ffefdf','#8abbd5')
peak(587,82,266,'#2b5682','#183863','#fff4ed','#a4d7e8')
function tree(x,y,h,col){poly(col,x-h*.022,y,x,y-h,x+h*.024,y);for(let i=0;i<14;i++){let w=h*(.02+i*.015),b=y-h+i*h*.061;for(let k of [-1,1])poly(col,x,b,x+k*w*(.55+R()*.6),b+h*.13,x,b+h*.086)}}
for(let j=0;j<4;j++){
let col=['#35628a','#1e456a','#132c4b','#0b182b'][j]
g.fillStyle=grad(202,337,'#7fc6e000','#8dd8e655');g.fillRect(0,202,960,158)
for(let x=0;x<960;x+=1){let y=288+j*44+26*sin(x*.009+j*2)-abs(x-570)*.18+8*sin(x*.025);g.fillStyle=col;g.fillRect(x,y,1,480-y);if(R()<.55)tree(x,y+4,6+R()*(10+j*j*5),col)}
if(j==0){g.fillStyle=grad(315,435,'#95d7de','#2c6288');g.fillRect(0,315,960,165);for(let i=0;i<1300;i++){g.fillStyle='#c3ffff44';g.fillRect(R()*960,315+R()*126,R()*44,1)}}
}
for(let i=0;i<26;i++)tree(960-R()*130,470,96+R()*180,'#09182a')
for(let i=0;i<490;i++)dot('#ffffff66',R()*960,R()*480,R()**5*1.8+.2)
return c.toDataURL('image/webp',.93).split(',')[1]}
