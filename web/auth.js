/* Browser entry. Credentials stay in the form; the session is an HttpOnly cookie. */
(() => {
  const $ = id => document.getElementById(id);
  let registering = false, busy = false;
  const lockKey = () => 'aggrebeauty:lock:' + $('username').value.trim().toLowerCase();
  const readDeadline = key => { try { return Number(localStorage.getItem(key)) || 0; } catch { return 0; } };
  const writeDeadline = (key, value) => { try { localStorage.setItem(key, String(value)); } catch {} };
  const message = text => { $('auth-message').textContent = text; $('auth-message').hidden = !text; };
  const loading = (show, text) => {
    busy = show;
    $('loading-message').textContent = text || '正在打开你的专属衣橱…';
    $('brand-loading').hidden = !show;
    $('auth-shell').inert = show;
    tick();
  };
  function tick() {
    const remaining = Math.max(0, Math.ceil((Math.max(readDeadline(lockKey()), readDeadline('aggrebeauty:source-lock')) - Date.now()) / 1000));
    $('submit').disabled = busy || remaining > 0;
    $('submit').textContent = remaining ? `${remaining} 秒后重试` : registering ? '注册并进入' : '登录';
  }
  async function request(action, data = {}) {
    const response = await fetch('/web/auth/' + action, {
      method: 'POST', credentials: 'same-origin',
      headers: {'Content-Type': 'application/json'}, body: JSON.stringify(data),
      signal: AbortSignal.timeout(15000)
    });
    const result = await response.json();
    if (!response.ok) throw result;
    return result;
  }
  function enterApp() {
    try { localStorage.setItem('aggrebeauty:session-change', String(Date.now())); } catch {}
    location.replace('/app');
  }
  $('switch-mode').addEventListener('click', () => {
    registering = !registering;
    $('nickname-row').hidden = $('confirm-row').hidden = !registering;
    $('form-title').textContent = registering ? '遇见更好的自己' : '欢迎回来';
    $('form-intro').textContent = registering ? '创建账号，收藏属于你的风格' : '登录，开启你的专属衣橱';
    $('switch-mode').textContent = registering ? '已有账号？返回登录' : '还没有账号？立即注册';
    $('password').autocomplete = registering ? 'new-password' : 'current-password';
    $('password').value = $('confirm').value = '';
    message(''); tick();
    (registering ? $('nickname') : $('username')).focus();
  });
  document.querySelectorAll('[data-password]').forEach(button => button.addEventListener('click', () => {
    const input = $(button.dataset.password), visible = input.type === 'password';
    input.type = visible ? 'text' : 'password';
    button.textContent = visible ? '隐藏' : '显示';
    button.setAttribute('aria-label', (visible ? '隐藏' : '显示') + (input.id === 'confirm' ? '确认密码' : '密码'));
  }));
  $('username').addEventListener('input', tick);
  $('auth-form').addEventListener('submit', async event => {
    event.preventDefault(); tick();
    if ($('submit').disabled) return;
    const username = $('username').value.trim(), password = $('password').value, nickname = $('nickname').value.trim();
    if (!/^[A-Za-z0-9_]{3,32}$/.test(username)) { message('账号需要 3–32 位字母、数字或下划线'); $('username').focus(); return; }
    if (Array.from(password).length < 8 || Array.from(password).length > 64) { message('密码需要 8–64 位'); $('password').focus(); return; }
    if (registering && !nickname) { message('请填写昵称'); $('nickname').focus(); return; }
    if (registering && password !== $('confirm').value) { message('两次输入的密码不一致，请重新确认'); $('confirm').focus(); return; }
    message(''); loading(true, registering ? '正在为你准备专属衣橱…' : '正在登录你的账号…');
    try {
      await request(registering ? 'register' : 'login', {username, password, nickname});
      $('password').value = $('confirm').value = '';
      enterApp();
    } catch (error) {
      const texts = {
        account_not_found: '这个账号还没有注册，点击下方“立即注册”创建账号。',
        account_exists: '这个账号已经注册，请返回登录或换一个账号。',
        invalid_username: '账号需要 3–32 位字母、数字或下划线',
        invalid_password: '密码需要 8–64 位', invalid_nickname: '昵称需要 1–24 个字',
        account_locked: '连续输错 5 次，该账号已暂停登录，请等待倒计时结束。',
        rate_limited: '操作较频繁，请稍等后重试。'
      };
      if (error.retry_after) writeDeadline(error.error === 'rate_limited' ? 'aggrebeauty:source-lock' : lockKey(), Date.now() + error.retry_after * 1000);
      message(error.error === 'wrong_password' ? `密码不正确，还可以尝试 ${error.attempts_remaining} 次。` : texts[error.error] || '暂时连接不上账号服务，请确认服务窗口仍在运行，然后重试。');
      loading(false);
    }
  });
  setInterval(tick, 250);
  (async () => {
    const started = Date.now();
    try { await request('me'); enterApp(); return; }
    catch (error) { if (error.error !== 'session_expired') message('暂时连接不上账号服务，请确认服务窗口仍在运行，然后重试。'); }
    await new Promise(resolve => setTimeout(resolve, Math.max(0, 600 - (Date.now() - started))));
    $('auth-shell').hidden = false; loading(false);
  })();
})();
