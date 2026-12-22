// node render-large.js a b c [--lang nl]  ->  ../<en-GB|nl-NL>/graphics/<style>/<foldable|tablet>/1.png … and overview.png
const {chromium}=require('playwright');const fs=require('fs');
const args=process.argv.slice(2),li=args.indexOf('--lang'),lang=li<0?'en':args.splice(li,2)[1];process.env.SHOT_LANG=lang;
const DIR={a:'a-big-type',b:'b-pop-out',c:'c-character'};
(async()=>{const {page}=require('./lib.js'),{SIZE}=require('./large.js');
const b=await chromium.launch({executablePath:process.env.HOME+'/Library/Caches/ms-playwright/chromium_headless_shell-1255/chrome-headless-shell-mac-arm64/chrome-headless-shell'});
const open=async(name,html,opt)=>{fs.writeFileSync(name,html);const p=await b.newPage(opt);await p.goto('file://'+process.cwd()+'/'+name);await p.evaluate(()=>document.fonts.ready);fs.unlinkSync(name);return p};
await Promise.all(args.flatMap(n=>['foldable','tablet'].map(async kind=>{const O=`../${{en:'en-GB',nl:'nl-NL'}[lang]}/graphics/${DIR[n]}/${kind}/`,id=`_${lang}-${n}-${kind}`;fs.mkdirSync(O,{recursive:true});
 const shots=require(`./${n}-large.js`)[kind],size=[];
 for(let i=0;i<shots.length;i++){const [w,h,s]=SIZE[shots[i].match(/data-win="(\w+)"/)[1]];size.push([w,h]);
  const p=await open(`${id}${i}.html`,page([shots[i]]),{viewport:{width:w,height:h},deviceScaleFactor:s});await p.screenshot({path:`${O}${i+1}.png`});
  // Notes: broken images, and headlines or labels that leave the image or touch the app's UI
  for(const m of await p.evaluate(([w,h])=>{const out=[],box=(e)=>{const r=document.createRange();r.selectNodeContents(e);return [...r.getClientRects()]};for(const i of document.images)if(!i.naturalWidth)out.push('missing '+i.src);
   const ui=[...document.querySelectorAll('.crop,.phone')].map(e=>e.getBoundingClientRect());for(const e of [...document.querySelectorAll('.h,.pill,.badge,.a')].filter(e=>e.innerText&&!e.closest('.phone')))for(const r of box(e)){if(r.left<20||r.right>w-20||r.top<10||r.bottom>h)out.push(`off edge: ${e.innerText.replace(/\n/g,' ')} ${Math.round(r.left)}-${Math.round(r.right)}`);
    if(e.className==='h'&&ui.some(u=>r.left<u.right&&r.right>u.left&&r.top+r.height*.2<u.bottom&&r.bottom-r.height*.2>u.top))out.push('touches UI: '+e.innerText.replace(/\n/g,' '))}return [...new Set(out)]},[w,h]))console.log(`${lang} ${n} ${kind} ${i+1}: ${m}`);await p.close()}
 const H=400,s=await open(id+'_s.html','<body style="margin:0;padding:10px;display:flex;gap:14px;background:#e3e3e3">'+size.map((_,i)=>`<img style="height:${H}px;border-radius:18px" src="${O}${i+1}.png?${Date.now()}">`).join(''),{viewport:{width:Math.round(size.reduce((a,[w,h])=>a+w*H/h+14,6)),height:H+20}});await s.screenshot({path:O+'overview.png'})})));
await b.close()})().catch(e=>{console.error(e);process.exit(1)})
