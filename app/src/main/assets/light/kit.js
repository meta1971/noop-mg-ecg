// kit.js (0.155.0, LIGHT6): what the pages Twelve lights, The loop, P wave, Breath and beat, Strap and belt and The sea share. A NEW PAGE = one html of the same dozen lines, one row in LightPages.ALL, one builder.
// Kit.page({say, yaw, pitch, seg:[words], rng:[from,to], read, text(k), draw(t,k)}): builds the page (title, headline, picture, control row, words, "i" sheet) from window.MG and runs the picture.
//   say = what the picture is, for a screen reader | seg = a row of choices, k.seg | rng = a slider, k.val, k.play = nobody has touched it | read = room beside the slider | text(k) = {title, head, note} when a choice changes them
//   draw: k.g the engine, k.cam({...}) camera with the drag in it, k.lab(words, point, on, dx, dy, colour) a label, k.big(number, words), k.read(html), k.still = no motion wanted
// Touch: a sideways drag turns the picture, up and down scrolls the page. window.MGZ = the phone's text size (1 to 1.3).
const Kit=(()=>{
 const X=c=>[1,3,5].map(i=>Math.pow(parseInt(c.slice(i,i+2),16)/255,2.2)),C={GOLD:X('#F2B35B'),BLUE:X('#4DB8FF'),TEAL:X('#4EE3CB'),ROSE:X('#FF6F8C'),VIO:X('#9A9FF5'),WH:[.8,.86,.92]};
 const css=`:root{color-scheme:dark;--z:${Math.max(1,Math.min(1.3,window.MGZ||1))}}*{box-sizing:border-box;margin:0;-webkit-tap-highlight-color:transparent}html{height:100%;background:#07090C}
body{min-height:100%;background:#07090C;color:#F2F6FA;font:400 calc(15px*var(--z))/1.4 Outfit,system-ui,sans-serif;font-variant-numeric:tabular-nums;-webkit-font-smoothing:antialiased;overflow-x:hidden;-webkit-user-select:none;user-select:none}
#app{position:relative;max-width:430px;min-height:100vh;margin:0 auto;display:flex;flex-direction:column;padding-bottom:12px}
#top{padding:14px 60px 0 20px}#top p{font-size:calc(14px*var(--z));line-height:1.4;color:#98A5B3}#top h1{font-size:calc(25px*(var(--z)*.5 + .5));line-height:1.16;font-weight:300;margin-top:4px;letter-spacing:-.01em}
button{font:inherit;color:inherit;background:none;border:0;cursor:pointer;padding:0}button:focus-visible,input:focus-visible{outline:2px solid #2FA8F0;outline-offset:2px}
#i{position:absolute;z-index:4;top:2px;right:8px;width:48px;height:48px;display:grid;place-items:center}#i span{width:28px;height:28px;border:1px solid #3A4653;border-radius:50%;display:grid;place-items:center;font-size:14px;color:#C6D0DA}
#v{position:relative;flex:1 0 calc(300px + (var(--z) - 1)*200px);overflow:hidden}#v canvas{position:absolute;left:0;top:0;width:100%;height:100%;touch-action:pan-y;outline:0}
#b{position:absolute;z-index:2;left:20px;top:10px;pointer-events:none;text-shadow:0 0 8px #07090C}#b b{display:block;font-size:calc(50px*(var(--z)*.5 + .5));line-height:1;font-weight:200;letter-spacing:-.02em}#b span{font-size:calc(14px*var(--z));line-height:1.3;color:#B4BFCA;display:block;margin-top:4px;max-width:calc(200px*var(--z))}
.l{position:absolute;left:0;top:0;font-size:calc(13px*var(--z));line-height:16px;white-space:nowrap;color:#A9B6C3;pointer-events:none;text-shadow:0 0 5px #07090C,0 0 9px #07090C}.l.on{color:#fff}
#c{padding:0 20px;min-height:48px;display:flex;align-items:center;font-size:calc(14px*var(--z));color:#7F8C9A}#c input{flex:1;min-width:0;height:48px;margin:0;accent-color:#2FA8F0;touch-action:pan-y}#c #rd{margin-left:14px;white-space:nowrap;font-size:calc(15px*var(--z))}
.sg{display:flex;max-width:100%;border:1px solid #36414C;border-radius:24px;overflow-x:auto;scrollbar-width:none}.sg::-webkit-scrollbar{display:none}.sg button{flex:1 0 auto;padding:0 14px;height:46px;border-radius:23px;color:#A9B5C0;white-space:nowrap}.sg [aria-pressed=true]{background:#1B2733;color:#fff}
#n{padding:4px 20px 0;font-size:calc(14px*var(--z));line-height:1.42;color:#A9B5C0}
#sheet{position:fixed;left:0;right:0;top:0;bottom:0;z-index:9;background:#0008;opacity:0;visibility:hidden;transition:opacity .25s,visibility .25s;display:flex;align-items:flex-end;justify-content:center}#sheet.on{opacity:1;visibility:visible}
#sheet>div{width:100%;max-width:430px;max-height:86vh;overflow:auto;background:#10151B;border-top:1px solid #2A3440;border-radius:22px 22px 0 0;padding:22px 20px 28px;transform:translateY(24px);transition:transform .25s}#sheet.on>div{transform:none}
#sheet h2{font-size:20px;font-weight:400;margin-bottom:14px}#sheet dl{display:grid;grid-template-columns:calc(88px*var(--z)) 1fr;gap:10px 12px;font-size:calc(14px*var(--z));line-height:1.4}#sheet dt{color:#F2F6FA}#sheet dd{color:#A9B6C3}#x{margin-top:18px;width:100%;height:48px;border:1px solid #2F3A46;border-radius:24px;font-size:15px}
@media (prefers-reduced-motion:reduce){#sheet,#sheet>div{transition:none}}`;
 const $=i=>document.getElementById(i),el=(t,a,p)=>{const e=document.createElement(t);for(const k in a)k==='text'?e.textContent=a[k]:k==='html'?e.innerHTML=a[k]:e.setAttribute(k,a[k]);if(p)p.append(e);return e};
 const mv=v=>(v/1000).toFixed(2).replace('-','\u2212')+' mV',avg=(A,n)=>A[0].map((_,j)=>{let s=0;for(let i=0;i<n;i++)s+=A[i][j];return s/n});
 const page=s=>{
  el('style',{text:css},document.head);const app=el('main',{id:'app'},document.body);
  app.innerHTML='<div id="top"><p id="tt"></p><h1 id="h1"></h1></div><button id="i" aria-label="How to read this"><span>i</span></button><div id="v"><canvas id="cv" role="img" tabindex="0"></canvas><div id="b"><b></b><span></span></div></div><div id="c"></div><p id="n"></p><div id="sheet"><div><h2>How to read it</h2><dl id="dl"></dl><button id="x">Close</button></div></div>';
  const v=$('v'),cv=$('cv');cv.setAttribute('aria-label',s.say);MGX.sheet($('dl'));$('i').onclick=()=>$('sheet').classList.add('on');$('sheet').onclick=e=>{if(e.target.id==='sheet'||e.target.id==='x')$('sheet').classList.remove('on')};
  const k={seg:0,val:s.rng?s.rng[0]:0,play:true,auto:true,still:matchMedia('(prefers-reduced-motion:reduce)').matches,yaw:s.yaw||0,pitch:s.pitch||0,z:Math.max(1,Math.min(1.3,window.MGZ||1))};let vy=0,drag=null,T0=-1,li=0,kick=()=>{};const pool=[];
  const words=()=>{const q=s.text?s.text(k):MG;$('tt').textContent=q.title;$('h1').textContent=q.head;$('n').textContent=q.note};words();
  const c=$('c');
  if(s.seg&&s.seg.length>1){const d=el('div',{class:'sg'},c);s.seg.forEach((m,i)=>{const b=el('button',{text:m,'aria-pressed':i===0},d);b.onclick=()=>{k.seg=i;[...d.children].forEach((q,j)=>q.setAttribute('aria-pressed',j===i));k.play=true;T0=-1;words();kick()}})}
  if(s.rng){const r=el('input',{type:'range',id:'r',min:s.rng[0],max:s.rng[1],'aria-label':'Move through the data'},c);r.value=k.val;r.oninput=()=>{k.play=false;k.val=+r.value;kick();r.setAttribute('aria-valuetext',$('b').textContent)};if(s.seg&&s.seg.length>1)r.style.marginLeft='14px'}
  if(s.read)el('div',{id:'rd'},c);if(!c.children.length)c.textContent='Drag to turn';
  const g=k.g=Glow(cv,{bloom:.6,exposure:1.05,maxDpr:2});if(!g)return;
  const zoom=()=>{const{w,h}=g.size();return Math.max(1,(h/w)/1.15)*Math.max(1,1/((w/h)/.62)*.9)};
  k.cam=q=>{const s=Math.max(0,440-g.size().h);g.cam(Object.assign({},q,{yaw:q.yaw===undefined?k.yaw:q.yaw,pitch:k.pitch,dist:q.dist*zoom()*(1+s*.0012),y:(q.y||0)+s*.3}))}; // a low picture makes room for the number above it
  k.lab=(t,p,on,dx=0,dy=0,col)=>{let e=pool[li];if(!e){e=el('div',{class:'l'},v);pool.push(e)}li++;if(e.textContent!==t)e.textContent=t;const[a,b]=g.project(p),w=e.offsetWidth,W=g.size().w;e.className='l'+(on?' on':'');e.style.color=col||'';e.style.opacity=1;e.style.transform=`translate(${Math.max(6,Math.min(W-w-6,a-w/2+dx)).toFixed(1)}px,${(b-8+dy).toFixed(1)}px)`};
  k.big=(a,b)=>{const q=$('b').children;if(q[0].textContent!==a)q[0].textContent=a;if(q[1].textContent!==b)q[1].textContent=b};k.read=h=>{const r=$('rd');if(r&&r._h!==h){r._h=h;r.innerHTML=h}};k.slide=x=>{k.val=x;const r=$('r');if(r)r.value=x};
  k.sway=(t,f,a)=>k.still?0:Math.sin(t*f)*a;
  const f=now=>{if(T0<0)T0=now;li=0;if(!k.still)k.yaw+=vy;vy*=.93;s.draw(now-T0,k);for(let i=li;i<pool.length;i++)pool[i].style.opacity=0};
  cv.onpointerdown=e=>{drag=[e.clientX,k.yaw,e.clientX];k.auto=false;vy=0;cv.setPointerCapture(e.pointerId)};cv.onpointermove=e=>{if(!drag)return;k.yaw=drag[1]+(e.clientX-drag[0])*.0085;vy=(e.clientX-drag[2])*.004;drag[2]=e.clientX;kick()};cv.onpointerup=cv.onpointercancel=()=>drag=null;
  cv.onkeydown=e=>{const q={ArrowLeft:-.12,ArrowRight:.12}[e.key];if(q){k.auto=false;k.yaw+=q;kick()}};
  if(k.still){kick=()=>requestAnimationFrame(()=>g.once(f));kick();addEventListener('resize',kick);document.fonts.ready.then(kick)}else g.frame(f);
  window.__k={k,set:x=>{k.play=false;k.slide(x);kick()}}};
 return Object.assign({page,mv,avg},C)})();
