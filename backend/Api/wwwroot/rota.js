'use strict'
const $=s=>document.querySelector(s)
const app=$('#app'), modal=$('#modal')
const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))
const num=v=>v.toLocaleString('tr-TR')
const tl=v=>(v/100).toLocaleString('tr-TR',{minimumFractionDigits:2,maximumFractionDigits:2})+' TL'
const km=v=>num(v/1000)+' km'
const date=(v,time=false)=>new Date(v).toLocaleString('tr-TR',{day:'numeric',month:'short',year:time?undefined:'numeric',timeZone:'Europe/Istanbul',...(time?{hour:'2-digit',minute:'2-digit'}:{})})
const art=e=>({running:'lake',cycling:'book',walking:'forest'})[e.sport]+'.svg'
const initials=n=>n.split(' ').slice(0,2).map(s=>s[0]).join('').toLocaleUpperCase('tr')
const paths={
 grid:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
 calendar:'M5 5H19Q21 5 21 7V19Q21 21 19 21H5Q3 21 3 19V7Q3 5 5 5M3 10H21M8 3V7M16 3V7M8 14h1m4 0h1m-6 3h1',
 heart:'M12 21L3.9 13A5.8 5.8 0 0 1 12 4.8A5.8 5.8 0 0 1 20.1 13Z',
 handshake:'M2 7l4-3 4 2h4l4-2 4 3-2 8-3 1M3.5 14L9 19l3 1 6-6-5-5-3 3c-2 2-4 0-3-2l4-4M10 17l2 2m1-4 2 2m1-5 2 2',
 wallet:'M20 8V6H5a2 2 0 0 1 0-4h13v4M3 4v14q0 2 2 2h15v-5M21 10h-5a2.5 2.5 0 0 0 0 5h5Z',
 people:'M16 21v-2a5 5 0 0 0-5-5H7a5 5 0 0 0-5 5v2M13 7a4 4 0 1 0-8 0a4 4 0 1 0 8 0M16 3a4 4 0 0 1 0 8m2 4q4 1 4 6',
 pie:'M10 3A9 9 0 1 0 21 14H10ZM14 2v8h8a9 9 0 0 0-8-8Z',
 leaf:'M20 3C17 6 4 2 4 13a7 7 0 0 0 7 7C22 20 20 7 20 3ZM2 22 14 10',
 up:'M5 19 19 5M6 5H19V18',arrow:'M3 12H21M14 5l7 7-7 7',down:'M6 9l6 6 6-6',right:'M9 6l6 6-6 6',
 plus:'M5 12H19M12 5V19',close:'M5 5l14 14M5 19 19 5',menu:'M3 5h18M3 12h18M3 19h18',
 check:'M3 12l6 6L21 5',clock:'M22 12a10 10 0 1 1-20 0a10 10 0 1 1 20 0M12 6v6l4 2',
 flag:'M5 22V4q4-3 8 0t7 0v10q-3 3-7 0t-8 0',settings:'M3 7H9m4 0h8M3 17h10m4 0h4M9 5h4v4H9zM13 15h4v4h-4z',
 bell:'M18 8a6 6 0 0 0-12 0q0 6-3 9h18q-3-3-3-9m-8 12q2 3 4 0',
 site:'M3 21h18M5 21V4q0-2 2-2h8v19m0-13h4v13M9 7h2M9 11h2m-2 4h2',
 pin:'M12 22Q4 14 4 9a8 8 0 1 1 16 0q0 5-8 13ZM9 9a3 3 0 1 0 6 0a3 3 0 1 0-6 0',
 refresh:'M20 10A8 8 0 0 0 6 6L3 9m0-6v6h6m-5 5a8 8 0 0 0 14 4l3-3m0 6v-6h-6',
 route:'M4 18L10 6L15 16L21 4M15 4H21V10',send:'M3 10L21 3L14 21L11 13Z M11 13L21 3',
 chart:'M3 19h18M6 15v-4M12 15V5M18 15V8',back:'M21 12H3m7-7-7 7 7 7',
 home:'M3 10L12 3L21 10V21H15V14H9V21H3Z',bank:'M2 9L12 3L22 9ZM5 12V18M12 12V18M19 12V18M2 21H22',
 help:'M22 12a10 10 0 1 1-20 0a10 10 0 1 1 20 0M9 9a3 3 0 1 1 5 2q-2 1-2 3m0 3h.01'
}
function icon(k){return `<svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="${paths[k]}"/></svg>`}
function btn(action,label,cls='',glyph=''){return `<button type="button" data-do="${esc(action)}" class="${cls}">${glyph?icon(glyph):''}${label}</button>`}
const badge=(text,cl='')=>`<span class="tag ${cl}">${text}</span>`
const status=s=>badge(({pending:'Bekliyor',accepted:'Kabul edildi',declined:'Reddedildi'})[s],s)
const stampIcon=(k,tone='')=>`<span class="stamp ${tone}">${icon(k)}</span>`
const money=v=>tl(v).replace(' TL',' <small>TL</small>')
const blank=(msg,act='')=>`<div class="empty">${icon('leaf')}<strong>${msg}</strong>${act}</div>`
const meter=(a,b)=>`<progress aria-label="Kullanım" max="${b||1}" value="${a}"></progress>`
const percentage=(a,b)=>b?'%'+num(Math.round(1000*a/b)/10):'Sponsor bekleniyor'
const wordmark=src=>`<span class="logo"><img src="${src}" alt="">MoveFor</span>`
const logo=wordmark('mark.svg?v=2')
const query=new URLSearchParams(location.search)
let actor=byId(query.get('as'))||users[2], page='home', detail='', days=7, filter='', selected='', index=0, failNext=false
let ngo,firm,mobile,mine,offers,donations,focusBefore,timer,prevScroll=0
function save(){try{localStorage.setItem(localKey,JSON.stringify(db))}catch{}}
try{ db=JSON.parse(localStorage.getItem(localKey)) }catch{}
if(!db||!demoScenes[db.scene]){reset('show');save()}
function scope(){
  assignPoints()
  ngo=actor.role==='ngo';firm=actor.role==='company';mobile=actor.role==='user'
  mine=db.events.filter(e=>!ngo||e.ngoId===actor.id)
  offers=db.requests.filter(r=>ngo?mine.some(e=>e.id===r.eventId):r.companyId===actor.id)
  donations=db.donations.filter(d=>mine.some(e=>e.id===d.eventId)&&(!mobile||d.userId===actor.id))
  index=Math.min(index,Math.max(0,mine.length-1))
}
const menu=()=>mobile?[['home','home','Bugün'],['events','flag','Etkinlikler'],['history','clock','Geçmiş'],['inbox','bell','Sonuçlar']]:
 ngo?[['home','grid','Genel bakış'],['events','calendar','Etkinlikler'],['offers','handshake','Sponsorluklar'],['gifts','heart','Bağışlar'],['periods','wallet','Dönemler']]:
 [['home','grid','Genel bakış'],['offers','handshake','STK teklifleri'],['events','calendar','Etkinlikler'],['periods','wallet','Dönemler'],['report','pie','Araştırma']]
