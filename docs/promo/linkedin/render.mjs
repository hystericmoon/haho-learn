// node docs/promo/linkedin/render.mjs  ->  haho-learn-linkedin.pdf (7 pages, 1080×1352)
import {createRequire} from 'module';import {fileURLToPath} from 'url';import path from 'path';
const {chromium}=createRequire(import.meta.url)('playwright');
const dir=path.dirname(fileURLToPath(import.meta.url));
const b=await chromium.launch(),p=await b.newPage({viewport:{width:1080,height:1352}});
await p.goto('file://'+dir+'/linkedin.html',{waitUntil:'networkidle'});await p.evaluate(()=>document.fonts.ready);
await p.pdf({path:dir+'/haho-learn-linkedin.pdf',width:'1080px',height:'1352px',printBackground:true,preferCSSPageSize:true,tagged:true});
await b.close();
