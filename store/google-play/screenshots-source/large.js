// Blocks for the foldable and tablet layouts. Captures: screens/large/<en|nl>/<window>_<state>.png
const {C,L,h,logo}=require('./lib.js');
const DIR='screens/large/'+(process.env.SHOT_LANG==='nl'?'nl/':'en/');
// The four windows: capture size in px, px per dp, px of status bar to cut off
const W={sq:{w:2550,h:2550,d:3,cut:62},wide:{w:2640,h:1980,d:3,cut:62},tab:{w:3200,h:2000,d:2.5,cut:52},out:{w:1600,h:2560,d:4,cut:84}};
// The canvas each is drawn on (css px) and its scale: 2160x2160, 2160x1620, 2560x1440, 1620x2592
const SIZE={sq:[1080,1080,2],wide:[1440,1080,1.5],tab:[1920,1080,4/3],out:[1080,1728,1.5]};
const TIME={home:'08:11',route:'08:11',evening:'17:01',night:'21:35'};
// Cards, px in the captures: [x,y,w,h,radius in dp]
const two=(l,w,r,rw,y,hh,nh,rows,rh,ey,eh,hr,li)=>({hero:[l,y,w,hh,28],heron:[l,y,w,nh,28],r1:[r,rows[0],rw,rh,20],r2:[r,rows[1],rw,rh,20],r3:[r,rows[2],rw,rh,20],edit:[r,ey,rw,eh,26],head:[l,72,w,hr,28],list:[r,li[0],rw,li[1],20]});
const B={sq:two(48,1203,1299,1203,240,977,737,[240,501,762],231,1023,156,785,[168,792]),wide:two(48,1248,1344,1248,240,977,737,[240,501,762],231,1023,156,785,[168,792]),
 tab:two(40,1540,1620,1540,212,816,616,[212,431,650],194,869,130,577,[152,662]),
 out:{hero:[64,312,1472,1303,28],heron:[64,312,1472,983,28],r1:[64,1807,1472,308,20],r2:[64,2155,1472,308,20],night:[64,312,1472,1831,0]}};
// One card, w px wide. o.h: show only this many capture px of its height
const card=(win,st,k,x,y,w,o={})=>{const [bx,by,bw,bh,r]=B[win][k],s=w/bw;return `<div class="crop" style="left:${x}px;top:${y}px;width:${w}px;height:${(o.h||bh)*s}px;border-radius:${r*W[win].d*s}px;transform:rotate(${o.r||0}deg);box-shadow:${o.sh||'none'};z-index:${o.z||'auto'}"><img src="${DIR}${win}_${st}.png" style="width:${W[win].w*s}px;left:${-bx*s}px;top:${-by*s}px"></div>`};
// Both panes as the app places them, without the app's background; w is the width across both
const pair=(win,st,x,y,w,keys)=>{const b=B[win],k0=b[keys[0]],last=b[keys[keys.length-1]],s=w/(last[0]+last[2]-k0[0]),top=Math.min(...keys.map(k=>b[k][1]));
 return keys.map(k=>card(win,st,k,x+(b[k][0]-k0[0])*s,y+(b[k][1]-top)*s,b[k][2]*s)).join('')};
const HOME=['hero','r1','r2','r3','edit'],NIGHT=['heron','r1','r2','r3','edit'],ROUTE=['head','list'];
const icons=(c,s)=>`<svg height="${s}" viewBox="0 0 64 24" fill="${c}"><path d="M14 21 1 7a20 20 0 0 1 26 0z"/><rect x="40" y="3" width="13" height="19" rx="3"/><rect x="43.5" y="0" width="6" height="5" rx="1.5"/></svg>`;
// An unfolded foldable, tablet or outer screen of `w` px wide, showing the whole capture under a clean status bar
const device=(win,st,x,y,w,o={})=>{const f=W[win],b=w*({tab:.019,out:.028}[win]||.014),sw=w-2*b,s=sw/f.w,sh=sw*f.h/f.w,dark=st==='night',bg=o.bg||(dark?'#18191A':C.p),fg=o.fg||(dark?'#fff':C.k),bar=28*f.d*s,R={tab:.028,out:.1}[win]||.045;
 const dot=win==='tab'?`<div class="a" style="left:50%;top:${b*.32}px;width:${b*.36}px;height:${b*.36}px;margin-left:${-b*.18}px;border-radius:50%;background:#2c3338"></div>`:`<div class="a" style="z-index:3;${win==='out'?'left:50%':'left:75%'};top:${b+bar*.2}px;width:${bar*.62}px;height:${bar*.62}px;margin-left:${-bar*.31}px;border-radius:50%;background:#000"></div>`;
 const fold=win==='sq'||win==='wide'?`<div class="a" style="z-index:3;left:50%;top:0;bottom:0;width:${sw*.034}px;margin-left:${-sw*.017}px;background:linear-gradient(90deg,rgba(0,0,0,0),rgba(0,0,0,.075) 48%,rgba(255,255,255,.12) 52%,rgba(0,0,0,0))"></div>`:'';
 return `<div class="phone" style="left:${x}px;top:${y}px;width:${w}px;height:${sh+2*b}px;border-radius:${w*R}px;transform:rotate(${o.r||0}deg);z-index:${o.z||'auto'}"><div class="scr" style="left:${b}px;top:${b}px;width:${sw}px;height:${sh}px;border-radius:${w*R-b}px;background:${bg}">
 ${st?`<img src="${DIR}${win}_${st}.png" style="width:${sw}px;top:${bar-f.cut*s}px">`:''}${o.inner||''}<div class="sb" style="height:${bar}px;padding:0 ${bar*1.1}px;font-size:${bar*.62}px;color:${fg};${st?`background:${bg}`:''}"><span>${o.t||TIME[st]||'08:11'}</span>${icons(fg,bar*.52)}</div>${fold}</div>${dot}</div>`};
const shot=(win,bg,...x)=>`<div class="shot" data-win="${win}" style="width:${SIZE[win][0]}px;height:${SIZE[win][1]}px;background:${bg}">${x.join('')}</div>`;
// Centred headline
const hc=(win,t,y,fs,o={})=>h(t,0,y,fs,{...o,css:`width:${SIZE[win][0]}px;text-align:center;${o.css||''}`});
module.exports={SIZE,card,pair,device,shot,hc,HOME,NIGHT,ROUTE};
