/* FoodSlot — My Orders: cancel an order through POST /user/cancel-order */
(function () {
  'use strict';

  function showToast(msg, type) {
    const t = document.getElementById('toast');
    t.textContent = msg;
    t.className = 'toast show ' + type;
    setTimeout(() => { t.className = 'toast'; }, 3200);
  }

  async function cancelOrder(id, button) {
    if (!confirm('Cancel this order? This cannot be undone.')) return;
    button.disabled = true;
    const data = await apiFetch('/user/cancel-order', { order_id: Number(id) });
    if (data && data.success) {
      showToast('Order cancelled.', 'success');
      const card  = document.getElementById('order-' + id);
      const badge = card.querySelector('.status-badge');
      badge.textContent = 'Cancelled';
      badge.className = 'status-badge status-cancelled';
      button.remove();
    } else {
      showToast((data && data.error) || 'Could not cancel.', 'error');
      button.disabled = false;
    }
  }

  document.querySelectorAll('.btn-cancel').forEach(b =>
    b.addEventListener('click', () => cancelOrder(b.dataset.orderId, b)));
})();
