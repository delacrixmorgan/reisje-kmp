const {L,C,ui,phone,h,hc,sp,logo,shot}=require('./lib.js');
const S='0 40px 80px rgba(0,0,0,.38)',S2='0 24px 50px rgba(0,0,0,.28)';
const badge=(t,x,y,d,bg,c,fs,r=0,z=9)=>`<div class="badge" style="left:${x}px;top:${y}px;width:${d}px;height:${d}px;background:${bg};color:${c};font-size:${fs}px;transform:rotate(${r}deg);z-index:${z};border:8px solid ${C.k}">${t}</div>`;
const tag=(t,x,y,fs,bg,c,r=0,z=9)=>`<div class="pill" style="left:${x}px;top:${y}px;font-size:${fs}px;background:${bg};color:${c};padding:${fs*.42}px ${fs*.75}px;transform:rotate(${r}deg);z-index:${z};box-shadow:${S2}">${t}</div>`;
const disc=(x,y,d,c)=>`<div class="a" style="left:${x}px;top:${y}px;width:${d}px;height:${d}px;border-radius:50%;background:${c}"></div>`;
const wall=(...w)=>(sw)=>`<div class="a" style="inset:0;background:linear-gradient(160deg,#ffe08a,#f9a35c 55%,#d95a2b)"></div>`+w.join('');
exports.shots=[
 shot(C.o, disc(-160,760,1400,'#ff8a4d'), L(hc('Know when<br>to leave',90,184), hc('Weet wanneer<br>je moet gaan',100,152)), phone('home',190,560,700,{r:-7}), ui('work',60,775,960,{r:4,sh:S,z:5}), tag(L('Live countdown','Live aftelling'),90,1690,58,C.y,C.k,-5)),
 shot(C.y, disc(-200,820,1480,'#ffdc5e'), L(hc('Your train on<br>your home screen',90,132), hc('Je trein op<br>je beginscherm',90,144)), phone(null,190,470,700,{r:6,bar:'transparent',inner:wall()}), ui('med',50,690,980,{r:-4,sh:S,z:5}), ui('air',70,1230,440,{r:5,sh:S,z:6}), ui('wknd',560,1290,440,{r:-3,sh:S,z:6})),
 shot(C.b, disc(-160,800,1400,'#1a6db3'), L(hc(`The right route<br>at the right time`,90,142,{c:C.w}), hc(`De juiste route,<br>precies op tijd`,90,142,{c:C.w})), phone('evening',190,500,700,{r:5,t:'17:01'}), ui('eve',60,640,940,{r:-4,sh:S,z:5}), ui('ontop',110,1440,860,{r:3,sh:S,z:6})),
 shot(C.g, disc(-160,800,1400,'#1c8a45'), hc(L(`See what’s<br>coming next`,`Zie wat er<br>hierna komt`),90,156,{c:C.w}), phone('route',190,500,700,{r:-6,bg:C.b,light:1}), ui('later',70,1040,940,{r:3,sh:S,z:5}), ui('rev',770,560,210,{r:8,z:7,sh:'0 0 0 12px '+C.b+','+S}), tag(L('Direct trains only','Alleen directe treinen'),60,1745,56,C.y,C.k,-4)),
 shot(C.p, disc(-160,700,1400,'#e9e4d8'), L(hc(`Save every trip<br>you take`,90,152), hc(`Bewaar al<br>je reisjes`,90,172)), ui('work',110,480,860,{r:-3,sh:S,z:2}), ui('r1',50,1210,940,{r:3,sh:S2,z:3}), ui('r2',90,1430,940,{r:-2,sh:S2,z:4}), ui('r3',40,1650,940,{r:2,sh:S2,z:5})),
 shot(C.k, disc(-160,760,1400,'#2f3231'), L(hc(`Nothing<br>but trains`,90,190,{c:C.w}), hc(`Alleen<br>maar treinen`,90,166,{c:C.w})), phone('night',200,560,680,{r:-5,bg:'#18191A',light:1,t:'21:35'}), badge(L('No<br>ads','Geen<br>reclame'),20,1190,330,C.y,C.k,L(92,74),-10), badge(L('No<br>account','Geen<br>account'),700,470,350,C.o,C.k,L(82,80),9), badge(L('No<br>tracking','Geen<br>tracking'),660,1470,380,C.g,C.w,84,6)),
];
exports.fg=`<div class="fg" style="background:${C.o}">${[disc(440,-90,760,'#ff8a4d'), L(h(`Know when<br>to leave`,90,170,84), h(`Weet wanneer<br>je moet gaan`,90,180,72)), ui('work',580,80,390,{r:4,sh:S,z:5})].join('')}</div>`;
Object.assign(exports,{badge,tag,disc,wall});
