// Small helpers for forms on signed-in pages
//   <textarea maxlength="1000" data-count>   shows "96 / 1000" under the field
//   <label class="uc-drop"><input type="file">...<span class="uc-drop-name">   shows the chosen file's name
//   <input type="datetime-local" data-min-now>   cannot pick a time in the past
//   <label class="uc-attach"><input type="file"><span>   shows the chosen file names in the span
//   <div class="uc-password"><input type="password"><button data-reveal>   shows or hides the password
(function () {
    document.querySelectorAll('textarea[data-count][maxlength]').forEach(function (field) {
        var counter = document.createElement('span');
        counter.className = 'uc-count';
        counter.setAttribute('aria-live', 'polite');
        field.insertAdjacentElement('afterend', counter);
        function update() {
            counter.textContent = field.value.length + ' / ' + field.maxLength;
        }
        field.addEventListener('input', update);
        update();
    });

    document.querySelectorAll('.uc-drop').forEach(function (drop) {
        var input = drop.querySelector('input[type=file]');
        var name = drop.querySelector('.uc-drop-name');
        if (!input || !name) return;
        var empty = name.innerHTML;
        input.addEventListener('change', function () {
            if (input.files.length) {
                name.textContent = input.files[0].name;
                drop.classList.add('has-file');
            } else {
                name.innerHTML = empty;
                drop.classList.remove('has-file');
            }
        });
        ['dragenter', 'dragover'].forEach(function (type) {
            drop.addEventListener(type, function () { drop.classList.add('is-over'); });
        });
        ['dragleave', 'drop'].forEach(function (type) {
            drop.addEventListener(type, function () { drop.classList.remove('is-over'); });
        });
    });

    document.querySelectorAll('input[type=datetime-local][data-min-now]').forEach(function (input) {
        var now = new Date();
        now.setMinutes(now.getMinutes() - now.getTimezoneOffset());
        input.min = now.toISOString().slice(0, 16);
    });

    // A small "Attach files" link: its text becomes the chosen names, or "3 files"
    document.querySelectorAll('.uc-attach').forEach(function (attach) {
        var input = attach.querySelector('input[type=file]');
        var label = attach.querySelector('span');
        if (!input || !label) return;
        var empty = label.textContent;
        input.addEventListener('change', function () {
            var files = input.files;
            label.textContent = !files.length ? empty
                : files.length === 1 ? files[0].name
                : files.length + ' files';
        });
    });

    document.querySelectorAll('.uc-password').forEach(function (box) {
        var input = box.querySelector('input');
        var button = box.querySelector('[data-reveal]');
        if (!input || !button) return;
        button.addEventListener('click', function () {
            var hidden = input.type === 'password';
            input.type = hidden ? 'text' : 'password';
            button.querySelector('span').textContent = hidden ? 'Hide' : 'Show';
            button.setAttribute('aria-pressed', hidden ? 'true' : 'false');
        });
    });
})();
