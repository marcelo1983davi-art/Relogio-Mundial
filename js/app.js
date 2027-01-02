/* Relógio Mundial v1.2.6 — Etapa 1 local. Sem conta: favoritos e alarmes ficam no celular. */
const APP_VERSION="1.2.6";
const $=s=>document.querySelector(s);
function toast(m){const t=$("#toast");t.textContent=m;t.hidden=false;setTimeout(()=>t.hidden=true,3500)}

/* ---------- Cidades e fusos ---------- */
const CITIES=[
["São Paulo","Brasil","America/Sao_Paulo"],["Rio de Janeiro","Brasil","America/Sao_Paulo"],["Brasília","Brasil","America/Sao_Paulo"],["Manaus","Brasil","America/Manaus"],["Belém","Brasil","America/Belem"],["Fortaleza","Brasil","America/Fortaleza"],["Recife","Brasil","America/Recife"],["Salvador","Brasil","America/Bahia"],["Porto Alegre","Brasil","America/Sao_Paulo"],["Curitiba","Brasil","America/Sao_Paulo"],["Cuiabá","Brasil","America/Cuiaba"],["Rio Branco","Brasil","America/Rio_Branco"],
["Lisboa","Portugal","Europe/Lisbon"],["Porto","Portugal","Europe/Lisbon"],["Açores","Portugal","Atlantic/Azores"],["Madeira","Portugal","Atlantic/Madeira"],
["Madri","Espanha","Europe/Madrid"],["Londres","Reino Unido","Europe/London"],["Dublin","Irlanda","Europe/Dublin"],["Paris","França","Europe/Paris"],["Berlim","Alemanha","Europe/Berlin"],["Roma","Itália","Europe/Rome"],["Amsterdã","Holanda","Europe/Amsterdam"],["Bruxelas","Bélgica","Europe/Brussels"],["Zurique","Suíça","Europe/Zurich"],["Viena","Áustria","Europe/Vienna"],["Estocolmo","Suécia","Europe/Stockholm"],["Oslo","Noruega","Europe/Oslo"],["Copenhague","Dinamarca","Europe/Copenhagen"],["Helsinque","Finlândia","Europe/Helsinki"],["Varsóvia","Polônia","Europe/Warsaw"],["Praga","República Tcheca","Europe/Prague"],["Budapeste","Hungria","Europe/Budapest"],["Atenas","Grécia","Europe/Athens"],["Istambul","Turquia","Europe/Istanbul"],["Moscou","Rússia","Europe/Moscow"],["Kiev","Ucrânia","Europe/Kyiv"],
["Nova York","Estados Unidos","America/New_York"],["Miami","Estados Unidos","America/New_York"],["Orlando","Estados Unidos","America/New_York"],["Chicago","Estados Unidos","America/Chicago"],["Houston","Estados Unidos","America/Chicago"],["Denver","Estados Unidos","America/Denver"],["Las Vegas","Estados Unidos","America/Los_Angeles"],["Los Angeles","Estados Unidos","America/Los_Angeles"],["São Francisco","Estados Unidos","America/Los_Angeles"],["Anchorage","Estados Unidos (Alasca)","America/Anchorage"],["Honolulu","Estados Unidos (Havaí)","Pacific/Honolulu"],
["Toronto","Canadá","America/Toronto"],["Vancouver","Canadá","America/Vancouver"],["Cidade do México","México","America/Mexico_City"],["Cancún","México","America/Cancun"],
["Buenos Aires","Argentina","America/Argentina/Buenos_Aires"],["Santiago","Chile","America/Santiago"],["Lima","Peru","America/Lima"],["Bogotá","Colômbia","America/Bogota"],["Quito","Equador","America/Guayaquil"],["La Paz","Bolívia","America/La_Paz"],["Assunção","Paraguai","America/Asuncion"],["Montevidéu","Uruguai","America/Montevideo"],["Caracas","Venezuela","America/Caracas"],["Havana","Cuba","America/Havana"],["Santo Domingo","República Dominicana","America/Santo_Domingo"],["Cidade do Panamá","Panamá","America/Panama"],["San José","Costa Rica","America/Costa_Rica"],
["Luanda","Angola","Africa/Luanda"],["Maputo","Moçambique","Africa/Maputo"],["Praia","Cabo Verde","Atlantic/Cape_Verde"],["Lagos","Nigéria","Africa/Lagos"],["Cairo","Egito","Africa/Cairo"],["Joanesburgo","África do Sul","Africa/Johannesburg"],["Nairóbi","Quênia","Africa/Nairobi"],["Casablanca","Marrocos","Africa/Casablanca"],
["Dubai","Emirados Árabes","Asia/Dubai"],["Doha","Catar","Asia/Qatar"],["Riad","Arábia Saudita","Asia/Riyadh"],["Jerusalém","Israel","Asia/Jerusalem"],["Teerã","Irã","Asia/Tehran"],["Bagdá","Iraque","Asia/Baghdad"],
["Nova Délhi","Índia","Asia/Kolkata"],["Karachi","Paquistão","Asia/Karachi"],["Daca","Bangladesh","Asia/Dhaka"],["Bangcoc","Tailândia","Asia/Bangkok"],["Jacarta","Indonésia","Asia/Jakarta"],["Singapura","Singapura","Asia/Singapore"],["Kuala Lumpur","Malásia","Asia/Kuala_Lumpur"],["Manila","Filipinas","Asia/Manila"],["Hong Kong","Hong Kong","Asia/Hong_Kong"],["Pequim","China","Asia/Shanghai"],["Xangai","China","Asia/Shanghai"],["Taipei","Taiwan","Asia/Taipei"],["Seul","Coreia do Sul","Asia/Seoul"],["Tóquio","Japão","Asia/Tokyo"],
["Sydney","Austrália","Australia/Sydney"],["Melbourne","Austrália","Australia/Melbourne"],["Perth","Austrália","Australia/Perth"],["Auckland","Nova Zelândia","Pacific/Auckland"]
];
const DEFAULT_FAVS=["Europe/Lisbon","America/New_York","Europe/London","Asia/Tokyo","America/Argentina/Buenos_Aires"];
let favs=JSON.parse(localStorage.getItem("relogio-favs")||"null")||DEFAULT_FAVS.slice();
const saveFavs=()=>localStorage.setItem("relogio-favs",JSON.stringify(favs));
const localZone=Intl.DateTimeFormat().resolvedOptions().timeZone;
function timeIn(zone,date=new Date()){return new Intl.DateTimeFormat("pt-BR",{timeZone:zone,hour:"2-digit",minute:"2-digit",second:"2-digit",hour12:false}).format(date)}
function dateIn(zone,date=new Date()){return new Intl.DateTimeFormat("pt-BR",{timeZone:zone,weekday:"short",day:"2-digit",month:"2-digit"}).format(date)}
function offsetMinutes(zone,date=new Date()){
 const parts=new Intl.DateTimeFormat("en-US",{timeZone:zone,hour12:false,year:"numeric",month:"2-digit",day:"2-digit",hour:"2-digit",minute:"2-digit",second:"2-digit"}).formatToParts(date);
 const p={};parts.forEach(x=>p[x.type]=x.value);
 const asUTC=Date.UTC(+p.year,+p.month-1,+p.day,(+p.hour)%24,+p.minute,+p.second);
 return Math.round((asUTC-date.getTime())/60000);
}
function diffText(zone){
 const d=offsetMinutes(zone)-offsetMinutes(localZone);
 if(d===0)return "mesma hora que aqui";
 const h=Math.floor(Math.abs(d)/60),m=Math.abs(d)%60;
 const txt=(h?h+"h":"")+(m?(h?" ":"")+m+"min":"");
 return txt+(d>0?" à frente":" atrás");
}
function cityRow(c,starred){
 const [city,country,zone]=c;
 return `<li><strong>${city}</strong> · ${country}<br><span style="font-size:24px;font-weight:800">${timeIn(zone)}</span> <small>${dateIn(zone)} · ${diffText(zone)}</small><br><button type="button" class="btn" data-fav="${zone}">${starred?"⭐ Remover dos favoritos":"☆ Favoritar"}</button></li>`;
}
function renderCities(){
 const q=($("#city-search").value||"").toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g,"");
 const match=c=>(c[0]+" "+c[1]).toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g,"").includes(q);
 const seen=new Set();
 $("#fav-list").innerHTML=favs.map(z=>CITIES.find(c=>c[2]===z)).filter(Boolean).filter(c=>{if(seen.has(c[2]+c[0]))return false;seen.add(c[2]+c[0]);return true}).map(c=>cityRow(c,true)).join("")||"<li>Nenhum favorito ainda. Busque abaixo e toque em Favoritar.</li>";
 const list=CITIES.filter(match).slice(0,q?60:30);
 $("#city-list").innerHTML=list.map(c=>cityRow(c,favs.includes(c[2]))).join("")||"<li>Nenhuma cidade encontrada.</li>";
 document.querySelectorAll("[data-fav]").forEach(b=>b.addEventListener("click",()=>{
  const z=b.dataset.fav;
  favs=favs.includes(z)?favs.filter(x=>x!==z):[...favs,z];
  saveFavs();renderCities();
 }));
}