function nav(){
  const pending=offers.filter(o=>o.status==='pending').length
  return menu().map(([id,k,t])=>btn('go:'+id,t+(id==='offers'&&pending?`<i>${pending}</i>`:''),page===id||page==='create'&&id==='events'?'active':'',k)).join('')
}
function shell(body){
 const actions=ngo?btn('go:create','Etkinlik oluştur','primary','plus'):btn('go:events','Etkinlikleri keşfet','primary','flag')
 const title=detail?esc(event(detail).title):page==='create'?'Etkinlik oluştur':menu().find(m=>m[0]===page)[2]
 return `<aside id="rail">
 <div class="brand">${wordmark('mark-inverse.svg')}${btn('menu',icon('close'),'bare hideWide')}</div>
 <div class="org">${stampIcon(ngo?'leaf':'site')}<div><strong>${esc(actor.name)}</strong><small>${ngo?'STK paneli':'Firma paneli'}</small></div></div>
 <div class="eyebrow">Yönetim</div><nav>${nav()}</nav>
 <div class="railFoot">${btn('help','Yardım','', 'help') }${btn('demo','Demo ayarları','', 'settings')}</div>
 <div class="contours"></div></aside>
 <div class="desk">
 <header class="top"><div class="row">${btn('menu',icon('menu'),'bare hideWide')}${logo}<span class="crumb">${ngo?'STK':'Firma'} paneli</span>${icon('right')}<b>${detail?'Etkinlik detayı':title}</b></div>
 <div class="row">${btn('demo','Demo','demobtn')}${btn('feed',icon('bell')+(offers.some(r=>r.status==='pending')?'<i></i>':''),'bare bell')}
 ${btn('account',`<span class="avatar">${initials(actor.name)}</span>${icon('down')}`,'bare switch')}</div></header>
 <main><div class="heading"><div>${detail||page==='create'?btn('go:events','Etkinlikler','link','back'):''}<h1>${title}</h1>${page==='home'&&!detail?'<p>15 Haziran 2026, Pazartesi</p>':''}</div>
 ${page==='home'||(ngo&&page==='events'&&!detail)?actions:ngo&&page==='offers'?btn('request','Teklif oluştur','primary','plus'):''}</div>${body}</main></div>`
}
function kpi(iconName,tone,title,v){
 return `<article class="kpi"><div class="row">${stampIcon(iconName,tone)}<span>${title}</span></div><strong>${v}</strong></article>`
}
function heading(t,act,label='Tümünü gör'){return `<div class="between"><h2>${t}</h2>${act?btn(act,label+icon('arrow'),'link'):''}</div>`}
function chart(rows){
 const values=Array.from({length:days},(_,i)=>{
  const n=16-days+i
  return {label:n+' Haz',value:sum(rows.filter(r=>new Date(r.at).getUTCDate()===n))/100}
 })
 const max=Math.max(...values.map(d=>d.value),1)
 const step=Math.max(1,Math.ceil(max/4/(max>40?10:1))*(max>40?10:1))
 const xy=values.map(({value},i)=>[100*i/(days-1),100-value*25/step])
 const line=xy.reduce((s,[x,y],i)=>i?s+` C${x-52/(days-1)},${xy[i-1][1]} ${x-48/(days-1)},${y} ${x},${y}`:`M0,${y}`,'')
 return `<article class="panel trend">
 <div class="between"><h2>Bağış hareketi</h2><select aria-label="Grafik dönemi" id="range">${[7,14].map(n=>`<option value="${n}" ${days===n?'selected':''}>Son ${n} gün</option>`).join('')}</select></div>
 <div class="chartValue">${money(Math.round(values.reduce((a,b)=>a+b.value,0)*100))}</div>
 <div class="chart" role="group" aria-label="Günlük bağış tutarları">
 ${[0,1,2,3,4].map(i=>`<div class="gridline" style="bottom:${i*25}%"><span>${num(i*step)}</span></div>`).join('')}
 <svg viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true"><defs><linearGradient x1="0" y1="0" x2="0" y2="1" id="shade"><stop stop-color="#1dad70" stop-opacity=".26"/><stop offset="1" stop-color="#1dad70" stop-opacity="0"/></linearGradient></defs><path fill="url(#shade)" d="${line}L100 100H0Z"/><path d="${line}" stroke="#108459" stroke-width="3" fill="none" vector-effect="non-scaling-stroke"/></svg>
 ${xy.map(([x,y],i)=>`<div class="point" style="left:${x}%;top:${y}%"><button aria-label="${values[i].label} · ${tl(Math.round(values[i].value*100))}" class="dot" data-do="tip"><span>${tl(Math.round(values[i].value*100))}</span></button></div>${days===7||i%2===1?`<small style="left:${x}%">${values[i].label}</small>`:''}`).join('')}</div></article>`
}
function highlight(e){
 if(!e)return blank('Henüz etkinlik yok',ngo?btn('go:create','Etkinlik oluştur','primary'):'')
 return `<article class="panel feature"><div class="scenery"><img src="${art(e)}" alt="">${badge('Aktif etkinlik','live')}
 ${mine.length>1?`<div class="slide">${btn('prev',icon('right'))}${btn('next',icon('right'))}</div>`:''}</div>
 <div class="featurebody">
 <div class="between"><h2>${esc(e.title)}</h2>${btn('detail:'+e.id,icon('up'),'round')}</div>
 <div class="meta">${icon('people')} ${members(e.id).length} katılım <span>·</span> ${sports[e.sport]} <span>·</span> ${km(e.goalMetres)}</div>
 <div class="between budget"><b>${tl(used(e.id))} <small>/ ${tl(budget(e.id))}</small></b><b>${percentage(used(e.id),budget(e.id))}</b></div>
 ${meter(used(e.id),budget(e.id))}</div></article>`
}
function table(head,rows){
 return rows.length?`<table><thead><tr>${head.map(h=>`<th>${h}</th>`).join('')}</tr></thead><tbody>${rows.map(row=>'<tr>'+row.map((cell,i)=>`<td data-label="${head[i]}">${cell}</td>`).join('')+'</tr>').join('')}</tbody></table>`:blank('Henüz kayıt yok.')
}
function gifts(rows,compact=false){
 return table(['Katkı','Etkinlik','Tarih','Puan','Tutar'],rows.map((r,i)=>{
 const n=r.label||nameOf(r.userId)
 return [`<div class="row"><span class="avatar a${i%4}">${initials(n)}</span><b>${esc(n)}</b></div>`,
 esc(event(r.eventId).title),date(r.at,true),num(r.points),`<b class="green">${tl(r.amountKurus)}</b>`]
 }))
}
function ngoHome(){
 const total=mine.reduce((s,e)=>s+budget(e.id),0),given=sum(donations)
 const count=mine.reduce((s,e)=>s+members(e.id).length,0)
 return `<div class="stats">${kpi('wallet','sage','Sponsor taahhüdü',money(total))}${kpi('heart','rose','Bağışa dönüşen',money(given))}${kpi('pie','gold','Kalan bütçe',money(total-given))}${kpi('people','violet','Toplam katılım',num(count))}</div>
 <div class="split">${chart(donations)}${highlight(mine[index])}</div>`
}
function firmHome(){
 const rows=mine.filter(e=>sponsors(e.id).some(s=>s.companyId===actor.id)).map(e=>{
  const amount=sum(sponsors(e.id).filter(s=>s.companyId===actor.id))
  return {e,amount,share:related(db.donations,e.id).reduce((v,d)=>v+(d.shares[actor.id]?.points||0)*10,0)}
 })
 const total=sum(rows,'amount'),given=sum(rows,'share')
 const pending=offers.filter(r=>r.status==='pending')
 return `<div class="stats">${kpi('wallet','sage','Toplam taahhüt',money(total))}${kpi('heart','rose','Kullanılan pay',money(given))}${kpi('pie','gold','Kalan pay',money(total-given))}${kpi('send','violet','Bekleyen teklif',pending.length)}</div>
 ${pending.length?`<section class="callout"><div><h2>${pending.length} teklif yanıt bekliyor</h2><p>${esc(event(pending[0].eventId).title)} · ${tl(pending[0].amountKurus)}</p></div>${btn('go:offers','Teklifleri incele'+icon('arrow'),'lime')}</section>`:''}
 <section class="panel list">${heading('Sponsorluklarım','go:events','Etkinliklere git')}
 ${table(['Etkinlik','STK','Taahhüdüm','Etkinlikte kullanılan','Firma payı'],rows.map(({e,amount,share})=>[btn('detail:'+e.id,esc(e.title),'link'),nameOf(e.ngoId),tl(amount),tl(used(e.id))+' / '+tl(budget(e.id)),tl(share)]))}</section>`
}

