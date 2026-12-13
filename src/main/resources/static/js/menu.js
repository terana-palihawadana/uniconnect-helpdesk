// Shared header: opens the menu on small screens and marks the current page
(function () {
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
