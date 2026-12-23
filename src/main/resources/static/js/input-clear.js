(function () {
    function isFullWidth(input) {
        var parent = input.parentElement;
        var parentWidth = parent.clientWidth
            - parseFloat(getComputedStyle(parent).paddingLeft || '0')
            - parseFloat(getComputedStyle(parent).paddingRight || '0');
        return Math.abs(input.getBoundingClientRect().width - parentWidth) <= 2;
    }

    function wrapInput(input) {
        if (input.dataset.clearable) {
            return;
        }
        input.dataset.clearable = '1';
        var wrap = document.createElement('span');
        wrap.className = 'clearable-wrap';

        var cs = getComputedStyle(input);
        var flexGrow = parseFloat(cs.flexGrow || '0');
        var isHiddenNow = input.getBoundingClientRect().width === 0 && input.offsetWidth === 0;
        if (flexGrow > 0) {
            wrap.style.flex = cs.flexGrow + ' ' + cs.flexShrink + ' ' + cs.flexBasis;
            wrap.style.minWidth = '0';
        } else if (isHiddenNow) {
            // 初始隐藏容器（如下拉面板）无法测量，假定流体宽度
            wrap.style.width = '100%';
        } else if (cs.maxWidth && cs.maxWidth !== 'none') {
            wrap.style.width = '100%';
            wrap.style.maxWidth = cs.maxWidth;
        } else if (isFullWidth(input)) {
            wrap.style.width = '100%';
        } else {
            wrap.style.width = input.getBoundingClientRect().width + 'px';
        }

        ['Top', 'Bottom', 'Left', 'Right'].forEach(function (side) {
            var m = cs['margin' + side];
            if (m && m !== '0px') {
                wrap.style['margin' + side] = m;
            }
        });
        input.style.margin = '0';
        input.style.width = '100%';

        var btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'input-clear';
        btn.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>';
        btn.title = '清空';
        btn.tabIndex = -1;

        function update() {
            wrap.classList.toggle('has-value', input.value.length > 0);
        }

        btn.addEventListener('click', function () {
            input.value = '';
            input.dispatchEvent(new Event('input', { bubbles: true }));
            input.focus();
            update();
        });

        input.addEventListener('input', update);

        input.parentNode.insertBefore(wrap, input);
        wrap.appendChild(input);
        wrap.appendChild(btn);
        update();
    }

    function init() {
        var inputs = document.querySelectorAll('input[type="text"]');
        Array.prototype.forEach.call(inputs, wrapInput);
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
})();
