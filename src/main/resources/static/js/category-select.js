(function () {
    var roots = Array.prototype.slice.call(document.querySelectorAll('.cat-select'));

    function closeAll(exceptRoot) {
        Array.prototype.forEach.call(roots, function (root) {
            if (root === exceptRoot) {
                return;
            }
            close(root);
        });
    }

    function close(root) {
        var panel = root.querySelector('.cat-select-panel');
        var toggle = root.querySelector('.cat-select-toggle');
        panel.hidden = true;
        root.classList.remove('open');
        toggle.setAttribute('aria-expanded', 'false');
    }

    function options(root) {
        return Array.prototype.slice.call(root.querySelectorAll('.cat-select-list li'));
    }

    function selectedOption(root, hidden) {
        var found = null;
        Array.prototype.forEach.call(options(root), function (option) {
            if (!found && hidden.value === option.dataset.value) {
                found = option;
            }
        });
        return found;
    }

    function refreshLabel(root, hidden) {
        var option = selectedOption(root, hidden);
        var value = root.querySelector('.cat-select-value');
        var label = option ? option.dataset.name : (root.dataset.placeholder || '请选择分类');
        value.textContent = label;
        value.title = label;
        value.classList.toggle('cat-select-placeholder', !option);
        Array.prototype.forEach.call(options(root), function (item) {
            item.classList.toggle('active', hidden.value === item.dataset.value);
            item.setAttribute('aria-selected', hidden.value === item.dataset.value ? 'true' : 'false');
        });
    }

    function filter(root, query) {
        query = query.trim().toLowerCase();
        var visible = 0;
        Array.prototype.forEach.call(options(root), function (option) {
            var haystack = ((option.dataset.search || '') + ' ' + (option.dataset.name || '')).toLowerCase();
            var match = !query || haystack.indexOf(query) !== -1;
            option.classList.toggle('cat-hidden', !match);
            if (match) {
                visible++;
            }
        });
        root.querySelector('.cat-select-empty').hidden = visible > 0;
    }

    function select(root, hidden, option) {
        hidden.value = option.dataset.value;
        refreshLabel(root, hidden);
        close(root);
        hidden.dispatchEvent(new Event('change', { bubbles: true }));
    }

    function initialize(root) {
        var hidden = root.querySelector('input[type="hidden"]');
        var toggle = root.querySelector('.cat-select-toggle');
        var panel = root.querySelector('.cat-select-panel');
        var search = root.querySelector('.cat-select-search');
        var list = root.querySelector('.cat-select-list');

        function open() {
            closeAll(root);
            panel.hidden = false;
            root.classList.add('open');
            toggle.setAttribute('aria-expanded', 'true');
            search.value = '';
            filter(root, '');
            refreshLabel(root, hidden);
            search.focus();
        }

        toggle.addEventListener('click', function () {
            if (panel.hidden) {
                open();
            } else {
                close(root);
            }
        });

        search.addEventListener('input', function () {
            filter(root, search.value);
        });

        search.addEventListener('keydown', function (event) {
            if (event.key === 'Enter') {
                event.preventDefault();
                var first = list.querySelector('li:not(.cat-hidden)');
                if (first) {
                    select(root, hidden, first);
                }
            }
        });

        list.addEventListener('click', function (event) {
            var option = event.target.closest('li');
            if (option && list.contains(option)) {
                select(root, hidden, option);
            }
        });

        if (root.dataset.autoSelectFirst === 'true' && !hidden.value) {
            var first = list.querySelector('li');
            if (first) {
                hidden.value = first.dataset.value;
            }
        }

        refreshLabel(root, hidden);
    }

    Array.prototype.forEach.call(roots, initialize);

    document.addEventListener('click', function (event) {
        Array.prototype.forEach.call(roots, function (root) {
            if (!root.contains(event.target)) {
                close(root);
            }
        });
    });

    document.addEventListener('keydown', function (event) {
        if (event.key === 'Escape') {
            closeAll(null);
        }
    });
})();
