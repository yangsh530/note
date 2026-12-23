(function () {
    var menuBtn = document.getElementById('pageMenuBtn');
    var menuPanel = document.getElementById('pageMenuPanel');
    if (!menuBtn || !menuPanel) {
        return;
    }

    function closeMenu() {
        menuPanel.hidden = true;
        menuBtn.setAttribute('aria-expanded', 'false');
    }

    menuBtn.addEventListener('click', function (event) {
        event.stopPropagation();
        var shouldOpen = menuPanel.hidden;
        menuPanel.hidden = !shouldOpen;
        menuBtn.setAttribute('aria-expanded', shouldOpen ? 'true' : 'false');
    });

    document.addEventListener('click', function (event) {
        if (!menuPanel.hidden && !menuPanel.contains(event.target) && !menuBtn.contains(event.target)) {
            closeMenu();
        }
    });

    document.addEventListener('keydown', function (event) {
        if (event.key === 'Escape') {
            closeMenu();
        }
    });
})();
