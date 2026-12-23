(function () {
    function init() {
        var inputs = document.querySelectorAll('.color-form input[type="color"]');
        Array.prototype.forEach.call(inputs, function (input) {
            input.addEventListener('change', function () {
                if (input.form) {
                    input.form.submit();
                }
            });
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
})();
