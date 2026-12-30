/* Best from here: two-phase planner — pick commodities, then find best destinations. */
(function () {
    'use strict';

    var PRICE = 0, STOCK = 1, CAPACITY = 2;

    var origin = document.getElementById('origin');
    var shipSelect = document.getElementById('ship');
    var rangeSelect = document.getElementById('range');
    var phase1 = document.getElementById('phase1');
    var phase2 = document.getElementById('phase2');

    function inRange(from, to) {
        var mode = rangeSelect.value;
        if (mode === 'system') return SC.sameSystem(from, to);
        if (mode === 'planet') return SC.samePlanet(from, to);
        return true;
    }

    function loadCommodities() {
        phase1.textContent = '';
        phase2.textContent = '';

        var from = origin.value.trim();
        if (!from) {
            phase1.appendChild(SC.el('p', 'notice', 'Pick the terminal you are docked at.'));
            return;
        }
        var termData = SC.at(from);
        if (!termData) {
            phase1.appendChild(SC.el('p', 'notice', 'Unknown terminal; pick one from the list.'));
            return;
        }

        var buys = termData.b;
        var comms = Object.keys(buys).sort();
        if (!comms.length) {
            phase1.appendChild(SC.el('p', 'notice', 'No buyable commodities at this terminal.'));
            return;
        }

        var header = SC.el('div', 'comm-header');
        header.appendChild(SC.el('div', '', '')); // checkbox spacer
        header.style.cssText = 'display:flex;align-items:center;gap:.5rem;padding:.3rem .6rem;font-size:.75rem;color:#888;max-width:40rem;margin:0 auto .25rem';
        var chName = SC.el('div', 'ch-name', 'Commodity');
        chName.style.flex = '1';
        header.appendChild(chName);
        var chPrice = SC.el('div', '', 'Price');
        chPrice.style.cssText = 'width:2.5rem;text-align:right';
        header.appendChild(chPrice);
        var chPriceInp = SC.el('div', 'ch-inp', 'aUEC');
        chPriceInp.style.cssText = 'width:5.5rem;text-align:right';
        header.appendChild(chPriceInp);
        var chStock = SC.el('div', '', 'Stock');
        chStock.style.cssText = 'width:2.5rem;text-align:right';
        header.appendChild(chStock);
        var chStockInp = SC.el('div', 'ch-inp', 'SCU');
        chStockInp.style.cssText = 'width:5.5rem;text-align:right';
        header.appendChild(chStockInp);
        phase1.appendChild(header);

        var list = SC.el('div', 'comm-list');
        list.style.cssText = 'max-width:40rem;margin:0 auto';

        comms.forEach(function (c) {
            var entry = buys[c];
            var row = SC.el('div', 'comm-row');
            row.setAttribute('data-comm', c);

            var cb = document.createElement('input');
            cb.type = 'checkbox';
            cb.checked = true;
            cb.title = 'Include this commodity';
            row.appendChild(cb);

            var name = SC.el('span', 'comm-name', c);
            name.title = c;
            row.appendChild(name);

            row.appendChild(SC.el('span', 'inp-label', 'aUEC'));

            var priceInp = document.createElement('input');
            priceInp.type = 'number';
            priceInp.className = 'comm-inp price-inp';
            priceInp.value = Math.round(entry[PRICE]);
            priceInp.min = '0';
            row.appendChild(priceInp);

            row.appendChild(SC.el('span', 'inp-label', 'SCU'));

            var scuInp = document.createElement('input');
            scuInp.type = 'number';
            scuInp.className = 'comm-inp scu-inp';
            scuInp.value = Math.round(entry[STOCK]);
            scuInp.min = '0';
            row.appendChild(scuInp);

            function toggle() { row.classList.toggle('off', !cb.checked); }
            cb.addEventListener('change', toggle);
            name.addEventListener('click', function () { cb.checked = !cb.checked; toggle(); });

            list.appendChild(row);
        });

        phase1.appendChild(list);

        var btn = SC.el('button', 'find-btn', 'Find best destinations →');
        btn.type = 'button';
        btn.style.cssText = 'max-width:40rem';
        btn.addEventListener('click', findDestinations);
        phase1.appendChild(btn);
    }

    function findDestinations() {
        var from = origin.value.trim();
        var hold = parseInt(shipSelect.value, 10) || 0;
        phase2.textContent = '';

        var inventory = [];
        var rows = phase1.querySelectorAll('.comm-row');
        for (var i = 0; i < rows.length; i++) {
            var row = rows[i];
            var cb = row.querySelector('input[type=checkbox]');
            if (!cb || !cb.checked) continue;
            var comm = row.getAttribute('data-comm');
            var buyPrice = parseFloat(row.querySelector('.price-inp').value) || 0;
            var avail = parseFloat(row.querySelector('.scu-inp').value) || 0;
            if (buyPrice > 0) inventory.push({ comm: comm, buyPrice: buyPrice, avail: avail });
        }

        if (!inventory.length) {
            phase2.appendChild(SC.el('p', 'notice', 'No commodities selected.'));
            return;
        }

        var tripMap = {};
        inventory.forEach(function (item) {
            SC.terminals().forEach(function (t) {
                if (t === from || !inRange(from, t)) return;
                var destData = SC.at(t);
                if (!destData) return;
                var sell = destData.s[item.comm];
                if (!sell || sell[PRICE] <= item.buyPrice) return;
                if (!tripMap[t]) tripMap[t] = [];
                tripMap[t].push({
                    comm: item.comm,
                    buyPrice: item.buyPrice,
                    sellPrice: sell[PRICE],
                    profit: sell[PRICE] - item.buyPrice,
                    avail: item.avail,
                    demand: sell[STOCK],
                    demandMax: sell[CAPACITY]
                });
            });
        });

        var trips = Object.keys(tripMap).map(function (t) {
            var lines = tripMap[t].slice().sort(function (a, b) { return b.profit - a.profit; });
            var remaining = hold > 0 ? hold : Infinity;
            var totalProfit = 0;
            var plan = [];
            lines.forEach(function (l) {
                if (remaining <= 0) return;
                var canBuy = l.avail > 0 ? Math.min(l.avail, remaining) : remaining;
                var load = Math.floor(Math.min(canBuy, remaining));
                if (load <= 0) return;
                totalProfit += l.profit * load;
                remaining -= load;
                plan.push({
                    comm: l.comm, buyPrice: l.buyPrice, sellPrice: l.sellPrice,
                    profit: l.profit, load: load,
                    demand: l.demand, demandMax: l.demandMax
                });
            });
            return { terminal: t, totalProfit: totalProfit, plan: plan };
        });

        trips = trips.filter(function (t) { return t.totalProfit > 0; });
        trips.sort(function (a, b) { return b.totalProfit - a.totalProfit; });

        if (!trips.length) {
            phase2.appendChild(SC.el('p', 'notice', 'No profitable destinations found.'));
            return;
        }

        var best = trips[0];
        var bestDiv = SC.el('div', 'trip-best');
        var bestH3 = SC.el('h3');
        bestH3.appendChild(document.createTextNode(best.terminal));
        var bestTotal = SC.el('span', 'trip-total', SC.num(best.totalProfit) + ' aUEC');
        bestH3.appendChild(bestTotal);
        bestDiv.appendChild(bestH3);
        bestDiv.appendChild(tripTable(best, hold));
        phase2.appendChild(bestDiv);

        if (trips.length > 1) {
            phase2.appendChild(SC.el('h2', 'alt-header', 'Alternative destinations'));
            var limit = Math.min(trips.length, 10);
            for (var a = 1; a < limit; a++) {
                var trip = trips[a];
                var altDiv = SC.el('div', 'trip-alt');
                var altH3 = SC.el('h3');
                altH3.appendChild(document.createTextNode(trip.terminal));
                var altTotal = SC.el('span', 'trip-total', SC.num(trip.totalProfit) + ' aUEC');
                altH3.appendChild(altTotal);
                altDiv.appendChild(altH3);
                altDiv.appendChild(tripTable(trip, hold));
                phase2.appendChild(altDiv);
            }
        }
    }

    function demandText(demand, demandMax) {
        if (demand <= 0 && demandMax <= 0) return '?';
        if (demandMax > 0) return SC.num(demand) + ' / ' + SC.num(demandMax);
        return SC.num(demand);
    }

    function demandClass(demand, hold) {
        if (demand <= 0) return 'scu-none';
        if (hold > 0 && demand >= hold) return 'scu-ok';
        if (hold > 0 && demand < hold) return 'scu-low';
        return '';
    }

    function tripTable(trip, hold) {
        var t = SC.el('table', 'trip-table');
        var head = SC.el('tr');
        ['Commodity', 'Buy aUEC', 'Sell aUEC', 'Profit/SCU', 'Load SCU', 'Demand SCU', 'Subtotal aUEC'].forEach(function (label) {
            head.appendChild(SC.el('th', '', label));
        });
        t.appendChild(SC.el('thead')).appendChild(head);

        var body = SC.el('tbody');
        trip.plan.forEach(function (p) {
            var tr = SC.el('tr');
            tr.appendChild(SC.el('td', '', p.comm));
            tr.appendChild(SC.el('td', 'num', SC.num(p.buyPrice)));
            tr.appendChild(SC.el('td', 'num', SC.num(p.sellPrice)));
            tr.appendChild(SC.el('td', 'num profit', SC.num(p.profit)));
            tr.appendChild(SC.el('td', 'num', SC.num(p.load)));
            tr.appendChild(SC.el('td', 'num ' + demandClass(p.demand, hold), demandText(p.demand, p.demandMax)));
            tr.appendChild(SC.el('td', 'num total-col', SC.num(p.profit * p.load)));
            body.appendChild(tr);
        });
        t.appendChild(body);
        return t;
    }

    origin.addEventListener('change', loadCommodities);
    origin.addEventListener('input', loadCommodities);
    rangeSelect.addEventListener('change', function () {
        if (phase2.children.length) findDestinations();
    });
    shipSelect.addEventListener('change', function () {
        if (phase2.children.length) findDestinations();
    });
    loadCommodities();
})();
