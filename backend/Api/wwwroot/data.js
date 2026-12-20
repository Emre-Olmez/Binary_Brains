const seed = {
  "version": 1,
  "demoDate": "2026-06-15",
  "timeZone": "Europe/Istanbul",
  "profiles": [
    {
      "id": "user-ayse",
      "role": "user",
      "name": "Ayşe Yılmaz"
    },
    {
      "id": "user-mert",
      "role": "user",
      "name": "Mert Kaya"
    },
    {
      "id": "ngo-a",
      "role": "ngo",
      "name": "Yeşil Adım Derneği"
    },
    {
      "id": "ngo-b",
      "role": "ngo",
      "name": "Umut Kitaplığı Vakfı"
    },
    {
      "id": "company-a",
      "role": "company",
      "name": "Anadolu Enerji A.Ş."
    },
    {
      "id": "company-b",
      "role": "company",
      "name": "Kuzey Gıda A.Ş."
    }
  ],
  "events": [
    {
      "id": "event-a",
      "ngoId": "ngo-a",
      "title": "Burdur Gölü için 5 km",
      "description": "Göl kıyısının temizliğine ve fidan dikimine destek ol.",
      "sport": "running",
      "goalMetres": 5000,
      "startsOn": "2026-06-14",
      "endsOn": "2026-07-14",
      "location": "Burdur Gölü sahili"
    },
    {
      "id": "event-b",
      "ngoId": "ngo-b",
      "title": "Kitap için pedal",
      "description": "Köy okullarına kitap ulaştırmak için pedal çevir.",
      "sport": "cycling",
      "goalMetres": 30000,
      "startsOn": "2026-06-15",
      "endsOn": "2026-06-29",
      "location": "Uzaktan katılım"
    }
  ],
  "sponsorships": [
    {
      "id": "sp-1",
      "eventId": "event-a",
      "companyId": "company-a",
      "amountKurus": 50000,
      "at": "2026-06-14T09:00:00+03:00"
    }
  ],
  "requests": [
    {
      "id": "rq-1",
      "eventId": "event-b",
      "companyId": "company-a",
      "amountKurus": 30000,
      "message": "Kitap kampanyamıza sponsor olur musunuz?",
      "status": "pending",
      "at": "2026-06-15T08:00:00+03:00"
    }
  ],
  "participations": [],
  "activities": [],
  "donations": [
    {
      "id": "don-seed",
      "userId": "seed-community",
      "label": "Önceki katılımcılar · kurgusal",
      "eventId": "event-a",
      "points": 970,
      "amountKurus": 9700,
      "at": "2026-06-14T14:00:00+03:00"
    }
  ]
}
const users = seed.profiles
const byId = id => users.find(p=>p.id===id)
const nameOf = id => byId(id)?.name || 'Önceki katılımcılar'
const sum = (rows, field='amountKurus') => rows.reduce((v,r)=>v+r[field],0)
const rates = {running:10,walking:10,cycling:5}
const sports = {running:'Koşu',walking:'Yürüyüş',cycling:'Bisiklet'}
const demoScenes = {show:'Vitrin',start:'İlk kullanım',active:'Aktif',done:'Bağış sonrası',waiting:'Sponsor bekliyor',empty:'Boş ekranlar'}
const localKey = 'rota.ui.v1'
const stamp = () => new Date(Date.parse('2026-06-15T06:00:00Z')+60000*db.seq++).toISOString()
let db
function reset(scene) {
  db = {...structuredClone(seed), scene, seq:1}
  if(scene==='empty') {
    for(const key of ['events','donations','sponsorships','requests']) db[key]=[]
  }
  if(scene==='show') {
    // A separate portfolio with populated tables. The first-use fixture stays unchanged.
    db.events.push(
      {...seed.events[0],id:'event-c',title:'Bir fidan için yürü',description:'Ormanlarımız için birlikte yürüyoruz.',location:'Belgrad Ormanı',sport:'walking',goalMetres:10000},
      {...seed.events[1],id:'event-d',ngoId:'ngo-a',title:'Pedalla doğayı koru',description:'Sürdürülebilir ulaşım için yola çık.',location:'Eğirdir Gölü'})
    const names=['Defne Kaya','Can Yıldız','Deniz Akın','Ece Şen','Umut Koç','Elif Aras','Kaan Yalçın','Duru Yılmaz','Ege Taş','Nil Güven','Arda Işık','Ezgi Can']
    db.events[0].startsOn='2026-05-20'
    db.events[2].startsOn='2026-05-22'
    db.events[3].startsOn='2026-05-24'
    db.sponsorships[0].amountKurus=150000
    db.sponsorships.push({eventId:'event-c',companyId:'company-b',amountKurus:95000},
      {eventId:'event-d',companyId:'company-a',amountKurus:105000})
    db.requests.push({id:'rq-2',eventId:'event-a',companyId:'company-b',amountKurus:60000,status:'pending',message:'Göl kıyısı temizliğine destek verir misiniz?',at:'2026-06-14T12:00:00+03:00'})
    db.donations=[]
    const counts=[6,11,8,16,13,19,24,18,22,14,23,29,24,33]
    counts.forEach((n,day)=>{
      for(let i=0;i<n;i++){
        const userId='demo-'+db.participations.length
        const eventId=['event-a','event-c','event-d'][(i+day)%3]
        const points=[30,50,40,20,50,30,40][(day+i)%7]
        const at=new Date(Date.UTC(2026,5,day+2,5,59-i)).toISOString()
        db.participations.push({eventId,userId,name:names[(i+day)%names.length]+' · '+db.participations.length})
        db.activities.push({userId,eventId,points,metres:points*1000/rates[event(eventId).sport],counted:points*1000/rates[event(eventId).sport],at})
        db.donations.unshift({eventId,userId,points,amountKurus:points*10,at,label:names[(day+i)%names.length]})
      }
    })
    db.donations.sort((a,b)=>b.at.localeCompare(a.at))
  }
  if(['active','done','waiting'].includes(scene)){
    const id=scene==='waiting'?'event-b':'event-a'
    join(id,'user-ayse')
    record(id,'user-ayse',id==='event-a'?3000:4000)
    if(scene==='done') donate(id,'user-ayse',30)
  }
}

