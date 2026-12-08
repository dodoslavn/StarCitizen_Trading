(function () {

    // Populate datalist
    var dl = document.getElementById('terminals-list');
    TERMINALS.forEach(function (n) {
        var opt = document.createElement('option');
        opt.value = n;
        dl.appendChild(opt);
    });

    var stops = [];   // array of input elements
    var stopsRow = document.getElementById('stops-row');
    var shipSel  = document.getElementById('ship-select');
    shipSel.addEventListener('change', computeAndShow);

    function addStop(value) {
        var wrap = document.createElement('div');
        wrap.className = 'stop-wrap';


        var inp = document.createElement('input');
        inp.type = 'text';
        inp.className = 'stop-input';
        inp.placeholder = 'Stop ' + (stops.length + 1);
        inp.setAttribute('list', 'terminals-list');
        inp.setAttribute('autocomplete', 'off');
        if (value) inp.value = value;
        inp.addEventListener('change', computeAndShow);
        inp.addEventListener('input', computeAndShow);
        wrap.appendChild(inp);

        if (stops.length > 1) {
            var del = document.createElement('button');
            del.className = 'btn red';
            del.textContent = '\\u00d7';
            del.style.padding = '0.35rem 0.55rem';
            del.onclick = function () { wrap.remove(); stops.splice(stops.indexOf(inp), 1); computeAndShow(); };
            wrap.appendChild(del);
        }

        stopsRow.appendChild(wrap);
        stops.push(inp);
        inp.focus();
    }

    function clearAll() {
        stopsRow.innerHTML = '';
        stops = [];
        document.getElementById('results').innerHTML = '';
        addStop();
        addStop();
    }

    function fmtNum(n) {
        return ('' + Math.round(n)).replace(/\\B(?=(\\d{3})+(?!\\d))/g, '\\u202f') + ' aUEC';
    }

    function computeAndShow() {
        var names = stops.map(function (i) { return i.value.trim(); }).filter(Boolean);
        var results = document.getElementById('results');

        if (names.length < 2) {
            results.innerHTML = '<p id="no-trades">Add at least 2 stops to see trades.</p>';
            return;
        }

        var opt = shipSel.options[shipSel.selectedIndex];
        var m = opt ? opt.text.match(/\\((\\d+) SCU\\)/) : null;
        var scu = m ? parseInt(m[1]) : 1;

        var rows = [];

        for (var i = 0; i < names.length - 1; i++) {
            for (var j = i + 1; j < names.length; j++) {
                var buyTerm  = names[i];
                var sellTerm = names[j];
                var B = INDEX[buyTerm];
                var S = INDEX[sellTerm];
                if (!B || !S) continue;

                var hops = j - i;
                Object.keys(B.b).forEach(function (c) {
                    var bEntry = B.b[c];
                    var sEntry = S.s[c];
                    if (!sEntry || sEntry.p <= bEntry.p) return;
                    var profit = sEntry.p - bEntry.p;
                    var stockScu = Math.min(bEntry.scu || 0, sEntry.scu || 0);
                    rows.push({
                        commodity: c,
                        buyTerm:   buyTerm,
                        sellTerm:  sellTerm,
                        buyPrice:  bEntry.p,
                        sellPrice: sEntry.p,
                        buyCur:    bEntry.cur || 0,
                        buyScu:    bEntry.scu || 0,
                        buyMax:    bEntry.max || 0,
                        sellCur:   sEntry.cur || 0,
                        sellScu:   sEntry.scu || 0,
                        sellMax:   sEntry.max || 0,
                        stockScu:  stockScu,
                        profit:    profit,
                        total:     profit * Math.min(stockScu || scu, scu),
                        hops:      hops,
                        eff:       profit / hops
                    });
                });
            }
        }

        if (!rows.length) {
            results.innerHTML = '<p id="no-trades">No profitable trades found between the selected stops.</p>';
            return;
        }

        // Build per-stop actions: buy[stopIndex] and sell[stopIndex]
        var buyAt  = names.map(function () { return []; });
        var sellAt = names.map(function () { return []; });
        rows.forEach(function (r) {
            var bi = names.indexOf(r.buyTerm);
            var si = names.indexOf(r.sellTerm);
            if (bi < 0 || si < 0) return;
            buyAt[bi].push(r);
            sellAt[si].push(r);
        });

        var anyFound = false;
        var html = '';
        names.forEach(function (name, idx) {
            var buys  = buyAt[idx].sort(function (a, b) { return b.eff - a.eff; });
            var sells = sellAt[idx].sort(function (a, b) { return b.eff - a.eff; });
            anyFound = true;

            // Merge: sells first (do these first on arrival), then buys
            var allRows = [];
            sells.forEach(function (r) { allRows.push({ action: 'Sell', terminal: r.buyTerm, termClass: 'from', r: r }); });
            buys.forEach(function (r)  { allRows.push({ action: 'Buy',  terminal: r.sellTerm, termClass: 'to',   r: r }); });

            html += '<div class="stop-section">'
                + '<h3 class="stop-header">' + name + '</h3>';

            if (!buys.length && !sells.length) {
                html += '<p class="stop-empty">Nothing to do here — pass through.</p></div>';
                return;
            }

            html += '<table><thead><tr>'
                + '<th>Action</th><th>Commodity</th>'
                + '<th>Buy avg</th><th>Sell avg</th>'
                + '<th>Profit/SCU</th><th>Hops</th><th title="Profit per SCU divided by number of stops the cargo rides">Eff./SCU</th>'
                + '<th title="Current / avg / max SCU at buy terminal">Supply (cur/avg/max)</th>'
                + '<th title="Current / avg / max SCU at sell terminal">Demand (cur/avg/max)</th>'
                + '<th>Est. Total</th>'
                + '<th>Terminal</th>'
                + '</tr></thead><tbody>';

            allRows.forEach(function (entry) {
                var r = entry.r;
                var actionClass = entry.action === 'Buy' ? 'action-buy' : 'action-sell';
                var hopClass = r.hops === 1 ? 'hops-good' : r.hops >= 3 ? 'hops-bad' : '';
                var supplyClass = r.buyScu >= scu ? 'scu-ok' : r.buyScu > 0 ? 'scu-low' : 'scu-none';
                var demandClass = r.sellScu >= scu ? 'scu-ok' : r.sellScu > 0 ? 'scu-low' : 'scu-none';
                var supplyAvgPart = r.buyScu > 0 ? ' (' + r.buyScu + ')' : '';
                var supplyMaxPart = r.buyMax > 0 ? ' / ' + r.buyMax : '';
                var supplyTxt = (r.buyCur > 0 || r.buyScu > 0) ? r.buyCur + supplyAvgPart + supplyMaxPart : '?';
                var demandAvgPart = r.sellScu > 0 ? ' (' + r.sellScu + ')' : '';
                var demandMaxPart = r.sellMax > 0 ? ' / ' + r.sellMax : '';
                var demandTxt = (r.sellCur > 0 || r.sellScu > 0) ? r.sellCur + demandAvgPart + demandMaxPart : '?';
                html += '<tr>'
                    + '<td class="' + actionClass + '">' + entry.action + '</td>'
                    + '<td>' + r.commodity + '</td>'
                    + '<td>' + fmtNum(r.buyPrice) + '</td>'
                    + '<td>' + fmtNum(r.sellPrice) + '</td>'
                    + '<td class="profit">' + fmtNum(r.profit) + '</td>'
                    + '<td class="' + hopClass + '">' + r.hops + '</td>'
                    + '<td class="eff">' + fmtNum(r.eff) + '</td>'
                    + '<td class="' + supplyClass + '">' + supplyTxt + '</td>'
                    + '<td class="' + demandClass + '">' + demandTxt + '</td>'
                    + '<td class="total">' + fmtNum(r.total) + '</td>'
                    + '<td class="' + entry.termClass + '">' + entry.terminal + '</td>'
                    + '</tr>';
            });

            html += '</tbody></table></div>';
        });

        results.innerHTML = anyFound ? html : '<p id="no-trades">No profitable trades found between the selected stops.</p>';
    }

    // Start with 2 empty stops
    addStop();
    addStop();
    computeAndShow();

    // Expose for onclick
    window.addStop = addStop;
    window.clearAll = clearAll;
    window.computeAndShow = computeAndShow;
})();
