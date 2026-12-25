// node docs/promo/carousel/render.mjs  ->  haho-karusel-1.png … 7.png (1080×1350)
import {createRequire} from 'module';import {fileURLToPath} from 'url';import path from 'path';
const {chromium}=createRequire(import.meta.url)('playwright');
const dir=path.dirname(fileURLToPath(import.meta.url));
const b=await chromium.launch(),p=await b.newPage({viewport:{width:7560,height:1350}});
await p.goto('file://'+dir+'/carousel.html',{waitUntil:'networkidle'});await p.evaluate(()=>document.fonts.ready);
for(let i=0;i<7;i++)await p.screenshot({path:`${dir}/haho-karusel-${i+1}.png`,clip:{x:i*1080,y:0,width:1080,height:1350}});
await b.close();
