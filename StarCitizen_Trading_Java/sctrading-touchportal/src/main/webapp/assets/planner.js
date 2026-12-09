/*
 * Shared helpers for the two interactive planners.
 *
 * Both read the price table the server embedded as JSON and recompute on
 * every edit, which is why the data is sent once rather than queried per
 * change.
 *
 * Index shape, abbreviated to keep the payload small:
 *   { "(ST) Area 18": { n, sys, planet,
 *                       b: { commodity: [price, stock, capacity] },   // buy here
 *                       s: { commodity: [price, stock, capacity] } }  // sell here
 *   }
 */
window.SC = (function () {
    'use strict';

    var PRICE = 0, STOCK = 1, CAPACITY = 2;

    var index = JSON.parse(document.getElementById('price-index').textContent);

    function terminals() {
        return Object.keys(index);
    }

    function at(name) {
        return index[name] || null;
    }

    /**
     * Every commodity profitable to carry from one terminal to another,
     * best margin first.
     *
     * Quantity is capped by what is on offer at the origin, what the
     * destination can still take, and the hold. A destination with no
     * recorded capacity is treated as unlimited rather than zero — refusing
     * to suggest a trade because we lack data would hide real opportunities.
     */
    function trades(fromName, toName, holdScu) {
        var from = at(fromName);
        var to = at(toName);
        if (!from || !to || fromName === toName) return [];

        var out = [];
        Object.keys(from.b).forEach(function (commodity) {
            var buy = from.b[commodity];
            var sell = to.s[commodity];
            if (!sell) return;

            var margin = sell[PRICE] - buy[PRICE];
            if (margin <= 0) return;

            var quantity = buy[STOCK];
            if (sell[CAPACITY] > 0) quantity = Math.min(quantity, sell[CAPACITY]);
            if (holdScu > 0) quantity = Math.min(quantity, holdScu);
            quantity = Math.floor(quantity);
            if (quantity <= 0) return;

            out.push({
                commodity: commodity,
                buyPrice: buy[PRICE],
                sellPrice: sell[PRICE],
                margin: margin,
                quantity: quantity,
                investment: quantity * buy[PRICE],
                profit: quantity * margin
            });
        });

        out.sort(function (a, b) { return b.profit - a.profit; });
        return out;
    }

    function sameSystem(a, b) {
        var x = at(a), y = at(b);
        return x && y && x.sys && x.sys === y.sys;
    }

    function samePlanet(a, b) {
        var x = at(a), y = at(b);
        return x && y && x.planet && x.planet === y.planet;
    }

    /** Thousands separated by spaces, matching the server-rendered pages. */
    function num(value) {
        return Math.round(value).toLocaleString('en-US').replace(/,/g, ' ');
    }

    function el(tag, className, text) {
        var node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined) node.textContent = text;
        return node;
    }

    return {
        terminals: terminals,
        at: at,
        trades: trades,
        sameSystem: sameSystem,
        samePlanet: samePlanet,
        num: num,
        el: el
    };
})();
