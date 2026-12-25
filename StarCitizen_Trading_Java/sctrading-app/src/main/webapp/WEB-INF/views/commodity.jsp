<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sc" uri="urn:sctrading:tags" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title><c:choose><c:when test="${not empty commodity}">${fn:escapeXml(commodity)} &mdash; </c:when></c:choose>Commodity &mdash; SC Trading</title>
<link rel="stylesheet" href="${ctx}/assets/default.css?v=${v}">
<link rel="icon" href="${ctx}/assets/favicon.ico">
<meta http-equiv="refresh" content="300">
<style>
.cmd-grid {
    display: grid; grid-template-columns: 1fr 1fr; gap: 1rem; margin-top: .75rem;
}
@media (max-width: 80rem) { .cmd-grid { grid-template-columns: 1fr; } }
.cmd-panel { background: #1e1e1e; border-radius: 8px; padding: .75rem; }
.cmd-panel h2 {
    font-size: .95rem; color: #4ab8ff; margin: 0 0 .5rem;
    display: flex; justify-content: space-between; align-items: baseline;
}
.cmd-panel h2 .count { color: #888; font-weight: normal; font-size: .85rem; }
.cmd-table { width: 100%; border-collapse: separate; border-spacing: 2px 0; }
.cmd-table thead th {
    background: #006fdd; color: #fff; font-size: .82rem; border-radius: 5px;
    padding: 5px 6px; cursor: pointer; white-space: nowrap; user-select: none;
}
.cmd-table thead th .si { font-size: .72rem; opacity: .8; }
.cmd-table tbody td { padding: .35rem .5rem; font-size: .85rem; }
.cmd-table tbody tr { background: #1e1e1e; }
.cmd-table tbody tr:hover { background: #252525; }
.cmd-summary {
    display: flex; flex-wrap: wrap; gap: .75rem 2rem;
    background: #1e1e1e; border-radius: 8px; padding: .75rem 1rem; margin-top: .75rem;
}
.cmd-stat { text-align: center; }
.cmd-stat .label { display: block; font-size: .75rem; color: #888; margin-bottom: .15rem; }
.cmd-stat .value { font-size: 1.1rem; font-weight: 600; font-variant-numeric: tabular-nums; }
.cmd-stat .value.good { color: #8fd68f; }
.cmd-stat .value.highlight { color: #4ab8ff; }
.cmd-pick {
    background: #2a2a2a; color: #ccc; border: 1px solid #3a3a3a;
    border-radius: 6px; padding: .4rem .6rem; font-size: .9rem; min-width: 14rem;
}
.cmd-pick:focus { border-color: #006fdd; outline: none; }
.cmd-loc { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 20rem; }
</style>
</head>
<body>

<nav class="main-nav">
  <a class="nav-tile" href="${ctx}/">Home</a>
  <a class="nav-tile" href="${ctx}/trades">Best trades</a>
  <a class="nav-tile" href="${ctx}/routes">Routes</a>
  <a class="nav-tile" href="${ctx}/market">Market depth</a>
  <a class="nav-tile active" href="${ctx}/commodity">Commodity</a>
  <a class="nav-tile" href="${ctx}/best-from">Best from here</a>
  <a class="nav-tile" href="${ctx}/chain">Chain planner</a>
  <a class="nav-tile" href="${ctx}/reporting">Reporting</a>
  <span class="nav-sep"></span>
  <a class="nav-tile" href="${ctx}/touchportal/">Touch Portal</a>
  <a class="nav-tile" href="${ctx}/about">About</a>
</nav>

<div class="rt-page">

<c:set var="qBase" value="${not empty commodity ? 'commodity='.concat(commodity) : ''}${not empty ship ? (not empty commodity ? '&' : '').concat('ship=').concat(ship.slug()) : ''}${wallet > 0 ? (not empty commodity or not empty ship ? '&' : '').concat('wallet=').concat(wallet) : ''}" />

<section class="rt-filters">
  <c:if test="${not empty commodity}">
  <div class="rt-filter-group">
    <span class="rt-label">Commodity</span>
    <select class="cmd-pick" onchange="if(this.value)location.href=this.value">
      <option value="">pick one&hellip;</option>
      <c:forEach var="d" items="${commodities}">
        <option value="${ctx}/commodity?commodity=${fn:escapeXml(d.commodity())}${not empty system ? '&system='.concat(system) : ''}${not empty ship ? '&ship='.concat(ship.slug()) : ''}${wallet > 0 ? '&wallet='.concat(wallet) : ''}"
                ${commodity eq d.commodity() ? 'selected' : ''}>
          <c:out value="${d.commodity()}" /> &middot; margin ${sc:round(d.margin())}
        </option>
      </c:forEach>
    </select>
  </div>
  </c:if>

  <div class="rt-filter-group">
    <span class="rt-label">Ship</span>
    <a class="rt-chip ${empty ship ? 'on' : ''}" href="${ctx}/commodity?${not empty commodity ? 'commodity='.concat(commodity) : ''}${not empty system ? (not empty commodity ? '&' : '').concat('system=').concat(system) : ''}${wallet > 0 ? '&wallet='.concat(wallet) : ''}">any</a>
    <c:if test="${not empty ship}">
      <span class="rt-chip on"><c:out value="${ship.name()}" /> &middot; ${ship.capacityScu()} SCU</span>
    </c:if>
    <details class="rt-picker">
      <summary class="rt-chip">choose&hellip;</summary>
      <div class="rt-picker-body">
        <c:forEach var="s" items="${ships}">
          <a class="rt-chip small" href="${ctx}/commodity?${not empty commodity ? 'commodity='.concat(commodity).concat('&') : ''}ship=${s.slug()}${not empty system ? '&system='.concat(system) : ''}${wallet > 0 ? '&wallet='.concat(wallet) : ''}"
             title="<c:out value="${s.manufacturer()}" /> &middot; ${s.capacityScu()} SCU">
            <c:out value="${s.name()}" /> <span class="rt-muted">${s.capacityScu()}</span>
          </a>
        </c:forEach>
      </div>
    </details>
  </div>

  <form class="rt-filter-group" method="get" action="${ctx}/commodity">
    <c:if test="${not empty commodity}"><input type="hidden" name="commodity" value="<c:out value='${commodity}' />"></c:if>
    <c:if test="${not empty ship}"><input type="hidden" name="ship" value="${ship.slug()}"></c:if>
    <c:if test="${not empty system}"><input type="hidden" name="system" value="<c:out value='${system}' />"></c:if>
    <span class="rt-label">Wallet</span>
    <input class="rt-wallet" type="number" name="wallet" min="0" inputmode="numeric"
           placeholder="unlimited" value="${wallet > 0 ? wallet : ''}">
    <button class="rt-chip" type="submit">apply</button>
  </form>

  <div class="rt-filter-group">
    <span class="rt-label">System</span>
    <a class="rt-chip ${empty system ? 'on' : ''}"
       href="${ctx}/commodity?${qBase}">any</a>
    <c:forEach var="s" items="${systems}">
      <a class="rt-chip ${system eq s ? 'on' : ''}"
         href="${ctx}/commodity?${not empty qBase ? qBase.concat('&') : ''}system=${s}"><c:out value="${s}" /></a>
    </c:forEach>
  </div>
</section>

<c:choose>
  <c:when test="${empty commodity}">

<p style="text-align:center; color:#666; margin: .25rem 0 .5rem; font-size:.8rem;">
  Commodities ranked by sweep profit &mdash; buy at the cheapest terminals, sell at the most expensive.
  Click a row to see every terminal.
</p>
<p style="text-align:center; color:#666; margin: -.25rem 0 .5rem; font-size:.8rem;">Click column to sort &middot; Shift+click to add secondary sort</p>

<c:choose>
  <c:when test="${empty overview}">
    <p class="rt-notice">No profitable commodities found.</p>
  </c:when>
  <c:otherwise>
    <c:set var="hasShip" value="${not empty ship}" />
    <c:set var="defSort" value="${hasShip ? 9 : 7}" />
    <table class="rt-table" id="ov-table">
      <thead>
        <tr>
          <th onclick="handleSort(0,event)">Commodity <span class="si"></span></th>
          <th class="num" onclick="handleSort(1,event)" title="Best sell minus best buy">Margin <span class="si"></span></th>
          <th class="num" onclick="handleSort(2,event)" title="Average profit per SCU across the sweep">aUEC/SCU <span class="si"></span></th>
          <th class="num" onclick="handleSort(3,event)" title="Total SCU available to buy">Supply <span class="si"></span></th>
          <th class="num" onclick="handleSort(4,event)" title="Total SCU terminals will accept">Demand <span class="si"></span></th>
          <th class="num" onclick="handleSort(5,event)" title="How many SCU you can profitably move">Volume <span class="si"></span></th>
          <th class="num" onclick="handleSort(6,event)" title="Total cost to buy sweep volume">Investment <span class="si"></span></th>
          <th class="num" onclick="handleSort(7,event)" title="Total profit from buying cheapest, selling highest">Sweep profit <span class="si">${not hasShip ? '&#x2193;' : ''}</span></th>
          <c:if test="${hasShip}">
          <th class="num" onclick="handleSort(8,event)" title="Number of trips with ${ship.name()}">Trips <span class="si"></span></th>
          <th class="num" onclick="handleSort(9,event)" title="Average profit per trip">Profit/trip <span class="si">&#x2193;</span></th>
          </c:if>
          <th class="num" onclick="handleSort(${hasShip ? 10 : 8},event)" title="Terminals you buy from">Buy <span class="si"></span></th>
          <th class="num" onclick="handleSort(${hasShip ? 11 : 9},event)" title="Terminals you sell to">Sell <span class="si"></span></th>
        </tr>
      </thead>
      <tbody id="ov-body">
        <c:forEach var="o" items="${overview}">
          <tr onclick="location.href='${ctx}/commodity?commodity=${fn:escapeXml(o.commodity())}${not empty ship ? "&ship=".concat(ship.slug()) : ""}${wallet > 0 ? "&wallet=".concat(wallet) : ""}${not empty system ? "&system=".concat(system) : ""}'" style="cursor:pointer">
            <td data-val="${fn:escapeXml(o.commodity())}" class="rt-commodity"><c:out value="${o.commodity()}" /></td>
            <td class="num" data-val="${o.margin()}">${sc:round(o.margin())}</td>
            <td class="num" data-val="${o.profitPerScu()}">${sc:round(o.profitPerScu())}</td>
            <td class="num" data-val="${o.totalSupply()}">${sc:round(o.totalSupply())}</td>
            <td class="num" data-val="${o.totalDemand()}">${sc:round(o.totalDemand())}</td>
            <td class="num" data-val="${o.sweepVolume()}">${sc:round(o.sweepVolume())}</td>
            <td class="num" data-val="${o.investment()}">${sc:round(o.investment())}</td>
            <td class="num rt-good" data-val="${o.sweepProfit()}">${sc:round(o.sweepProfit())}</td>
            <c:if test="${hasShip}">
            <td class="num" data-val="${o.trips()}">${o.trips()}</td>
            <td class="num rt-highlight" data-val="${o.profitPerTrip()}">${sc:round(o.profitPerTrip())}</td>
            </c:if>
            <td class="num" data-val="${o.buyTerminals()}">${o.buyTerminals()}</td>
            <td class="num" data-val="${o.sellTerminals()}">${o.sellTerminals()}</td>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </c:otherwise>
</c:choose>

  </c:when>
  <c:when test="${empty buyTerminals and empty sellTerminals}">
    <p class="rt-notice">No terminals trade <c:out value="${commodity}" /> with that filter.</p>
  </c:when>
  <c:otherwise>

<div class="cmd-summary">
  <div class="cmd-stat">
    <span class="label">Best buy</span>
    <span class="value">${sc:round(summary.bestBuyPrice())}</span>
  </div>
  <div class="cmd-stat">
    <span class="label">Best sell</span>
    <span class="value">${sc:round(summary.bestSellPrice())}</span>
  </div>
  <div class="cmd-stat">
    <span class="label">Margin</span>
    <span class="value highlight">${sc:round(summary.margin())}</span>
  </div>
  <div class="cmd-stat">
    <span class="label">Total supply</span>
    <span class="value">${sc:round(summary.totalSupply())}</span>
  </div>
  <div class="cmd-stat">
    <span class="label">Total demand</span>
    <span class="value">${sc:round(summary.totalDemand())}</span>
  </div>
  <div class="cmd-stat">
    <span class="label">Sweep volume</span>
    <span class="value">${sc:round(summary.sweepVolume())} SCU</span>
  </div>
  <div class="cmd-stat">
    <span class="label">Sweep profit</span>
    <span class="value good">${sc:round(summary.sweepProfit())} aUEC</span>
  </div>
</div>

<p style="text-align:center; color:#666; margin: .5rem 0; font-size:.8rem;">Click column to sort &middot; Shift+click to add secondary sort</p>

<div class="cmd-grid">

  <div class="cmd-panel">
    <h2>Buy from <span class="count">${fn:length(buyTerminals)} terminals &middot; cheapest first</span></h2>
    <c:choose>
      <c:when test="${empty buyTerminals}">
        <p style="color:#888; font-size:.85rem;">No supply terminals.</p>
      </c:when>
      <c:otherwise>
        <table class="cmd-table" id="buy-table">
          <thead>
            <tr>
              <th onclick="tSort('buy',0,event)">Terminal <span class="si"></span></th>
              <th class="num" onclick="tSort('buy',1,event)">Price <span class="si"></span></th>
              <th class="num" onclick="tSort('buy',2,event)">Stock <span class="si"></span></th>
              <th class="num" onclick="tSort('buy',3,event)">Max <span class="si"></span></th>
              <th class="num" onclick="tSort('buy',4,event)">Fill <span class="si"></span></th>
              <th onclick="tSort('buy',5,event)">Data <span class="si"></span></th>
            </tr>
          </thead>
          <tbody id="buy-body">
            <c:forEach var="t" items="${buyTerminals}">
              <tr>
                <td class="cmd-loc" data-val="${fn:escapeXml(t.terminal().label())}" title="<c:out value='${t.terminal().location().trail()}' />"><c:out value="${t.terminal().label()}" /></td>
                <td class="num" data-val="${t.price()}">${sc:decimals(t.price(), 2)}</td>
                <td class="num" data-val="${t.stockNow()}">${sc:round(t.stockNow())}</td>
                <td class="num" data-val="${t.stockMax()}">${t.stockMax() > 0 ? sc:round(t.stockMax()) : '—'}</td>
                <td class="num" data-val="${t.fillPercent()}">${sc:percent(t.fillPercent())}</td>
                <td data-val="${t.confidence().multiplier()}" style="color: ${t.confidence().colour()}">${t.confidence().label()}</td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </c:otherwise>
    </c:choose>
  </div>

  <div class="cmd-panel">
    <h2>Sell to <span class="count">${fn:length(sellTerminals)} terminals &middot; best price first</span></h2>
    <c:choose>
      <c:when test="${empty sellTerminals}">
        <p style="color:#888; font-size:.85rem;">No demand terminals.</p>
      </c:when>
      <c:otherwise>
        <table class="cmd-table" id="sell-table">
          <thead>
            <tr>
              <th onclick="tSort('sell',0,event)">Terminal <span class="si"></span></th>
              <th class="num" onclick="tSort('sell',1,event)">Price <span class="si"></span></th>
              <th class="num" onclick="tSort('sell',2,event)">Demand <span class="si"></span></th>
              <th class="num" onclick="tSort('sell',3,event)">Max <span class="si"></span></th>
              <th class="num" onclick="tSort('sell',4,event)">Fill <span class="si"></span></th>
              <th onclick="tSort('sell',5,event)">Data <span class="si"></span></th>
            </tr>
          </thead>
          <tbody id="sell-body">
            <c:forEach var="t" items="${sellTerminals}">
              <tr>
                <td class="cmd-loc" data-val="${fn:escapeXml(t.terminal().label())}" title="<c:out value='${t.terminal().location().trail()}' />"><c:out value="${t.terminal().label()}" /></td>
                <td class="num" data-val="${t.price()}">${sc:decimals(t.price(), 2)}</td>
                <td class="num" data-val="${t.stockNow()}">${sc:round(t.stockNow())}</td>
                <td class="num" data-val="${t.stockMax()}">${t.stockMax() > 0 ? sc:round(t.stockMax()) : '—'}</td>
                <td class="num" data-val="${t.fillPercent()}">${sc:percent(t.fillPercent())}</td>
                <td data-val="${t.confidence().multiplier()}" style="color: ${t.confidence().colour()}">${t.confidence().label()}</td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </c:otherwise>
    </c:choose>
  </div>

</div>

  </c:otherwise>
</c:choose>

</div>

<script>
var sortState = { buy: [{col:1, dir:1}], sell: [{col:1, dir:-1}] };
var ovKeys = [{col: ${not empty ship ? 9 : 7}, dir: -1}];

function handleSort(colIndex, event) {
    if (event.shiftKey) {
        var existing = ovKeys.findIndex(function(s) { return s.col === colIndex; });
        if (existing >= 0) { ovKeys[existing].dir *= -1; }
        else { ovKeys.push({col: colIndex, dir: -1}); }
    } else {
        if (ovKeys.length === 1 && ovKeys[0].col === colIndex) { ovKeys[0].dir *= -1; }
        else { ovKeys = [{col: colIndex, dir: -1}]; }
    }
    var tbody = document.getElementById('ov-body');
    if (!tbody) return;
    var rows = Array.prototype.slice.call(tbody.querySelectorAll('tr'));
    rows.sort(function(a, b) {
        for (var i = 0; i < ovKeys.length; i++) {
            var col = ovKeys[i].col, dir = ovKeys[i].dir;
            var av = a.children[col].getAttribute('data-val');
            var bv = b.children[col].getAttribute('data-val');
            var an = parseFloat(av), bn = parseFloat(bv);
            var cmp = (!isNaN(an) && !isNaN(bn)) ? (an - bn) * dir : av.localeCompare(bv) * dir;
            if (cmp !== 0) return cmp;
        }
        return 0;
    });
    rows.forEach(function(r) { tbody.appendChild(r); });
    var ths = document.querySelectorAll('#ov-table th');
    for (var i = 0; i < ths.length; i++) {
        var span = ths[i].querySelector('.si');
        if (!span) continue;
        var key = ovKeys.findIndex(function(s) { return s.col === i; });
        if (key >= 0) {
            var priority = ovKeys.length > 1 ? (key + 1) : '';
            span.textContent = priority + (ovKeys[key].dir === -1 ? '↓' : '↑');
        } else { span.textContent = ''; }
    }
}

function tSort(table, colIndex, event) {
    var keys = sortState[table];
    if (event.shiftKey) {
        var existing = keys.findIndex(function(s) { return s.col === colIndex; });
        if (existing >= 0) { keys[existing].dir *= -1; }
        else { keys.push({col: colIndex, dir: -1}); }
    } else {
        if (keys.length === 1 && keys[0].col === colIndex) { keys[0].dir *= -1; }
        else { sortState[table] = [{col: colIndex, dir: -1}]; keys = sortState[table]; }
    }
    applyTableSort(table);
    updateTableHeaders(table);
}

function applyTableSort(table) {
    var tbody = document.getElementById(table + '-body');
    if (!tbody) return;
    var keys = sortState[table];
    var rows = Array.prototype.slice.call(tbody.querySelectorAll('tr'));
    rows.sort(function(a, b) {
        for (var i = 0; i < keys.length; i++) {
            var col = keys[i].col, dir = keys[i].dir;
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

function updateTableHeaders(table) {
    var keys = sortState[table];
    var ths = document.querySelectorAll('#' + table + '-table th');
    for (var i = 0; i < ths.length; i++) {
        var span = ths[i].querySelector('.si');
        if (!span) continue;
        var key = keys.findIndex(function(s) { return s.col === i; });
        if (key >= 0) {
            var priority = keys.length > 1 ? (key + 1) : '';
            span.textContent = priority + (keys[key].dir === -1 ? '↓' : '↑');
        } else { span.textContent = ''; }
    }
}

function spectrumColor(fraction) {
    var EDGE = 0.15;
    var neutral = [210,210,210], low = [204,80,80], high = [80,180,100];
    var rgb;
    if (fraction <= EDGE) {
        var t = fraction / EDGE;
        rgb = neutral.map(function(n,i) { return Math.round(low[i] + (n-low[i]) * t); });
    } else if (fraction >= 1-EDGE) {
        var t2 = (fraction - (1-EDGE)) / EDGE;
        rgb = neutral.map(function(n,i) { return Math.round(n + (high[i]-n) * t2); });
    } else { rgb = neutral; }
    return 'rgb(' + rgb.join(',') + ')';
}

(function() {
    // Overview table spectrum
    var ovBody = document.getElementById('ov-body');
    if (ovBody) {
        var ovRows = ovBody.querySelectorAll('tr');
        var colorCols = ${not empty ship ? '[1, 2, 5, 7, 9]' : '[1, 2, 5, 7]'};
        colorCols.forEach(function(col) {
            var vals = [];
            ovRows.forEach(function(r) {
                var v = parseFloat(r.children[col].getAttribute('data-val'));
                if (!isNaN(v)) vals.push({row:r, val:v});
            });
            vals.sort(function(a,b) { return a.val - b.val; });
            vals.forEach(function(item, i) {
                var frac = vals.length > 1 ? i / (vals.length - 1) : 0.5;
                item.row.children[col].style.color = spectrumColor(frac);
            });
        });
    }

    ['buy','sell'].forEach(function(table) {
        var tbody = document.getElementById(table + '-body');
        if (!tbody) return;
        var rows = tbody.querySelectorAll('tr');
        // Price column spectrum: for buy, low=green (cheap=good); for sell, high=green (expensive=good)
        var priceVals = [];
        rows.forEach(function(r) {
            var v = parseFloat(r.children[1].getAttribute('data-val'));
            if (!isNaN(v)) priceVals.push({row:r, val:v});
        });
        priceVals.sort(function(a,b) { return a.val - b.val; });
        priceVals.forEach(function(item, i) {
            var frac = priceVals.length > 1 ? i / (priceVals.length - 1) : 0.5;
            if (table === 'buy') frac = 1 - frac;
            item.row.children[1].style.color = spectrumColor(frac);
        });
        // Stock column spectrum: more stock = greener
        [2].forEach(function(col) {
            var vals = [];
            rows.forEach(function(r) {
                var v = parseFloat(r.children[col].getAttribute('data-val'));
                if (!isNaN(v)) vals.push({row:r, val:v});
            });
            vals.sort(function(a,b) { return a.val - b.val; });
            vals.forEach(function(item, i) {
                var frac = vals.length > 1 ? i / (vals.length - 1) : 0.5;
                item.row.children[col].style.color = spectrumColor(frac);
            });
        });
        // Fill% column: high fill = green
        rows.forEach(function(r) {
            var pct = parseFloat(r.children[4].getAttribute('data-val'));
            if (!isNaN(pct) && pct >= 0) {
                r.children[4].style.color = spectrumColor(pct / 100);
            }
        });
    });
})();
</script>
</body>
</html>
