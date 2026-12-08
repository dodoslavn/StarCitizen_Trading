var sortKeys = [{col: 12, dir: -1}];

function handleSort(colIndex, event) {
    if (event.shiftKey) {
        var existing = sortKeys.findIndex(function(s) { return s.col === colIndex; });
        if (existing >= 0) {
            sortKeys[existing].dir *= -1;
        } else {
            sortKeys.push({col: colIndex, dir: -1});
        }
    } else {
        if (sortKeys.length === 1 && sortKeys[0].col === colIndex) {
            sortKeys[0].dir *= -1;
        } else {
            sortKeys = [{col: colIndex, dir: -1}];
        }
    }
    applySort();
    updateHeaders();
}

function applySort() {
    var tbody = document.getElementById('mkt-body');
    var rows = Array.prototype.slice.call(tbody.querySelectorAll('tr'));
    rows.sort(function(a, b) {
        for (var i = 0; i < sortKeys.length; i++) {
            var col = sortKeys[i].col, dir = sortKeys[i].dir;
            var av = a.children[col].getAttribute('data-val');
            var bv = b.children[col].getAttribute('data-val');
            var an = parseFloat(av), bn = parseFloat(bv);
            var cmp = (!isNaN(an) && !isNaN(bn)) ? (an - bn) * dir : av.localeCompare(bv) * dir;
            if (cmp !== 0) return cmp;
        }
        return 0;
    });
    rows.forEach(function(r) { tbody.appendChild(r); });
}

function updateHeaders() {
    var ths = document.querySelectorAll('#mkt-table th');
    for (var i = 0; i < ths.length; i++) {
        var span = ths[i].querySelector('.si');
        if (!span) continue;
        var key = sortKeys.findIndex(function(s) { return s.col === i; });
        if (key >= 0) {
            var priority = sortKeys.length > 1 ? (key + 1) : '';
            span.textContent = priority + (sortKeys[key].dir === -1 ? '↓' : '↑');
        } else {
            span.textContent = '';
        }
    }
}

function switchSystem(s) {
    activeSystem = s;
    document.getElementById('mkt-body').innerHTML = marketData[s] || '<tr><td colspan="13">No data</td></tr>';
    try { localStorage.setItem('mkt-system', s); } catch(e) {}
    applySort();
    updateHeaders();
    document.querySelectorAll('[id^="btn-"]').forEach(function(b) {
        b.style.background = '#2e2e2e';
        b.style.color = '#ccc';
        b.style.borderColor = '#444';
    });
    var active = document.getElementById('btn-' + s);
    if (active) { active.style.background = '#006fdd'; active.style.color = '#fff'; active.style.borderColor = '#006fdd'; }
}

function toggleView() {
    var expanded = document.body.classList.toggle('expanded');
    var btn = document.getElementById('toggle-btn');
    btn.textContent = expanded ? 'Collapse columns' : 'Expand columns';
    btn.classList.toggle('active', expanded);
    try { localStorage.setItem('mkt-view', expanded ? 'expanded' : 'combined'); } catch(e) {}
    sortKeys = [{col: expanded ? 12 : 12, dir: -1}];
    applySort();
    updateHeaders();
}

window.addEventListener('load', function() {
    var savedView = null;
    try { savedView = localStorage.getItem('mkt-view'); } catch(e) {}
    if (savedView === 'expanded') toggleView();

    var saved = null;
    try { saved = localStorage.getItem('mkt-system'); } catch(e) {}
    var keys = switcherKeys;
    switchSystem(saved && keys.indexOf(saved) >= 0 ? saved : allKey);
});

// Click handling is delegated from data-* attributes rather than inline
// onclick: Thymeleaf refuses to interpolate string variables into event
// handler attributes, and this keeps the markup free of generated JS.
document.addEventListener('click', function (e) {
    var btn = e.target.closest('button[data-system]');
    if (btn) { switchSystem(btn.getAttribute('data-system')); return; }
    var th = e.target.closest('#mkt-table th[data-col]');
    if (th) { handleSort(parseInt(th.getAttribute('data-col'), 10), e); }
});