// Allocate whole points against existing commitments, oldest first. Closed periods never change.
function assignPoints(){
 db.periods??=[]
 if(db.donations.every(d=>d.shares))return
 const rooms={}
 for(const s of db.sponsorships){
  const pool=rooms[s.eventId]??={}
  pool[s.companyId]=(pool[s.companyId]||0)+s.amountKurus/10
 }
 for(const d of db.donations)if(d.shares){
  for(const [company,v] of Object.entries(d.shares))rooms[d.eventId][company]-=v.points
 }
 for(const d of db.donations.slice().reverse()){
  if(d.shares)continue
  const ngoId=event(d.eventId).ngoId
  let left=d.points
  d.shares={}
  for(const [companyId,limit] of Object.entries(rooms[d.eventId]||{})){
   const points=Math.min(limit,left)
   if(points<=0)continue
   const pair=db.periods.filter(p=>p.ngoId===ngoId&&p.companyId===companyId)
   let p=pair.find(p=>p.stage===0)
   if(!p){
    p={id:db.periods.length,number:pair.length+1,companyId,ngoId,points:0,stage:0,at:d.at}
    db.periods.push(p)
   }
   p.points+=points
   d.shares[companyId]={points,period:p.id}
   rooms[d.eventId][companyId]-=points
   left-=points
  }
 }
}
const phaseNames=['Açık dönem','Teyit bekleniyor','İncelemede','Tahsil edildi','Yayımlandı']
function periodsPage(){
 const rows=db.periods.filter(p=>p.companyId===actor.id||p.ngoId===actor.id)
 return `<p>Simülasyon · Örnek aylık sözleşmeler. Gerçek transfer yapılmaz.</p>
 <div class="cards">${rows.map(p=>`<article class="panel pad stack">
 <div class="between"><small>Dönem ${p.number} · ${date(p.at)}</small>${badge(phaseNames[p.stage],p.stage===2?'pending':'live')}</div>
 <h2>${nameOf(ngo?p.companyId:p.ngoId)}</h2>
 <div class="info"><h2>${tl(p.points*10)}</h2>${num(p.points)} puan</div>
 ${p.ref?'<p>Referans · '+p.ref+'</p>':''}
 ${p.stage===2?'<b>İnceleme sürüyor · '+tl(p.points*9)+' alındı. Tam tutar doğrulanana kadar yayın yapılamaz.</b>':''}
 ${firm&&p.stage===0?btn('stage:'+p.id+':1','Ödeme bildir','primary'):
 ngo&&[1,2].includes(p.stage)?btn('stage:'+p.id+':3','Tam tutarı doğrula','primary')+(p.stage===1?btn('stage:'+p.id+':2','Eksik tutar bildir'):''):
 ngo&&p.stage===3?btn('stage:'+p.id+':4','Sonucu yayımla','primary'):
 '<p>'+['Firma bildirimi bekleniyor.','STK teyidi bekleniyor.','Düzeltme bekleniyor.','Yayın bekleniyor.','Katkı sahiplerine iletildi.'][p.stage]+'</p>'}
 </article>`).join('')||blank('Henüz bu hesaba ait bir dönem yok.')}</div>`
}
function transition(id,target,confirmed){
 const p=db.periods[id]
 if(!p||!(p.stage===0&&target===1&&actor.id===p.companyId||
 actor.id===p.ngoId&&((target===2&&p.stage===1)||(target===3&&[1,2].includes(p.stage))||(target===4&&p.stage===3))))return
 const label=['','Ödeme bildir','Eksik tutar bildir','Tam tutarı doğrula','Sonucu yayımla'][target]
 if(!confirmed){
  confirmAction(label,`<div class="info">${nameOf(p.ngoId)} · Dönem ${p.number}<br>${num(p.points)} puan · ${tl(p.points*10)}</div><p>${['','Dönem kapanacak. Yeni bağışlar bir sonraki döneme aktarılacak.',tl(p.points*9)+' alındı. Yayın engellenecek.','Tutar, dönem ve referans eşleşiyor.','Yalnızca bu döneme katkısı olanlara bildirim gidecek.'][target]}</p>`,'commitStage:'+id+':'+target,label)
  return
 }
 if(failure())return
 if(target===1)p.ref='DEMO-'+(100+p.id)
 p.stage=target
 finish(phaseNames[target],'periods')
}
function results(){
 return db.periods.filter(p=>p.stage===4).map(p=>{
  const own=donations.reduce((a,d)=>a+(d.shares[p.companyId]?.period===p.id?d.shares[p.companyId].points:0),0)
  return own?`<article class="panel pad stack"><small>Dönem ${p.number} · Doğrulandı</small><h2>${nameOf(p.ngoId)}</h2><b>Senin katkın · ${own} puan</b><p>Toplam · ${num(p.points)} puan</p></article>`:''
 }).join('')
}
function report(){
 const group=Array.from({length:40},(_,i)=>i+1).filter(i=>i%5&&i%8)
 const pace=group.map(i=>300+3*i)
 const median=(pace[13]+pace[14])/2
 return `<section class="panel pad stack"><h2>Göl parkuru · Örnek araştırma</h2>
 <p>40 kurgusal katılımcı · Yalnız izinli cihaz ölçümleri. Elle beyanlar hariç.</p>
 <div class="stats">${kpi('people','sage','Örneklem',group.length)}${kpi('clock','gold','Medyan tempo',Math.floor(median/60)+' dk '+median%60+' sn/km')}${kpi('flag','violet','Tamamlama','%'+Math.floor(100*group.filter(i=>i%3).length/group.length))}</div>
 <p>Bu özet sentetik parkur verisinden hesaplanır. Katılımcı kayıtları kullanılmaz.</p></section>`
}
const destinations = [
 {name:'Çendik Plajı', lat:37.692108, lon:30.185003},
 {name:'Burdur Müzesi', lat:37.719479, lon:30.286228},
 {name:'Salda Gölü Tabiat Parkı', lat:37.520758, lon:29.681522}
]
function destinationMap(place,box){
 const current=()=>modal.open && box.isConnected
 const unavailable=()=>{ if(current())box.textContent='Konum kullanılamıyor. Aktivite haritasız devam ediyor.' }
 if(!navigator.geolocation){unavailable();return}
 const {lat,lon,name}=place
 const show=(text)=>{
  if(!current())return
  const map='https://www.openstreetmap.org/export/embed.html?bbox='+[lon-.012,lat-.006,lon+.012,lat+.006].join(',')+'&layer=mapnik&marker='+lat+','+lon
  box.innerHTML=`<div class="between"><div><small>Varış noktası</small><h3>${name}</h3></div>
    <a href="https://www.openstreetmap.org/?mlat=${lat}&mlon=${lon}#map=15/${lat}/${lon}" target="_blank" rel="noopener noreferrer">Haritada aç ↗</a></div>
    <iframe title="${name} haritası" src="${map}" allow="geolocation 'none'"></iframe><small>${text}</small>`
 }
 const denied=async error=>{
  if(error.code!==1 && navigator.permissions){
   try{
    const access=await navigator.permissions.query({name:'geolocation'})
    if(access.state==='granted'){show('Yaklaşık uzaklık alınamadı.');return}
   }catch{}
  }
  unavailable()
 }
 navigator.geolocation.getCurrentPosition(({coords})=>{
  if(!current())return
  const rad=Math.PI/180
  const a=Math.sin((lat-coords.latitude)*rad/2)**2+Math.cos(coords.latitude*rad)*Math.cos(lat*rad)*Math.sin((lon-coords.longitude)*rad/2)**2
  const d=12742*Math.asin(Math.min(1,Math.sqrt(a)))
  show(d<1?'Hedef yaklaşık 1 km içinde':'Kuş uçuşu yaklaşık '+num(Math.round(d))+' km')
 },denied,{enableHighAccuracy:false,maximumAge:60000,timeout:12000})
}

