(function () {

    var dl = document.getElementById('terminals-list');
    TERMINALS.forEach(function (n) { var o = document.createElement('option'); o.value = n; dl.appendChild(o); });

    var shipSel   = document.getElementById('ship-select');
    var termInp   = document.getElementById('terminal-input');
    var sysFilter = document.getElementById('sys-filter');
    var phase1    = document.getElementById('phase1');
    var phase2    = document.getElementById('phase2');

    termInp.addEventListener('change', loadCommodities);
    termInp.addEventListener('input', debounce(loadCommodities, 500));
    sysFilter.addEventListener('change', function () { if (phase2.innerHTML) findDestinations(); });

    function getScu() {
        var opt = shipSel.options[shipSel.selectedIndex];
        var m = opt ? opt.text.match(/\\((\\d+) SCU\\)/) : null;
        return m ? parseInt(m[1]) : 1;
    }

    function debounce(fn, ms) { var t; return function () { clearTimeout(t); t = setTimeout(fn, ms); }; }

    function fmtNum(n) {
        return ('' + Math.round(n)).replace(/\\B(?=(\\d{3})+(?!\\d))/g, '\\u202f') + ' aUEC';
    }

    function esc(s) {
        return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
    }

    function loadCommodities() {
        var term = termInp.value.trim();
        phase1.innerHTML = '';
        phase2.innerHTML = '';
        if (!term) return;
        if (!INDEX[term]) {
            phase1.innerHTML = '<p class="note">Terminal not found — check the name.</p>';
            return;
        }
        var buys = INDEX[term].b;
        var comms = Object.keys(buys).sort();
        if (!comms.length) {
            phase1.innerHTML = '<p class="note">No buyable commodities at this terminal.</p>';
            return;
        }
        var items = comms.map(function (c) {
            var e = buys[c];
            var scuVal = e.cur > 0 ? e.cur : (e.scu || 0);
            return '<div class="comm-row" data-comm="' + esc(c) + '">'
                + '<input type="checkbox" checked title="Include this commodity" />'
                + '<span class="comm-name" title="' + esc(c) + '">' + esc(c) + '</span>'
                + '<span class="inp-label">aUEC</span>'
                + '<input class="comm-inp price-inp" type="number" value="' + Math.round(e.p) + '" min="0" />'
                + '<span class="inp-label">SCU</span>'
                + '<input class="comm-inp scu-inp" type="number" value="' + scuVal + '" min="0" />'
                + '</div>';
        }).join('');

        phase1.innerHTML = '<div id="comm-header">'
            + '<div style="width:1.1rem"></div>'
            + '<div class="ch-name">Commodity</div>'
            + '<div style="width:2.5rem;text-align:right">Price</div>'
            + '<div class="ch-inp">aUEC</div>'
            + '<div style="width:2.5rem;text-align:right">Stock</div>'
            + '<div class="ch-inp">SCU</div>'
            + '</div>'
            + '<div id="comm-list">' + items + '</div>'
            + '<button class="find-btn" onclick="window.findDestinations()">Find Best Destinations &#x2192;</button>';

        // Toggle row dim on checkbox change, and on name click
        phase1.querySelectorAll('.comm-row').forEach(function (row) {
            var cb = row.querySelector('input[type=checkbox]');
            var name = row.querySelector('.comm-name');
            function toggle() { row.classList.toggle('off', !cb.checked); }
            cb.addEventListener('change', toggle);
            name.addEventListener('click', function () { cb.checked = !cb.checked; toggle(); });
        });
    }

    function findDestinations() {
        var term   = termInp.value.trim();
        var scu    = getScu();
        var filter = sysFilter.value;
        var originSys    = INDEX[term] ? INDEX[term].sys    : '';
        var originPlanet = INDEX[term] ? INDEX[term].planet : '';
        phase2.innerHTML = '';

        // Build list of user's available commodities from phase1 table
        var inventory = [];
        phase1.querySelectorAll('.comm-row').forEach(function (row) {
            var cb = row.querySelector('input[type=checkbox]');
            if (!cb || !cb.checked) return;
            var comm     = row.getAttribute('data-comm');
            var buyPrice = parseFloat(row.querySelector('.price-inp').value) || 0;
            var avail    = parseFloat(row.querySelector('.scu-inp').value)   || 0;
            if (buyPrice > 0) inventory.push({ comm: comm, buyPrice: buyPrice, avail: avail });
        });
        if (!inventory.length) return;

        // For each possible destination, compute optimal cargo load and total profit
        var tripMap = {};
        inventory.forEach(function (item) {
            Object.keys(INDEX).forEach(function (t) {
                if (t === term) return;
                var destEntry = INDEX[t];
                if (filter === 'system' && destEntry.sys !== originSys) return;
                if (filter === 'planet') {
                    if (!originPlanet || destEntry.planet !== originPlanet) return;
                }
                var s = INDEX[t].s[item.comm];
                if (!s || s.p <= item.buyPrice) return;
                if (!tripMap[t]) tripMap[t] = [];
                tripMap[t].push({
                    comm:     item.comm,
                    buyPrice: item.buyPrice,
                    sellP:    s.p,
                    profit:   s.p - item.buyPrice,
                    avail:    item.avail,
                    demScu:   s.scu,
                    demCur:   s.cur,
                    demMax:   s.max
                });
            });
        });

        // For each destination, greedily fill ship by profit/SCU, respect available stock
        var trips = Object.keys(tripMap).map(function (t) {
            var lines = tripMap[t].slice().sort(function (a, b) { return b.profit - a.profit; });
            var remaining = scu;
            var totalProfit = 0;
            var plan = [];
            lines.forEach(function (l) {
                if (remaining <= 0) return;
                var canBuy = l.avail > 0 ? Math.min(l.avail, remaining) : remaining;
                var load = Math.min(canBuy, remaining);
                if (load <= 0) return;
                totalProfit += l.profit * load;
                remaining -= load;
                plan.push({ comm: l.comm, buyPrice: l.buyPrice, sellP: l.sellP, profit: l.profit, load: load, demScu: l.demScu, demCur: l.demCur, demMax: l.demMax });
            });
            return { t: t, totalProfit: totalProfit, plan: plan };
        });

        trips = trips.filter(function (t) { return t.totalProfit > 0; });
        trips.sort(function (a, b) { return b.totalProfit - a.totalProfit; });

        if (!trips.length) {
            phase2.innerHTML = '<p class="note">No profitable destinations found.</p>';
            return;
        }

        function tripTable(trip) {
            var demClass = function (s) { return s.demScu >= scu ? 'scu-ok' : s.demScu > 0 ? 'scu-low' : 'scu-none'; };
            var demTxt = function (s) {
                return (s.demCur > 0 || s.demScu > 0)
                    ? s.demCur + (s.demScu > 0 ? ' (' + s.demScu + ')' : '') + (s.demMax > 0 ? ' / ' + s.demMax : '')
                    : '?';
            };
            var t = '<table><thead><tr>'
                + '<th>Commodity</th><th>Buy</th><th>Sell</th><th>Profit/SCU</th><th>Load (SCU)</th><th>Demand (cur/avg/max)</th><th>Subtotal</th>'
                + '</tr></thead><tbody>';
            trip.plan.forEach(function (p) {
                t += '<tr>'
                    + '<td>' + esc(p.comm) + '</td>'
                    + '<td>' + fmtNum(p.buyPrice) + '</td>'
                    + '<td>' + fmtNum(p.sellP) + '</td>'
                    + '<td class="profit">' + fmtNum(p.profit) + '</td>'
                    + '<td>' + p.load + '</td>'
                    + '<td class="' + demClass(p) + '">' + demTxt(p) + '</td>'
                    + '<td class="total">' + fmtNum(p.profit * p.load) + '</td>'
                    + '</tr>';
            });
            return t + '</tbody></table>';
        }

        var best = trips[0];
        var html = '<div class="trip-best">'
            + '<h3>' + esc(best.t) + ' <span class="trip-total">' + fmtNum(best.totalProfit) + '</span></h3>'
            + tripTable(best)
            + '</div>';

        if (trips.length > 1) {
            html += '<h2 class="alt-header">Alternative destinations</h2>';
            trips.slice(1, 10).forEach(function (trip) {
                html += '<div class="trip-alt">'
                    + '<h3>' + esc(trip.t) + ' <span class="trip-total">' + fmtNum(trip.totalProfit) + '</span></h3>'
                    + tripTable(trip)
                    + '</div>';
            });
        }

        phase2.innerHTML = html;
    }

    window.findDestinations = findDestinations;
})();
