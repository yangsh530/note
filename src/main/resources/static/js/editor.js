(function () {
    var textarea = document.getElementById('content');
    var preview = document.getElementById('preview');
    if (!textarea || !preview) {
        return;
    }
    var counter = document.getElementById('charCount');
    var timer = null;

    function updateCount() {
        if (!counter) {
            return;
        }
        var count = textarea.value.replace(/\s/g, '').length;
        counter.textContent = count + ' 字';
    }

    function render() {
        if (!textarea.value) {
            preview.innerHTML = '';
            if (window.attachCodeBlockUi) {
                window.attachCodeBlockUi(preview);
            }
            return;
        }
        fetch('/api/preview', {
            method: 'POST',
            headers: { 'Content-Type': 'text/plain;charset=UTF-8' },
            body: textarea.value
        }).then(function (resp) {
            if (!resp.ok) {
                throw new Error('render failed');
            }
            return resp.text();
        }).then(function (html) {
            preview.innerHTML = html;
            if (window.hljs) {
                var blocks = preview.querySelectorAll('pre code');
                Array.prototype.forEach.call(blocks, function (block) {
                    hljs.highlightElement(block);
                });
            }
            if (window.attachCodeBlockUi) {
                window.attachCodeBlockUi(preview);
            }
        }).catch(function () {
            preview.textContent = '预览失败，请稍后重试';
        });
    }

    textarea.addEventListener('input', function () {
        clearTimeout(timer);
        updateCount();
        timer = setTimeout(render, 300);
    });

    updateCount();
    render();
})();
