/**
 * FoodSlot — Global UI Utilities  (assets/js/ui.js)
 * Toast notifications, spinners, loading overlays, fetch helpers
 */

/* ── Toast System ─────────────────────────────────────────────── */
const Toast = (() => {
  let container;

  function getContainer() {
    if (!container) {
      container = document.createElement('div');
      container.id = 'toast-container';
      document.body.appendChild(container);
    }
    return container;
  }

  function show(message, type = 'info', duration = 3500) {
    const icons = { success: '✓', error: '✕', info: '●', warning: '⚠' };
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.innerHTML = `<span style="font-size:1rem;">${icons[type] || '●'}</span><span>${message}</span>`;

    getContainer().appendChild(toast);

    // Auto-remove
    setTimeout(() => {
      toast.classList.add('leaving');
      toast.addEventListener('animationend', () => toast.remove());
    }, duration);

    return toast;
  }

  return {
    success: (msg, ms) => show(msg, 'success', ms),
    error:   (msg, ms) => show(msg, 'error',   ms),
    info:    (msg, ms) => show(msg, 'info',     ms),
    warning: (msg, ms) => show(msg, 'warning',  ms),
  };
})();


/* ── Loading Overlay ──────────────────────────────────────────── */
const Loader = (() => {
  let overlay;

  function get() {
    if (!overlay) {
      overlay = document.createElement('div');
      overlay.className = 'loading-overlay';
      overlay.innerHTML = `
        <div class="spinner spinner-lg"></div>
        <p id="loader-msg">Please wait…</p>`;
      document.body.appendChild(overlay);
    }
    return overlay;
  }

  return {
    show(msg = 'Please wait…') {
      const o = get();
      document.getElementById('loader-msg').textContent = msg;
      o.classList.add('active');
    },
    hide() {
      get().classList.remove('active');
    }
  };
})();


/* ── Button Loading State ─────────────────────────────────────── */
function btnLoading(btn, loading = true) {
  if (loading) {
    btn.dataset.origText = btn.innerHTML;
    btn.classList.add('btn-loading');
    btn.disabled = true;
  } else {
    btn.innerHTML = btn.dataset.origText || btn.innerHTML;
    btn.classList.remove('btn-loading');
    btn.disabled = false;
  }
}


/* ── Fetch Helper ─────────────────────────────────────────────── */
/* CSRF token (Spring Security) is published in <meta name="_csrf"> by the head fragment */
function csrfHeaders() {
  const token  = document.querySelector('meta[name="_csrf"]');
  const header = document.querySelector('meta[name="_csrf_header"]');
  return (token && header) ? { [header.content]: token.content } : {};
}

async function apiFetch(url, payload = null, opts = {}) {
  const options = {
    method:  payload ? 'POST' : 'GET',
    headers: { 'Content-Type': 'application/json', 'Accept': 'application/json', ...csrfHeaders() },
    credentials: 'same-origin',
    ...opts,
  };
  if (payload) options.body = JSON.stringify(payload);

  try {
    const res = await fetch(url, options);
    const type = res.headers.get('content-type') || '';
    if (!type.includes('application/json')) {
      // redirected to a login page or an error page
      return { error: res.status === 403
        ? 'Your session expired. Please reload the page and try again.'
        : 'Your session has expired. Please log in again.' };
    }
    return await res.json();
  } catch (err) {
    console.error('API error:', err);
    return { error: 'Network error. Please check your connection.' };
  }
}


/* ── Skeleton Loader ──────────────────────────────────────────── */
function showSkeletons(container, count = 3) {
  container.innerHTML = Array(count).fill(`
    <div class="card card-body" style="margin-bottom:1rem;">
      <div class="skeleton skeleton-title"></div>
      <div class="skeleton skeleton-text" style="width:80%"></div>
      <div class="skeleton skeleton-text" style="width:55%"></div>
      <div class="skeleton skeleton-card" style="margin-top:0.75rem;height:60px;"></div>
    </div>`).join('');
}


/* ── Confirm Dialog ───────────────────────────────────────────── */
function confirmAction(message) {
  return window.confirm(message);
}


/* ── Page Entry Animation ─────────────────────────────────────── */
document.addEventListener('DOMContentLoaded', () => {
  document.querySelectorAll('[data-animate]').forEach((el, i) => {
    el.style.animationDelay = `${i * 80}ms`;
    el.classList.add('page-enter');
  });
});


/* ── Auto-dismiss alerts ──────────────────────────────────────── */
document.addEventListener('DOMContentLoaded', () => {
  document.querySelectorAll('.alert[data-autodismiss]').forEach(el => {
    const ms = parseInt(el.dataset.autodismiss) || 4000;
    setTimeout(() => {
      el.style.transition = 'opacity 0.4s, height 0.4s';
      el.style.opacity = '0';
      setTimeout(() => el.remove(), 400);
    }, ms);
  });
});


/* ── Status Badge helper ──────────────────────────────────────── */
const statusClasses = {
  pending:   'badge-pending',
  confirmed: 'badge-confirmed',
  preparing: 'badge-preparing',
  ready:     'badge-ready',
  completed: 'badge-completed',
  cancelled: 'badge-cancelled',
};

function makeStatusBadge(status) {
  const cls = statusClasses[status] || 'badge-pending';
  return `<span class="badge ${cls}">${status}</span>`;
}


/* ── Format currency ──────────────────────────────────────────── */
function formatINR(amount) {
  return '₹' + parseFloat(amount).toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  });
}


/* ── Smooth scroll to element ─────────────────────────────────── */
function scrollTo(selector) {
  const el = document.querySelector(selector);
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' });
}
