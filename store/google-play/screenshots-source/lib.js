const F='../../../shared/src/commonMain/composeResources/font/figtree_';
// L(english, dutch): `node render.js a b c --lang nl` picks Dutch text, sizes and captures
const NL=process.env.SHOT_LANG==='nl',L=(en,nl)=>NL?nl:en;
const SH=NL?'screens/nl/':'screens/';
const C={o:'#F26522',y:'#FFC80B',g:'#00712A',b:'#005599',k:'#202221',p:'#F5F3EE',w:'#fff'};
const css=`@font-face{font-family:Fig;font-weight:800;src:url(${F}extrabold.ttf)}@font-face{font-family:Fig;font-weight:700;src:url(${F}bold.ttf)}@font-face{font-family:Fig;font-weight:600;src:url(${F}semibold.ttf)}@font-face{font-family:Fig;font-weight:500;src:url(${F}medium.ttf)}
*{box-sizing:border-box;margin:0;padding:0}body{font-family:Fig;font-weight:800;background:#999;color:${C.k}}
.shot{width:1080px;height:1920px;position:relative;overflow:hidden;margin-bottom:20px}.fg{width:1024px;height:500px;position:relative;overflow:hidden}
.a{position:absolute}.h{position:absolute;letter-spacing:-.045em;line-height:.9;white-space:nowrap;word-spacing:.05em}
.crop{position:absolute;overflow:hidden}.crop img{position:absolute;max-width:none}
.phone{position:absolute;background:#0e0f0f;box-shadow:0 0 0 3px #4a4d4b,0 50px 90px rgba(0,0,0,.35)}.scr{position:absolute;overflow:hidden}.scr img{position:absolute;left:0}
.sb{position:absolute;left:0;right:0;top:0;display:flex;align-items:center;justify-content:space-between;font-weight:700;z-index:2}
.badge{position:absolute;border-radius:50%;display:flex;align-items:center;justify-content:center;text-align:center;line-height:1;letter-spacing:-.03em}
.pill{position:absolute;border-radius:999px;white-space:nowrap;letter-spacing:-.02em}`;
// UI pieces, px in the 1620-wide captures: [file,x,y,w,h,r]
const U={work:['home',63,308,1494,1286,110],eve:['evening',63,308,1494,1286,110],dark:['night',63,308,1494,2160,0],
 med:['addwidget_m',94,623,1433,669,95],sm:['addwidget_s',476,623,669,669,95],medhome:['wm_home',94,623,1433,669,95],
 air:['w_air',476,623,669,669,95],wknd:['w_wknd',476,623,669,669,95],hom:['w_home',476,623,669,669,95],
 r1:['home',63,1783,1494,303,79],r2:['home',63,2125,1494,303,79],r3:['home',63,2467,1494,303,79],
 later:['route',63,1286,1494,1041,79],ontop:['edit',63,1555,1494,717,79],head:['route',0,0,1620,1096,0],rev:['route',1163,104,173,173,87]};
const ui=(k,x,y,w,o={})=>{const [f,ux,uy,uw,uh,r]=U[k],s=w/uw,h=(o.h||uh)*s;return `<div class="crop" style="left:${x}px;top:${y}px;width:${w}px;height:${h}px;border-radius:${r*s}px;transform:rotate(${o.r||0}deg);box-shadow:${o.sh||'none'};z-index:${o.z||'auto'};${o.css||''}"><img src="${SH}${f}.png" style="width:${1620*s}px;left:${-ux*s}px;top:${-uy*s}px"></div>`};
const icons=(c,h)=>`<svg height="${h}" viewBox="0 0 64 24" fill="${c}"><path d="M14 21 1 7a20 20 0 0 1 26 0z"/><rect x="40" y="3" width="13" height="19" rx="3"/><rect x="43.5" y="0" width="6" height="5" rx="1.5"/></svg>`;
// phone: screen shows `file` below a clean status strip
const phone=(file,x,y,w,o={})=>{const b=w*.026,sw=w-2*b,s=sw/1620,sh=o.h||sw*2.17,bar=sw*.09,fg=o.light?'#fff':C.k;
 return `<div class="phone" style="left:${x}px;top:${y}px;width:${w}px;height:${sh+2*b}px;border-radius:${w*.125}px;transform:rotate(${o.r||0}deg);z-index:${o.z||'auto'}"><div class="scr" style="left:${b}px;top:${b}px;width:${sw}px;height:${sh}px;border-radius:${w*.1}px;background:${o.bg||C.p}">
 <div class="sb" style="height:${bar}px;padding:0 ${sw*.075}px;font-size:${sw*.038}px;color:${fg};background:${o.bar||o.bg||C.p}"><span>${o.t||'08:11'}</span>${icons(fg,sw*.032)}</div><div class="a" style="z-index:3;left:50%;top:${bar*.25}px;width:${sw*.046}px;height:${sw*.046}px;margin-left:${-sw*.023}px;border-radius:50%;background:#000"></div>
 ${file?`<div class="a" style="top:${bar}px;left:0;right:0;bottom:0;overflow:hidden"><img src="${SH}${file}.png" style="width:${sw}px;top:${-(o.cut||74)*s}px"></div>`:''}${o.inner?o.inner(sw,sh):''}</div></div>`};
const h=(t,x,y,fs,o={})=>`<div class="h" style="left:${x}px;top:${y}px;font-size:${fs}px;color:${o.c||C.k};${o.css||''}">${t}</div>`;
const hc=(t,y,fs,o={})=>h(t,0,y,fs,{...o,css:'width:1080px;text-align:center;'+(o.css||'')});
const sp=(c,t)=>`<span style="color:${c}">${t}</span>`;
const logo=(x,y,s,bg=C.y,fg=C.k,r=0)=>`<svg class="a" style="left:${x}px;top:${y}px;transform:rotate(${r}deg)" width="${s}" height="${s}" viewBox="0 0 24 24"><rect width="24" height="24" rx="7" fill="${bg}"/><path d="M4.78 12H18.66M12.8 6.14L18.66 12L12.8 17.86" fill="none" stroke="${fg}" stroke-width="2.91" stroke-linecap="round" stroke-linejoin="round"/></svg>`;
const shot=(bg,...x)=>`<div class="shot" style="background:${bg}">${x.join('')}</div>`;
const page=(shots)=>`<!doctype html><meta charset=utf8><style>${css}</style>${shots.join('')}`;
module.exports={L,C,ui,phone,h,hc,sp,logo,shot,page,U};