/* ---------- Relógio local ---------- */
function tickClock(){
 const now=new Date();
 $("#local-clock").textContent=now.toLocaleTimeString("pt-BR",{hour12:false});
 $("#local-date").textContent=now.toLocaleDateString("pt-BR",{weekday:"long",day:"numeric",month:"long",year:"numeric"});
 $("#local-zone").textContent="Seu fuso: "+localZone;
 renderCities();
 checkAlarms(now);
}

/* ---------- Cronômetro ---------- */
let swStart=0,swElapsed=0,swTimer=null,swLaps=[];
function swFmt(ms){const c=Math.floor(ms/10)%100,s=Math.floor(ms/1000)%60,m=Math.floor(ms/60000);return String(m).padStart(2,"0")+":"+String(s).padStart(2,"0")+"."+String(c).padStart(2,"0")}
function swRender(){$("#sw-display").textContent=swFmt(swElapsed+(swTimer?Date.now()-swStart:0))}
function swToggle(){
 if(swTimer){swElapsed+=Date.now()-swStart;clearInterval(swTimer);swTimer=null;$("#sw-start").textContent="Continuar";}
 else{swStart=Date.now();swTimer=setInterval(swRender,31);$("#sw-start").textContent="Pausar";}
 swRender();
}

/* ---------- Som ---------- */
let audioCtx=null,beepTimer=null;
function beep(){
 try{
  audioCtx=audioCtx||new (window.AudioContext||window.webkitAudioContext)();
  const o=audioCtx.createOscillator(),g=audioCtx.createGain();
  o.frequency.value=880;o.connect(g);g.connect(audioCtx.destination);
  g.gain.setValueAtTime(.4,audioCtx.currentTime);g.gain.exponentialRampToValueAtTime(.001,audioCtx.currentTime+.7);
  o.start();o.stop(audioCtx.currentTime+.7);
 }catch{}
 if(navigator.vibrate)navigator.vibrate([300,150,300]);
}
function ringStart(){beep();clearInterval(beepTimer);beepTimer=setInterval(beep,1200)}
function ringStop(){clearInterval(beepTimer);beepTimer=null;if(navigator.vibrate)navigator.vibrate(0)}

