/* FoodSlot — system admin: confirm dialogs for destructive forms: <form data-confirm="Are you sure?"> */
(function () {
  'use strict';
  document.addEventListener('submit', e => {
    const msg = e.target.dataset && e.target.dataset.confirm;
    if (msg && !window.confirm(msg)) e.preventDefault();
  });
})();
