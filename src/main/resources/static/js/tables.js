// Search, filters and sortable headings for tables marked with data-table.
//   <table data-table="filter" data-filter-title="Filter Tickets">
//                                filter card above the table, and sortable headings
//   <table data-table="sort">    sortable headings only
//   <table data-table="toolbar" data-search="Search by title or ticket ID" data-count-label="tickets">
//                                tabs, search and dropdowns in one row above the table (no card),
//                                and a "Showing 8 of 12 tickets" line under it
//   <table data-table="toolbar" data-remember>   keeps the chosen tab, search and dropdowns for the session
//   <th data-tabs="All">             (toolbar) tabs with a count for each value of that column
//   <th data-tabs="All" data-tab-values="Open,In progress,Resolved">   tabs always shown, even with no rows
//   <th data-filter="All statuses">  adds a dropdown for that column
//   <th data-sorted="desc">          the order the page arrives in
//   <th data-plain>                  not sortable or searchable, such as Actions
//   <td data-sort="2">               value to sort by when the text is not enough
//   <td data-text="5 stars">       wording for cells that only hold icons
//   <tr data-linked="notes-5">       id of another element to hide along with the row
(function () {
    function text(cell) {
        return (cell.dataset.text || cell.textContent).replace(/\s+/g, ' ').trim();
    }
    function sortKey(cell) {
        return cell.dataset.sort !== undefined ? cell.dataset.sort : text(cell);
    }
    function compare(a, b) {
        return a.localeCompare(b, 'en', { numeric: true, sensitivity: 'base' });
    }

    function addSorting(table, heads, body) {
        heads.forEach(function (th, col) {
            if (th.hasAttribute('data-plain')) return;
            var button = document.createElement('button');
            button.type = 'button';
            button.className = 'uc-sort';
            button.textContent = th.textContent.trim();
            th.textContent = '';
            th.appendChild(button);
            if (th.dataset.sorted) {
                th.setAttribute('aria-sort', th.dataset.sorted === 'desc' ? 'descending' : 'ascending');
            }

            button.addEventListener('click', function () {
                var current = th.getAttribute('aria-sort');
                // Dates start with the newest, everything else from the lowest value
                var down = current ? current === 'ascending' : th.hasAttribute('data-sorted');
                heads.forEach(function (other) { other.removeAttribute('aria-sort'); });
                th.setAttribute('aria-sort', down ? 'descending' : 'ascending');
                Array.from(body.rows).sort(function (a, b) {
                    var order = compare(sortKey(a.cells[col]), sortKey(b.cells[col]));
                    return down ? -order : order;
                }).forEach(function (row) { body.appendChild(row); });
            });
        });
    }

    function addField(form, label, control, className) {
        var field = document.createElement('label');
        field.className = className;
        field.append(label, control);
        form.appendChild(field);
    }

    function addFilters(table, heads, body) {
        var rows = Array.from(body.rows);
        var card = document.createElement('div');
        card.className = 'card';
        card.innerHTML = '<div class="card-header"><h5 class="mb-0"><i class="fas fa-filter me-2"></i></h5></div>'
            + '<div class="card-body"><div class="uc-filter"></div></div>';
        card.querySelector('h5').append(table.dataset.filterTitle || 'Filter');
        var form = card.querySelector('.uc-filter');

        var search = document.createElement('input');
        search.type = 'search';
        search.className = 'form-control';
        search.placeholder = 'Type to search';
        addField(form, 'Search', search, 'uc-filter-search');

        var selects = [];
        heads.forEach(function (th, col) {
            if (!th.dataset.filter) return;
            var select = document.createElement('select');
            select.className = 'form-select';
            select.add(new Option(th.dataset.filter, ''));
            var keys = {};
            rows.forEach(function (row) { keys[text(row.cells[col])] = sortKey(row.cells[col]); });
            Object.keys(keys).filter(Boolean)
                .sort(function (a, b) { return compare(keys[a], keys[b]); })
                .forEach(function (label) { select.add(new Option(label, label)); });
            addField(form, th.textContent.trim(), select, '');
            selects.push({ col: col, select: select });
        });

        var reset = document.createElement('button');
        reset.type = 'button';
        reset.className = 'btn btn-outline-secondary';
        reset.innerHTML = '<i class="fas fa-undo"></i> Reset';
        form.appendChild(reset);

        var empty = document.createElement('p');
        empty.className = 'uc-filter-empty';
        empty.setAttribute('role', 'status');
        table.after(empty);

        var searchable = rows.map(function (row) {
            return Array.from(row.cells).filter(function (cell, col) {
                return !heads[col].hasAttribute('data-plain');
            }).map(text).join(' ').toLowerCase();
        });

        function apply() {
            var words = search.value.toLowerCase().split(/\s+/).filter(Boolean);
            var shown = 0;
            rows.forEach(function (row, i) {
                var match = words.every(function (word) { return searchable[i].includes(word); })
                    && selects.every(function (f) { return !f.select.value || text(row.cells[f.col]) === f.select.value; });
                row.hidden = !match;
                var linked = row.dataset.linked && document.getElementById(row.dataset.linked);
                if (linked) linked.hidden = !match;
                if (match) shown++;
            });
            empty.textContent = shown ? '' : 'Nothing matches these filters.';
        }

        form.addEventListener('input', apply);
        reset.addEventListener('click', function () {
            search.value = '';
            selects.forEach(function (f) { f.select.value = ''; });
            apply();
        });
        table.closest('.card').before(card);
    }

    // Toolbar: tabs for one column, a search box and dropdowns in a plain row above the table
    function addToolbar(table, heads, body) {
        var rows = Array.from(body.rows);
        var box = table.closest('.uc-table-card') || table;
        var bar = document.createElement('div');
        bar.className = 'uc-toolbar';
        var tabCol = heads.findIndex(function (th) { return th.dataset.tabs; });
        var tabValue = '';

        if (tabCol >= 0) {
            var tabs = document.createElement('div');
            tabs.className = 'uc-tabs';
            tabs.setAttribute('role', 'group');
            tabs.setAttribute('aria-label', 'Show by ' + heads[tabCol].textContent.trim().toLowerCase());
            var counts = {}, keys = {};
            rows.forEach(function (row) {
                var value = text(row.cells[tabCol]);
                counts[value] = (counts[value] || 0) + 1;
                keys[value] = sortKey(row.cells[tabCol]);
            });
            var fixed = (heads[tabCol].dataset.tabValues || '').split(',').map(function (v) { return v.trim(); }).filter(Boolean);
            var found = Object.keys(counts).filter(function (v) { return v && fixed.indexOf(v) < 0; })
                .sort(function (a, b) { return compare(keys[a], keys[b]); });
            var values = [''].concat(fixed, found);
            values.forEach(function (value) {
                var tab = document.createElement('button');
                tab.type = 'button';
                tab.textContent = value || heads[tabCol].dataset.tabs;
                var count = document.createElement('span');
                count.textContent = value ? (counts[value] || 0) : rows.length;
                tab.appendChild(count);
                tab.setAttribute('aria-pressed', value === '');
                tab.addEventListener('click', function () {
                    tabValue = value;
                    tabs.querySelectorAll('button').forEach(function (b) { b.setAttribute('aria-pressed', b === tab); });
                    apply();
                });
                tabs.appendChild(tab);
            });
            bar.appendChild(tabs);
        }

        var fields = document.createElement('div');
        fields.className = 'uc-toolbar-fields';
        var searchBox = document.createElement('label');
        searchBox.className = 'uc-search';
        searchBox.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg>';
        var search = document.createElement('input');
        search.type = 'search';
        search.placeholder = table.dataset.search || 'Search';
        search.setAttribute('aria-label', search.placeholder);
        searchBox.appendChild(search);
        fields.appendChild(searchBox);

        var selects = [];
        heads.forEach(function (th, col) {
            if (!th.dataset.filter || col === tabCol) return;
            var select = document.createElement('select');
            select.className = 'form-select';
            select.setAttribute('aria-label', th.textContent.trim());
            select.add(new Option(th.dataset.filter, ''));
            var keys = {};
            rows.forEach(function (row) { keys[text(row.cells[col])] = sortKey(row.cells[col]); });
            Object.keys(keys).filter(Boolean)
                .sort(function (a, b) { return compare(keys[a], keys[b]); })
                .forEach(function (label) { select.add(new Option(label, label)); });
            fields.appendChild(select);
            selects.push({ col: col, select: select });
        });
        bar.appendChild(fields);

        var searchable = rows.map(function (row) {
            return Array.from(row.cells).filter(function (cell, col) {
                return !heads[col].hasAttribute('data-plain');
            }).map(text).join(' ').toLowerCase();
        });
        var note = document.createElement('p');
        note.className = 'uc-table-note';
        note.setAttribute('role', 'status');
        box.after(note);
        var label = table.dataset.countLabel || 'rows';

        function apply() {
            var words = search.value.toLowerCase().split(/\s+/).filter(Boolean);
            var shown = 0;
            rows.forEach(function (row, i) {
                var match = words.every(function (word) { return searchable[i].includes(word); })
                    && (!tabValue || text(row.cells[tabCol]) === tabValue)
                    && selects.every(function (f) { return !f.select.value || text(row.cells[f.col]) === f.select.value; });
                row.hidden = !match;
                if (match) shown++;
            });
            note.textContent = shown === 0 ? 'Nothing matches. Try another search or filter.'
                : rows.length === 1 ? 'Showing 1 ' + label.replace(/s$/, '') + '.'
                : shown === rows.length ? 'Showing all ' + rows.length + ' ' + label + '.'
                : 'Showing ' + shown + ' of ' + rows.length + ' ' + label + '.';
            box.hidden = shown === 0;
        }
        // data-remember: keep the tab, search and dropdowns for this page until the browser tab closes,
        // so they survive actions that reload the page (such as claiming a ticket)
        var memoryKey = table.hasAttribute('data-remember') ? 'uc-toolbar:' + location.pathname : null;
        function save() {
            if (!memoryKey) return;
            sessionStorage.setItem(memoryKey, JSON.stringify({
                tab: tabValue, search: search.value,
                selects: selects.map(function (f) { return f.select.value; })
            }));
        }
        function restore() {
            var saved = memoryKey && JSON.parse(sessionStorage.getItem(memoryKey) || 'null');
            if (!saved) return;
            search.value = saved.search || '';
            selects.forEach(function (f, i) {
                var value = (saved.selects || [])[i] || '';
                if (Array.from(f.select.options).some(function (o) { return o.value === value; })) f.select.value = value;
            });
            if (tabCol >= 0 && values.indexOf(saved.tab) >= 0) {
                tabValue = saved.tab;
                bar.querySelectorAll('.uc-tabs button').forEach(function (b, i) {
                    b.setAttribute('aria-pressed', values[i] === tabValue);
                });
            }
        }
        fields.addEventListener('input', function () { apply(); save(); });
        bar.addEventListener('click', function (e) { if (e.target.closest('.uc-tabs button')) save(); });
        box.before(bar);
        restore();
        apply();
    }

    document.querySelectorAll('table[data-table]').forEach(function (table) {
        var heads = Array.from(table.tHead.rows[0].cells);
        var body = table.tBodies[0];
        if (table.dataset.table === 'filter') addFilters(table, heads, body);
        if (table.dataset.table === 'toolbar') addToolbar(table, heads, body);
        addSorting(table, heads, body);
    });
})();
