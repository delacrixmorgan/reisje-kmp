const {L,C,ui,phone,h,hc,sp,logo,shot}=require('./lib.js');
const X=64,T=196;
exports.shots=[
 shot(C.y, L(h(`Your<br>next<br>train<br>is in`,X,110,250), h(`Je<br>volgende<br>trein<br>gaat over`,X,110,212,{css:'line-height:1.02'})), ui('work',-20,1105,1120)),
 shot(C.o, h(L(`Leave<br>the app<br>${sp(C.w,'closed.')}`,`Laat<br>de app<br>${sp(C.w,'dicht.')}`),X,110,232), ui('med',64,880,952), ui('air',64,1352,464), ui('wknd',552,1352,464)),
 shot(C.p, L(h(`${sp(C.b,'Mornings')}<br>to work.`,X,110,T), h(`${sp(C.b,'’s Ochtends')}<br>naar werk.`,X,124,172)), ui('work',X,480,952,{h:725}), L(h(`${sp(C.o,'Evenings')}<br>home.`,X,1020,T), h(`${sp(C.o,'’s Avonds')}<br>naar huis.`,X,1034,172)), ui('eve',X,1390,952,{h:725})),
 shot(C.g, L(h(`Missed<br>it?<br>${sp(C.y,'Next!')}`,X,110,262,{c:C.w}), h(`Net<br>gemist?<br>${sp(C.y,'Volgende!')}`,X,104,210,{c:C.w,css:'line-height:1.04'})), ui('later',64,1040,952)),
 shot('#18191A', L(h(`Late<br>night?<br>${sp(C.y,'Go now.')}`,X,110,250,{c:C.w}), h(`Laat<br>geworden?<br>${sp(C.y,'Ga nu.')}`,X,104,194,{c:C.w,css:'line-height:1.06'})), ui('dark',64,900,952)),
 shot(C.y, L(h(`No ads.<br>No account.<br>No tracking.<br>Just trains.`,X,110,172), h(`Geen reclame.<br>Geen account.<br>Geen tracking.<br>Alleen treinen.`,X,120,146)), logo(-60,960,1200,C.k,C.y,-8)),
];
exports.fg=`<div class="fg" style="background:${C.y}">${[L(h(`Your next<br>train is in`,90,142,104), h(`Je trein<br>gaat over`,90,146,102)), ui('work',570,78,400)].join('')}</div>`;
