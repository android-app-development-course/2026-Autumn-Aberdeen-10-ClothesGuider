/* Per-account browser state. No authentication credentials are stored here. */
(() => {
  const $ = id => document.getElementById(id);
  let user, db, hydrated = false, saving, timer, leaving = false;
  const examples = itemsDb.slice();
  let library = 'personal';
  let positions = {personal:[0,0], examples:[2,2]};
  let wardrobeRevision = 0, edits = 0, committedEdits = 0;
  const libraryItems = () => library === 'examples' ? examples : itemsDb;
  const fields = ['userNickInput','userAgeInput','aiNameInput','inH','inW','inBust','inWaist','inHip','skinQ1','skinQ2','skinQ3'];
  const style = document.createElement('style');
  style.textContent = `
    .account-loading[hidden]{display:none!important}
    .account-loading{position:fixed;inset:0;z-index:99999;background:#f5efe6;display:flex;align-items:center;justify-content:center;flex-direction:column;gap:12px;font:15px sans-serif;color:#6e523a}
    .account-loading img{width:140px;height:140px;object-fit:cover;border-radius:50%;animation:account-breathe 1.8s ease-in-out infinite}
    .account-loading strong{font-size:25px}.account-loading small{letter-spacing:2px}.account-loading button{padding:12px 24px;border:0;border-radius:24px;background:#6e523a;color:white;cursor:pointer}
    @keyframes account-breathe{50%{opacity:.7;transform:scale(.97)}}
    .app-screen:not(.active){visibility:hidden}
    @media(max-width:440px){.stage{padding:0}.phone-frame{width:100vw;max-width:408px;border-radius:0}}
    @media(prefers-reduced-motion:reduce){.account-loading img{animation:none}}
  `;
  document.head.append(style);
  const overlay = document.createElement('div');
  overlay.className = 'account-loading';
  overlay.innerHTML = '<img src="/web/assets/brand-logo.png" alt="衣妆有度标志"><strong>衣妆有度</strong><small>AggreBeauty</small><p>正在打开你的专属衣橱…</p>';
  document.body.append(overlay);
  document.documentElement.style.visibility = 'visible';

  async function auth(action) {
    const response = await fetch('/web/auth/' + action, {method:'POST', credentials:'same-origin', headers:{'Content-Type':'application/json'}, body:'{}', signal:AbortSignal.timeout(15000)});
    if (response.status === 401) { location.replace('/'); throw new Error('请重新登录'); }
    if (!response.ok) throw new Error('连接失败，请确认服务窗口仍在运行');
    return response.json();
  }
  const openDb = () => new Promise((resolve,reject) => {
    const request = indexedDB.open('aggrebeauty-accounts',1);
    request.onupgradeneeded = () => request.result.createObjectStore('states');
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(new Error('无法打开本机衣橱，请允许浏览器保存网站数据后重试'));
  });
  const readState = () => new Promise((resolve,reject) => {
    const request = db.transaction('states').objectStore('states').get(user.id);
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
  function snapshot() {
    const profile = {};
    fields.forEach(id => { if ($(id)) profile[id] = $(id).value; });
    const face = {};
    document.querySelectorAll('#profileFaceGrid [data-fkey]').forEach(el => face[el.dataset.fkey] = el.value);
    positions[library] = [topIdx, botIdx];
    return {version:1, items:itemsDb.slice(), profile, face, library, topIdx:positions.personal[0],
      botIdx:positions.personal[1], examplePosition:positions.examples,
      hair:document.querySelector('#hairRow .active')?.dataset.hair,
      chat:Array.from($('chatLog').children, el => ({text:el.textContent, role:el.classList.contains('user') ? 'user' : 'ai'}))};
  }
  function save() {
    if (!hydrated || leaving) return Promise.resolve();
    clearTimeout(timer);
    const state = snapshot(), editNumber = edits;
    // Serialize transactions and preserve errors for logout to report accurately.
    saving = (saving || Promise.resolve()).catch(() => {}).then(() => new Promise((resolve,reject) => {
      const tx = db.transaction('states','readwrite');
      const store = tx.objectStore('states');
      const read = store.get(user.id);
      let conflict = false;
      read.onsuccess = () => {
        const stored = read.result;
        const revision = stored?.wardrobeRevision || 0;
        const changed = editNumber !== committedEdits;
        if (changed && revision !== wardrobeRevision) {
          conflict = true; tx.abort(); return;
        }
        // A tab that only browsed examples must never replace another tab's uploads.
        state.items = changed ? state.items : (stored?.items ?? state.items);
        state.wardrobeRevision = changed ? revision + 1 : revision;
        store.put(state, user.id);
      };
      tx.oncomplete = () => {
        if (editNumber !== committedEdits) {
          wardrobeRevision = state.wardrobeRevision;
          committedEdits = editNumber;
        }
        resolve();
      };
      tx.onerror = () => reject(new Error('本机空间不足或保存被阻止，请释放空间后重试'));
      tx.onabort = () => reject(new Error(conflict ? '另一标签页已修改衣橱，请刷新后再操作' : '物品保存失败，请重试'));
    }));
    return saving;
  }
  function scheduleSave() {
    clearTimeout(timer);
    timer = setTimeout(() => save().catch(error => showToast(error.message)),150);
  }
  // Build names with DOM APIs, so arbitrary uploaded item names are always text.
  renderItems = function() {
    const grid = $('homeItemsGrid'); grid.replaceChildren();
    const source = libraryItems();
    const list = itemCat === 'all' ? source : source.filter(item => item.cat === itemCat);
    for (const item of list) {
      const card = document.createElement('div'); card.className = 'glass device-card';
      const remove = document.createElement('button'); remove.className = 'del-item-btn'; remove.textContent = '×'; remove.title = '删除物品';
      remove.addEventListener('click', event => { event.stopPropagation(); deleteItem(itemsDb.indexOf(item)); });
      const thumb = document.createElement('div'); thumb.className = 'device-thumb';
      const img = document.createElement('img'); img.src = item.img; img.alt = item.name; thumb.append(img);
      const small = document.createElement('small'); small.textContent = item.label;
      const name = document.createElement('b'); name.textContent = item.name;
      if (library === 'personal') card.append(remove);
      card.append(thumb,small,name); card.addEventListener('click', () => showToast(item.label + ' · ' + item.name)); grid.append(card);
    }
    if (!list.length) {
      const hint = document.createElement('p'); hint.style.cssText = 'grid-column:1/-1;padding:24px 4px;font-size:13px;line-height:1.8';
      hint.textContent = source.length ? '这个分类还没有物品' : '这是你的专属衣橱，点击右上角 ＋ 添加第一件衣服吧'; grid.append(hint);
    }
    save().catch(error => showToast(error.message));
  };
  updateStageTryOn = function() {
    topIdx = topRotList.length ? (topIdx + topRotList.length) % topRotList.length : 0;
    botIdx = botRotList.length ? (botIdx + botRotList.length) % botRotList.length : 0;
    const top = topRotList[topIdx], bottom = botRotList[botIdx];
    $('curTopName').textContent = top?.name || '请先添加上装';
    $('curBotName').textContent = bottom?.name || '请先添加下装';
    [['layerDressImg',top?.isDress ? top : null],['layerUpperImg',top && !top.isDress ? top : null],['layerLowerImg',!top?.isDress ? bottom : null]].forEach(([id,item]) => {
      $(id).style.display = item ? 'block' : 'none'; if (item) $(id).src = item.img;
    });
    $('botRotatorBox').style.opacity = top?.isDress ? '.45' : '1';
    for (const [id,list,index,set] of [['topRotator',topRotList,topIdx,window.setTop],['botRotator',botRotList,botIdx,window.setBot]]) {
      $(id).replaceChildren();
      if (!list.length) { $(id).textContent = '录入衣物后即可换装'; continue; }
      [-1,0,1].forEach(off => {
        const next = (index + off + list.length) % list.length, item = list[next];
        const card = document.createElement('div'); card.className = 'c3d-card' + (off === 0 ? ' center' : '');
        const img = document.createElement('img'); img.src = item.img; img.alt = item.name;
        const name = document.createElement('span'); name.textContent = item.name;
        card.append(img,name); card.addEventListener('click', () => set(next)); $(id).append(card);
      });
    }
    scheduleSave();
  };
  const rebuild = () => {
    topRotList = libraryItems().filter(item => ['top','dress'].includes(item.cat)).map(item => ({...item,isDress:item.cat === 'dress'}));
    botRotList = libraryItems().filter(item => item.cat === 'bottom');
  };
  function selectLibrary(next) {
    positions[library] = [topIdx,botIdx];
    library = next;
    [topIdx,botIdx] = positions[next];
    rebuild();
    document.querySelectorAll('[data-library]').forEach(button => {
      const active = button.dataset.library === library;
      button.classList.toggle('active', active);
      button.setAttribute('aria-pressed', String(active));
    });
    renderItems(); updateStageTryOn();
  }
  function addLibrarySwitch(before) {
    const row = document.createElement('div');
    row.className = 'pill-row';
    row.setAttribute('role','group'); row.setAttribute('aria-label','选择衣橱');
    for (const [value, label] of [['personal','我的衣橱'],['examples','示例衣橱']]) {
      const button = document.createElement('button'); button.className = 'chip';
      button.textContent = label; button.dataset.library = value;
      button.addEventListener('click', () => selectLibrary(value)); row.append(button);
    }
    before.before(row);
  }
  window.prepareAccountUpload = () => {
    if (library !== 'personal') selectLibrary('personal');
    edits++;
  };
  window.persistAccount = save;
  window.deleteItem = index => {
    if (index < 0 || index >= itemsDb.length) return;
    if (library !== 'personal') return;
    edits++;
    const removed = itemsDb.splice(index,1)[0]; rebuild(); renderItems(); updateStageTryOn(); showToast('已删除：' + removed.name);
  };
  window.rotateTop = direction => { topIdx += direction; updateStageTryOn(); };
  window.rotateBot = direction => { botIdx += direction; updateStageTryOn(); };
  window.setTop = index => { topIdx = index; updateStageTryOn(); };
  window.setBot = index => { botIdx = index; if (topRotList[topIdx]?.isDress) topIdx = Math.max(0,topRotList.findIndex(item => !item.isDress)); updateStageTryOn(); };
  window.accountLogout = async () => {
    if (leaving || !hydrated) return;
    $('authBtn').disabled = true;
    try {
      await save(); leaving = true;
      overlay.querySelector('p').textContent = '正在退出账号…'; overlay.hidden = false;
      await auth('logout');
      try { localStorage.setItem('aggrebeauty:session-change',String(Date.now())); } catch {}
      location.replace('/');
    } catch(error) { leaving = false; overlay.hidden = true; $('authBtn').disabled = false; showToast(error.message); }
  };
  window.addEventListener('storage', event => { if (event.key === 'aggrebeauty:session-change') { leaving = true; location.replace('/'); } });
  window.addEventListener('focus', async () => {
    if (!hydrated || leaving) return;
    try { const current = await auth('me'); if (current.user.id !== user.id) { leaving = true; location.replace('/'); } } catch {}
  });
  document.addEventListener('input', scheduleSave);
  document.addEventListener('change', scheduleSave);
  document.addEventListener('click', () => { if (!leaving) scheduleSave(); });
  document.addEventListener('visibilitychange', () => { if (document.hidden) save().catch(() => {}); });
  new MutationObserver(scheduleSave).observe($('chatLog'),{childList:true});
  async function start() {
    try {
      ({user} = await auth('me')); db = await openDb(); const state = await readState();
      if (state && state.version !== 1) throw new Error('衣橱数据版本暂不兼容，请保留浏览器数据并联系维护者');
      if (state && !Array.isArray(state.items)) throw new Error('无法读取衣橱，请保留网站数据后重试');
      itemsDb = state?.items ?? [];
      wardrobeRevision = state?.wardrobeRevision || 0;
      addLibrarySwitch($('itemCatRow'));
      addLibrarySwitch(document.querySelector('#screen-outfit .stage-card'));
      for (const [id,value] of Object.entries(state?.profile || {})) if (fields.includes(id) && $(id)) $(id).value = value;
      if (!state) $('userNickInput').value = user.nickname;
      for (const [key,value] of Object.entries(state?.face || {})) document.querySelectorAll('[data-fkey]').forEach(el => { if(el.dataset.fkey === key) el.value = value; });
      aiName = safeText($('aiNameInput').value.trim() || '小依');
      $('homeUserTitle').textContent = '你好，' + ($('userNickInput').value.trim() || user.nickname);
      $('authBtn').textContent = user.username + ' · 退出登录';
      $('authBtn').setAttribute('aria-label','退出登录');
      if (!state) $('chatLog').firstElementChild.textContent = '你好，' + user.nickname + '！我是小依，可以和我聊聊你的穿搭与妆容需求。';
      if (state?.chat) { $('chatLog').replaceChildren(); state.chat.forEach(msg => { const div = document.createElement('div'); div.className = 'msg ' + (msg.role === 'user' ? 'user' : 'ai'); div.textContent = msg.text; $('chatLog').append(div); }); }
      topIdx = Number(state?.topIdx) || 0; botIdx = Number(state?.botIdx) || 0;
      if (Array.isArray(state?.examplePosition)) positions.examples = state.examplePosition;
      selectLibrary(state?.library === 'examples' || (!itemsDb.length && state?.library !== 'personal') ? 'examples' : 'personal');
      if (state?.hair) document.querySelectorAll('#hairRow [data-hair]').forEach(el => { if(el.dataset.hair === state.hair) el.click(); });
      renderItems(); updateStageTryOn(); hydrated = true; await save(); overlay.hidden = true;
    } catch (error) {
      overlay.querySelector('p').textContent = error.message;
      const retry = document.createElement('button'); retry.textContent = '重新连接'; retry.onclick = () => location.reload(); overlay.append(retry);
    }
  }
  start();
})();
