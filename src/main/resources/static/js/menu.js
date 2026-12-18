// Shared header: opens the menu on small screens and marks the current page
(function () {
    // Account menu: close it with a click elsewhere or Escape
    var account = document.querySelector('.uc-account');
    if (account) {
        document.addEventListener('click', function (e) {
            if (account.open && !account.contains(e.target)) account.open = false;
        });
        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && account.open) {
                account.open = false;
                account.querySelector('summary').focus();
            }
        });
    }

    var button = document.querySelector('.uc-menu-btn');
    var menu = document.getElementById('uc-menu');
    if (!button || !menu) return;

    function toggle(open) {
        menu.classList.toggle('is-open', open);
        button.setAttribute('aria-expanded', open);
    }
    button.addEventListener('click', function () {
        toggle(button.getAttribute('aria-expanded') !== 'true');
    });
    menu.addEventListener('click', function (e) {
        if (e.target.closest('a')) toggle(false);
    });

    menu.querySelectorAll('.uc-menu-links a').forEach(function (link) {
        if (!link.hash && link.pathname === location.pathname) link.setAttribute('aria-current', 'page');
    });
})();
