(function () {
  const { $, ico, api, getToken, setToken, homeFor, enhancePasswords, attachStrengthMeter, isDark, toggleTheme } = window.FixLoop;

  document.querySelectorAll('[data-ico]').forEach(el => {
    el.innerHTML = ico(el.dataset.ico);
  });

  const themeBtn = $('#authThemeBtn');
  function syncThemeBtn() {
    if (!themeBtn) return;
    themeBtn.innerHTML = `${ico(isDark() ? 'sun' : 'moon')}<span>${isDark() ? 'Light' : 'Dark'}</span>`;
  }
  syncThemeBtn();
  if (themeBtn) {
    themeBtn.addEventListener('click', () => {
      toggleTheme();
      syncThemeBtn();
    });
  }

  const forms = {
    login: $('#loginForm'),
    register: $('#registerForm'),
    forgot: $('#forgotForm'),
    reset: $('#resetForm')
  };
  const msgBox = $('#authMsg');
  const tabBtns = document.querySelectorAll('[data-auth-tab]');

  function showMsg(text, ok) {
    if (!text) {
      msgBox.className = 'alert-msg hidden';
      msgBox.textContent = '';
      return;
    }
    msgBox.className = 'alert-msg ' + (ok ? 'ok' : 'err');
    msgBox.textContent = text;
  }

  function showTab(name) {
    showMsg('');
    Object.entries(forms).forEach(([k, form]) => {
      form.classList.toggle('hidden', k !== name);
    });
    tabBtns.forEach(btn => {
      btn.classList.toggle('on', btn.dataset.authTab === name);
    });
  }

  async function initSessionCheck() {
    if (!getToken()) return;
    try {
      const me = await api('/api/me');
      location.href = homeFor(me.role);
    } catch (e) {
      setToken(null);
    }
  }

  enhancePasswords(document);
  attachStrengthMeter($('#regPw'), $('#regMeter'));
  attachStrengthMeter($('#resetPw'), $('#resetMeter'));

  tabBtns.forEach(btn => {
    btn.addEventListener('click', () => showTab(btn.dataset.authTab));
  });
  $('#goForgotBtn').addEventListener('click', () => showTab('forgot'));
  $('#goResetBtn').addEventListener('click', () => showTab('reset'));
  $('#backLoginBtn').addEventListener('click', () => showTab('login'));

  const params = new URLSearchParams(location.search);
  const resetToken = params.get('resetToken');
  if (resetToken) {
    showTab('reset');
    forms.reset.elements.token.value = resetToken;
  } else {
    initSessionCheck();
  }

  async function withBusy(form, busyLabel, fn) {
    const btn = form.querySelector('button[type="submit"]');
    const orig = btn ? btn.textContent : '';
    if (btn) {
      btn.disabled = true;
      btn.textContent = busyLabel;
    }
    try {
      await fn();
    } finally {
      if (btn) {
        btn.disabled = false;
        btn.textContent = orig;
      }
    }
  }

  forms.login.addEventListener('submit', async e => {
    e.preventDefault();
    showMsg('');
    const f = new FormData(e.target);
    await withBusy(e.target, 'Signing in…', async () => {
      try {
        const res = await api('/api/auth/login', {
          email: String(f.get('email')).trim(),
          password: String(f.get('password'))
        });
        setToken(res.token);
        location.href = homeFor(res.role);
      } catch (err) {
        showMsg(err.message, false);
      }
    });
  });

  forms.register.addEventListener('submit', async e => {
    e.preventDefault();
    showMsg('');
    const f = new FormData(e.target);
    const pw = String(f.get('password'));
    const confirm = String(f.get('confirmPassword'));
    if (pw !== confirm) {
      showMsg('Passwords do not match.', false);
      return;
    }
    await withBusy(e.target, 'Creating account…', async () => {
      try {
        const res = await api('/api/auth/register', {
          name: String(f.get('name')).trim(),
          email: String(f.get('email')).trim(),
          password: pw
        });
        setToken(res.token);
        location.href = homeFor(res.role);
      } catch (err) {
        showMsg(err.message, false);
      }
    });
  });

  forms.forgot.addEventListener('submit', async e => {
    e.preventDefault();
    showMsg('');
    const f = new FormData(e.target);
    await withBusy(e.target, 'Sending…', async () => {
      try {
        const res = await api('/api/auth/forgot-password', {
          email: String(f.get('email')).trim()
        });
        showMsg(res.message, true);
      } catch (err) {
        showMsg(err.message, false);
      }
    });
  });

  forms.reset.addEventListener('submit', async e => {
    e.preventDefault();
    showMsg('');
    const f = new FormData(e.target);
    const pw = String(f.get('newPassword'));
    const confirm = String(f.get('confirmPassword'));
    if (pw !== confirm) {
      showMsg('Passwords do not match.', false);
      return;
    }
    await withBusy(e.target, 'Updating…', async () => {
      try {
        const res = await api('/api/auth/reset-password', {
          token: String(f.get('token')).trim(),
          newPassword: pw
        });
        showTab('login');
        showMsg(res.message, true);
      } catch (err) {
        showMsg(err.message, false);
      }
    });
  });
})();
