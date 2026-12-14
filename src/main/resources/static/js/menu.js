/* FoodSlot — customer menu page: time-slot selection, cart, live slot availability, order placement.
 * Prices shown here are for display only; the server recalculates every price from the database. */
(function () {
  'use strict';

  const app          = document.getElementById('orderApp');
  const restaurantId = Number(app.dataset.restaurantId);
  const locationId   = Number(app.dataset.locationId);

  let selectedSlotId    = null;
  let selectedSlotLabel = '';
  const cart = {};                 // { itemId: { name, price, qty } }
  const MAX_QTY = 50;

  const el = id => document.getElementById(id);
  const money = n => '₹' + Number(n).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  /* ── slots ─────────────────────────────────────────────── */
  function selectSlot(btn) {
    document.querySelectorAll('.slot-btn').forEach(b => b.classList.remove('selected'));
    btn.classList.add('selected');
    selectedSlotId    = btn.dataset.slotId;
    selectedSlotLabel = btn.dataset.slotLabel;
    const info = el('cartSlotInfo');
    info.style.display = 'block';
    info.textContent   = '⏰ ' + selectedSlotLabel;
    clearError();
    renderCart();
  }

  function bindSlotButtons() {
    document.querySelectorAll('.slot-btn').forEach(b => b.addEventListener('click', () => selectSlot(b)));
  }

  function clearSelectedSlot(message) {
    selectedSlotId = null;
    selectedSlotLabel = '';
    el('cartSlotInfo').style.display = 'none';
    const n = el('slotNotice');
    n.textContent = message;
    n.classList.add('show');
    renderCart();
  }

  /* Real-time availability: rebuild the slot grid from /user/check-slot */
  async function refreshSlots() {
    const data = await apiFetch('/user/check-slot?restaurant_id=' + restaurantId);
    if (!data || !Array.isArray(data.slots)) return null;   // keep the current grid on errors

    const grid = el('slotsGrid');
    grid.innerHTML = data.slots.map(s => `
      <button type="button" class="slot-btn${String(s.slot_id) === String(selectedSlotId) ? ' selected' : ''}"
              data-slot-id="${s.slot_id}"
              data-slot-label="${esc(s.date_label + ' · ' + s.start + '–' + s.end)}">
        <span class="slot-date">${esc(s.date_label)}</span>
        <span>${esc(s.start)} – ${esc(s.end)}</span>
        <span class="slot-date">${s.remaining} left</span>
      </button>`).join('');
    bindSlotButtons();
    el('noSlots').style.display = data.slots.length ? 'none' : '';

    if (selectedSlotId && !data.slots.some(s => String(s.slot_id) === String(selectedSlotId))) {
      clearSelectedSlot('The slot you selected is no longer available. Please choose another one.');
    }
    return data.slots;
  }

  /* ── cart ──────────────────────────────────────────────── */
  function addToCart(id, name, price) {
    if (!selectedSlotId) {
      alert('Please select a time slot before adding items.');
      return;
    }
    if (cart[id]) {
      if (cart[id].qty >= MAX_QTY) { showError('You can order at most ' + MAX_QTY + ' of one item.'); return; }
      cart[id].qty++;
    } else {
      cart[id] = { name, price, qty: 1 };
    }
    clearError();
    renderCart();
  }

  function changeQty(id, delta) {
    if (!cart[id]) return;
    cart[id].qty = Math.min(MAX_QTY, cart[id].qty + delta);
    if (cart[id].qty <= 0) delete cart[id];
    renderCart();
  }

  function renderCart() {
    const items   = Object.entries(cart);
    const empty   = el('cartEmpty');
    const itemsEl = el('cartItems');
    const footer  = el('cartFooter');

    if (items.length === 0) {
      empty.style.display  = 'block';
      itemsEl.innerHTML    = '';
      footer.style.display = 'none';
      return;
    }
    empty.style.display  = 'none';
    footer.style.display = 'block';

    let total = 0;
    itemsEl.innerHTML = items.map(([id, item]) => {
      const sub = item.price * item.qty;
      total += sub;
      return `
        <div class="cart-item">
          <div class="cart-item-name">${esc(item.name)}</div>
          <div class="qty-control">
            <button type="button" class="qty-btn" data-id="${id}" data-delta="-1">−</button>
            <span class="qty-num">${item.qty}</span>
            <button type="button" class="qty-btn" data-id="${id}" data-delta="1">+</button>
          </div>
          <div class="item-subtotal">${money(sub)}</div>
        </div>`;
    }).join('');
    el('cartTotal').textContent = money(total);
  }

  /* ── errors ────────────────────────────────────────────── */
  function showError(msg) { const e = el('orderError'); e.textContent = msg; e.classList.add('show'); }
  function clearError()   { el('orderError').classList.remove('show'); el('slotNotice').classList.remove('show'); }

  /* ── place order ───────────────────────────────────────── */
  async function placeOrder() {
    clearError();
    if (!selectedSlotId) { alert('Please select a time slot.'); return; }
    if (Object.keys(cart).length === 0) { alert('Your cart is empty.'); return; }

    const btn = el('checkoutBtn');
    btn.disabled    = true;
    btn.textContent = 'Placing Order...';

    // availability is re-checked right before submitting (the server checks again inside the transaction)
    const slots = await refreshSlots();
    if (slots && !slots.some(s => String(s.slot_id) === String(selectedSlotId))) {
      showError('Sorry, that time slot just became unavailable. Please pick another slot.');
      btn.disabled = false; btn.textContent = 'Place Order';
      return;
    }

    const payload = {
      restaurant_id: restaurantId,
      location_id:   locationId,
      slot_id:       Number(selectedSlotId),
      notes:         el('specialNotes').value,
      items: Object.entries(cart).map(([id, item]) => ({ item_id: Number(id), quantity: item.qty }))
    };

    const data = await apiFetch('/user/place-order', payload);
    if (data && data.success) {
      window.location.href = '/user/orders/' + data.order_id;
    } else {
      showError((data && data.error) || 'Failed to place order. Please try again.');
      btn.disabled    = false;
      btn.textContent = 'Place Order';
      refreshSlots();
    }
  }

  /* ── wiring ────────────────────────────────────────────── */
  document.querySelectorAll('.add-btn').forEach(b => b.addEventListener('click', () =>
    addToCart(b.dataset.itemId, b.dataset.itemName, parseFloat(b.dataset.itemPrice))));
  el('cartItems').addEventListener('click', e => {
    const b = e.target.closest('.qty-btn');
    if (b) changeQty(b.dataset.id, Number(b.dataset.delta));
  });
  el('checkoutBtn').addEventListener('click', placeOrder);
  bindSlotButtons();
  setInterval(refreshSlots, 30000);
})();
