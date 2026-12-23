(function () {
    function fallbackCopy(text) {
        var ta = document.createElement('textarea');
        ta.value = text;
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        document.body.appendChild(ta);
        ta.select();
        try {
            document.execCommand('copy');
        } catch (e) { /* ignore */ }
        document.body.removeChild(ta);
    }

    function copyText(text, btn) {
        function done() {
            btn.textContent = '已复制';
            btn.classList.add('copied');
            setTimeout(function () {
                btn.textContent = '复制';
                btn.classList.remove('copied');
            }, 1500);
        }
        if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(text).then(done, function () {
                fallbackCopy(text);
                done();
            });
        } else {
            fallbackCopy(text);
            done();
        }
    }

    function langOf(pre) {
        var code = pre.querySelector('code');
        var m = /language-([\w+#-]+)/.exec((code && code.className) || '');
        if (!m) {
            return '';
        }
        return m[1].charAt(0).toUpperCase() + m[1].slice(1);
    }

    window.attachCodeBlockUi = function (scope) {
        var root = scope || document;
        var pres = root.querySelectorAll('.markdown-body pre');
        Array.prototype.forEach.call(pres, function (pre) {
            pre.dataset.lang = langOf(pre);
            if (pre.querySelector('.copy-code-btn')) {
                return;
            }
            var btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'copy-code-btn';
            btn.textContent = '复制';
            btn.addEventListener('click', function (event) {
                event.stopPropagation();
                var code = pre.querySelector('code');
                copyText((code || pre).innerText, btn);
            });
            pre.appendChild(btn);
        });
    };

    function init() {
        window.attachCodeBlockUi(document);
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
})();
