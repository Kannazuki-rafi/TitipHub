'use strict';
const $ = id => document.getElementById(id);
const groups = [['Kecil', 'S', 4], ['Sedang', 'M', 4], ['Besar', 'L', 2], ['Pendingin', 'C', 1], ['Brankas', 'V', 1]];
const lockers = groups.flatMap(([type, prefix, count]) =>
  Array.from({length: count}, (_, i) => ({type, id: prefix + '-0' + (i + 1)})));
const esc = value => String(value).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const dateTime = value => new Date(value).toLocaleString('id-ID', {day:'numeric',month:'short',year:'numeric',hour:'2-digit',minute:'2-digit'});
let db, records = [], tab = 'map', staff = localStorage.getItem('titip-staff') || '';
const active = id => records.find(r => r.locker === id && !r.end);
const dlg = $('dlg');
function closeSheet() { dlg.close(); $('body').replaceChildren(); }
dlg.addEventListener('cancel', event => { event.preventDefault(); closeSheet(); });
document.querySelector('.close').onclick = closeSheet;
window.backToDesk = () => {
  if (dlg.open) { closeSheet(); return true; }
  if (tab === 'history') { changeTab('map'); return true; }
  return false;
};
function show(html) {
  $('body').innerHTML = html + '<p class="error" role="alert" id="error"></p>';
  if (!dlg.open) dlg.showModal();
}
function profile(next) {
  show('<h2>Pegawai bertugas</h2><form><label>Nama pegawai<input name="staff" required maxlength="60" autocomplete="off" value="'+esc(staff)+'"></label><button class="primary">Gunakan nama ini</button></form>');
  const form = $('body').querySelector('form');
  form.onsubmit = event => {
    event.preventDefault();
    const name = form.elements.staff.value.trim();
    if (!name) { $('error').textContent = 'Isi nama pegawai terlebih dahulu.'; return; }
    localStorage.setItem('titip-staff',name);
    staff = name;
    render();
    if (next) next(); else closeSheet();
  };
}
function withStaff(fn) { if (staff) fn(); else profile(fn); }
$('profile').onclick = () => profile();
function changeTab(name) { tab = name; render(); }
$('map').onclick = () => changeTab('map');
$('history').onclick = () => changeTab('history');
function render() {
  const used = records.filter(r => !r.end).length;
  $('profile').textContent = staff ? 'Pegawai · '+staff : 'Pilih pegawai';
  $('summary').textContent = (lockers.length-used)+' loker kosong · '+used+' terisi';
  $('new').disabled = !db || used === lockers.length;
  for (const name of ['map','history']) {
    $(name).classList.toggle('current', tab === name);
    $(name).setAttribute('aria-pressed',String(tab === name));
  }
  const panel = $('panel');
  if (tab === 'map') {
    panel.innerHTML = groups.map(([type]) => '<h3>'+type+'</h3><div class="grid">'+lockers.filter(l=>l.type===type).map(l => {
      const busy = !!active(l.id);
      return '<button data-locker="'+l.id+'" class="tile '+(busy?'busy':'')+'"><strong>'+l.id+'</strong><small>'+(busy?'Terisi':'Kosong')+'</small></button>';
    }).join('')+'</div>').join('');
  } else {
    const sorted = records.slice().sort((a,b)=>(b.end||b.start)-(a.end||a.start));
    panel.innerHTML = sorted.length ? sorted.map(r => '<article class="row"><strong>'+esc(r.item)+'</strong> · '+r.locker+'<br>'+esc(r.owner)+' · '+(r.end?'Sudah diambil':'Dalam penitipan')+'<br><small>Masuk '+dateTime(r.start)+' · '+esc(r.staff)+'</small>'+(r.end?'<br><small>Keluar '+dateTime(r.end)+' · '+esc(r.receiver)+'</small>':'')+'</article>').join('') : '<p class="empty">Belum ada penitipan. Transaksi pertama akan muncul di sini.</p>';
  }
  panel.classList.remove('anim'); void panel.offsetWidth; panel.classList.add('anim');
}
$('panel').onclick = event => {
  const button = event.target.closest('[data-locker]');
  if (!button) return;
  const id = button.dataset.locker, row = active(id);
  if (row) detail(row); else withStaff(() => deposit(id));
};
function pinField(name, label) {
  return '<label>'+label+'<input name="'+name+'" type="password" inputmode="numeric" pattern="[0-9]{6}" minlength="6" maxlength="6" autocomplete="off" required title="Masukkan tepat 6 angka"></label>';
}
function newPinFields() {
  return '<fieldset><legend>PIN titipan</legend><p class="hint">Minta penitip memilih 6 angka dan mengingatnya untuk pengambilan.</p>'+
    pinField('pin','Buat PIN (6 angka)')+pinField('repeatPin','Ulangi PIN')+'</fieldset>';
}
async function fingerprint(pin, salt) {
  const key = await crypto.subtle.importKey('raw',new TextEncoder().encode(pin),'PBKDF2',false,['deriveBits']);
  const bits = await crypto.subtle.deriveBits({name:'PBKDF2',salt:new Uint8Array(salt),iterations:210000,hash:'SHA-256'},key,256);
  return Array.from(new Uint8Array(bits), byte=>byte.toString(16).padStart(2,'0')).join('');
}
async function choosePin(form, finish) {
  if (form.elements.pin.value !== form.elements.repeatPin.value) {
    $('error').textContent='Kedua PIN berbeda. Ulangi PIN untuk memastikan.';
    form.elements.repeatPin.select();
    return;
  }
  const button = form.querySelector('button');
  button.disabled = true;
  try {
    const salt = Array.from(crypto.getRandomValues(new Uint8Array(16)));
    const hash = await fingerprint(form.elements.pin.value,salt);
    if (form.isConnected) finish({salt,hash});
  } catch {
    if (form.isConnected) { $('error').textContent='PIN gagal dibuat. Coba kembali.'; button.disabled=false; }
  }
}
function deposit(selected) {
  const free = lockers.filter(l => !active(l.id));
  if (!free.length) { show('<h2>Loker penuh</h2><p>Selesaikan pengambilan sebelum menerima barang baru.</p>'); return; }
  show('<h2>Titipkan barang</h2><form><label>Nama penitip<input name="owner" required maxlength="80" placeholder="Contoh: Rani"></label><label>Nama atau ciri barang<input name="item" required maxlength="120" placeholder="Contoh: Ransel hitam, gantungan biru"></label><label>Loker<select name="locker" required><option value="">Pilih loker kosong</option>'+free.map(l=>'<option '+(selected===l.id?'selected ':'')+'value="'+l.id+'">'+l.id+' · '+l.type+'</option>').join('')+'</select></label>'+newPinFields()+'<p class="hint">Letakkan barang di loker pilihan, lalu tekan tombol di bawah.</p><button class="primary">Konfirmasi barang masuk</button></form>');
  const form = $('body').querySelector('form');
  form.onsubmit = e => {
    e.preventDefault();
    const owner=form.elements.owner.value.trim(), item=form.elements.namedItem('item').value.trim(), locker=form.elements.locker.value;
    if (!owner || !item) { $('error').textContent='Lengkapi nama penitip dan barang.'; return; }
    choosePin(form, credential => commit(form.querySelector('button'),{owner,item,locker,staff,start:Date.now(),credential},'deposit'));
  };
}
$('new').onclick = () => withStaff(() => deposit());
function detail(row) {
  const fields = [['Barang',row.item],['Penitip',row.owner],['Diterima oleh',row.staff],['Waktu masuk',dateTime(row.start)]];
  show('<h2>Loker '+row.locker+'</h2><dl>'+fields.map(([k,v])=>'<dt>'+k+'</dt><dd>'+esc(v)+'</dd>').join('')+'</dl><button id="release" class="primary">Proses pengambilan</button>');
  $('release').onclick = () => withStaff(()=>pickup(row));
}
function pickup(row) {
  if (!row.credential) {
    show('<h2>Titipan versi lama</h2><p>Loker '+row.locker+' belum memiliki PIN. Cocokkan nama <b>'+esc(row.owner)+'</b> dan barang <b>'+esc(row.item)+'</b> dengan penitip sebelum membuat PIN.</p><form>'+newPinFields()+'<button class="primary">Simpan PIN titipan lama</button></form>');
    const form=$('body').querySelector('form');
    form.onsubmit=e=>{
      e.preventDefault();
      choosePin(form,credential=>commit(form.querySelector('button'),{...row,credential},'enroll'));
    };
    return;
  }
  show('<h2>Verifikasi pengambilan</h2><p><b>'+row.locker+'</b> · '+esc(row.item)+'<br>Penitip: '+esc(row.owner)+'</p><form>'+pinField('pin','Masukkan PIN titipan')+'<button class="primary">Periksa PIN</button></form>');
  const form=$('body').querySelector('form');
  form.onsubmit=async e=>{
    e.preventDefault();
    const button=form.querySelector('button');
    button.disabled=true;
    try {
      const hash=await fingerprint(form.elements.pin.value,row.credential.salt);
      if (!form.isConnected) return;
      if (hash!==row.credential.hash) {
        $('error').textContent='PIN tidak cocok. Barang tetap tersimpan. Cek nomor loker dan ulangi.';
        form.elements.pin.value='';
        form.elements.pin.focus();
        button.disabled=false;
        return;
      }
      show('<h2>PIN cocok</h2><p>Serahkan <b>'+esc(row.item)+'</b> kepada <b>'+esc(row.owner)+'</b>. Tekan konfirmasi setelah barang diserahkan.</p><button id="confirm" class="primary">Konfirmasi sudah diambil</button>');
      $('confirm').onclick=()=>commit($('confirm'),row,'release');
    } catch {
      if(form.isConnected){ $('error').textContent='Verifikasi gagal. Silakan ulangi.'; button.disabled=false; }
    }
  };
}
function refresh(done) {
  const read=db.transaction('records').objectStore('records').getAll();
  read.onsuccess=()=>{ records=read.result; render(); if(done) done(); };
  read.onerror=()=>{ $('summary').textContent='Data gagal dimuat. Buka kembali aplikasi.'; $('new').disabled=true; };
}
let noticeTimer;
function message(value) {
  $('notice').textContent=value;
  clearTimeout(noticeTimer);
  noticeTimer=setTimeout(()=>{$('notice').textContent='';},3500);
}
function commit(button,row,mode) {
  button.disabled=true;
  const tx=db.transaction('records','readwrite'), store=tx.objectStore('records');
  let conflict=false;
  const query=store.index('locker').getAll(row.locker);
  query.onsuccess=()=>{
    const current=query.result.find(r=>!r.end);
    if (mode === 'deposit' ? !!current : !current || current.id!==row.id) { conflict=true; tx.abort(); return; }
    if (mode==='release') {
      if (!current.credential || current.credential.hash!==row.credential.hash) { conflict=true; tx.abort(); return; }
      const completed={...current,end:Date.now(),receiver:staff};
      delete completed.credential;
      store.put(completed);
    } else if(mode==='enroll') {
      if(current.credential){ conflict=true; tx.abort(); return; }
      store.put({...current,credential:row.credential});
    }
    else store.add(row);
  };
  tx.oncomplete=()=>refresh(()=>{ if(mode==='enroll'){ pickup(active(row.locker)); return; } closeSheet(); message(mode==='release'?'Barang diserahkan · '+row.locker+' kosong':'Barang tersimpan di '+row.locker); });
  tx.onabort=()=>{
    button.disabled=false;
    if(conflict){ closeSheet(); refresh(); message('Status loker berubah. Pilih kembali dari peta.'); }
    else $('error').textContent='Gagal menyimpan. Coba lagi.';
  };
}
$('date').textContent=new Date().toLocaleDateString('id-ID',{weekday:'long',day:'numeric',month:'long',year:'numeric'});
const openDB=indexedDB.open('titiphub-pegawai',1);
openDB.onupgradeneeded=()=>{openDB.result.createObjectStore('records',{keyPath:'id',autoIncrement:true}).createIndex('locker','locker');};
openDB.onsuccess=()=>{db=openDB.result;refresh();};
openDB.onerror=()=>{$('summary').textContent='Penyimpanan gagal dibuka. Buka kembali aplikasi.';};
document.addEventListener('visibilitychange',()=>{if(!document.hidden && db) refresh();});
