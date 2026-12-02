(async function () {
  const F = window.FixLoop;
  const { $, esc, ico, catIcon, today, addDays, money, LABEL, CATS, api, toast, ensureDialog, wireDropzones,
    ask, info, openDrawer, renderDiag, renderSteps, renderStat, renderToolbar, renderAlerts, renderShell, hydrateVisuals } = F;

  const me = await F.requireActor('CUSTOMER');
  if (!me) return;

  let tab = 'products';
  let q = '';
  let fl = '';
  let products = [];
  let repairs = [];
  let notes = [];

  async function sync() {
    [products, repairs, notes] = await Promise.all([
      api('/api/products'),
      api('/api/repairs'),
      api('/api/notifications')
    ]);
  }

  function warrantyBadge(p) {
    if (p.warrantyStatus === 'EXPIRED') return ['Warranty expired', 'bad'];
    if (p.warrantyStatus === 'EXPIRING_SOON') return ['Expires in ' + p.warrantyDaysLeft + 'd', 'warn'];
    return ['Active · ' + p.warrantyDaysLeft + 'd left', 'ok'];
  }

  function healthInfo(p) {
    const usedMonths = Math.max(0, (Date.now() - new Date(p.purchaseDate)) / 2.63e9);
    const ratio = p.expectedLifespanMonths ? Math.min(1, usedMonths / p.expectedLifespanMonths) : 0;
    const label = ratio < 0.6 ? ['Healthy', 'ok'] : ratio < 1 ? ['Aging', 'warn'] : ['Past lifespan', 'bad'];
    return { ratio, label };
  }

  function productFields(p) {
    return [
      { k: 'name', l: 'Product name', v: p?.name },
      { k: 'category', l: 'Category', t: 'select', v: p?.category || 'Laptop', o: CATS.map(c => [c, c]) },
      { k: 'price', l: 'Price paid (₹)', t: 'number', v: p?.price },
      { k: 'purchaseDate', l: 'Purchase date', t: 'date', v: p?.purchaseDate || today() },
      { k: 'warrantyEndDate', l: 'Warranty ends on', t: 'date', v: p?.warrantyEndDate || addDays(today(), 365) },
      { k: 'expectedLifespanMonths', l: 'Expected lifespan (months)', t: 'number', v: p?.expectedLifespanMonths || 48 }
    ];
  }

  function productBody(v) {
    if (v.warrantyEndDate && v.purchaseDate && v.warrantyEndDate < v.purchaseDate) {
      throw new Error('The warranty cannot end before the purchase date.');
    }
    return {
      name: String(v.name || '').trim(),
      category: v.category,
      price: Number(v.price),
      purchaseDate: v.purchaseDate,
      warrantyEndDate: v.warrantyEndDate,
      expectedLifespanMonths: Number(v.expectedLifespanMonths)
    };
  }

  function hasOpenRepair(productId) {
    return repairs.some(r => r.productId === productId && !['COMPLETED', 'CANCELLED'].includes(r.status));
  }

  function productCard(p) {
    const w = warrantyBadge(p);
    const h = healthInfo(p);
    const activeRepair = hasOpenRepair(p.id);
    return `<article class="card">
      <div class="card-head">
        <div class="card-title-row">
          <span class="cat-badge">${ico(catIcon(p.category))}</span>
          <div>
            <h3>${esc(p.name)}</h3>
            <p class="mut sm">${esc(p.category)}</p>
          </div>
        </div>
        <span class="tag ${w[1]}">${esc(w[0])}</span>
      </div>
      <div class="meta-grid">
        <div class="meta-item"><span>Purchase Price</span><strong>${money(p.price)}</strong></div>
        <div class="meta-item"><span>Bought On</span><strong>${esc(p.purchaseDate)}</strong></div>
        <div class="meta-item"><span>Warranty End</span><strong>${esc(p.warrantyEndDate)}</strong></div>
      </div>
      <div>
        <div class="row flush"><span class="xs mut">Lifecycle condition</span><span class="xs mut">${esc(h.label[0])}</span></div>
        <div class="bar"><i class="${h.label[1]}" data-pct="${Math.round(h.ratio * 100)}"></i></div>
      </div>
      <div class="row start">
        ${activeRepair
          ? `<button class="btn accent sm" data-act="goRepairs">${ico('wrench')}<span>Repair in progress</span></button>`
          : `<button class="btn sm" data-act="req" data-id="${p.id}">${ico('wrench')}<span>Request repair</span></button>`}
        <button class="btn ghost sm" data-act="rec" data-id="${p.id}">Repair vs. replace</button>
      </div>
      <div class="card-foot">
        <button class="btn subtle sm" data-act="hist" data-id="${p.id}">History</button>
        <button class="btn subtle sm" data-act="edp" data-id="${p.id}">Edit</button>
        <button class="btn subtle sm" data-act="inv" data-id="${p.id}">${p.hasInvoice ? 'View invoice' : 'Upload invoice'}</button>
        ${p.hasInvoice ? `<button class="btn subtle sm" data-act="reinv" data-id="${p.id}">Replace</button>` : ''}
        <button class="link" data-act="delp" data-id="${p.id}">Delete</button>
      </div>
    </article>`;
  }

  function repairCard(r) {
    let actions = '';
    if (r.status === 'ESTIMATE_SENT' && r.recommendation) {
      const rc = r.recommendation;
      actions += `<div class="rec ${rc.repair ? '' : 'no'}"><strong>${rc.repair ? 'Recommendation: Repair' : 'Recommendation: Replace'}</strong><br>${rc.reasons.map(esc).join(' ')}</div>
        <div class="row start">
          <button class="btn sm" data-act="ok" data-id="${r.id}">Approve estimate</button>
          <button class="btn ghost sm" data-act="no" data-id="${r.id}">Reject estimate</button>
        </div>`;
    } else if (r.status === 'REQUESTED' || r.status === 'ASSIGNED') {
      actions += `<div class="row start"><button class="btn ghost sm" data-act="no" data-id="${r.id}">Cancel request</button></div>`;
    } else if (r.status === 'COMPLETED' && !r.rating) {
      actions += `<div class="row start"><button class="btn amber sm" data-act="rate" data-id="${r.id}">${ico('star')}<span>Rate &amp; review</span></button></div>`;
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
        <div class="meta-item"><span>Technician</span><strong>${r.technicianName ? esc(r.technicianName) : 'Pending'}</strong></div>
        <div class="meta-item"><span>Estimate</span><strong>${r.estimatedCost ? money(r.estimatedCost) : '—'}</strong></div>
        <div class="meta-item"><span>Final Cost</span><strong>${r.finalCost ? money(r.finalCost) : '—'}</strong></div>
        <div class="meta-item"><span>Rating</span><strong>${r.rating ? `${r.rating}/5` : '—'}</strong></div>
      </div>
      ${r.feedbackComment ? `<p class="mut sm">Your review: "${esc(r.feedbackComment)}"</p>` : ''}
      ${actions}
      <div class="card-foot">
        <button class="btn accent sm" data-act="diag" data-id="${r.id}">${ico('activity')}<span>Issue Diagnostics</span></button>
      </div>
    </article>`;
  }

  function filteredProducts() {
    const list = products.filter(p => (!fl || p.category === fl) && (p.name + ' ' + p.category).toLowerCase().includes(q.toLowerCase()));
    return list.length ? `<div class="grid">${list.map(productCard).join('')}</div>`
      : '<div class="empty">No products registered yet. Add a product manually or scan an invoice to auto-fill.</div>';
  }

  function filteredRepairs() {
    const list = [...repairs].reverse().filter(r => (!fl || r.status === fl) && (r.productName + ' ' + r.issue).toLowerCase().includes(q.toLowerCase()));
    return list.length ? `<div class="stack">${list.map(repairCard).join('')}</div>`
      : '<div class="empty">No repair requests match your filter.</div>';
  }

  function pageMeta() {
    if (tab === 'products') {
      const active = products.filter(p => p.warrantyStatus === 'ACTIVE').length;
      const expiring = products.filter(p => p.warrantyStatus === 'EXPIRING_SOON').length;
      const open = repairs.filter(r => !['COMPLETED', 'CANCELLED'].includes(r.status)).length;
      const chips = [['', 'All', products.length], ...CATS.map(c => [c, c, products.filter(p => p.category === c).length]).filter(x => x[2] > 0)];
      return {
        title: 'My Products',
        subtitle: 'Track warranty coverage, store invoices, and monitor lifecycle health.',
        headerActions: `<button class="btn ghost" data-act="scan">${ico('fileScan')}<span>Scan invoice</span></button><button class="btn" data-act="addp">${ico('plus')}<span>Add product</span></button>`,
        body: `<div class="stats">
            ${renderStat('Registered Products', products.length, 'box', '', 'Tracked in your account')}
            ${renderStat('Active Warranties', active, 'shield', 'ok', 'Covered for service')}
            ${renderStat('Expiring Within 30d', expiring, 'clock', 'warn', 'Book checkups soon')}
            ${renderStat('Open Repairs', open, 'wrench', 'accent', 'In active workflow')}
          </div>
          ${renderToolbar(chips, fl, q, 'Search products...')}
          <div id="list">${filteredProducts()}</div>`
      };
    }
    if (tab === 'repairs') {
      const chips = [['', 'All', repairs.length], ...Object.entries(LABEL).map(([k, v]) => [k, v, repairs.filter(r => r.status === k).length]).filter(x => x[2] > 0)];
      return {
        title: 'My Repairs',
        subtitle: 'Review technician estimates, run diagnostics, and track live progress.',
        headerActions: '',
        body: `${renderToolbar(chips, fl, q, 'Search repairs...')}
          <div id="list">${filteredRepairs()}</div>`
      };
    }
    if (tab === 'alerts') {
      return {
        title: 'Alerts & Notifications',
        subtitle: 'Warranty expiration reminders and repair status updates.',
        headerActions: '',
        body: renderAlerts(notes)
      };
    }
    return {
      title: 'Profile & Security',
      subtitle: 'Manage your account display name and password.',
      headerActions: '',
      body: `<div class="card">
        <h3>${esc(me.name)}</h3>
        <p class="mut">${esc(me.email)} · Customer account</p>
        <div class="row start mt-10">
          <button class="btn ghost sm" data-act="prof">Edit name</button>
          <button class="btn ghost sm" data-act="pw">Change password</button>
        </div>
      </div>`
    };
  }

  function render() {
    const unread = notes.filter(n => !n.read).length;
    const navItems = [
      ['products', 'My Products', 'box'],
      ['repairs', 'My Repairs', 'wrench'],
      ['alerts', 'Alerts', 'bell', unread],
      ['profile', 'Profile & Security', 'user']
    ];
    const meta = pageMeta();
    const root = $('#root');
    root.innerHTML = renderShell({
      actorLabel: 'Customer Panel',
      navItems,
      tab,
      me,
      unreadCount: unread,
      ...meta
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

  async function openInvoice(id) {
    try {
      const res = await fetch('/api/products/' + id + '/invoice', {
        headers: { Authorization: 'Bearer ' + F.getToken() }
      });
      if (!res.ok) throw new Error('Could not open the invoice.');
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const p = products.find(x => x.id === id);
      const isImg = blob.type.startsWith('image/');
      const ext = blob.type === 'application/pdf' ? 'pdf' : blob.type === 'image/png' ? 'png' : 'jpg';
      const d = ensureDialog();
      d.classList.add('invoice-dialog');
      const preview = isImg
        ? `<img src="${url}" alt="Invoice preview">`
        : `<object data="${url}" type="${esc(blob.type || 'application/pdf')}"><p class="mut sm">Preview unavailable in this browser. Use Download or Open in new tab below.</p></object>`;
      d.innerHTML = `<form method="dialog"><h3>${esc(p ? p.name + ' — Invoice' : 'Invoice')}</h3>
        <div class="invoice-preview">${preview}</div>
        <div class="row mt-14">
          <div class="row start flush">
            <a class="btn ghost" href="${url}" download="invoice.${ext}">Download</a>
            <a class="btn ghost" href="${url}" target="_blank" rel="noopener">Open in new tab</a>
          </div>
          <button class="btn" value="x">Close</button>
        </div></form>`;
      d.addEventListener('close', () => {
        d.classList.remove('invoice-dialog');
        URL.revokeObjectURL(url);
      }, { once: true });
      if (!d.open) d.showModal();
    } catch (e) { toast(e.message); }
  }

  function openScanDialog() {
    const d = ensureDialog();
    d.classList.remove('invoice-dialog');
    d.innerHTML = `<form id="scanForm"><h3>Scan invoice</h3>
      <div class="field-lbl">Invoice document or photo</div>
      <div class="dropzone" data-dz>
        <input name="f" type="file" accept=".pdf,.png,.jpg,.jpeg" required>
        <div class="dropzone-ico">${ico('upload')}</div>
        <strong class="sm" data-dz-name>Choose or drop invoice file</strong>
        <p class="xs mut mt-6">PDF, PNG, or JPG up to 5 MB</p>
      </div>
      <div id="scanStatus"></div>
      <div class="row end mt-14">
        <button type="button" class="btn ghost" id="scanCancelBtn">Cancel</button>
        <button type="submit" class="btn" id="scanSubmitBtn">Scan</button>
      </div></form>`;
    wireDropzones(d);

    let controller = null;
    const form = d.querySelector('#scanForm');
    const fileInput = form.querySelector('input[name="f"]');
    const statusBox = d.querySelector('#scanStatus');
    const submitBtn = d.querySelector('#scanSubmitBtn');
    const cancelBtn = d.querySelector('#scanCancelBtn');

    const closeScan = () => {
      if (controller) controller.abort();
      if (d.open) d.close();
    };
    cancelBtn.addEventListener('click', closeScan);
    d.addEventListener('cancel', () => { if (controller) controller.abort(); }, { once: true });

    form.addEventListener('submit', async e => {
      e.preventDefault();
      const file = fileInput.files && fileInput.files[0];
      if (!(file instanceof File) || file.size === 0) {
        return toast('Choose a PDF, PNG, or JPG invoice file first.');
      }
      controller = new AbortController();
      submitBtn.disabled = true;
      submitBtn.textContent = 'Scanning…';
      fileInput.disabled = true;
      statusBox.innerHTML = '<div class="scan-status"><span class="spinner"></span><span>Reading invoice details with AI…</span></div>';

      try {
        const fd = new FormData();
        fd.append('file', file);
        const ex = await api('/api/ai/extract-invoice', fd, 'POST', controller.signal);
        if (d.open) d.close();
        const pre = {
          name: ex.name,
          category: ex.category,
          price: ex.price,
          purchaseDate: ex.purchaseDate,
          warrantyEndDate: ex.warrantyEndDate,
          expectedLifespanMonths: ex.expectedLifespanMonths
        };
        ask('Review extracted product', productFields(pre), async fv => {
          let created;
          try {
            created = await api('/api/products', productBody(fv));
          } catch (err) {
            toast(err.message, 'err');
            return;
          }
          try {
            const up = new FormData();
            up.append('file', file);
            await api('/api/products/' + created.id + '/invoice', up);
            await sync();
            toast('Product and invoice saved.', 'ok');
            render();
          } catch (err) {
            await sync();
            render();
            toast('Product saved, but invoice upload failed: ' + err.message, 'err');
          }
        });
        if (ex.notes) toast(ex.notes);
      } catch (err) {
        if (err.name === 'AbortError') return;
        if (d.open) d.close();
        info('Could not scan invoice', `<div class="alert-msg err">${esc(err.message)}</div><p class="sm mut">Check that the server invoice-extraction API key is configured in <code>.env</code>, or use <strong>Add product</strong> to enter details manually.</p>`);
      }
    });
    if (!d.open) d.showModal();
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
    goRepairs: () => goTab('repairs'),
    tab: (_, el) => goTab(el.dataset.t),
    out: () => F.signOut(),
    addp: () => ask('Add product', productFields(), v => run(() => api('/api/products', productBody(v)), 'Product added.')),
    edp: id => {
      const p = products.find(x => x.id === id);
      ask('Edit product', productFields(p), v => run(() => api('/api/products/' + id, productBody(v), 'PUT'), 'Product updated.'));
    },
    delp: id => {
      const p = products.find(x => x.id === id);
      ask('Delete ' + p.name + '?', [], () => run(() => api('/api/products/' + id, undefined, 'DELETE'), 'Product deleted.'), 'Delete');
    },
    scan: () => openScanDialog(),
    inv: id => {
      const p = products.find(x => x.id === id);
      if (p.hasInvoice) return openInvoice(id);
      ask('Upload invoice', [{ k: 'f', l: 'Invoice document or photo', t: 'file' }], v => {
        const fd = new FormData();
        fd.append('file', v.f);
        run(() => api('/api/products/' + id + '/invoice', fd), 'Invoice uploaded.');
      }, 'Upload');
    },
    reinv: id => ask('Replace invoice', [{ k: 'f', l: 'New invoice document or photo', t: 'file' }], v => {
      const fd = new FormData();
      fd.append('file', v.f);
      run(() => api('/api/products/' + id + '/invoice', fd), 'Invoice updated.');
    }, 'Upload'),
    rec: id => ask('Repair or replace?', [{ k: 'cost', l: 'Repair cost you were quoted (₹), optional', t: 'number', req: false }], async v => {
      try {
        const p = products.find(x => x.id === id);
        const rc = await api('/api/products/' + id + '/recommendation' + (v.cost ? '?cost=' + encodeURIComponent(v.cost) : ''));
        setTimeout(() => info(p.name, `<div class="rec ${rc.repair ? '' : 'no'}"><strong>${rc.repair ? 'Recommendation: Repair' : 'Recommendation: Replace'}</strong><br>${rc.reasons.map(esc).join(' ')}</div>`));
      } catch (e) { toast(e.message); }
    }, 'Check'),
    hist: id => {
      const p = products.find(x => x.id === id);
      const list = repairs.filter(r => r.productId === id);
      const body = `<div class="meta-grid">
          <div class="meta-item"><span>Category</span><strong>${esc(p.category)}</strong></div>
          <div class="meta-item"><span>Price</span><strong>${money(p.price)}</strong></div>
          <div class="meta-item"><span>Warranty</span><strong>${esc(p.warrantyEndDate)}</strong></div>
        </div>` + (list.length
          ? list.map(r => `<div class="card"><div class="row flush"><strong>${esc(LABEL[r.status] || r.status)}</strong><span class="xs mut num">${r.finalCost ? money(r.finalCost) : ''}</span></div><p class="sm">${esc(r.issue)}</p></div>`).join('')
          : '<div class="empty">No repairs recorded yet for this product.</div>');
      openDrawer(p.name, 'Product details & repair history', body);
    },
    req: id => {
      let d = $('#dlg');
      if (!d) { d = document.createElement('dialog'); d.id = 'dlg'; document.body.appendChild(d); }
      d.innerHTML = `<form method="dialog"><h3>Request a repair</h3>
        <label>Describe the issue<textarea name="issue" id="reqIssue" rows="3" required placeholder="Explain symptoms, error messages, or damage..."></textarea></label>
        <div id="reqDiag"></div>
        <div class="row mt-14"><button type="button" class="btn accent sm" id="reqAiBtn">${ico('activity')}<span>Quick Diagnostics</span></button>
        <div class="row end flush"><button class="btn ghost" value="x" formnovalidate>Cancel</button><button class="btn" value="ok">Send request</button></div></div></form>`;
      d.querySelector('#reqAiBtn').onclick = async () => {
        const issue = $('#reqIssue').value.trim();
        if (!issue) return toast('Describe the issue first.');
        const box = $('#reqDiag');
        box.innerHTML = '<p class="mut sm mt-10">Analyzing issue…</p>';
        try {
          box.innerHTML = renderDiag(await api('/api/ai/diagnose', { productId: id, issue }));
        } catch (e) { box.innerHTML = ''; toast(e.message); }
      };
      d.querySelector('form').onsubmit = e => {
        if (e.submitter && e.submitter.value === 'ok') {
          const issue = $('#reqIssue').value;
          tab = 'repairs';
          run(() => api('/api/repairs', { productId: id, issue }), 'Repair requested.');
        }
      };
      d.showModal();
    },
    diag: async id => {
      try {
        toast('Analyzing issue…');
        const r = repairs.find(x => x.id === id);
        const res = await api('/api/ai/diagnose', { repairId: id });
        openDrawer(r.productName, 'Issue Diagnostics', renderDiag(res));
      } catch (e) { toast(e.message); }
    },
    ok: id => run(() => api('/api/repairs/' + id + '/approve', null, 'PUT'), 'Estimate approved.'),
    no: id => run(() => api('/api/repairs/' + id + '/cancel', null, 'PUT'), 'Repair cancelled.'),
    rate: id => ask('Rate & review this repair', [
      { k: 'rating', l: 'Rating', t: 'select', v: 5, o: [[5, '5 - Excellent'], [4, '4 - Good'], [3, '3 - Okay'], [2, '2 - Poor'], [1, '1 - Bad']] },
      { k: 'comment', l: 'Review comment (optional)', t: 'textarea', req: false }
    ], v => run(() => api('/api/repairs/' + id + '/feedback', { rating: Number(v.rating), comment: v.comment || '' }), 'Thanks for your feedback.'), 'Submit'),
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
      if (list) list.innerHTML = tab === 'products' ? filteredProducts() : filteredRepairs();
      if (list) hydrateVisuals(list);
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
