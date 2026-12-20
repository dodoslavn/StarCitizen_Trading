/* Best from here: what to buy where you are, and where to take it. */
(function () {
    'use strict';

    var origin = document.getElementById('origin');
    var shipSelect = document.getElementById('ship');
    var rangeSelect = document.getElementById('range');
    var results = document.getElementById('results');

    function inRange(from, to) {
        var mode = rangeSelect.value;
        if (mode === 'system') return SC.sameSystem(from, to);
        if (mode === 'planet') return SC.samePlanet(from, to);
        return true;
    }

    function render() {
        results.textContent = '';

        var from = origin.value.trim();
        if (!from) {
            results.appendChild(SC.el('p', 'notice', 'Pick the terminal you are docked at.'));
            return;
        }
        if (!SC.at(from)) {
            results.appendChild(SC.el('p', 'notice', 'Unknown terminal; pick one from the list.'));
            return;
        }

        var hold = parseInt(shipSelect.value, 10) || 0;

        // Best destination per commodity, so the list answers "what should I
        // load" rather than repeating one commodity for every terminal.
        var best = {};
        SC.terminals().forEach(function (to) {
            if (to === from || !inRange(from, to)) return;
            SC.trades(from, to, hold).forEach(function (trade) {
                var current = best[trade.commodity];
                if (!current || trade.profit > current.profit) {
                    best[trade.commodity] = { trade: trade, to: to };
                }
            });
        });

        var rows = Object.keys(best).map(function (k) { return best[k]; });
        rows.sort(function (a, b) { return b.trade.profit - a.trade.profit; });

        if (!rows.length) {
            results.appendChild(SC.el('p', 'muted',
                'Nothing here is profitable to carry within that range.'));
            return;
        }

        var t = SC.el('table', 'trades');
        var head = SC.el('tr');
        ['Load', 'Take it to', 'SCU', 'Outlay', 'Profit'].forEach(function (label, i) {
            head.appendChild(SC.el('th', i < 2 ? '' : 'num', label));
        });
        t.appendChild(SC.el('thead')).appendChild(head);

        var body = SC.el('tbody');
        rows.slice(0, 25).forEach(function (r) {
            var tr = SC.el('tr');
            tr.appendChild(SC.el('td', '', r.trade.commodity));
            tr.appendChild(SC.el('td', '', r.to));
            tr.appendChild(SC.el('td', 'num', SC.num(r.trade.quantity)));
            tr.appendChild(SC.el('td', 'num', SC.num(r.trade.investment)));
            tr.appendChild(SC.el('td', 'num good', SC.num(r.trade.profit)));
            body.appendChild(tr);
        });
        t.appendChild(body);
        results.appendChild(t);
    }

    origin.addEventListener('change', render);
    shipSelect.addEventListener('change', render);
    rangeSelect.addEventListener('change', render);
    render();
})();
