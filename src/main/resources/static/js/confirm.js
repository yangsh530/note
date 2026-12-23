(function () {
    var popover = document.getElementById('confirmPopover');
    if (!popover) {
        return;
    }
    var textEl = document.getElementById('confirmText');
    var okBtn = popover.querySelector('.confirm-ok');
    var cancelBtn = popover.querySelector('.confirm-cancel');
    var pendingForm = null;

    function open(form, anchor) {
        pendingForm = form;
        textEl.textContent = form.getAttribute('data-confirm') || '确认删除？';
        popover.hidden = false;
        var rect = anchor.getBoundingClientRect();
        var popH = popover.offsetHeight;
        var popW = popover.offsetWidth;
        var top = rect.bottom + 6;
        if (top + popH > window.innerHeight - 8) {
            top = Math.max(8, rect.top - popH - 6);
        }
        var left = rect.left + rect.width / 2 - popW / 2;
        left = Math.max(8, Math.min(left, window.innerWidth - popW - 8));
        popover.style.top = top + 'px';
        popover.style.left = left + 'px';
    }

    function close() {
        popover.hidden = true;
        pendingForm = null;
    }

    document.addEventListener('submit', function (event) {
        var form = event.target;
        if (!form.matches || !form.matches('form[data-confirm]')) {
            return;
        }
        event.preventDefault();
        var anchor = (event.submitter && event.submitter.tagName === 'BUTTON')
            ? event.submitter
            : form.querySelector('button[type="submit"]') || form;
        open(form, anchor);
    }, true);

    okBtn.addEventListener('click', function () {
        var form = pendingForm;
        close();
        if (form) {
            form.submit();
        }
    });

    cancelBtn.addEventListener('click', close);

    document.addEventListener('click', function (event) {
        if (popover.hidden || popover.contains(event.target)) {
            return;
        }
        close();
    });

    document.addEventListener('keydown', function (event) {
        if (event.key === 'Escape' && !popover.hidden) {
            close();
        }
    });
})();
