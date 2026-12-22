const {L,C,ui,h,sp,logo}=require('./lib.js');const {card,pair,shot,HOME,NIGHT,ROUTE}=require('./large.js');
const X=64;
const next=(win,y,fs,py,pw)=>shot(win,C.y,h(win==='sq'?L('Your next<br>train is in','Je volgende<br>trein gaat over'):L('Your next<br>train is in','Je volgende<br>trein gaat over'),X,y,fs),pair(win,'home',X,py,pw,HOME));
const none=L('No ads.<br>No account.<br>No tracking.<br>Just trains.','Geen reclame.<br>Geen account.<br>Geen tracking.<br>Alleen treinen.');
const missed=(win,fs,py,pw)=>shot(win,C.g,h(`${L('Missed it?','Net gemist?')}<br>${sp(C.y,L('Next!','Volgende!'))}`,X,76,fs,{c:C.w}),pair(win,'route',X,py,pw,ROUTE));
const closed=`${L('Leave<br>the app','Laat<br>de app')}<br>${sp(C.w,L('closed.','dicht.'))}`;
const days=(win,w,x2,y,fe,fd,cy)=>shot(win,C.p,h(L(`${sp(C.b,'Mornings')}<br>to work.`,`${sp(C.b,'’s Ochtends')}<br>naar werk.`),X,y,L(fe,fd)),card(win,'home','hero',X,cy,w),h(L(`${sp(C.o,'Evenings')}<br>home.`,`${sp(C.o,'’s Avonds')}<br>naar huis.`),x2,y,L(fe,fd)),card(win,'evening','hero',x2,cy,w));
exports.foldable=[
 next('sq',90,L(210,148),580,952),
 shot('sq',C.o,h(closed,X,84,L(158,164)),ui('air',636,84,380),ui('med',X,560,952)),
 days('wide',640,736,90,L(142,120),118,470),
 missed('wide',L(236,220),548,1312),
 shot('out','#18191A',h(L(`Late<br>night?<br>${sp(C.y,'Go now.')}`,`Laat<br>geworden?<br>${sp(C.y,'Ga nu.')}`),X,100,L(236,188),{c:C.w}),card('out','night','night',X,L(810,690),952)),
 shot('out',C.y,h(none,X,110,L(172,146)),logo(-60,860,1200,C.k,C.y,-8)),
];
exports.tablet=[
 next('tab',76,L(224,210),530,1792),
 shot('tab',C.o,h(closed,96,L(190,190),L(250,250)),ui('med',980,130,860),ui('air',980,555,418),ui('wknd',1422,555,418)),
 days('tab',876,980,96,190,162,480),
 missed('tab',236,552,1792),
 shot('tab','#18191A',h(L(`Late night?<br>${sp(C.y,'Go now.')}`,`Laat geworden?<br>${sp(C.y,'Ga nu.')}`),X,76,L(230,210),{c:C.w}),pair('tab','night',X,540,1792,NIGHT)),
 shot('tab',C.y,h(none,96,L(176,196),L(196,170)),logo(1240,170,1130,C.k,C.y,-8)),
];
