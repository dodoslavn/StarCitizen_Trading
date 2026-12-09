/* Chain planner: pick stops in order, see what to carry on each leg. */
(function () {
    'use strict';

    var stopsRow = document.getElementById('stops');
    var legsBox = document.getElementById('legs');
    var shipSelect = document.getElementById('ship');

    function stopInputs() {
        return Array.prototype.slice.call(stopsRow.querySelectorAll('input'));
    }

    function addStop(value) {
        var input = SC.el('input', 'select stop');
        input.setAttribute('list', 'terminals');
        input.placeholder = 'stop ' + (stopInputs().length + 1);
        input.autocomplete = 'off';
        if (value) input.value = value;
        input.addEventListener('change', render);
        input.addEventListener('input', render);
        stopsRow.appendChild(input);
        return input;
    }

    function render() {
        legsBox.textContent = '';

        var stops = stopInputs().map(function (i) { return i.value.trim(); })
                                .filter(function (v) { return v.length > 0; });
        var hold = parseInt(shipSelect.value, 10) || 0;

        if (stops.length < 2) {
            legsBox.appendChild(SC.el('p', 'notice', 'Add at least two stops to see what to carry.'));
            return;
        }

        var total = 0;

        for (var i = 0; i < stops.length - 1; i++) {
            var from = stops[i], to = stops[i + 1];
            var section = SC.el('section', 'leg-block');

            var heading = SC.el('h2');
            heading.appendChild(SC.el('span', '', from));
            heading.appendChild(SC.el('span', 'arrow', ' → '));
            heading.appendChild(SC.el('span', '', to));
            section.appendChild(heading);

            if (!SC.at(from) || !SC.at(to)) {
                section.appendChild(SC.el('p', 'notice', 'Unknown terminal; pick one from the list.'));
                legsBox.appendChild(section);
                continue;
            }

            var options = SC.trades(from, to, hold);
            if (!options.length) {
                section.appendChild(SC.el('p', 'muted', 'Nothing worth carrying on this leg.'));
                legsBox.appendChild(section);
                continue;
            }

            total += options[0].profit;
            section.appendChild(table(options.slice(0, 8)));
            legsBox.appendChild(section);
        }

        if (total > 0) {
            var summary = SC.el('p', 'total');
            summary.appendChild(SC.el('span', '', 'Best case for the whole chain: '));
            summary.appendChild(SC.el('b', 'good', SC.num(total) + ' aUEC'));
            legsBox.insertBefore(summary, legsBox.firstChild);
        }
    }

    function table(rows) {
        var t = SC.el('table', 'trades');
        var head = SC.el('tr');
        ['Carry', 'Buy', 'Sell', 'SCU', 'Outlay', 'Profit'].forEach(function (label, i) {
            var th = SC.el('th', i === 0 ? '' : 'num', label);
            head.appendChild(th);
        });
        t.appendChild(SC.el('thead')).appendChild(head);

        var body = SC.el('tbody');
        rows.forEach(function (r) {
            var tr = SC.el('tr');
            tr.appendChild(SC.el('td', '', r.commodity));
            tr.appendChild(SC.el('td', 'num', SC.num(r.buyPrice)));
            tr.appendChild(SC.el('td', 'num', SC.num(r.sellPrice)));
            tr.appendChild(SC.el('td', 'num', SC.num(r.quantity)));
            tr.appendChild(SC.el('td', 'num', SC.num(r.investment)));
            tr.appendChild(SC.el('td', 'num good', SC.num(r.profit)));
            body.appendChild(tr);
        });
        t.appendChild(body);
        return t;
    }

    document.getElementById('add-stop').addEventListener('click', function () {
        addStop().focus();
    });
    shipSelect.addEventListener('change', render);

    addStop();
    addStop();
    render();
})();
