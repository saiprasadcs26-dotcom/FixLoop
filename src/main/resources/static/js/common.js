(function () {
  const TOKEN_KEY = 'fixloop_jwt';
  const THEME_KEY = 'fixloop_theme';
  const ROLE_HOME = { CUSTOMER: '/customer', TECHNICIAN: '/technician', ADMIN: '/admin' };
  const STEPS = ['REQUESTED', 'ASSIGNED', 'ESTIMATE_SENT', 'APPROVED', 'IN_PROGRESS', 'COMPLETED'];
  const STEP_SHORT = {
    REQUESTED: 'Requested',
    ASSIGNED: 'Assigned',
    ESTIMATE_SENT: 'Estimate',
    APPROVED: 'Approved',
    IN_PROGRESS: 'Repairing',
    COMPLETED: 'Completed'
  };
  const LABEL = {
    REQUESTED: 'Requested',
    ASSIGNED: 'Assigned',
    ESTIMATE_SENT: 'Estimate sent',
    APPROVED: 'Approved',
    IN_PROGRESS: 'In progress',
    COMPLETED: 'Completed',
    CANCELLED: 'Cancelled'
  };
  const CATS = ['Laptop', 'Mobile', 'AC', 'Appliance', 'TV', 'Other'];

  const SVG = {
    box: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z"/><path d="m3.3 7 8.7 5 8.7-5"/><path d="M12 22V12"/></svg>',
    wrench: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76Z"/></svg>',
    bell: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.94 1.94 0 0 0 3.4 0"/></svg>',
    user: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>',
    users: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>',
    chart: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 3v18h18"/><path d="M18 17V9"/><path d="M13 17V5"/><path d="M8 17v-3"/></svg>',
    activity: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2"/></svg>',
    fileScan: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/><polyline points="14 2 14 8 20 8"/><line x1="8" x2="16" y1="13" y2="13"/><line x1="8" x2="16" y1="17" y2="17"/></svg>',
    search: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><path d="m21 21-4.3-4.3"/></svg>',
    plus: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14"/><path d="M12 5v14"/></svg>',
    logout: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" x2="9" y1="12" y2="12"/></svg>',
    sun: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>',
    moon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>',
    eye: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/></svg>',
    eyeOff: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9.88 9.88a3 3 0 1 0 4.24 4.24"/><path d="M10.73 5.08A10.43 10.43 0 0 1 12 5c7 0 10 7 10 7a13.16 13.16 0 0 1-1.67 2.68"/><path d="M6.61 6.61A13.526 13.526 0 0 0 2 12s3 7 10 7a9.74 9.74 0 0 0 5.39-1.61"/><line x1="2" x2="22" y1="2" y2="22"/></svg>',
    shield: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z"/><path d="m9 12 2 2 4-4"/></svg>',
    clock: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>',
    star: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>',
    mail: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect width="20" height="16" x="2" y="4" rx="2"/><path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7"/></svg>',
    lock: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect width="18" height="11" x="3" y="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>',
    key: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="7.5" cy="15.5" r="5.5"/><path d="m21 2-9.6 9.6"/><path d="m15.5 7.5 3 3L22 7l-3-3"/></svg>',
    upload: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" x2="12" y1="3" y2="15"/></svg>',
    refresh: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a9 9 0 0 0-9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/><path d="M3 12a9 9 0 0 0 9 9 9.75 9.75 0 0 0 6.74-2.74L21 16"/><path d="M16 16h5v5"/></svg>',
    x: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 6 6 18"/><path d="m6 6 12 12"/></svg>',
    laptop: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 16V7a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v9m16 0H4m16 0 1.28 2.55a1 1 0 0 1-.9 1.45H3.62a1 1 0 0 1-.9-1.45L4 16"/></svg>',
    phone: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect width="14" height="20" x="5" y="2" rx="2" ry="2"/><path d="M12 18h.01"/></svg>',
    wind: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17.7 7.7a2.5 2.5 0 1 1 1.8 4.3H2"/><path d="M9.6 4.6A2 2 0 1 1 11 8H2"/><path d="M12.6 19.4A2 2 0 1 0 14 16H2"/></svg>',
    tv: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect width="20" height="15" x="2" y="7" rx="2" ry="2"/><polyline points="17 2 12 7 7 2"/></svg>',
    cpu: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect width="16" height="16" x="4" y="4" rx="2"/><rect width="6" height="6" x="9" y="9" rx="1"/><path d="M15 2v2"/><path d="M15 20v2"/><path d="M2 15h2"/><path d="M2 9h2"/><path d="M20 15h2"/><path d="M20 9h2"/><path d="M9 2v2"/><path d="M9 20v2"/></svg>'
  };

  const ico = name => `<span class="ico">${SVG[name] || SVG.box}</span>`;
  const catIcon = cat => ({ Laptop: 'laptop', Mobile: 'phone', AC: 'wind', TV: 'tv', Appliance: 'cpu' }[cat] || 'box');
  const $ = (s, root = document) => root.querySelector(s);
  const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[c]));
  const today = () => new Date().toISOString().slice(0, 10);
  const addDays = (iso, n) => {
    const d = new Date(iso);
    d.setDate(d.getDate() + n);
    return d.toISOString().slice(0, 10);
  };
  const money = n => '₹' + Number(n || 0).toLocaleString('en-IN');
  const initials = name => String(name || 'U').trim().split(/\s+/).slice(0, 2).map(w => w[0]?.toUpperCase() || '').join('') || 'U';

  function initTheme() {
    const saved = localStorage.getItem(THEME_KEY);
    if (saved === 'dark') document.documentElement.setAttribute('data-theme', 'dark');
  }
  function isDark() { return document.documentElement.getAttribute('data-theme') === 'dark'; }
  function toggleTheme() {
    const next = isDark() ? 'light' : 'dark';
    if (next === 'dark') document.documentElement.setAttribute('data-theme', 'dark');
    else document.documentElement.removeAttribute('data-theme');
    localStorage.setItem(THEME_KEY, next);
  }
  initTheme();

  function getToken() { return localStorage.getItem(TOKEN_KEY); }
  function setToken(t) {
    if (t) localStorage.setItem(TOKEN_KEY, t);
    else localStorage.removeItem(TOKEN_KEY);
  }
  function homeFor(role) { return ROLE_HOME[role] || '/'; }

  function toast(msg, tone = '') {
    let t = $('#toast');
    if (!t) {
      t = document.createElement('div');
      t.id = 'toast';
      t.setAttribute('role', 'status');
      document.body.appendChild(t);
    }
    t.textContent = msg;
    t.className = tone ? `show ${tone}` : 'show';
    clearTimeout(toast._t);
    toast._t = setTimeout(() => t.classList.remove('show'), 2800);
  }

  async function api(path, body, method, signal) {
    const token = getToken();
    const isForm = body instanceof FormData;
    let res;
    try {
      res = await fetch(path, {
        method: method || (body !== undefined ? 'POST' : 'GET'),
        headers: {
          ...(isForm ? {} : { 'Content-Type': 'application/json' }),
          ...(token ? { Authorization: 'Bearer ' + token } : {})
        },
        body: body !== undefined ? (isForm ? body : JSON.stringify(body)) : undefined,
        signal
      });
    } catch (err) {
      if (err && err.name === 'AbortError') throw err;
      throw new Error('Cannot reach the server. Check your connection and try again.');
    }
    if (!res.ok) {
      let msg = res.status === 413 ? 'The file is larger than 5 MB.'
        : res.status === 401 ? 'Session expired. Please sign in again.'
        : res.status >= 502 ? 'Service temporarily unavailable. Please try again.'
        : 'Something went wrong.';
      try {
        const data = await res.json();
        if (data && data.message) msg = data.message;
      } catch (e) { }
      if (res.status === 401 && token && !path.startsWith('/api/auth/login')) {
        setToken(null);
        location.href = '/';
      }
      throw new Error(msg);
    }
    return res.status === 204 ? null : res.json();
  }

  function enhancePasswords(root = document) {
    root.querySelectorAll('input[type="password"]').forEach(input => {
      if (input.dataset.pwReady) return;
      input.dataset.pwReady = '1';
      const wrap = document.createElement('div');
      wrap.className = 'pw-wrap';
      input.parentNode.insertBefore(wrap, input);
      wrap.appendChild(input);

      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'pw-toggle';
      btn.innerHTML = `${ico('eye')}<span>Show</span>`;
      btn.setAttribute('aria-label', 'Show password');
      btn.addEventListener('click', () => {
        const show = input.type === 'password';
        input.type = show ? 'text' : 'password';
        btn.innerHTML = show ? `${ico('eyeOff')}<span>Hide</span>` : `${ico('eye')}<span>Show</span>`;
        btn.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
      });
      wrap.appendChild(btn);
    });
  }

  function attachStrengthMeter(input, meterEl) {
    if (!input || !meterEl) return;
    const bar = meterEl.querySelector('i');
    const txt = meterEl.querySelector('span');
    input.addEventListener('input', () => {
      const v = input.value;
      let score = 0;
      if (v.length >= 6) score++;
      if (v.length >= 10) score++;
      if (/[A-Z]/.test(v) && /[0-9]/.test(v)) score++;
      if (/[^A-Za-z0-9]/.test(v)) score++;
      const pct = v.length === 0 ? 0 : Math.min(100, score * 25 || 20);
      bar.style.width = pct + '%';
      bar.className = score <= 1 ? 'weak' : score === 2 ? 'fair' : 'strong';
      txt.textContent = v.length === 0 ? '' : score <= 1 ? 'Weak' : score === 2 ? 'Fair' : 'Strong';
    });
  }

  function ensureDialog() {
    let d = $('#dlg');
    if (!d) {
      d = document.createElement('dialog');
      d.id = 'dlg';
      document.body.appendChild(d);
    }
    return d;
  }

  function wireDropzones(root) {
    root.querySelectorAll('[data-dz]').forEach(dz => {
      const inp = dz.querySelector('input[type="file"]');
      const lbl = dz.querySelector('[data-dz-name]');
      const updateLabel = () => {
        const file = inp.files && inp.files[0];
        lbl.textContent = file ? `${file.name} (${Math.max(1, Math.round(file.size / 1024))} KB)` : 'Choose or drop invoice file';
      };
      inp.addEventListener('change', updateLabel);
      dz.addEventListener('dragover', e => { e.preventDefault(); dz.classList.add('drag'); });
      dz.addEventListener('dragleave', () => dz.classList.remove('drag'));
      dz.addEventListener('drop', e => {
        e.preventDefault();
        dz.classList.remove('drag');
        if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files.length) {
          inp.files = e.dataTransfer.files;
          updateLabel();
        }
      });
    });
  }

  function ask(title, fields, cb, okLabel = 'Save') {
    const d = ensureDialog();
    d.classList.remove('invoice-dialog');
    const body = fields.map(f => {
      if (f.t === 'file') {
        return `<div class="field-lbl">${esc(f.l)}</div>
          <div class="dropzone" data-dz>
            <input name="${f.k}" type="file" accept=".pdf,.png,.jpg,.jpeg" ${f.req === false ? '' : 'required'}>
            <div class="dropzone-ico">${ico('upload')}</div>
            <strong class="sm" data-dz-name>Choose or drop invoice file</strong>
            <p class="xs mut mt-6">PDF, PNG, or JPG up to 5 MB</p>
          </div>`;
      }
      let control;
      if (f.t === 'textarea') {
        control = `<textarea name="${f.k}" rows="3" ${f.req === false ? '' : 'required'}>${esc(f.v || '')}</textarea>`;
      } else if (f.t === 'select') {
        control = `<select name="${f.k}">${f.o.map(o => `<option value="${esc(o[0])}" ${String(o[0]) === String(f.v) ? 'selected' : ''}>${esc(o[1])}</option>`).join('')}</select>`;
      } else {
        const extra = f.t === 'number' ? 'min="0" step="any"' : '';
        control = `<input name="${f.k}" type="${f.t || 'text'}" value="${esc(f.v ?? '')}" placeholder="${esc(f.ph || '')}" ${f.req === false ? '' : 'required'} ${extra}>`;
      }
      return `<label>${esc(f.l)}${control}</label>`;
    }).join('');
    d.innerHTML = `<form method="dialog"><h3>${esc(title)}</h3>${body}
      <div class="row end mt-14"><button class="btn ghost" value="x" formnovalidate>Cancel</button><button class="btn" value="ok">${esc(okLabel)}</button></div></form>`;
    enhancePasswords(d);
    wireDropzones(d);
    d.querySelector('form').onsubmit = e => {
      if (e.submitter && e.submitter.value === 'ok') {
        cb(Object.fromEntries(new FormData(e.target)));
      }
    };
    if (!d.open) d.showModal();
  }

  function info(title, html) {
    const d = ensureDialog();
    d.classList.remove('invoice-dialog');
    d.innerHTML = `<form method="dialog"><h3>${esc(title)}</h3><div class="mt-10">${html}</div>
      <div class="row end mt-14"><button class="btn">Close</button></div></form>`;
    if (!d.open) d.showModal();
  }

  function ensureDrawer() {
    let bd = $('#drawerBd');
    let dr = $('#drawer');
    if (!bd) {
      bd = document.createElement('div');
      bd.id = 'drawerBd';
      bd.className = 'drawer-backdrop';
      bd.addEventListener('click', closeDrawer);
      document.body.appendChild(bd);
    }
    if (!dr) {
      dr = document.createElement('aside');
      dr.id = 'drawer';
      dr.className = 'drawer';
      document.body.appendChild(dr);
    }
    return { bd, dr };
  }

  function openDrawer(title, subtitle, bodyHtml) {
    const { bd, dr } = ensureDrawer();
    dr.innerHTML = `<div class="drawer-head">
        <div><h3>${esc(title)}</h3>${subtitle ? `<p class="mut sm mt-6">${esc(subtitle)}</p>` : ''}</div>
        <button type="button" class="icon-btn" id="drawerCloseBtn" aria-label="Close panel">${ico('x')}</button>
      </div>
      <div class="drawer-body">${bodyHtml}</div>`;
    dr.querySelector('#drawerCloseBtn').addEventListener('click', closeDrawer);
    requestAnimationFrame(() => {
      bd.classList.add('open');
      dr.classList.add('open');
    });
  }

  function closeDrawer() {
    $('#drawerBd')?.classList.remove('open');
    $('#drawer')?.classList.remove('open');
  }

  function renderDiag(d) {
    const sev = d.severity === 'CRITICAL' || d.severity === 'HIGH' ? 'bad' : d.severity === 'LOW' ? 'ok' : 'warn';
    const checks = (d.diyChecks || []).length
      ? `<ul>${d.diyChecks.map(c => `<li>${esc(c)}</li>`).join('')}</ul>`
      : '';
    return `<div class="diag-box"><div class="row flush"><strong>${ico('activity')} Diagnostic Summary</strong><span class="tag ${sev}">${esc(d.severity)}</span></div>
      <p class="mt-6">${esc(d.likelyCause)}</p>
      <div class="meta-grid mt-10">
        <div class="meta-item"><span>Est. Cost Range</span><strong>${money(d.estimatedCostMin)} – ${money(d.estimatedCostMax)}</strong></div>
        <div class="meta-item"><span>Suggested Skill</span><strong>${esc(d.recommendedSkill)}</strong></div>
      </div>
      ${d.warrantyAdvice ? `<p class="sm mt-10">${esc(d.warrantyAdvice)}</p>` : ''}
      ${checks ? `<p class="sm mt-10"><strong>Recommended checks first:</strong></p>${checks}` : ''}</div>`;
  }

  function renderSteps(status) {
    if (status === 'CANCELLED') {
      return '<div class="xs mut">Workflow cancelled</div>';
    }
    const idx = STEPS.indexOf(status);
    return `<div class="timeline">${STEPS.map((s, k) => {
      const cls = k < idx || status === 'COMPLETED' ? 'done' : k === idx ? 'cur' : '';
      return `<div class="tl-node ${cls}">
        <span class="tl-dot">${cls === 'done' ? '✓' : k + 1}</span>
        <span class="tl-lbl">${esc(STEP_SHORT[s])}</span>
      </div>`;
    }).join('')}</div>`;
  }

  function renderStat(label, value, iconName, tone = '', sub = '') {
    return `<div class="stat">
      <div>
        <span class="stat-label">${esc(label)}</span>
        <strong>${esc(value)}</strong>
        ${sub ? `<span class="stat-sub">${esc(sub)}</span>` : ''}
      </div>
      <span class="stat-ico ${tone}">${ico(iconName)}</span>
    </div>`;
  }

  function renderToolbar(chips, activeChip, q, placeholder) {
    return `<div class="toolbar">
      <div class="chips">${chips.map(([val, label, count]) => `<button type="button" class="chip ${activeChip === val ? 'on' : ''}" data-chip="${esc(val)}"><span>${esc(label)}</span><span class="chip-n">${count}</span></button>`).join('')}</div>
      <div class="search-box">${ico('search')}<input id="q" placeholder="${esc(placeholder)}" value="${esc(q)}"></div>
    </div>`;
  }

  function renderDonutChart(map, labelMap) {
    const entries = Object.entries(map || {}).filter(([, v]) => v > 0);
    const total = entries.reduce((s, [, v]) => s + v, 0);
    if (!total) return '<p class="mut">No repair status data yet.</p>';
    const palette = ['#1E3A5F', '#2E6F4E', '#B45309', '#475569', '#0F766E', '#64748B', '#991B1B'];
    const r = 56;
    const c = 2 * Math.PI * r;
    let offset = 0;
    const arcs = entries.map(([k, v], i) => {
      const len = (v / total) * c;
      const color = palette[i % palette.length];
      const circle = `<circle cx="76" cy="76" r="${r}" fill="none" stroke="${color}" stroke-width="18" stroke-dasharray="${len.toFixed(2)} ${(c - len).toFixed(2)}" stroke-dashoffset="${(-offset).toFixed(2)}" transform="rotate(-90 76 76)" />`;
      offset += len;
      return { circle, color, label: labelMap?.[k] || k, value: v };
    });
    return `<div class="donut-wrap">
      <svg class="donut-svg" viewBox="0 0 152 152" aria-label="Repairs by status chart">
        ${arcs.map(a => a.circle).join('')}
        <text x="76" y="74" class="donut-center">${total}</text>
        <text x="76" y="92" class="donut-sub">Total</text>
      </svg>
      <div class="legend">
        ${arcs.map(a => `<div class="legend-item"><span class="legend-left"><span class="swatch" data-bg="${a.color}"></span>${esc(a.label)}</span><strong class="num">${a.value}</strong></div>`).join('')}
      </div>
    </div>`;
  }

  function renderColumnChart(map) {
    const entries = Object.entries(map || {});
    if (!entries.length) return '<p class="mut">No monthly data yet.</p>';
    const max = Math.max(1, ...entries.map(([, v]) => v));
    const w = 420;
    const h = 185;
    const padL = 16;
    const padB = 26;
    const padT = 22;
    const chartH = h - padB - padT;
    const slot = (w - padL * 2) / entries.length;
    const barW = Math.min(34, slot * 0.56);

    const grid = [0, 0.5, 1].map(f => {
      const y = (padT + chartH * (1 - f)).toFixed(1);
      return `<line x1="${padL}" y1="${y}" x2="${w - padL}" y2="${y}" class="col-grid" />`;
    }).join('');

    const bars = entries.map(([k, v], i) => {
      const bh = Math.max(v > 0 ? 6 : 2, (v / max) * chartH);
      const x = padL + i * slot + (slot - barW) / 2;
      const y = padT + chartH - bh;
      const cx = x + barW / 2;
      return `<rect x="${x.toFixed(1)}" y="${y.toFixed(1)}" width="${barW.toFixed(1)}" height="${bh.toFixed(1)}" fill="url(#barGrad)" rx="6" />
        <text x="${cx.toFixed(1)}" y="${(y - 6).toFixed(1)}" class="col-val">${v}</text>
        <text x="${cx.toFixed(1)}" y="${(h - 7).toFixed(1)}" class="col-lbl">${esc(k.slice(5))}</text>`;
    }).join('');

    return `<svg class="col-chart" viewBox="0 0 ${w} ${h}" aria-label="Repairs by month chart">
      <defs><linearGradient id="barGrad" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#1E3A5F"/><stop offset="100%" stop-color="#334E68"/></linearGradient></defs>
      ${grid}${bars}</svg>`;
  }

  function renderAlerts(notes) {
    if (!notes.length) return '<div class="empty">You are all caught up.</div>';
    return `<div class="stack">${notes.map(n => `<div class="card"><div class="row flush"><p>${esc(n.message)}</p>${n.read ? '' : '<span class="tag warn">New</span>'}</div><p class="mut xs num">${esc(String(n.sentAt).slice(0, 16).replace('T', ' '))}</p></div>`).join('')}</div>`;
  }

  function renderShell({ actorLabel, navItems, tab, me, unreadCount, title, subtitle, headerActions, body }) {
    return `<div class="app">
      <aside>
        <div class="aside-brand">
          <div class="logo"><span class="logo-mark"></span>FixLoop</div>
          <span class="actor-pill">${esc(actorLabel)}</span>
        </div>
        ${navItems.map(([k, label, iconName, count]) => `<button class="nav ${tab === k ? 'on' : ''}" data-act="tab" data-t="${k}">
          <span class="nav-left">${ico(iconName)}<span>${esc(label)}</span></span>
          ${count ? `<span class="badge">${count}</span>` : ''}
        </button>`).join('')}
        <div class="who">
          <span class="avatar">${esc(initials(me.name))}</span>
          <div class="who-meta">
            <strong>${esc(me.name)}</strong>
            <span>${esc(me.email)}</span>
          </div>
          <button class="who-out" data-act="out" title="Sign out" aria-label="Sign out">${ico('logout')}</button>
        </div>
      </aside>
      <div class="workspace">
        <header class="topbar">
          <div>
            <div class="crumb">FixLoop · ${esc(actorLabel)}</div>
            <h2>${esc(title)}</h2>
            ${subtitle ? `<p class="topbar-sub">${esc(subtitle)}</p>` : ''}
          </div>
          <div class="row flush">
            ${headerActions || ''}
            <button class="icon-btn" data-act="refresh" title="Refresh data" aria-label="Refresh">${ico('refresh')}</button>
            <button class="icon-btn" data-act="goAlerts" title="Alerts" aria-label="Alerts">${ico('bell')}${unreadCount ? '<span class="bell-dot"></span>' : ''}</button>
            <button class="btn ghost sm" data-act="theme" title="Toggle theme">${ico(isDark() ? 'sun' : 'moon')}<span>${isDark() ? 'Light' : 'Dark'}</span></button>
          </div>
        </header>
        <main>${body}</main>
      </div>
    </div>`;
  }

  function hydrateVisuals(root = document) {
    root.querySelectorAll('[data-pct]').forEach(el => {
      el.style.width = el.dataset.pct + '%';
    });
    root.querySelectorAll('[data-bg]').forEach(el => {
      el.style.backgroundColor = el.dataset.bg;
    });
  }

  function openChangePassword() {
    ask('Change password', [
      { k: 'currentPassword', l: 'Current password', t: 'password' },
      { k: 'newPassword', l: 'New password (6 or more characters)', t: 'password' },
      { k: 'confirmPassword', l: 'Confirm new password', t: 'password' }
    ], async v => {
      if (v.newPassword !== v.confirmPassword) return toast('New passwords do not match.');
      if (v.newPassword.length < 6) return toast('Password must have at least 6 characters.');
      try {
        await api('/api/me/password', { currentPassword: v.currentPassword, newPassword: v.newPassword }, 'PUT');
        toast('Password updated.');
      } catch (e) { toast(e.message); }
    }, 'Update');
  }

  function openEditName(me, onDone) {
    ask('Edit display name', [{ k: 'name', l: 'Full name', v: me.name }], async v => {
      try {
        const res = await api('/api/me', { name: v.name }, 'PUT');
        me.name = res.name;
        toast('Profile updated.');
        onDone();
      } catch (e) { toast(e.message); }
    });
  }

  function showBootError(err, onRetry) {
    const root = $('#root');
    if (!root) return;
    root.innerHTML = `<div class="boot-state"><div class="boot-card">
      <h3>Unable to load workspace</h3>
      <p class="mut sm mt-10">${esc(err?.message || 'Unexpected error.')}</p>
      <div class="row mt-14"><button type="button" class="btn ghost" id="bootSignOut">Sign out</button><button type="button" class="btn" id="bootRetry">Retry</button></div>
    </div></div>`;
    $('#bootRetry')?.addEventListener('click', onRetry);
    $('#bootSignOut')?.addEventListener('click', signOut);
  }

  function startAutoRefresh(syncAndRender, intervalMs = 30000) {
    return setInterval(async () => {
      if (document.hidden) return;
      const tag = document.activeElement?.tagName;
      if (tag === 'INPUT' || tag === 'SELECT' || tag === 'TEXTAREA') return;
      if ($('#dlg')?.open || $('#drawer')?.classList.contains('open')) return;
      const y = window.scrollY;
      try {
        await syncAndRender();
        window.scrollTo(0, y);
      } catch (e) { }
    }, intervalMs);
  }

  async function requireActor(expectedRole) {
    if (!getToken()) {
      location.href = '/';
      return null;
    }
    try {
      const me = await api('/api/me');
      if (me.role !== expectedRole) {
        location.href = homeFor(me.role);
        return null;
      }
      setInterval(async () => {
        if (getToken()) {
          try {
            const refreshed = await api('/api/auth/refresh', {});
            setToken(refreshed.token);
          } catch (e) { }
        }
      }, 10 * 60 * 1000);
      return me;
    } catch (e) {
      if (!getToken()) {
        location.href = '/';
        return null;
      }
      showBootError(e, () => location.reload());
      return null;
    }
  }

  function signOut() {
    setToken(null);
    location.href = '/';
  }

  window.FixLoop = {
    $, esc, ico, catIcon, initials, today, addDays, money, STEPS, LABEL, CATS,
    getToken, setToken, homeFor, toast, api, enhancePasswords, attachStrengthMeter,
    isDark, toggleTheme, ensureDialog, wireDropzones, ask, info, openDrawer, closeDrawer, renderDiag, renderSteps,
    renderStat, renderToolbar, renderDonutChart, renderColumnChart, renderAlerts,
    renderShell, hydrateVisuals, openChangePassword, openEditName, showBootError, startAutoRefresh, requireActor, signOut
  };
})();
