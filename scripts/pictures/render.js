// node render.js list.json outdir size : list = [[id, svgText], ...]
const fs=require('fs'),{Resvg}=require('@resvg/resvg-js');
const [,,list,out,size]=process.argv;fs.mkdirSync(out,{recursive:true});
let n=0,bad=[];
for(const [id,svg] of JSON.parse(fs.readFileSync(list))){
  const f=out+'/'+id.replace(/[^A-Za-z0-9_.-]/g,'_')+'.png';if(fs.existsSync(f))continue;
  try{const r=new Resvg(svg,{fitTo:{mode:'width',value:+size},font:{loadSystemFonts:true}});fs.writeFileSync(f,r.render().asPng());n++}catch(e){bad.push(id+': '+e)}
}
console.log('rendered',n,'bad',bad.slice(0,20));