/* ---------- Temporizador ---------- */
let timerEnd=0,timerLeft=300,timerInt=null;
function timerRender(){const s=Math.max(0,Math.ceil(timerLeft));$("#timer-display").textContent=String(Math.floor(s/60)).padStart(2,"0")+":"+String(s%60).padStart(2,"0")}
function timerToggle(){
 if(timerInt){timerLeft=(timerEnd-Date.now())/1000;clearInterval(timerInt);timerInt=null;$("#timer-start").textContent="Continuar";timerRender();return;}
 if(timerLeft<=0)timerLeft=(+$("#timer-minutes").value||0)*60+(+$("#timer-seconds").value||0);
 if(timerLeft<=0){toast("Coloque um tempo primeiro.");return;}
 timerEnd=Date.now()+timerLeft*1000;$("#timer-start").textContent="Pausar";
 timerInt=setInterval(()=>{timerLeft=(timerEnd-Date.now())/1000;timerRender();
  if(timerLeft<=0){clearInterval(timerInt);timerInt=null;timerLeft=0;timerRender();$("#timer-start").textContent="Iniciar";toast("⏳ Tempo acabou!");ringStart();setTimeout(ringStop,6000);}},250);
}

/* ---------- Alarmes ---------- */
const DAY_NAMES=["Dom","Seg","Ter","Qua","Qui","Sex","Sáb"];
let alarms=JSON.parse(localStorage.getItem("relogio-alarms")||"[]");
let editingAlarmId=null,lastRungKey="",snoozeUntil=0,snoozeLabel="";
const saveAlarms=()=>{localStorage.setItem("relogio-alarms",JSON.stringify(alarms));
 if(window.AlarmBridge&&AlarmBridge.syncAlarms){try{AlarmBridge.syncAlarms(JSON.stringify(alarms.map(a=>({...a,soundUri:localStorage.getItem("relogio-ringtone-uri")||""}))))}catch{}}};