// 0.155.0 LIGHTECG: Kit.tap(f): a short touch that did not turn the picture calls f(x, y, k) in picture pixels; the Enter key calls f(null, null, k). Kit.press(i) = the i-th choice, as if touched. Kit.clock(h) = "HH:MM" of an hour.
Kit.tap=f=>{const c=document.getElementById('cv');let d=null;c.addEventListener('pointerdown',e=>{d=[e.clientX,e.clientY,e.timeStamp]});c.addEventListener('pointercancel',()=>{d=null});c.addEventListener('pointerup',e=>{const q=d,r=c.getBoundingClientRect();d=null;if(q&&Math.hypot(e.clientX-q[0],e.clientY-q[1])<9&&e.timeStamp-q[2]<600&&window.__k)f(e.clientX-r.left,e.clientY-r.top,__k.k)});c.addEventListener('keydown',e=>{if(e.key==='Enter'&&window.__k)f(null,null,__k.k)})};
Kit.press=i=>{const b=document.querySelectorAll('.sg button')[i];if(b){b.click();b.scrollIntoView({inline:'center',block:'nearest'})}};
Kit.clock=h=>{const m=((Math.round(h*60)%1440)+1440)%1440;return String(m/60|0).padStart(2,'0')+':'+String(m%60).padStart(2,'0')};
