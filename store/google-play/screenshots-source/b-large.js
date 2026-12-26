const {L,C,ui,h}=require('./lib.js');const {card,device,shot,hc}=require('./large.js');const {badge,tag,disc,wall}=require('./b.js');
const S='0 40px 80px rgba(0,0,0,.38)',S2='0 24px 50px rgba(0,0,0,.28)';
const live=L('Live countdown','Live aftelling'),direct=L('Direct trains only','Alleen directe treinen');
const badges=(a,b,c)=>badge(L('No<br>ads','Geen<br>reclame'),a[0],a[1],a[2],C.y,C.k,a[2]*L(.28,.225),-10)+badge(L('No<br>account','Geen<br>account'),b[0],b[1],b[2],C.o,C.k,b[2]*.232,9)+badge(L('No<br>tracking','Geen<br>tracking'),c[0],c[1],c[2],C.g,C.w,c[2]*.221,6);
const time=L('The right route<br>at the right time','De juiste route,<br>precies op tijd'),rev=(x,y,w)=>ui('rev',x,y,w,{r:8,z:7,sh:`0 0 0 ${w*.055}px ${C.b},${S}`});
exports.foldable=[
 shot('sq',C.o,disc(-160,330,1400,'#ff8a4d'),hc('sq',L('Know when<br>to leave','Weet wanneer<br>je moet gaan'),64,L(152,136)),device('sq','home',215,400,840,{r:-4}),card('sq','home','hero',22,480,610,{r:3,sh:S,z:5}),tag(live,672,950,42,C.y,C.k,-4)),
 shot('sq',C.y,disc(-200,360,1480,'#ffdc5e'),hc('sq',L('Your train on<br>your home screen','Je trein op<br>je beginscherm'),64,L(126,138)),device('sq',null,130,390,820,{r:5,inner:wall()()}),ui('med',40,430,700,{r:-4,sh:S,z:5}),ui('air',310,745,310,{r:4,sh:S,z:6}),ui('wknd',715,690,330,{r:-3,sh:S,z:6})),
 shot('wide',C.b,disc(120,340,1200,'#1a6db3'),hc('wide',time,60,140,{c:C.w}),device('wide','evening',270,390,1060,{r:4}),card('wide','evening','hero',46,480,700,{r:-3,sh:S,z:5}),ui('ontop',790,690,600,{r:3,sh:S,z:6})),
 shot('wide',C.g,disc(120,340,1200,'#1c8a45'),hc('wide',L('See what’s<br>coming next','Zie wat er<br>hierna komt'),60,148,{c:C.w}),device('wide','route',150,400,1060,{r:-4}),card('wide','route','list',690,520,710,{r:3,sh:S,z:5}),rev(520,400,150),tag(direct,80,945,52,C.y,C.k,-4)),
 shot('out',C.p,disc(-160,620,1400,'#e9e4d8'),hc('out',L('Save every trip<br>you take','Bewaar al<br>je reisjes'),L(84,72),L(150,152)),card('out','home','hero',150,400,780,{r:-3,sh:S,z:2}),ui('r1',50,1085,940,{r:2,sh:S2,z:3}),ui('r2',90,1290,940,{r:-2,sh:S2,z:4}),ui('r3',40,1490,940,{r:2,sh:S2,z:5})),
 shot('out',C.k,disc(-160,660,1400,'#2f3231'),hc('out',L('Nothing<br>but trains','Alleen<br>maar treinen'),84,L(186,166),{c:C.w}),device('out','night',165,520,770,{r:-5}),badges([14,1080,310],[715,440,330],[690,1330,350])),
];
exports.tablet=[
 shot('tab',C.o,disc(260,300,1400,'#ff8a4d'),hc('tab',L('Know when to leave','Weet wanneer je moet gaan'),70,L(190,138)),device('tab','home',420,330,1360,{r:-3}),card('tab','home','hero',60,430,940,{r:3,sh:S,z:5}),tag(live,1350,900,58,C.y,C.k,-4)),
 shot('tab',C.y,disc(260,300,1400,'#ffdc5e'),hc('tab',L('Your train on your home screen','Je trein op je beginscherm'),80,L(120,136)),device('tab',null,300,290,1320,{r:3,inner:wall()()}),ui('med',110,370,930,{r:-3,sh:S,z:5}),ui('air',1010,660,380,{r:4,sh:S,z:7}),ui('wknd',1410,420,390,{r:-3,sh:S,z:6})),
 shot('tab',C.b,disc(260,300,1400,'#1a6db3'),hc('tab',time,52,136,{c:C.w}),device('tab','evening',430,370,1320,{r:3}),card('tab','evening','hero',70,450,930,{r:-3,sh:S,z:5}),ui('ontop',1130,630,700,{r:3,sh:S,z:6})),
 shot('tab',C.g,disc(260,300,1400,'#1c8a45'),hc('tab',L('See what’s coming next','Zie wat er hierna komt'),74,L(166,166),{c:C.w}),device('tab','route',190,330,1320,{r:-3}),card('tab','route','list',890,480,960,{r:3,sh:S,z:5}),rev(690,296,160),tag(direct,130,910,62,C.y,C.k,-4)),
 shot('tab',C.p,disc(260,240,1400,'#e9e4d8'),hc('tab',L('Save every trip you take','Bewaar al je reisjes'),80,L(160,186)),card('tab','home','hero',60,430,860,{r:-3,sh:S,z:2}),card('tab','home','r1',950,400,890,{r:2,sh:S2,z:3}),card('tab','home','r2',985,590,890,{r:-2,sh:S2,z:4}),card('tab','home','r3',945,780,890,{r:2,sh:S2,z:5})),
 shot('tab',C.k,disc(260,260,1400,'#2f3231'),hc('tab',L('Nothing but trains','Alleen maar treinen'),70,L(190,184),{c:C.w}),device('tab','night',310,340,1300,{r:-3}),badges([80,640,340],[1520,280,350],[1420,690,370])),
];
