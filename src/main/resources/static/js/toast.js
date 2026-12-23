(function () {
    var container = document.getElementById('toastContainer');
    if (!container) {
        return;
    }
    var toasts = container.querySelectorAll('.toast');
    if (!toasts.length) {
        container.remove();
        return;
    }

    Array.prototype.forEach.call(toasts, function (toast) {
        function dismiss() {
            if (toast.dataset.closing) {
                return;
            }
            toast.dataset.closing = '1';
            toast.classList.add('toast-out');
            setTimeout(function () {
                toast.remove();
                if (!container.querySelector('.toast')) {
                    container.remove();
                }
            }, 300);
        }

        toast.addEventListener('click', dismiss);
        setTimeout(dismiss, 3000);
    });
})();
