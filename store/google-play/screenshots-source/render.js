// node render.js a b c [--lang nl]  ->  out/<en|nl>/<proposal>/
const {chromium}=require('playwright');const fs=require('fs');
const args=process.argv.slice(2),li=args.indexOf('--lang'),lang=li<0?'en':args.splice(li,2)[1];process.env.SHOT_LANG=lang;const O='out/'+lang+'/';
(async()=>{const b=await chromium.launch({executablePath:process.env.HOME+'/Library/Caches/ms-playwright/chromium_headless_shell-1255/chrome-headless-shell-mac-arm64/chrome-headless-shell'});
await Promise.all(args.map(async n=>{const {shots,fg}=require('./'+n+'.js');const {page}=require('./lib.js');fs.writeFileSync(lang+'-'+n+'.html',page([...shots,...(fg?[fg]:[])]));fs.mkdirSync(O+n,{recursive:true});
const p=await b.newPage({viewport:{width:1080,height:1920}});await p.goto('file://'+process.cwd()+'/'+lang+'-'+n+'.html');await p.evaluate(()=>document.fonts.ready);
const e=await p.$$('.shot');for(let i=0;i<e.length;i++)await e[i].screenshot({path:`${O}${n}/${i+1}.png`});const f=await p.$('.fg');if(f)await f.screenshot({path:`${O}${n}/feature.png`});
const s=await b.newPage({viewport:{width:e.length*350+20,height:640}});fs.writeFileSync(lang+'-'+n+'_s.html','<body style="margin:0;padding:10px;display:flex;gap:14px;background:#e3e3e3">'+e.map((_,i)=>`<img style="width:336px;border-radius:26px" src="${O}${n}/${i+1}.png?${Date.now()}">`).join(''));await s.goto('file://'+process.cwd()+'/'+lang+'-'+n+'_s.html');await s.screenshot({path:`${O}${n}/overview.png`})}));await b.close()})()