function renderAlarmDays(selected=[]){
 $("#alarm-days").innerHTML=DAY_NAMES.map((d,i)=>`<label style="display:inline-block;margin:4px"><input type="checkbox" data-day="${i}" ${selected.includes(i)?"checked":""} style="width:auto"> ${d}</label>`).join("");
}
function renderAlarms(){
 $("#alarm-list").innerHTML=alarms.length?alarms.map(a=>`<li><strong style="font-size:22px">${a.time}</strong> ${a.label||""}<br><small>${a.days&&a.days.length?a.days.map(d=>DAY_NAMES[d]).join(", "):"Uma vez"} · ${a.enabled?"ligado":"desligado"}</small><br>
 <button type="button" class="btn" data-alarm-toggle="${a.id}">${a.enabled?"Desligar":"Ligar"}</button>
 <button type="button" class="btn" data-alarm-edit="${a.id}">✏️ Editar</button>
 <button type="button" class="btn" data-alarm-del="${a.id}">Apagar</button></li>`).join(""):"<li>Nenhum alarme ainda.</li>";
 document.querySelectorAll("[data-alarm-toggle]").forEach(b=>b.addEventListener("click",()=>{const a=alarms.find(x=>String(x.id)===b.dataset.alarmToggle);a.enabled=!a.enabled;saveAlarms();renderAlarms();}));
 document.querySelectorAll("[data-alarm-del]").forEach(b=>b.addEventListener("click",()=>{alarms=alarms.filter(x=>String(x.id)!==b.dataset.alarmDel);saveAlarms();renderAlarms();toast("Alarme apagado.");}));
 document.querySelectorAll("[data-alarm-edit]").forEach(b=>b.addEventListener("click",()=>editAlarm(b.dataset.alarmEdit)));
}
function editAlarm(id){
 const a=alarms.find(x=>String(x.id)===String(id));if(!a)return;
 editingAlarmId=a.id;$("#alarm-time").value=a.time;$("#alarm-label").value=a.label||"";renderAlarmDays(a.days||[]);
 $("#alarm-form-title").textContent="Editar alarme";$("#alarm-submit").textContent="Salvar correção";$("#alarm-cancel-edit").hidden=false;
 $("#alarm-form").scrollIntoView({behavior:"smooth"});
}
function cancelEditAlarm(){
 editingAlarmId=null;$("#alarm-form").reset();renderAlarmDays([]);
 $("#alarm-form-title").textContent="Novo alarme";$("#alarm-submit").textContent="Salvar alarme";$("#alarm-cancel-edit").hidden=true;
}
function checkAlarms(now){
 if(window.AlarmBridge)return; // no aplicativo Android quem toca é o alarme nativo
 if(snoozeUntil&&now.getTime()>=snoozeUntil){snoozeUntil=0;showRing(snoozeLabel,now);return;}
 const hhmm=String(now.getHours()).padStart(2,"0")+":"+String(now.getMinutes()).padStart(2,"0");
 for(const a of alarms){
  if(!a.enabled||a.time!==hhmm)continue;
  if(a.days&&a.days.length&&!a.days.includes(now.getDay()))continue;
  const key=a.id+"-"+now.toDateString()+"-"+hhmm;
  if(key===lastRungKey)continue;
  lastRungKey=key;
  if(!a.days||!a.days.length){a.enabled=false;saveAlarms();renderAlarms();}
  showRing(a.label||"Alarme",now);
 }
}
function showRing(label,now){
 $("#ring-label").textContent=label||"Alarme";
 $("#ring-time").textContent=now.toLocaleTimeString("pt-BR",{hour:"2-digit",minute:"2-digit"});
 $("#alarm-ring").hidden=false;ringStart();
}

