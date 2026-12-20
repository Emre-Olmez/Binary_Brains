function card(e,action,more=''){
 return `<article class="panel feature${mobile && page==='home' && !detail && joined(e.id,actor.id)?' compact':''}"><div class="scenery"><img alt="" src="${art(e)}">${badge(sports[e.sport],'live')}</div>
 <div class="featurebody"><h2>${esc(e.title)}</h2><b class="green">${nameOf(e.ngoId)}</b><p>${esc(e.description)}</p>
 <div class="meta">${icon('flag')} Kişi başı ${km(e.goalMetres)} · ${rates[e.sport]} puan/km</div>
 <div class="meta">${icon('calendar')} ${date(e.startsOn)} – ${date(e.endsOn)}</div>
 <div class="meta">${icon('pin')} ${esc(e.location)||'Uzaktan katılım'} · ${members(e.id).length} katılım</div>
 <p>Sponsor · ${[...new Set(sponsors(e.id).map(s=>nameOf(s.companyId)))].join(', ')||'Bekleniyor'}</p>
 ${!mobile?`<div><b>${tl(used(e.id))}</b> / ${tl(budget(e.id))}${meter(used(e.id),budget(e.id))}</div>`:''}
 ${more}${action}</div></article>`
}
function eventList(){
 if(!mine.length)return blank('Henüz etkinlik yok.')
 return `<div class="cards">${mine.map(e=>card(e,btn('detail:'+e.id,'Etkinliği incele'+icon('arrow')))).join('')}</div>`
}
function eventDetail(e){
 const people=members(e.id)
 const requests=offers.filter(r=>r.eventId===e.id&&r.status==='pending')
 const action=ngo?btn('request:'+e.id,'Teklif gönder','primary','send'):btn('fund:'+e.id,'Sponsor ol','primary','plus')
 const list=people.map(p=>{
 const s=stats(e.id,p.userId)
 return [p.name||nameOf(p.userId),km(s.progress),s.earned,s.given]
 })
 return `<div class="two">${card(e,action)}<div class="stack">
 <section class="panel pad stack"><h2>Sponsorlar</h2>
 ${sponsors(e.id).map(s=>`<div class="between"><b>${nameOf(s.companyId)}</b>${tl(s.amountKurus)}</div>`).join('')||'<p>Henüz sponsor yok.</p>'}
 <div class="info">Kalan bütçe · <b>${tl(budget(e.id)-used(e.id))}</b></div>
 ${requests.length?btn('offer:'+requests[0].id,'Mevcut teklifi incele','link'):''}</section>
 ${ngo?`<section class="panel list">${heading('Katılımcılar')}${list.length?table(['Katılımcı','Mesafe','Puan','Bağış'],list):blank('Henüz katılım yok.')}</section>`:''}
 </div></div>${ngo?`<section class="panel list">${heading('Gelen bağışlar')}${gifts(related(donations,e.id))}</section>`:''}`
}
const field=(t,n,attrs='')=>`<label>${t}<input required name="${n}" ${attrs}></label>`
const amountField=(t,v='')=>field(t,'amount',`type="number" min="1" max="10000000" step="1" value="${v}" inputmode="numeric"`)
const submit=t=>`<div class="error" role="alert"></div><button class="primary" type="submit">${t}</button>`
const options=(list,sel)=>list.map(e=>`<option value="${e.id}" ${e.id===sel?'selected':''}>${esc(e.name||e.title)}</option>`).join('')
function create(){
 return `<div class="two"><form id="create" class="panel pad">
 ${field('Etkinlik adı','title','maxlength="90" placeholder="Örn. Bir fidan için yürü"')}
 <label>Etkinliğin amacı<textarea name="description" required maxlength="350" placeholder="Katkıların nasıl kullanılacağını açıklayın."></textarea></label>
 <div class="formgrid"><label>Spor<select name="sport"><option value="running">Koşu</option><option value="walking">Yürüyüş</option><option value="cycling">Bisiklet</option></select></label>
 ${field('Kişi başı hedef (km)','goal','type="number" step=".5" min="1" max="1000" value="5"')}
 ${field('Başlangıç','startsOn','type="date" value="2026-06-15"') }${field('Bitiş','endsOn','type="date" value="2026-07-15"')}</div>
 ${field('Yer','location','maxlength="90" value="Uzaktan katılım"') }
 ${submit('Etkinliği yayımla')}</form>
 <div class="stack"><h2>Mobil önizleme</h2><div class="cards" id="preview"></div></div></div>`
}
function draft(){
 const obj=Object.fromEntries(new FormData($('#create')))
 return {...obj,title:obj.title.trim(),goalMetres:Math.round(Number(obj.goal)*1000),ngoId:actor.id,id:'event-'+db.seq}
}
function preview(){
 const e=draft()
 $('#preview').innerHTML=card({...e,title:e.title||'Etkinlik adı',startsOn:e.startsOn||seed.demoDate,endsOn:e.endsOn||seed.demoDate},'')
}
function request(id){
 if(!mine.length)return popup('Teklif oluştur',blank('Önce etkinlik oluşturun.',btn('go:create','Etkinlik oluştur','primary')))
 popup('Sponsorluk teklifi',`<form id="request">
 <label>Etkinlik<select name="eventId">${options(mine,id)}</select></label>
 <label>Firma<select name="companyId">${options(users.filter(u=>u.role==='company'))}</select></label>
 ${amountField('İstenen tutar (TL)')}<label>Mesaj<textarea required maxlength="400" name="message">Etkinliğimize sponsor olur musunuz?</textarea></label>
 ${submit('Teklifi gönder')}</form>`)
}
function offersPage(){
 const rows=offers.slice().sort((a,b)=>Number(b.status==='pending')-Number(a.status==='pending'))
 if(!rows.length)return blank(ngo?'Henüz teklif göndermediniz.':'Bekleyen veya sonuçlanan teklif yok.')
 const cur=rows.find(r=>r.id===selected)||rows[0]
 return `<div class="two"><div class="stack">${rows.map(r=>btn('offer:'+r.id,
 `<div class="between"><strong>${esc(event(r.eventId).title)}</strong>${status(r.status)}</div>
 <p>${nameOf(ngo?r.companyId:event(r.eventId).ngoId)} · ${tl(r.amountKurus)}</p>`,
 'request panel'+(r===cur?' active':''))).join('')}</div>
 <article class="panel pad stack"><img class="offerArt" alt="" src="${art(event(cur.eventId))}"><div class="between"><h2>${esc(event(cur.eventId).title)}</h2>${status(cur.status)}</div>
 <b>${nameOf(event(cur.eventId).ngoId)} → ${nameOf(cur.companyId)}</b>
 <p>${esc(event(cur.eventId).description)}</p><p>${date(event(cur.eventId).startsOn)} – ${date(event(cur.eventId).endsOn)}</p>
 <div class="info">${esc(cur.message)}</div><small>Teklif tarihi · ${date(cur.at,true)}</small>
 <div class="between">İstenen tutar <b>${tl(cur.amountKurus)}</b></div>
 ${cur.accepted?`<div class="between green">Kabul edilen <b>${tl(cur.accepted)}</b></div>`:''}
 ${cur.decided?`<small>Karar · ${date(cur.decided,true)}</small>`:''}
 ${firm&&cur.status==='pending'?fundForm(cur.eventId,cur):''}</article></div>`
}
function fundForm(id,r){
 return `<form id="fund" data-event="${id}" data-request="${r?.id||''}">
 ${amountField('Ayıracağınız tutar (TL)',r?r.amountKurus/100:'')}
 ${submit(r?num(r.amountKurus/100)+' TL ile sponsor ol':'Sponsorluğu incele')}
 ${r?btn('decline:'+r.id,'Teklifi reddet','danger'):''}</form>`
}
function playerCard(e){
 const s=stats(e.id,actor.id)
 const ok=joined(e.id,actor.id)
 const give=s.available>0&&budget(e.id)>used(e.id)
 const canRun=s.progress<e.goalMetres
 const view=`<div class="info"><div class="between"><b>${num(s.progress/1000)} / ${km(e.goalMetres)}</b>${canRun?km(e.goalMetres-s.progress)+' kaldı':'Hedef tamamlandı'}</div>
 ${meter(s.progress,e.goalMetres)}</div><b class="amount">${s.available} puan</b>
 <p>Bu STK’ya ayrılmış puanların</p>
 ${budget(e.id)<=used(e.id)?'<small>Etkinlik desteği bekleniyor. Puanların korunuyor.</small>':''}`
 return card(e,ok?
 (!detail?btn('detail:'+e.id,'Etkinlik ayrıntıları','link','arrow'):'')+
 (give?btn('give:'+e.id,'Puan bağışla','primary','heart'):'')+(canRun&&e.startsOn>db.demoDate?'<small>Etkinlik henüz başlamadı.</small>':canRun?btn('session:'+e.id,'Aktivite başlat',give?'':'primary','plus'):btn('go:history','Geçmişi gör')):
 btn('join:'+e.id,'Etkinliğe katıl','primary'),ok?view:`<p>Kazandığın puanları yalnızca ${nameOf(e.ngoId)} için kullanabilirsin.</p>`)
}
function player(){
 const own=mine.filter(e=>joined(e.id,actor.id))
 let body=''
 if(detail)body=btn('go:'+page,'Geri','link','back')+playerCard(event(detail))
 else if(page==='home'){
 const total=f=>own.reduce((t,e)=>t+stats(e.id,actor.id)[f],0)
 body=`<h1>Merhaba ${actor.name.split(' ')[0]}</h1>`+(own.length?own.map(playerCard).join('')+`<div class="panel pad"><h3>Tüm etkinliklerim</h3><p>${km(total('progress'))} · ${total('earned')} kazanılan · ${total('given')} bağışlanan</p></div>`:
 `<p>Bir etkinliğe katıl, hareket ettikçe destek ol.</p>${mine[0]?card(mine[0],btn('detail:'+mine[0].id,'Etkinliği incele','primary')):blank('Henüz etkinlik yok.') }`)+btn('go:events','Tüm etkinlikler','link','flag')
 }else if(page==='events'){
 body=`<h1>Etkinlikler</h1><div class="actions">${btn('filter:','Keşfet',!filter?'active':'')}${btn('filter:mine','Katıldıklarım',filter?'active':'')}</div>`+
 ((filter?own:mine).map(e=>card(e,btn('detail:'+e.id,joined(e.id,actor.id)?'İlerlemeyi gör':'Etkinliği incele'))).join('')||blank('Etkinlik bulunamadı.',btn('filter:','Keşfet')))
 }else if(page==='inbox'){
 body='<h1>Sonuçlar</h1>'+(results()||blank('Katkı sunduğun dönem sonuçları burada görünecek.'))
 }else{
 const entries=[...donations,...db.activities.filter(a=>a.userId===actor.id)].sort((a,b)=>b.at.localeCompare(a.at))
 body=`<h1>Geçmiş</h1><div class="actions">${['Tümü','Aktiviteler','Bağışlar'].map((t,i)=>btn('filter:'+i,t,(Number(filter)||0)===i?'active':'')).join('')}</div>`+
 (entries.filter(d=>!Number(filter)||(filter==='1'?d.metres:!d.metres)).map(r=>`<div class="panel pad stack"><div class="between"><b>${esc(event(r.eventId).title)}</b>${date(r.at,true)}</div>
 ${r.metres?`<p>${r.source||'Elle beyan'} · ${km(r.metres)} · ${km(r.counted)} sayıldı</p><b>+${r.points} puan</b>`:`<p>${nameOf(event(r.eventId).ngoId)} · ${r.points} puan</p><b>${Object.values(r.shares).map(v=>phaseNames[db.periods[v.period].stage]).join(' · ')||'Bekliyor'}</b>`}</div>`).join('')||blank('İlk kaydın burada görünecek.',btn('go:events','Etkinlikleri keşfet')))
 }
 return `<main class="player"><div class="between">${logo}<div class="row">${btn('demo','Demo','demobtn')}${btn('account',actor.name.split(' ')[0]+icon('down'),'bare')}</div></div>${body}<nav>${nav()}</nav></main>`
}
function render(){
 scope()
 let body
 if(!mobile){
 if(detail)body=eventDetail(event(detail))
 else if(page==='home')body=ngo?ngoHome():firmHome()
 else if(page==='periods')body=periodsPage()
 else if(page==='report')body=report()
 else if(page==='events')body=eventList()
 else if(page==='create')body=create()
 else if(page==='offers')body=offersPage()
 else body=`<section class="panel list"><div class="between"><h2>Gelen bağışlar</h2><select id="filter" aria-label="Etkinlik seç"><option value="">Tüm etkinlikler</option>${options(mine,filter)}</select></div>${gifts(donations.filter(d=>!filter||d.eventId===filter))}</section>`
 }
 app.innerHTML=mobile?player():shell(body)
 const labels={demo:'Demo ayarları',menu:'Menüyü aç veya kapat',account:'Hesap değiştir',feed:'Bildirimler',prev:'Önceki etkinlik',next:'Sonraki etkinlik'}
 app.querySelectorAll('button[data-do]').forEach(b=>{
 if(b.dataset.do==='account'||!b.textContent.trim())b.setAttribute('aria-label',labels[b.dataset.do]||'Etkinliği incele')
 })
 app.querySelector('nav .active')?.setAttribute('aria-current','page')
 if($('#create'))preview()
 document.title='MoveFor · '+actor.name+' · '+(detail?'Etkinlik detayı':menu().find(i=>i[0]===page)?.[2]||'Etkinlik oluştur')
}
function go(to,id=''){
 detail=id;page=to;selected='';filter='';index=0
 render();window.scrollTo(0,0)
}
function notify(t){
 clearTimeout(timer);$('#toast').textContent=t
 timer=setTimeout(()=>$('#toast').textContent='',3200)
}
function popup(t,content){
 if(!modal.open)focusBefore=document.activeElement
 modal.innerHTML=`<div class="between"><h2 id="modalTitle">${t}</h2><button class="bare" data-do="close" aria-label="Kapat">${icon('close')}</button></div>${content}`
 if(!modal.open)modal.showModal()
 modal.querySelector('input,select,textarea,.choices button,button.primary')?.focus()
}
function finish(text,to=page){
 save();modal.close();go(to);notify(text)
}
function amountInput(e,give,val=''){
 const s=stats(e.id,actor.id)
 popup(give?'Puan bağışı':'Etkinlik beyanı',`<form id="${give?'give':'record'}" data-event="${e.id}">
 <div><h3>${esc(e.title)}</h3><p>${nameOf(e.ngoId)}</p></div>
 ${give?`<div class="between">${s.available} puan hazır ${btn('all:'+s.available,'Tümünü seç','link')}</div>`:
 `<p>${sports[e.sport]} · ${km(e.goalMetres-s.progress)} kaldı</p>`}
 ${field(give?'Puan':'Mesafe (km)','quantity',`inputmode="${give?'numeric':'decimal'}" maxlength="12" value="${val}"`)}
 <div id="estimate" class="info"></div>${submit(give?'Bağışı incele':'Kaydet')}</form>`)
 estimate()
}
function estimate(){
 const f=modal.querySelector('form'),id=f.dataset.event,raw=f.elements.quantity.value.trim(),give=f.id==='give'
 const n=Number(raw.replace(',','.')),s=stats(id,actor.id),m=Math.round(n*1000)
 const count=Math.min(m,event(id).goalMetres-s.progress)
 let warn=''
 if(give){
 if(!/^[0-9]+$/.test(raw)||n<=0||n>s.available)warn=`1 ile ${s.available} arasında tam puan gir.`
 else if(n*10>budget(id)-used(id))warn='Etkinlik için yeterli destek yok. Puanların hesabında kaldı.'
 }else if(!/^[0-9]{1,3}([.,][0-9]{1,3})?$/.test(raw)||n<=0||n>200)warn='0,001 ile 200 km arasında bir mesafe gir.'
 $('#estimate').textContent=!raw?(give?'Bağışlamak istediğin puanı gir.':'Elle kaydettiğin mesafeyi gir.'):warn||(give?`${n} puan · ${s.available-n} puan kalacak.`:`${km(m)} kaydedilecek. ${km(count)} hedefe sayılacak. Tahmini ${Math.floor(count*rates[event(id).sport]/1000)} puan.`)
 f.querySelector('[type=submit]').disabled=!!warn
 return warn?0:give?n:m
}
function confirmAction(t,copy,action,label,back='close'){
 popup(t,`<div class="stack">${copy}<small>${mobile?'Demo · Örnek puanlar':'Demo · Gerçek ödeme yapılmaz.'}</small>${btn(action,label,'primary')}${btn(back,back==='close'?'Vazgeç':'Düzenle')}</div>`)
}
function failure(){
 if(!failNext)return false
 failNext=false
 popup('İşlem kaydedilemedi',`<div class="stack"><p>Deneme hatası. Bakiyeler değişmedi. İşlemi yeniden deneyebilirsin.</p>${btn('close','Geri dön','primary')}</div>`)
 return true
}
document.addEventListener('input',ev=>{
 const f=ev.target.form
 if(f?.id==='create')preview()
 if(f?.id==='give'||f?.id==='record')estimate()
 if(f?.id==='fund')f.querySelector('[type=submit]').textContent=num(Number(f.elements.amount.value))+' TL ile sponsor ol'
})
document.addEventListener('change',ev=>{
 if(ev.target.id==='range'){days=Number(ev.target.value);render();$('#range').focus()}
 if(ev.target.id==='filter'){filter=ev.target.value;render();$('#filter').focus()}
})
document.addEventListener('submit',ev=>{
 ev.preventDefault()
 const f=ev.target,data=Object.fromEntries(new FormData(f)),id=f.dataset.event
 if(f.id==='create'){
  const e=draft()
  if(!e.title||!e.description.trim()||e.endsOn<e.startsOn){f.querySelector('.error').textContent='Başlığı, amacı ve tarih sırasını kontrol edin.';return}
  if(failure())return
  db.seq++;db.events.unshift(e);finish('Etkinlik yayımlandı.','events')
  popup('Etkinlik yayımlandı',`<div class="stack"><p>${esc(e.title)}</p>${btn('request:'+e.id,'Sponsor teklifi oluştur','primary') }${btn('close','Etkinliklere dön')}</div>`)
 }else if(f.id==='request'){
  if(failure())return
  db.requests.unshift({...data,amountKurus:Number(data.amount)*100,id:'req-'+db.seq,status:'pending',at:stamp()})
  finish('Teklif gönderildi.','offers')
 }else if(f.id==='fund'){
  const value=Number(data.amount),r=offers.find(o=>o.id===f.dataset.request)
  const prior=sum(sponsors(id).filter(s=>s.companyId===actor.id))
  confirmAction('Sponsorluğu onaylayın',`<div><h3>${esc(event(id).title)}</h3><p>${nameOf(event(id).ngoId)}</p></div>
  ${r?`<p>İstenen tutar · ${tl(r.amountKurus)}</p>`:''}
  <div class="info">Bu taahhüt · ${tl(value*100)}<br>Yeni toplamınız · ${tl(prior+value*100)}</div>`,
  'accept:'+id+':'+value+':'+(r?.id||''),'Sponsorluğu onayla')
 }else if(f.id==='give'){
  const n=estimate()
  if(n)confirmAction('Bağışını incele',`<div><h3>${esc(event(id).title)}</h3><p>${nameOf(event(id).ngoId)}</p></div>
   <div class="info">${n} puan · ${stats(id,actor.id).available-n} puan kalacak.</div>
   <p>Yalnızca bu etkinliğe ait puanlar kullanılacak.</p>`,'confirm:'+id+':'+n,n+' puan bağışla','give:'+id+':'+n)
 }else if(f.id==='record'){
  const m=estimate()
  if(m&&!failure()&&record(id,actor.id,m)){
   const row=db.activities[0]
   finish(km(row.counted)+' hedefe sayıldı · +'+row.points+' puan','home')
  }
 }
})
document.addEventListener('click',ev=>{
 const button=ev.target.closest('button[data-do]')
 if(!button){
  if(!ev.target.closest('#rail'))$('#rail')?.classList.remove('open')
  return
 }
 const [a,id,x,y]=button.dataset.do.split(':')
 if(a==='close'){modal.close();return}
 if(a==='menu'){$('#rail').classList.toggle('open');return}
 if(a==='stage'||a==='commitStage'){transition(id,Number(x),a==='commitStage');return}
 if(a==='session'){activity(id,x);return}
 if(a==='demo'){
 popup('Demo ayarları',`<div class="stack"><p>Yalnız bu tarayıcıdaki örnek veriler kullanılır.</p>${btn('account','Hesap değiştir','primary','people')}
 <h3>Senaryolar</h3><div class="choices">${Object.entries(demoScenes).map(([key,t])=>btn('scene:'+key,t,key===db.scene?'active':'',key===db.scene?'check':'')).join('')}</div>
 ${btn('fail',failNext?'Deneme hatasını kapat':'Sonraki işlemde hata göster') }${btn('scene:start','Demoyu sıfırla','danger','refresh')}</div>`)
 }else if(a==='scene'){
 confirmAction('Senaryoyu yükle',`<p>Yerel değişiklikler silinecek. “${demoScenes[id]}” örneği açılsın mı?</p>`,'reset:'+id,'Örneği yükle')
 }else if(a==='reset'){reset(id);failNext=false;finish('Senaryo yüklendi.','home')}
 else if(a==='fail'){failNext=!failNext;modal.close();notify(failNext?'Bir sonraki işlemde hata gösterilecek.':'Hata provası kapatıldı.')}
 else if(a==='account'){
 popup('Demo hesabı seç',`<div class="choices">${users.map(u=>btn('as:'+u.id,`<span class="avatar">${initials(u.name)}</span>${u.name}<small>${({user:'Katılımcı',ngo:'STK',company:'Firma'})[u.role]}</small>`,u===actor?'active':'')).join('')}</div>`)
 }else if(a==='as'){
 actor=byId(id);modal.close();history.replaceState(null,'','?as='+id);go('home')
 }else if(a==='help'){
 popup('MoveFor rehberi',`<div class="stack"><p>Etkinliğe katılmak ücretsizdir. Katılımcılar mesafe kaydettikçe puan kazanır. Her puan, sponsor bütçesinden 10 kuruşa karşılık gelir.</p><p>Demo ayarlarında rolü değiştirerek aynı etkinliği katılımcı, STK ve firma gözünden inceleyebilirsin.</p>${btn('demo','Demo ayarları','primary')}</div>`)
 }else if(a==='feed'){
 popup('Bildirimler',`<div class="stack">${offers.filter(r=>r.status==='pending').map(r=>btn('offer:'+r.id,esc(event(r.eventId).title)+' · Bekleyen teklif','','send')).join('')||blank('Bekleyen teklif yok.')}</div>`)
 }else if(a==='go'){
 if(page==='create'&&document.querySelector('#create input').value&&!confirm('Etkinlik taslağından çıkılsın mı?'))return
 const back=!!detail&&page===id;modal.close();go(id);if(back)scrollTo(0,prevScroll)
 }else if(a==='detail'){prevScroll=scrollY;go(mobile?page:'events',id)}
 else if(a==='prev'||a==='next'){index=(index+(a==='prev'?-1:1)+mine.length)%mine.length;render();document.querySelector('[data-do="'+a+'"]').focus({preventScroll:true})}
 else if(a==='offer'){modal.close();selected=id;page='offers';detail='';render();if(innerWidth<790)$('.two article')?.scrollIntoView()}
 else if(a==='filter'){filter=id;render()}
 else if(a==='request'){request(id)}
 else if(a==='fund'){popup('Sponsor ol',`<div class="stack"><b>${esc(event(id).title)}</b>${fundForm(id)}</div>`)}
 else if(a==='decline'){confirmAction('Teklifi reddet','Bu teklif reddedilecek. Sponsorluk tutarınız değişmeyecek.','reject:'+id,'Reddet')}
 else if(a==='reject'){
 const r=offers.find(r=>r.id===id)
 if(r?.status==='pending'&&!failure()){r.status='declined';r.decided=stamp();finish('Teklif reddedildi.','offers')}
 }else if(a==='accept'){
 if(failure())return
 const req=y?offers.find(r=>r.id===y):null
 if((!y||req)&&sponsor(id,actor.id,Number(x),req))finish('Sponsorluk kaydedildi.','home')
 }else if(a==='join'){
 if(failure())return
 if(mine.some(e=>e.id!==id&&joined(e.id,actor.id)&&stats(e.id,actor.id).progress<e.goalMetres&&e.startsOn<=event(id).endsOn&&event(id).startsOn<=e.endsOn)){
 popup('Etkinlik tarihleri çakışıyor','Aynı anda yalnızca bir etkinlik aktif olabilir.');return
 }
 join(id,actor.id);finish('Katıldın. Aktivite başlatabilirsin.','home')
 }else if(a==='give'||a==='record')amountInput(event(id),a==='give',x)
 else if(a==='all'){$('#give').elements.quantity.value=id;estimate()}
 else if(a==='confirm'){
 if(failure())return
 if(donate(id,actor.id,Number(x))){
  save();go('home')
  popup(x+' puan bağışladın',`<div class="stack"><div class="info">Senin katkın · ${x} puan</div><b>Etkinlik toplamı · ${num(used(id)/10)} puan</b>
  <small>Sonuç yayımlandığında burada görebilirsin.</small>${btn('go:history','Geçmişi gör','primary')}${btn('close','Bugüne dön')}</div>`)
 }else popup('Bağış tamamlanamadı','Kullanılabilir puanlarını kontrol et.')
 }
 if(a!=='menu')$('#rail')?.classList.remove('open')
})
modal.addEventListener('close',()=>{if(!modal.open)modal.querySelector('.destination')?.replaceChildren();focusBefore?.focus({preventScroll:true})})
window.addEventListener('keydown',e=>{if(e.key==='Escape')$('#rail')?.classList.remove('open')})
window.addEventListener('storage',e=>{
 if(e.key===localKey&&e.newValue){db=JSON.parse(e.newValue);modal.close();go('home')}
})
render()
