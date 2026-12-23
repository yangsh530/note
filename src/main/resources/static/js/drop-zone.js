(function () {
    var zone = document.getElementById('dropZone');
    var input = document.getElementById('files');
    var list = document.getElementById('fileList');
    if (!zone || !input) {
        return;
    }

    function formatSize(bytes) {
        if (bytes < 1024) {
            return bytes + ' B';
        }
        if (bytes < 1024 * 1024) {
            return (bytes / 1024).toFixed(1) + ' KB';
        }
        return (bytes / 1024 / 1024).toFixed(1) + ' MB';
    }

    function render() {
        if (!list) {
            return;
        }
        var files = Array.prototype.slice.call(input.files || []);
        list.innerHTML = '';
        files.forEach(function (file) {
            var li = document.createElement('li');
            li.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z"></path><path d="M14 2v4a2 2 0 0 0 2 2h4"></path></svg>';
            var name = document.createElement('span');
            name.className = 'file-name';
            name.textContent = file.name;
            var size = document.createElement('span');
            size.className = 'file-size';
            size.textContent = formatSize(file.size);
            li.appendChild(name);
            li.appendChild(size);
            list.appendChild(li);
        });
        zone.classList.toggle('has-files', files.length > 0);
    }

    var dragDepth = 0;

    ['dragenter', 'dragover'].forEach(function (type) {
        zone.addEventListener(type, function (event) {
            event.preventDefault();
            event.stopPropagation();
            if (type === 'dragenter') {
                dragDepth++;
            }
            zone.classList.add('dragover');
        });
    });

    ['dragleave', 'drop'].forEach(function (type) {
        zone.addEventListener(type, function (event) {
            event.preventDefault();
            event.stopPropagation();
            if (type === 'dragleave') {
                dragDepth = Math.max(0, dragDepth - 1);
            }
            if (type === 'drop' || dragDepth === 0) {
                zone.classList.remove('dragover');
            }
        });
    });

    zone.addEventListener('drop', function (event) {
        dragDepth = 0;
        zone.classList.remove('dragover');
        if (event.dataTransfer && event.dataTransfer.files && event.dataTransfer.files.length) {
            input.files = event.dataTransfer.files;
            input.dispatchEvent(new Event('change', { bubbles: true }));
        }
    });

    input.addEventListener('change', render);
})();