/* ---------- Início ---------- */
function bind(){
 document.querySelectorAll("#tabs [data-tab]").forEach(b=>b.addEventListener("click",()=>{
  document.querySelectorAll("#tabs [data-tab]").forEach(x=>x.classList.toggle("btn-primary",x===b));
  ["mundo","cronometro","alarme","timer"].forEach(t=>$("#tab-"+t).hidden=t!==b.dataset.tab);
 }));
 $("#city-search").addEventListener("input",renderCities);
 $("#sw-start").addEventListener("click",swToggle);
 $("#sw-lap").addEventListener("click",()=>{const t=swElapsed+(swTimer?Date.now()-swStart:0);if(t>0){swLaps.push(t);$("#sw-laps").innerHTML=swLaps.map((l,i)=>`<li>Volta ${i+1}: ${swFmt(l)}</li>`).join("");}});
 $("#sw-reset").addEventListener("click",()=>{clearInterval(swTimer);swTimer=null;swElapsed=0;swLaps=[];$("#sw-laps").innerHTML="";$("#sw-start").textContent="Iniciar";swRender();});
 document.querySelectorAll("[data-preset]").forEach(b=>b.addEventListener("click",()=>{clearInterval(timerInt);timerInt=null;timerLeft=+b.dataset.preset*60;$("#timer-minutes").value=b.dataset.preset;$("#timer-seconds").value=0;$("#timer-start").textContent="Iniciar";timerRender();}));
 $("#timer-start").addEventListener("click",timerToggle);
 $("#timer-reset").addEventListener("click",()=>{clearInterval(timerInt);timerInt=null;timerLeft=(+$("#timer-minutes").value||0)*60+(+$("#timer-seconds").value||0);$("#timer-start").textContent="Iniciar";timerRender();});
 $("#alarm-form").addEventListener("submit",e=>{e.preventDefault();
  const days=[...document.querySelectorAll("[data-day]:checked")].map(x=>+x.dataset.day);
  const row={time:$("#alarm-time").value,label:$("#alarm-label").value.trim(),days,enabled:true};
  if(editingAlarmId){const a=alarms.find(x=>String(x.id)===String(editingAlarmId));Object.assign(a,row);toast("Alarme corrigido.");}
  else{alarms.push({id:Date.now(),...row});toast(window.AlarmBridge?"Alarme salvo. Toca mesmo com o app fechado.":"Alarme salvo. Deixe o app aberto para tocar.");}
  saveAlarms();cancelEditAlarm();renderAlarms();});
 $("#alarm-cancel-edit").addEventListener("click",cancelEditAlarm);
 $("#ring-stop").addEventListener("click",()=>{$("#alarm-ring").hidden=true;ringStop();});
 $("#ring-snooze").addEventListener("click",()=>{$("#alarm-ring").hidden=true;ringStop();snoozeLabel=$("#ring-label").textContent;snoozeUntil=Date.now()+5*60000;toast("Soneca: toca de novo em 5 minutos.");});
}
async function checkVersion(){try{const r=await fetch("version.json",{cache:"no-store"});if(!r.ok)return;const v=await r.json();
 if(v.version&&v.version!==APP_VERSION){toast(`Nova versão ${v.version} disponível. Atualizando...`);
 if("serviceWorker" in navigator){const reg=await navigator.serviceWorker.getRegistration();if(reg)await reg.update()}
 if(sessionStorage.getItem("updated-to")!==v.version){sessionStorage.setItem("updated-to",v.version);setTimeout(()=>location.reload(),2500)}}}catch{}}
document.addEventListener("DOMContentLoaded",()=>{
 document.querySelector("[data-app-version]").textContent=APP_VERSION;
 $("#net-status").textContent=navigator.onLine?"online":"offline";
 if("serviceWorker" in navigator)navigator.serviceWorker.register("sw.js").catch(()=>{});
 const ringName=localStorage.getItem("relogio-ringtone-name");
 if(ringName)document.querySelector("#ringtone-name").textContent="Toque: "+ringName;
 document.querySelector("#ringtone-btn").addEventListener("click",()=>{
  if(window.AlarmBridge&&AlarmBridge.pickRingtone){AlarmBridge.pickRingtone();}
  else toast("A escolha de toque funciona no aplicativo Android instalado.");
 });
 window.__ringtonePicked=(uri,name)=>{
  if(uri){localStorage.setItem("relogio-ringtone-uri",uri);localStorage.setItem("relogio-ringtone-name",name||"Toque escolhido");}
  else{localStorage.removeItem("relogio-ringtone-uri");localStorage.setItem("relogio-ringtone-name","Toque padrão do celular");}
  document.querySelector("#ringtone-name").textContent="Toque: "+(name||"Toque padrão do celular");
  saveAlarms();toast("Toque do alarme salvo.");
 };
 const syncFromNative=()=>{
  if(!window.AlarmBridge||!AlarmBridge.nativeAlarms)return;
  try{
   const native=JSON.parse(AlarmBridge.nativeAlarms()||"[]");
   let changed=false;
   alarms.forEach(a=>{const n=native.find(x=>String(x.id)===String(a.id));
    if(n&&n.enabled!==a.enabled){a.enabled=n.enabled;changed=true;}});
   if(changed){localStorage.setItem("relogio-alarms",JSON.stringify(alarms));renderAlarms();}
  }catch{}
 };
 syncFromNative();saveAlarms(); // reenvia a lista atual: apaga alarme fantasma do Android
 document.addEventListener("visibilitychange",()=>{if(!document.hidden)syncFromNative();});
 bind();renderAlarmDays();renderAlarms();timerRender();swRender();tickClock();
 setInterval(tickClock,1000);checkVersion();
});
