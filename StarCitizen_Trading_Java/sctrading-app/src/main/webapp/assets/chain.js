/* Chain planner: multi-hop trade detection with per-stop grouping. */
(function () {
    'use strict';

    var PRICE = 0, STOCK = 1, CAPACITY = 2;

    var stopsBox = document.getElementById('stops');
    var legsBox = document.getElementById('legs');
    var shipSelect = document.getElementById('ship');

    function stopInputs() {
        return Array.prototype.slice.call(stopsBox.querySelectorAll('input'));
    }

    function renumber() {
        var stops = stopsBox.querySelectorAll('.chain-stop');
        for (var i = 0; i < stops.length; i++) {
            stops[i].querySelector('.dot').textContent = String(i + 1);
            stops[i].querySelector('input').placeholder = 'terminal ' + (i + 1);
            var line = stops[i].querySelector('.line');
            line.style.display = (i < stops.length - 1) ? '' : 'none';
        }
    }

    function addStop(value) {
        var row = SC.el('div', 'chain-stop');

        var dot = SC.el('span', 'dot', String(stopInputs().length + 1));
        row.appendChild(dot);

        var line = SC.el('span', 'line');
        row.appendChild(line);

        var input = SC.el('input');
        input.setAttribute('list', 'terminals');
        input.placeholder = 'terminal ' + (stopInputs().length + 1);
        input.autocomplete = 'off';
        if (value) input.value = value;
        input.addEventListener('change', render);
        input.addEventListener('input', render);
        row.appendChild(input);

        var remove = SC.el('button', 'remove', '×');
        remove.type = 'button';
        remove.title = 'Remove stop';
        remove.addEventListener('click', function () {
            var spacer = row.nextElementSibling;
            if (spacer && spacer.classList.contains('chain-spacer')) spacer.remove();
            else {
                spacer = row.previousElementSibling;
                if (spacer && spacer.classList.contains('chain-spacer')) spacer.remove();
            }
            row.remove();
            renumber();
            render();
        });
        row.appendChild(remove);

        stopsBox.appendChild(row);

        var spacer = SC.el('div', 'chain-spacer');
        stopsBox.appendChild(spacer);

        renumber();
        return input;
    }

    function clearAll() {
        stopsBox.textContent = '';
        legsBox.textContent = '';
        addStop();
        addStop();
    }

    function render() {
        legsBox.textContent = '';

        var stops = stopInputs().map(function (inp) { return inp.value.trim(); })
                                .filter(function (v) { return v.length > 0; });
        var hold = parseInt(shipSelect.value, 10) || 0;

        if (stops.length < 2) {
            legsBox.appendChild(SC.el('p', 'notice', 'Add at least two stops to see trades.'));
            return;
        }

        for (var v = 0; v < stops.length; v++) {
            if (!SC.at(stops[v])) {
                legsBox.appendChild(SC.el('p', 'notice', 'Unknown terminal: ' + stops[v]));
                return;
            }
        }

        var allTrades = [];
        for (var i = 0; i < stops.length; i++) {
            for (var j = i + 1; j < stops.length; j++) {
                var fromData = SC.at(stops[i]);
                var toData = SC.at(stops[j]);
                if (!fromData || !toData) continue;

                var buySide = fromData.b;
                var sellSide = toData.s;

                Object.keys(buySide).forEach(function (commodity) {
                    var buy = buySide[commodity];
                    var sell = sellSide[commodity];
                    if (!sell) return;

                    var margin = sell[PRICE] - buy[PRICE];
                    if (margin <= 0) return;

                    var supply = buy[STOCK];
                    var supplyMax = buy[CAPACITY];
                    var demand = sell[STOCK];
                    var demandMax = sell[CAPACITY];

                    var quantity = supply;
                    if (demandMax > 0) quantity = Math.min(quantity, demandMax);
                    if (hold > 0) quantity = Math.min(quantity, hold);
                    quantity = Math.floor(quantity);
                    if (quantity <= 0) return;

                    var hops = j - i;
                    var eff = margin / hops;

                    allTrades.push({
                        commodity: commodity,
                        buyIdx: i,
                        sellIdx: j,
                        buyTerminal: stops[i],
                        sellTerminal: stops[j],
                        buyPrice: buy[PRICE],
                        sellPrice: sell[PRICE],
                        margin: margin,
                        hops: hops,
                        eff: eff,
                        supply: supply,
                        supplyMax: supplyMax,
                        demand: demand,
                        demandMax: demandMax,
                        quantity: quantity,
                        total: quantity * margin
                    });
                });
            }
        }

        if (allTrades.length === 0) {
            legsBox.appendChild(SC.el('p', 'notice', 'No profitable trades found across these stops.'));
            return;
        }

        var buyAt = {};
        var sellAt = {};
        for (var t = 0; t < allTrades.length; t++) {
            var trade = allTrades[t];
            if (!buyAt[trade.buyIdx]) buyAt[trade.buyIdx] = [];
            if (!sellAt[trade.sellIdx]) sellAt[trade.sellIdx] = [];
            buyAt[trade.buyIdx].push(trade);
            sellAt[trade.sellIdx].push(trade);
        }

        function sortByEff(a, b) { return b.eff - a.eff; }
        var bk, sk;
        for (bk in buyAt) buyAt[bk].sort(sortByEff);
        for (sk in sellAt) sellAt[sk].sort(sortByEff);

        var bestByPair = {};
        for (var bp = 0; bp < allTrades.length; bp++) {
            var tr = allTrades[bp];
            var pairKey = tr.buyIdx + '-' + tr.sellIdx;
            if (!bestByPair[pairKey] || tr.total > bestByPair[pairKey].total) {
                bestByPair[pairKey] = tr;
            }
        }
        var grandTotal = 0;
        var pk;
        for (pk in bestByPair) grandTotal += bestByPair[pk].total;

        for (var s = 0; s < stops.length; s++) {
            var sells = sellAt[s] || [];
            var buys = buyAt[s] || [];
            if (sells.length === 0 && buys.length === 0) continue;

            var section = SC.el('section', 'leg-block');
            section.appendChild(SC.el('h2', '', stops[s]));

            var rows = [];
            sells.forEach(function (r) { rows.push({ trade: r, action: 'sell' }); });
            buys.forEach(function (r) { rows.push({ trade: r, action: 'buy' }); });

            section.appendChild(buildTable(rows, hold));
            legsBox.appendChild(section);
        }

        if (grandTotal > 0) {
            var summary = SC.el('p', 'total');
            summary.appendChild(SC.el('span', '', 'Best case for the whole chain: '));
            summary.appendChild(SC.el('b', 'good', SC.num(grandTotal) + ' aUEC'));
            legsBox.insertBefore(summary, legsBox.firstChild);
        }
    }

    function stockText(cur, max) {
        if (max > 0) return SC.num(cur) + ' / ' + SC.num(max);
        return SC.num(cur);
    }

    function stockClass(cur, hold) {
        if (cur <= 0) return 'scu-none';
        if (hold > 0 && cur >= hold) return 'scu-ok';
        if (hold > 0 && cur < hold) return 'scu-low';
        return '';
    }

    function buildTable(rows, hold) {
        var t = SC.el('table', 'trades chain-results');
        var head = SC.el('tr');
        ['Action', 'Commodity', 'Buy aUEC', 'Sell aUEC', 'Profit/SCU', 'Hops',
         'Eff/SCU', 'Supply SCU', 'Demand SCU', 'Total aUEC', 'Terminal'].forEach(function (label) {
            head.appendChild(SC.el('th', '', label));
        });
        t.appendChild(SC.el('thead')).appendChild(head);

        var body = SC.el('tbody');
        rows.forEach(function (row) {
            var r = row.trade;
            var tr = SC.el('tr');

            var actionLabel = row.action === 'buy' ? 'Buy' : 'Sell';
            tr.appendChild(SC.el('td', row.action === 'buy' ? 'action-buy' : 'action-sell', actionLabel));
            tr.appendChild(SC.el('td', '', r.commodity));
            tr.appendChild(SC.el('td', 'num', SC.num(r.buyPrice)));
            tr.appendChild(SC.el('td', 'num', SC.num(r.sellPrice)));
            tr.appendChild(SC.el('td', 'num good', SC.num(r.margin)));

            var hopsCls = 'num';
            if (r.hops === 1) hopsCls = 'num hops-good';
            else if (r.hops >= 3) hopsCls = 'num hops-bad';
            tr.appendChild(SC.el('td', hopsCls, String(r.hops)));

            tr.appendChild(SC.el('td', 'num', SC.num(Math.round(r.eff))));
            tr.appendChild(SC.el('td', 'num ' + stockClass(r.supply, hold), stockText(r.supply, r.supplyMax)));
            tr.appendChild(SC.el('td', 'num ' + stockClass(r.demand, hold), stockText(r.demand, r.demandMax)));
            tr.appendChild(SC.el('td', 'num good', SC.num(r.total)));

            var counter = row.action === 'buy' ? r.sellTerminal : r.buyTerminal;
            tr.appendChild(SC.el('td', 'counter-terminal', counter));

            body.appendChild(tr);
        });
        t.appendChild(body);
        return t;
    }

    document.getElementById('add-stop').addEventListener('click', function () {
        addStop().focus();
    });
    document.getElementById('clear-stops').addEventListener('click', clearAll);
    shipSelect.addEventListener('change', render);

    addStop();
    addStop();
    render();
})();
