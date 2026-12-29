// Run with node, playwright-core and CHROME pointing at an installed headless Chromium.
// The Chinese labels use PingFang SC on macOS. Diagrams are built offline from HN assets
// and schematic symbols. The game loads only the resulting PNGs and the native BQ text.
const path = require('node:path');
const fs = require('node:fs');
const { chromium } = require('playwright-core');
const assets = path.resolve(__dirname, '../../src/main/resources/assets');
const book = JSON.parse(fs.readFileSync(path.join(assets, 'gtnh-hn/quests/chapter.json')));
const dir = path.join(assets, 'gtnh-hn/textures/quests');
const sprites = {};
const st = 'structureterminal/textures/', ae = 'aeorderoptimizer/textures/blocks/', v = 'aestoragevault/textures/blocks/';
for (const [key, file] of Object.entries({
  tool: st+'items/structure_terminal_logo', tape: st+'items/me_packing_tape',
  pack: st+'items/package', pattern: st+'items/integrated_pattern', gate: st+'blocks/projector_top',
  input: st+'blocks/wireless_cable_input', output: st+'blocks/wireless_cable_output',
  controller: v+'controller_overlay', link: v+'access_overlay', core: ae+'core',
  ...Object.fromEntries([16384,65536,262144,1048576].map((n,i)=>['cpu'+i,ae+'coprocessor/'+n+'_fit']))
})) sprites[key]='data:image/png;base64,'+fs.readFileSync(path.join(assets,file+'.png')).toString('base64');
const pages = Object.fromEntries(book.quests.flatMap(q =>
  [...q.description.matchAll(/\[img height=(\d+)\]gtnh-hn:textures\/quests\/(\w+)\.png\[\/img\]/g)]
    .map(m=>[m[2],Number(m[1])*2])));
(async () => {
  const browser = await chromium.launch({executablePath:process.env.CHROME, headless:true, args:['--disable-gpu','--disable-background-networking']});
  try {
    const p=await browser.newPage();
    p.on('console',m=>console.log(m.text()));
    await p.evaluate(async sprites => {
      window.art = {};
      await Promise.all(Object.entries(sprites).map(async ([k,src])=>{
        const im=new Image(); im.src=src; await im.decode(); window.art[k]=im;
      }));
    },sprites);
    await p.addScriptTag({path:path.join(__dirname,'diagrams.js')});
    for(const [name,h] of Object.entries({chapter:1760,...pages})){
      const png=await p.evaluate(args=>window.render(...args),[name,h,book]);
      fs.writeFileSync(path.join(dir,name+'.png'),Buffer.from(png.split(',')[1],'base64'));
    }
    console.log(Object.keys(pages).length+' illustrated tasks and one chapter map');
  } finally {await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
