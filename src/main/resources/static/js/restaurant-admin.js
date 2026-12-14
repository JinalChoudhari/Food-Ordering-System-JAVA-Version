/* FoodSlot — restaurant admin: expandable order items and AJAX status updates */
(function () {
  'use strict';

  const money = n => '₹' + parseFloat(n).toFixed(2);
  const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  /* "n item(s) ▾" toggles a list loaded from GET /restaurant-admin/orders/{id}/items */
  document.addEventListener('click', async e => {
    const btn = e.target.closest('.items-toggle');
    if (!btn) return;
    const id = btn.dataset.orderId;
    const el = document.getElementById('items-' + id);
    el.classList.toggle('open');
    if (el.classList.contains('open') && el.dataset.loaded !== '1') {
      const data = await apiFetch('/restaurant-admin/orders/' + id + '/items');
      if (data && Array.isArray(data.items)) {
        el.innerHTML = data.items.map(i => esc(i.item_name) + ' x' + i.quantity + ' — ' + money(i.subtotal)).join('<br>');
        el.dataset.loaded = '1';
      } else {
        el.textContent = (data && data.error) || 'Could not load items.';
      }
    }
  });

  /* Status <select>: POST /restaurant-admin/orders/status, then reload */
  document.addEventListener('change', async e => {
    const sel = e.target.closest('.status-select');
    if (!sel || !sel.value) return;
    sel.disabled = true;
    const data = await apiFetch('/restaurant-admin/orders/status',
      { order_id: Number(sel.dataset.orderId), status: sel.value });
    if (data && data.success) {
      location.reload();
    } else {
      alert((data && data.error) || 'Update failed.');
      sel.disabled = false;
      sel.value = '';
    }
  });

  /* confirm destructive actions: <form data-confirm="Are you sure?"> */
  document.addEventListener('submit', e => {
    const msg = e.target.dataset && e.target.dataset.confirm;
    if (msg && !window.confirm(msg)) e.preventDefault();
  });
})();
