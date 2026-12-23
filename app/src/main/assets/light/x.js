// x.js: what the five light pages share. window.MG = the page's data (one JSON object, schema in LightData.java); window.MGL = the app (absent in a browser).
// MGX.clock(k) 'HH:MM' of slot k; MGX.fit(el,min) shrinks one line until it fits; MGX.sheet(dl) fills the "i" sheet; MGX.miss() the calm page when data is missing;
// MGX.ready() first picture drawn; MGX.fail(why) this phone cannot draw it (the app closes the page and opens the normal screen).
const MG=window.MG||{ok:false,title:'',miss:'Nothing to show yet.'};
const MGX={told:0,
 tell(f,a){if(this.told)return;this.told=1;try{if(window.MGL)MGL[f](String(a||''))}catch(e){}window.__mg=f},
 ready(){this.tell('ready')},
 fail(w){this.told=0;this.tell('fail',w)},
 go(w){try{if(window.MGL)MGL.go(w)}catch(e){}},
 clock(k){const s=MG.step||5;let m=MG.m0+Math.round(k*s);if(MG.dst&&k>=MG.dst[0])m+=MG.dst[1];m=((m%1440)+1440)%1440;return String(m/60|0).padStart(2,'0')+':'+String(m%60).padStart(2,'0')},
 fit(e,min){e.style.whiteSpace='nowrap';let s=parseFloat(getComputedStyle(e).fontSize);while(e.scrollWidth>e.clientWidth+1&&s>min){s-=.5;e.style.fontSize=s+'px'}if(e.scrollWidth>e.clientWidth+1)e.style.whiteSpace='normal'},
 sheet(dl){dl.textContent='';(MG.sheet||[]).forEach(r=>{const a=document.createElement('dt'),b=document.createElement('dd');a.textContent=r[0];b.textContent=r[1];dl.append(a,b)})},
 miss(){const b=document.body;b.innerHTML='<div style="position:fixed;inset:0;background:#07090c;color:#f2f6fa;font:300 27px/1.2 Outfit,sans-serif;padding:26px 24px"><p style="font-size:14px;font-weight:400;color:#93a0ae;margin:0 0 8px"></p><h1 style="all:unset;display:block"></h1><p style="font-size:16px;font-weight:400;line-height:1.5;color:#b4bfca;margin:18px 0 0;max-width:340px"></p></div>';
  const p=b.querySelectorAll('p');p[0].textContent=MG.title||'';b.querySelector('h1').textContent=MG.head||'Not enough yet';p[1].textContent=MG.miss||'';this.ready()},
 run(f){if(!MG.ok)return this.miss();try{f()}catch(e){this.fail(String(e&&e.message||e));throw e}}};
addEventListener('error',e=>MGX.fail(e.message));
