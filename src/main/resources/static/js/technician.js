(async function () {
  const F = window.FixLoop;
  const { $, esc, ico, catIcon, money, LABEL, api, toast, ask, openDrawer,
    renderDiag, renderSteps, renderStat, renderToolbar, renderAlerts, renderShell } = F;

  let me = await F.requireActor('TECHNICIAN');
  if (!me) return;

  let tab = 'jobs';
  let q = '';
  let fl = '';
  let jobs = [];
  let notes = [];

  async function sync() {
    [me, jobs, notes] = await Promise.all([
      api('/api/me'),
      api('/api/repairs'),
      api('/api/notifications')
    ]);
  }

  function jobCard(r) {
    let actions = '';
    if (r.status === 'ASSIGNED') {
      actions = `<div class="row start">
        <button class="btn sm" data-act="est" data-id="${r.id}">Send estimate</button>
        <button class="btn ghost sm" data-act="rej" data-id="${r.id}">Return to admin</button>
      </div>`;
    } else if (r.status === 'APPROVED') {
      actions = `<div class="row start"><button class="btn sm" data-act="start" data-id="${r.id}">Start repair</button></div>`;
    } else if (r.status === 'IN_PROGRESS') {
      actions = `<div class="row start"><button class="btn sm" data-act="fin" data-id="${r.id}">Mark completed</button></div>`;
    }
    const tag = r.status === 'COMPLETED' ? 'ok' : r.status === 'CANCELLED' ? 'bad' : 'n';
    return `<article class="card">
      <div class="card-head">
        <div class="card-title-row">
          <span class="cat-badge">${ico(catIcon(r.category))}</span>
          <div>
            <h3>${esc(r.productName)}</h3>
            <p class="mut sm">${esc(r.category)}</p>
          </div>
        </div>
        <span class="tag ${tag}">${esc(LABEL[r.status] || r.status)}</span>
      </div>
      <p>${esc(r.issue)}</p>
      ${renderSteps(r.status)}
      <div class="meta-grid">
        <div class="meta-item"><span>Customer</span><strong>${esc(r.ownerName)}</strong></div>
        <div class="meta-item"><span>Estimate</span><strong>${r.estimatedCost ? money(r.estimatedCost) : '—'}</strong></div>
        <div class="meta-item"><span>Final Cost</span><strong>${r.finalCost ? money(r.finalCost) : '—'}</strong></div>
        <div class="meta-item"><span>Rating</span><strong>${r.rating ? `${r.rating}/5` : '—'}</strong></div>
      </div>
      ${r.feedbackComment ? `<p class="mut sm">Customer review: "${esc(r.feedbackComment)}"</p>` : ''}
      ${actions}
      <div class="card-foot">
        <button class="btn accent sm" data-act="diag" data-id="${r.id}">${ico('activity')}<span>Issue Diagnostics</span></button>
      </div>
    </article>`;
  }

  function filteredJobs() {
    const list = [...jobs].reverse().filter(r => (!fl || r.status === fl) && (r.productName + ' ' + r.issue + ' ' + r.ownerName).toLowerCase().includes(q.toLowerCase()));
    return list.length ? `<div class="stack">${list.map(jobCard).join('')}</div>`
      : '<div class="empty">No assigned jobs match your filter.</div>';
  }

  function pageMeta() {
    if (tab === 'jobs') {
      const pendingEst = jobs.filter(r => r.status === 'ASSIGNED').length;
      const active = jobs.filter(r => ['APPROVED', 'IN_PROGRESS'].includes(r.status)).length;
      const done = jobs.filter(r => r.status === 'COMPLETED').length;
      const rating = me.ratingCount ? `${Number(me.rating).toFixed(1)} (${me.ratingCount})` : '—';
      const chips = [['', 'All', jobs.length], ...Object.entries(LABEL).map(([k, v]) => [k, v, jobs.filter(r => r.status === k).length]).filter(x => x[2] > 0)];
      return {
        title: 'My Jobs',
        subtitle: 'Inspect assigned repair tickets, run diagnostics, and update repair status.',
        headerActions: `<span class="tag n">Skills: ${esc(me.skills || 'Not set')}</span>`,
        body: `<div class="stats">
            ${renderStat('Awaiting Estimate', pendingEst, 'clock', 'warn', 'Need your quote')}
            ${renderStat('Approved / Active', active, 'wrench', '', 'Ready or in progress')}
            ${renderStat('Completed Jobs', done, 'shield', 'ok', 'Closed repairs')}
            ${renderStat('Customer Rating', rating, 'star', 'accent', 'Verified feedback')}
          </div>
          ${renderToolbar(chips, fl, q, 'Search jobs...')}
          <div id="list">${filteredJobs()}</div>`
      };
    }
    if (tab === 'alerts') {
      return {
        title: 'Alerts & Notifications',
        subtitle: 'New job assignments, customer approvals, and cancellations.',
        headerActions: '',
        body: renderAlerts(notes)
      };
    }
    return {
      title: 'Profile & Skills',
      subtitle: 'Keep your specialist skills and account password up to date.',
      headerActions: '',
      body: `<div class="card">
        <h3>${esc(me.name)}</h3>
        <p class="mut">${esc(me.email)} · Technician account</p>
        <p><strong>Skills:</strong> ${esc(me.skills || 'None listed')}</p>
        <p class="mut sm num">${me.ratingCount ? `Average rating ${Number(me.rating).toFixed(1)} across ${me.ratingCount} completed repairs` : 'No customer ratings yet'}</p>
        <div class="row start mt-10">
          <button class="btn ghost sm" data-act="prof">Edit name</button>
          <button class="btn ghost sm" data-act="skills">Edit skills</button>
          <button class="btn ghost sm" data-act="pw">Change password</button>
        </div>
      </div>`
    };
  }

  function render() {
    const unread = notes.filter(n => !n.read).length;
    const navItems = [
      ['jobs', 'My Jobs', 'wrench'],
      ['alerts', 'Alerts', 'bell', unread],
      ['profile', 'Profile & Skills', 'user']
    ];
    $('#root').innerHTML = renderShell({
      actorLabel: 'Technician Panel',
      navItems,
      tab,
      me,
      unreadCount: unread,
      ...pageMeta()
    });
  }

  async function run(fn, msg) {
    try {
      await fn();
      await sync();
      if (msg) toast(msg, 'ok');
      render();
    } catch (e) { toast(e.message, 'err'); }
  }

  function goTab(target) {
    tab = target;
    q = '';
    fl = '';
    if (tab === 'alerts' && notes.some(n => !n.read)) {
      notes.forEach(n => n.read = true);
      api('/api/notifications/read-all', {}).catch(() => { });
    }
    render();
  }

  const actions = {
    theme: () => { F.toggleTheme(); render(); },
    refresh: () => run(() => Promise.resolve(), 'Refreshed.'),
    goAlerts: () => goTab('alerts'),
    tab: (_, el) => goTab(el.dataset.t),
    out: () => F.signOut(),
    est: id => ask('Send estimate', [{ k: 'cost', l: 'Estimated cost (₹)', t: 'number' }], v =>
      run(() => api('/api/repairs/' + id + '/estimate', { cost: Number(v.cost) }, 'PUT'), 'Estimate sent.'), 'Send'),
    rej: id => ask('Return job to admin?', [], () =>
      run(() => api('/api/repairs/' + id + '/reject', null, 'PUT'), 'Job returned to admin.'), 'Return job'),
    start: id => run(() => api('/api/repairs/' + id + '/start', null, 'PUT'), 'Repair started.'),
    fin: id => {
      const r = jobs.find(x => x.id === id);
      ask('Complete repair', [{ k: 'finalCost', l: 'Final cost (₹)', t: 'number', v: r.estimatedCost }], v =>
        run(() => api('/api/repairs/' + id + '/complete', { finalCost: Number(v.finalCost) }, 'PUT'), 'Marked completed.'), 'Complete');
    },
    diag: async id => {
      try {
        toast('Analyzing issue…');
        const r = jobs.find(x => x.id === id);
        const res = await api('/api/ai/diagnose', { repairId: id });
        openDrawer(r.productName, 'Issue Diagnostics', renderDiag(res));
      } catch (e) { toast(e.message); }
    },
    prof: () => F.openEditName(me, render),
    skills: () => ask('Update skills', [{ k: 'skills', l: 'Skills (e.g. Laptop, Mobile, AC)', v: me.skills || '' }], v =>
      run(() => api('/api/me/skills', { skills: v.skills }, 'PUT'), 'Skills updated.')),
    pw: () => F.openChangePassword()
  };

  document.addEventListener('click', e => {
    const chip = e.target.closest('[data-chip]');
    if (chip) {
      fl = chip.dataset.chip;
      render();
      return;
    }
    const btn = e.target.closest('[data-act]');
    if (btn && actions[btn.dataset.act]) actions[btn.dataset.act](Number(btn.dataset.id), btn);
  });

  document.addEventListener('input', e => {
    if (e.target.id === 'q') {
      q = $('#q').value;
      const list = $('#list');
      if (list) list.innerHTML = filteredJobs();
    }
  });

  try {
    await sync();
    render();
  } catch (e) {
    return F.showBootError(e, () => location.reload());
  }
  F.startAutoRefresh(async () => {
    await sync();
    render();
  });
})();