function activity(id,mode){
 const e=event(id)
 if(!mobile||!joined(id,actor.id)||!e)return
 if(mode==='done'){
  if(!failure()&&record(id,actor.id,3000)){
   const row=db.activities[0]
   row.source='Huawei Watch 5 · Simülasyon'
   finish('Aktivite bitti · +'+row.points+' puan','home')
   popup('Aktivite özeti',`<div class="stack"><p>${row.source}</p><h3>${sports[e.sport]} · 3 km</h3><div class="info">${km(row.counted)} hedefe sayıldı · +${row.points} puan</div>${btn('close','Bugüne dön','primary')}</div>`)
  }
  return
 }
 const next=(m,t,cls)=>btn('session:'+id+':'+m,t,cls)
 const intro=`<h3>${esc(e.title)}</h3><p>Huawei Watch 5 · Simülasyon</p>`
 if(!mode){
  const fixed=e.location==='Burdur Gölü sahili'?destinations[0]:destinations.find(p=>p.name===e.location)
  const target=fixed?'<p>Varış noktası · '+fixed.name+'</p>':
   '<label>Örnek varış noktası<select id="destination">'+destinations.map((d,i)=>`<option value="${i}" ${i===(e.sport==='cycling'?1:0)?'selected':''}>${d.name}</option>`).join('')+'</select></label>'
  popup('Aktivite başlat',`<div class="stack">${intro}${target}
   <small>Konum izniyle hedef haritasını ve yaklaşık uzaklığı görebilirsin. Konumun saklanmaz. OpenStreetMap yalnızca seçilen hedefi alır.</small>
   ${next('start','Başlat','primary')}${btn('record:'+id,'Etkinlik için elle beyan')}</div>`)
  return
 }
 if(mode==='start'){
  const place=destinations[Number($('#destination')?.value)]||destinations.find(p=>p.name===e.location)||destinations[0]
  popup('Aktivite sürüyor',`<div class="stack">${intro}<div class="info"><h2>3 km</h2>${sports[e.sport]} · Örnek ölçüm</div>
    <div class="stack destination">Konum izni bekleniyor…</div>
    <div id="sessionControls" class="actions">${next('paused','Duraklat','primary')}${next('done','Bitir')}</div></div>`)
  destinationMap(place,modal.querySelector('.destination'))
 }else{
  const paused=mode==='paused'
  $('#modalTitle').textContent=paused?'Duraklatıldı':'Aktivite sürüyor'
  $('#sessionControls').innerHTML=next(paused?'run':'paused',paused?'Sürdür':'Duraklat','primary')+next('done','Bitir')
  $('#sessionControls button').focus()
 }
}
