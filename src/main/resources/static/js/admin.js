(async function () {
  const F = window.FixLoop;
  const { $, esc, ico, catIcon, initials, money, LABEL, api, toast, ask, openDrawer,
    renderDiag, renderSteps, renderStat, renderToolbar, renderDonutChart, renderColumnChart,
    renderAlerts, renderShell, hydrateVisuals } = F;

  const me = await F.requireActor('ADMIN');
  if (!me) return;

  let tab = 'overview';
  let q = '';
  let fl = '';
  let stats = null;
  let repairs = [];
  let techs = [];
  let customers = [];
  let notes = [];

  async function sync() {
    [stats, repairs, techs, customers, notes] = await Promise.all([
      api('/api/admin/analytics'),
      api('/api/repairs'),
      api('/api/admin/technicians'),
      api('/api/admin/customers'),
      api('/api/notifications')
    ]);
  }

  function barsHtml(obj, labelMap) {
    const entries = Object.entries(obj || {});
    if (!entries.length) return '<p class="mut">No data recorded yet.</p>';
    const max = Math.max(1, ...entries.map(([, v]) => v));
    return entries.map(([k, v]) => `<div class="hb">
      <span>${esc(labelMap && labelMap[k] || k)}</span>
      <div class="bar"><i class="brand" data-pct="${Math.round((v / max) * 100)}"></i></div>
      <b>${v}</b>
    </div>`).join('');
  }

  function repairCard(r) {
    let actions = '';
    if (r.status === 'REQUESTED') {
      const activeTechs = techs.filter(t => !t.blocked);
      actions = activeTechs.length
        ? `<div class="row start"><select id="as${r.id}"><option value="" disabled selected>Choose technician...</option>${activeTechs.map(t => `<option value="${t.userId}">${esc(t.name)} (${esc(t.skills || 'General')})</option>`).join('')}</select><button class="btn sm" data-act="assign" data-id="${r.id}">Assign technician</button></div>`
        : `<p class="mut sm">No active technicians available. <button class="link" data-act="addt">Create a technician account</button></p>`;
    }
    const canCancel = !['COMPLETED', 'CANCELLED', 'IN_PROGRESS'].includes(r.status);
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
        <div class="meta-item"><span>Technician</span><strong>${r.technicianName ? esc(r.technicianName) : 'Unassigned'}</strong></div>
        <div class="meta-item"><span>Estimate</span><strong>${r.estimatedCost ? money(r.estimatedCost) : '—'}</strong></div>
        <div class="meta-item"><span>Final Cost</span><strong>${r.finalCost ? money(r.finalCost) : '—'}</strong></div>
      </div>
      ${actions}
      <div class="card-foot">
        <button class="btn accent sm" data-act="diag" data-id="${r.id}">${ico('activity')}<span>Issue Diagnostics</span></button>
        ${canCancel ? `<button class="btn ghost sm" data-act="cancel" data-id="${r.id}">Cancel repair</button>` : ''}
      </div>
    </article>`;
  }

  function filteredRepairs() {
    const list = [...repairs].reverse().filter(r => (!fl || r.status === fl) && (r.productName + ' ' + r.issue + ' ' + r.ownerName).toLowerCase().includes(q.toLowerCase()));
    return list.length ? `<div class="stack">${list.map(repairCard).join('')}</div>`
      : '<div class="empty">No repair requests match your filter.</div>';
  }

  function pageMeta() {
    if (tab === 'overview') {
      const pending = repairs.filter(r => r.status === 'REQUESTED').length;
      const banner = pending
        ? `<div class="banner"><div><strong>${pending} repair request${pending === 1 ? '' : 's'} awaiting technician assignment</strong><p class="sm mut">Review diagnostics and assign an active technician.</p></div><button class="btn sm" data-act="goRequests">Review queue</button></div>`
        : '';
      return {
        title: 'Analytics Overview',
        subtitle: 'Live operational telemetry across customers, registered products, and repairs.',
        headerActions: `<button class="btn" data-act="addt">${ico('plus')}<span>Create technician account</span></button>`,
        body: `${banner}
          <div class="stats">
            ${renderStat('Customers', stats.customers, 'users', '', 'Registered accounts')}
            ${renderStat('Registered Products', stats.products, 'box', 'ok', 'Tracked warranties')}
            ${renderStat('Total Repairs', stats.repairs, 'wrench', 'warn', `${pending} awaiting assignment`)}
            ${renderStat('Avg. Repair Cost', money(stats.averageRepairCost), 'chart', 'accent', 'Completed jobs')}
          </div>
          <div class="grid-2">
            <div class="card"><h3>Repairs by status</h3>${renderDonutChart(stats.repairsByStatus, LABEL)}</div>
            <div class="card"><h3>Monthly repair volume</h3>${renderColumnChart(stats.repairsByMonth)}</div>
          </div>
          <div class="card"><h3>Repairs by category</h3>${barsHtml(stats.repairsByCategory)}</div>`
      };
    }
    if (tab === 'requests') {
      const chips = [['', 'All', repairs.length], ...Object.entries(LABEL).map(([k, v]) => [k, v, repairs.filter(r => r.status === k).length]).filter(x => x[2] > 0)];
      return {
        title: 'Repair Requests',
        subtitle: 'Triage incoming requests and assign qualified technicians.',
        headerActions: '',
        body: `${renderToolbar(chips, fl, q, 'Search requests...')}
          <div id="list">${filteredRepairs()}</div>`
      };
    }
    if (tab === 'techs') {
      const cards = techs.length ? `<div class="grid">${techs.map(t => {
        const openJobs = repairs.filter(r => r.technicianId === t.userId && !['COMPLETED', 'CANCELLED'].includes(r.status)).length;
        return `<article class="card">
          <div class="card-head">
            <div class="card-title-row">
              <span class="avatar light">${esc(initials(t.name))}</span>
              <div>
                <h3>${esc(t.name)}</h3>
                <p class="mut sm">${esc(t.email)}</p>
              </div>
            </div>
            ${t.blocked ? '<span class="tag bad">Blocked</span>' : '<span class="tag ok">Active</span>'}
          </div>
          <div class="meta-grid">
            <div class="meta-item"><span>Skills</span><strong>${esc(t.skills || 'General')}</strong></div>
            <div class="meta-item"><span>Rating</span><strong>${t.ratingCount ? `${Number(t.rating).toFixed(1)} (${t.ratingCount})` : '—'}</strong></div>
            <div class="meta-item"><span>Open Jobs</span><strong>${openJobs}</strong></div>
          </div>
          <div class="card-foot">
            <button class="btn ghost sm" data-act="blk" data-id="${t.userId}">${t.blocked ? 'Unblock technician' : 'Block technician'}</button>
          </div>
        </article>`;
      }).join('')}</div>` : '<div class="empty">No technicians yet. Create a technician account to assign repair jobs.</div>';
      return {
        title: 'Technicians',
        subtitle: 'Provision technician accounts, review ratings, and manage availability.',
        headerActions: `<button class="btn" data-act="addt">${ico('plus')}<span>Create technician account</span></button>`,
        body: cards
      };
    }
    if (tab === 'customers') {
      const rows = customers.length
        ? `<div class="table-wrap"><table><thead><tr><th>Customer</th><th>Email</th><th>Products</th><th>Repairs</th><th>Status</th><th>Action</th></tr></thead><tbody>
          ${customers.map(c => `<tr>
            <td><div class="user-cell"><span class="avatar light">${esc(initials(c.name))}</span><strong>${esc(c.name)}</strong></div></td>
            <td>${esc(c.email)}</td>
            <td class="num">${c.productCount}</td>
            <td class="num">${c.repairCount}</td>
            <td><span class="tag ${c.blocked ? 'bad' : 'ok'}">${c.blocked ? 'Blocked' : 'Active'}</span></td>
            <td><button class="btn ghost sm" data-act="blkc" data-id="${c.id}">${c.blocked ? 'Unblock' : 'Block'}</button></td>
          </tr>`).join('')}</tbody></table></div>`
        : '<div class="empty">No registered customers yet.</div>';
      return {
        title: 'Customers',
        subtitle: 'Directory of registered customer accounts and activity.',
        headerActions: '',
        body: rows
      };
    }
    if (tab === 'alerts') {
      return {
        title: 'Alerts & Notifications',
        subtitle: 'New repair requests and technician rejections requiring attention.',
        headerActions: '',
        body: renderAlerts(notes)
      };
    }
    return {
      title: 'Profile & Security',
      subtitle: 'Manage your administrator display name and password.',
      headerActions: '',
      body: `<div class="card">
        <h3>${esc(me.name)}</h3>
        <p class="mut">${esc(me.email)} · Administrator</p>
        <div class="row start mt-10">
          <button class="btn ghost sm" data-act="prof">Edit name</button>
          <button class="btn ghost sm" data-act="pw">Change password</button>
        </div>
      </div>`
    };
  }

  function render() {
    const unread = notes.filter(n => !n.read).length;
    const pendingAssign = repairs.filter(r => r.status === 'REQUESTED').length;
    const navItems = [
      ['overview', 'Analytics', 'chart'],
      ['requests', 'Repair Requests', 'wrench', pendingAssign],
      ['techs', 'Technicians', 'shield'],
      ['customers', 'Customers', 'users'],
      ['alerts', 'Alerts', 'bell', unread],
      ['profile', 'Profile & Security', 'user']
    ];
    const root = $('#root');
    root.innerHTML = renderShell({
      actorLabel: 'Admin Panel',
      navItems,
      tab,
      me,
      unreadCount: unread,
      ...pageMeta()
    });
    hydrateVisuals(root);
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
    goRequests: () => goTab('requests'),
    tab: (_, el) => goTab(el.dataset.t),
    out: () => F.signOut(),
    assign: id => {
      const sel = $('#as' + id);
      if (!sel || !sel.value) return toast('Choose a technician first.');
      run(() => api('/api/repairs/' + id + '/assign', { technicianId: Number(sel.value) }, 'PUT'), 'Technician assigned.');
    },
    cancel: id => ask('Cancel this repair request?', [], () =>
      run(() => api('/api/repairs/' + id + '/cancel', null, 'PUT'), 'Repair cancelled.'), 'Cancel repair'),
    diag: async id => {
      try {
        toast('Analyzing issue…');
        const r = repairs.find(x => x.id === id);
        const res = await api('/api/ai/diagnose', { repairId: id });
        openDrawer(r.productName, 'Issue Diagnostics', renderDiag(res));
      } catch (e) { toast(e.message); }
    },
    addt: () => ask('Create technician account', [
      { k: 'name', l: 'Full name' },
      { k: 'email', l: 'Email', t: 'email' },
      { k: 'password', l: 'Temporary password (6 or more characters)', t: 'password' },
      { k: 'skills', l: 'Skills (e.g. Laptop, Mobile, AC)', req: false }
    ], v => {
      if (v.password.length < 6) return toast('Password must have at least 6 characters.');
      run(() => api('/api/admin/technicians', {
        name: v.name,
        email: v.email,
        password: v.password,
        skills: v.skills || ''
      }), 'Technician account created.');
    }, 'Create account'),
    blk: id => {
      const t = techs.find(x => x.userId === id);
      const action = t && t.blocked ? 'Unblock' : 'Block';
      ask(`${action} technician ${t ? t.name : ''}?`, [], () =>
        run(() => api('/api/admin/technicians/' + id + '/block', null, 'PUT'), 'Technician updated.'), action);
    },
    blkc: id => {
      const c = customers.find(x => x.id === id);
      const action = c && c.blocked ? 'Unblock' : 'Block';
      ask(`${action} customer ${c ? c.name : ''}?`, [], () =>
        run(() => api('/api/admin/customers/' + id + '/block', null, 'PUT'), 'Customer updated.'), action);
    },
    prof: () => F.openEditName(me, render),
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
      if (list) list.innerHTML = filteredRepairs();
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
