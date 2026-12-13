// Search, filters and sortable headings for tables marked with data-table.
//   <table data-table="filter" data-filter-title="Filter Tickets">
//                                filter card above the table, and sortable headings
//   <table data-table="sort">    sortable headings only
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

    document.querySelectorAll('table[data-table]').forEach(function (table) {
        var heads = Array.from(table.tHead.rows[0].cells);
        var body = table.tBodies[0];
        if (table.dataset.table === 'filter') addFilters(table, heads, body);
        addSorting(table, heads, body);
    });
})();