const event=id=>db.events.find(e=>e.id===id)
const related=(list,id,user)=>list.filter(r=>r.eventId===id&&(!user||r.userId===user))
const sponsors=id=>related(db.sponsorships,id)
const budget=id=>sum(sponsors(id))
const used=id=>sum(related(db.donations,id))
const members=id=>related(db.participations,id)
const joined=(id,user)=>members(id).some(p=>p.userId===user)
function stats(id,user) {
  const acts=related(db.activities,id,user)
  const earned=sum(acts,'points'), given=sum(related(db.donations,id,user),'points')
  return {progress:sum(acts,'counted'),earned,given,available:earned-given}
}
function join(eventId,userId){
  if(event(eventId)&&!joined(eventId,userId))db.participations.push({eventId,userId})
}
function record(eventId,userId,metres){
  const e=event(eventId)
  if(!e||!joined(eventId,userId)||!Number.isInteger(metres)||metres<1||metres>200000)return false
  const counted=Math.min(metres,e.goalMetres-stats(eventId,userId).progress)
  if(counted<=0)return false
  const points=Math.floor(counted*rates[e.sport]/1000)
  db.activities.unshift({eventId,userId,metres,counted,points,at:stamp()})
  return true
}
function donate(eventId,userId,points){
  if(!joined(eventId,userId)||!Number.isInteger(points)||points<=0||points>stats(eventId,userId).available||points*10>budget(eventId)-used(eventId))return false
  db.donations.unshift({eventId,userId,points,amountKurus:points*10,at:stamp()})
  return true
}
function sponsor(eventId,companyId,amount,req){
  if(!event(eventId)||!Number.isInteger(amount)||amount<=0||amount>10000000)return false
  if(req){
    if(req.status!=='pending'||req.companyId!==companyId||req.eventId!==eventId)return false
    req.status='accepted'
    req.accepted=amount*100
    req.decided=stamp()
  }
  db.sponsorships.push({eventId,companyId,amountKurus:amount*100,at:stamp()})
  return true
}
