(function () {
    function init() {
        var view = document.querySelector('.view-content');
        var progress = null;

        if (view) {
            progress = document.createElement('div');
            progress.className = 'reading-progress';
            progress.setAttribute('aria-hidden', 'true');
            document.body.appendChild(progress);
        }

        function updateProgress() {
            if (!progress) {
                return;
            }
            var rect = view.getBoundingClientRect();
            var viewTop = rect.top + window.scrollY;
            var maxScroll = Math.max(0, document.documentElement.scrollHeight - window.innerHeight);
            var ratio;

            if (maxScroll <= 0 || window.scrollY >= maxScroll - 1) {
                // 页面已经滚动到底，进度必须为 100%
                ratio = 1;
            } else if (window.scrollY <= 0) {
                ratio = 0;
            } else {
                var startY = Math.max(0, viewTop - window.innerHeight * 0.3);
                var endY = Math.min(viewTop + view.offsetHeight - window.innerHeight * 0.7, maxScroll);
                ratio = endY > startY
                    ? ((window.scrollY - startY) / (endY - startY))
                    : 0;
            }

            ratio = Math.min(Math.max(ratio, 0), 1);
            progress.style.transform = 'scaleX(' + ratio + ')';
        }

        var topBtn = document.createElement('button');
        topBtn.type = 'button';
        topBtn.className = 'back-to-top';
        topBtn.title = '返回顶部';
        topBtn.setAttribute('aria-label', '返回顶部');
        topBtn.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="12" y1="19" x2="12" y2="5"></line><polyline points="5 12 12 5 19 12"></polyline></svg>';
        document.body.appendChild(topBtn);

        // 编辑页：保存按钮区域进入视口时隐藏回到顶部按钮，避免遮挡「保存笔记」
        var editorActions = document.querySelector('.editor-actions');
        if (editorActions) {
            if ('IntersectionObserver' in window) {
                var suppressObserver = new IntersectionObserver(function (entries) {
                    entries.forEach(function (entry) {
                        topBtn.classList.toggle('is-suppressed', entry.isIntersecting);
                    });
                }, { rootMargin: '0px 0px 90px 0px' });
                suppressObserver.observe(editorActions);
            } else {
                topBtn.parentNode.removeChild(topBtn);
            }
        }

        var ticking = false;
        function onScroll() {
            if (ticking) {
                return;
            }
            ticking = true;
            window.requestAnimationFrame(function () {
                updateProgress();
                topBtn.classList.toggle('show', window.scrollY > 480);
                ticking = false;
            });
        }

        window.addEventListener('scroll', onScroll, { passive: true });
        window.addEventListener('resize', onScroll);
        updateProgress();

        topBtn.addEventListener('click', function () {
            window.scrollTo({ top: 0, behavior: 'smooth' });
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
})();
