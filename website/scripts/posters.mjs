// Stills of the live scene: first paint, fallback without 3D, and the picture shown when the link is shared.
import {execFileSync} from 'node:child_process';
import {rm} from 'node:fs/promises';
import {open} from './browser.mjs';

const out = import.meta.dirname + '/../src/img/', bare = 'header{visibility:hidden!important}#act,#hot{display:none!important}*{transition:none!important}';
const shot = async (name, width, height, born, scale = 1) => {
  const b = await open({width, height, deviceScaleFactor: scale}), png = out + name + '.png';
  await b.page.addStyleTag({content: bare}); if (born) { await b.page.waitForFunction(() => __haho.haho); await b.page.evaluate(() => __haho.birth()); await b.run(70); } else await b.run(2);
  await b.snap({path: png}); await b.close();
  execFileSync('ffmpeg', ['-y', '-loglevel', 'error', '-i', png, ...(name === 'share' ? ['-q:v', '4', out + name + '.jpg'] : ['-quality', '80', out + name + '.webp'])]); await rm(png);
};
await Promise.all([shot('start-wide', 1600, 1000), shot('start-tall', 780, 1560)]);
await Promise.all([shot('start-low', 844, 390, false, 2), shot('flat-low', 844, 390, true, 2)]); // phones held sideways
await Promise.all([shot('flat-wide', 1600, 1000, true), shot('flat-tall', 780, 1560, true), shot('share', 1200, 630, true)]);
