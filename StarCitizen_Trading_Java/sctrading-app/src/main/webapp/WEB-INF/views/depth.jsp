<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sc" uri="urn:sctrading:tags" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>Market depth &mdash; SC Trading</title>
<link rel="stylesheet" href="${ctx}/assets/default.css?v=${v}">
<link rel="icon" href="${ctx}/assets/favicon.ico">
<meta http-equiv="refresh" content="1800">
<style>
.sup-col, .dem-col { display: none; }
.sup-combined, .dem-combined { display: table-cell; }
body.expanded .sup-col, body.expanded .dem-col { display: table-cell; }
body.expanded .sup-combined, body.expanded .dem-combined { display: none; }
#mkt-table th { cursor: pointer; white-space: nowrap; user-select: none; }
#mkt-table th .si { font-size: .75rem; opacity: .8; }
</style>
</head>
<body>

<nav class="main-nav">
  <a class="nav-tile" href="${ctx}/">Home</a>
  <a class="nav-tile" href="${ctx}/trades">Best trades</a>
  <a class="nav-tile" href="${ctx}/routes">Routes</a>
  <a class="nav-tile active" href="${ctx}/market">Market depth</a>
  <a class="nav-tile" href="${ctx}/commodity">Commodity</a>
  <a class="nav-tile" href="${ctx}/best-from">Best from here</a>
  <a class="nav-tile" href="${ctx}/chain">Chain planner</a>
  <a class="nav-tile" href="${ctx}/reporting">Reporting</a>
  <span class="nav-sep"></span>
  <a class="nav-tile" href="${ctx}/touchportal/">Touch Portal</a>
  <a class="nav-tile" href="${ctx}/about">About</a>
</nav>

<div class="rt-page">

<section class="rt-filters">
  <div class="rt-filter-group">
    <span class="rt-label">System</span>
    <a class="rt-chip ${empty system ? 'on' : ''}" href="${ctx}/market">any</a>
    <c:forEach var="s" items="${systems}">
      <a class="rt-chip ${system eq s ? 'on' : ''}"
         href="${ctx}/market?system=${s}"><c:out value="${s}" /></a>
    </c:forEach>
  </div>
  <div class="rt-filter-group">
    <button class="rt-chip" id="toggle-btn" onclick="toggleView()">Expand columns</button>
  </div>
</section>

<p style="text-align:center; color:#666; margin: -.25rem 0 .5rem; font-size:.8rem;">Click column to sort &middot; Shift+click to add secondary sort</p>

<c:choose>
  <c:when test="${empty rows}">
    <p class="rt-notice">No tradeable commodities for that filter.</p>
  </c:when>
  <c:otherwise>
    <table class="rt-table" id="mkt-table">
      <thead>
        <tr>
          <th onclick="handleSort(0,event)">Commodity <span class="si"></span></th>
          <th class="num" onclick="handleSort(1,event)" title="Best sell price minus best buy price">Margin aUEC <span class="si"></span></th>
          <th class="num" onclick="handleSort(2,event)" title="Margin as percentage of buy price">Profit % <span class="si"></span></th>
          <th class="num sup-col" onclick="handleSort(3,event)" title="Current buy stock SCU">Supply SCU <span class="si"></span></th>
          <th class="num sup-col" onclick="handleSort(4,event)" title="Maximum buy stock SCU">Supply Max SCU <span class="si"></span></th>
          <th class="num sup-col" onclick="handleSort(5,event)" title="Buy stock fill percentage">Supply % <span class="si"></span></th>
          <th class="num sup-combined" onclick="handleSort(6,event)" title="Current / max / fill %">Supply <span class="si"></span></th>
          <th class="num dem-col" onclick="handleSort(7,event)" title="Current sell demand SCU">Demand SCU <span class="si"></span></th>
          <th class="num dem-col" onclick="handleSort(8,event)" title="Maximum sell demand SCU">Demand Max SCU <span class="si"></span></th>
          <th class="num dem-col" onclick="handleSort(9,event)" title="Sell stock fill percentage">Demand % <span class="si"></span></th>
          <th class="num dem-combined" onclick="handleSort(10,event)" title="Current / max / fill %">Demand <span class="si"></span></th>
          <th class="num" onclick="handleSort(11,event)" title="min(supply, demand)">Tradeable SCU <span class="si"></span></th>
          <th class="num" onclick="handleSort(12,event)" title="Tradeable x margin">Opportunity aUEC <span class="si">&#x2193;</span></th>
        </tr>
      </thead>
      <tbody id="mkt-body">
        <c:forEach var="d" items="${rows}">
          <tr>
            <td data-val="${fn:escapeXml(d.commodity())}"><a href="${ctx}/commodity?commodity=${fn:escapeXml(d.commodity())}${not empty system ? '&system='.concat(system) : ''}" class="rt-commodity"><c:out value="${d.commodity}" /></a></td>
            <td class="num" data-val="${d.margin()}">${sc:round(d.margin())}</td>
            <td class="num" data-val="${d.marginPercent()}">${sc:decimals(d.marginPercent(), 1)}%</td>
            <td class="num sup-col" data-val="${d.supplyNow()}">${sc:round(d.supplyNow())}</td>
            <td class="num sup-col" data-val="${d.supplyMax()}">${sc:round(d.supplyMax())}</td>
            <td class="num sup-col" data-val="${d.supplyFillPercent()}">${sc:percent(d.supplyFillPercent())}</td>
            <td class="num sup-combined" data-val="${d.supplyNow()}">${sc:round(d.supplyNow())} / ${sc:round(d.supplyMax())} <span class="rt-muted">${sc:percent(d.supplyFillPercent())}</span></td>
            <td class="num dem-col" data-val="${d.demandNow()}">${sc:round(d.demandNow())}</td>
            <td class="num dem-col" data-val="${d.demandMax()}">${sc:round(d.demandMax())}</td>
            <td class="num dem-col" data-val="${d.demandFillPercent()}">${sc:percent(d.demandFillPercent())}</td>
            <td class="num dem-combined" data-val="${d.demandNow()}">${sc:round(d.demandNow())} / ${sc:round(d.demandMax())} <span class="rt-muted">${sc:percent(d.demandFillPercent())}</span></td>
            <td class="num" data-val="${d.tradeableNow()}">${sc:round(d.tradeableNow())}</td>
            <td class="num rt-good" data-val="${d.potentialNow()}">${sc:round(d.potentialNow())}</td>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </c:otherwise>
</c:choose>

</div>

<script>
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

function toggleView() {
    var expanded = document.body.classList.toggle('expanded');
    var btn = document.getElementById('toggle-btn');
    btn.textContent = expanded ? 'Collapse columns' : 'Expand columns';
    btn.classList.toggle('on', expanded);
    try { localStorage.setItem('mkt-view', expanded ? 'expanded' : 'combined'); } catch(e) {}
}

(function() {
    try {
        if (localStorage.getItem('mkt-view') === 'expanded') toggleView();
    } catch(e) {}

    // Apply spectrum coloring
    var tbody = document.getElementById('mkt-body');
    if (!tbody) return;
    var rows = tbody.querySelectorAll('tr');
    var colorCols = [1, 2, 11, 12]; // margin, profit%, tradeable, opportunity
    colorCols.forEach(function(col) {
        var vals = [];
        rows.forEach(function(r) {
            var v = parseFloat(r.children[col].getAttribute('data-val'));
            if (!isNaN(v)) vals.push({row: r, val: v});
        });
        vals.sort(function(a, b) { return a.val - b.val; });
        vals.forEach(function(item, i) {
            var frac = vals.length > 1 ? i / (vals.length - 1) : 0.5;
            item.row.children[col].style.color = spectrumColor(frac);
        });
    });

    // Supply fill%: high = green (well stocked)
    var supCols = [3, 4, 5, 6]; // sup-col current, max, %, combined
    rows.forEach(function(r) {
        var pctCell = r.children[5];
        var pct = parseFloat(pctCell.getAttribute('data-val'));
        if (isNaN(pct) || pct < 0) return;
        var color = spectrumColor(pct / 100);
        supCols.forEach(function(c) { r.children[c].style.color = color; });
    });

    // Demand fill%: high = green
    var demCols = [7, 8, 9, 10];
    rows.forEach(function(r) {
        var pctCell = r.children[9];
        var pct = parseFloat(pctCell.getAttribute('data-val'));
        if (isNaN(pct) || pct < 0) return;
        var color = spectrumColor(pct / 100);
        demCols.forEach(function(c) { r.children[c].style.color = color; });
    });
})();

function spectrumColor(fraction) {
    var EDGE = 0.15;
    var neutral = [210, 210, 210];
    var low = [204, 80, 80];
    var high = [80, 180, 100];
    var rgb;
    if (fraction <= EDGE) {
        var t = fraction / EDGE;
        rgb = neutral.map(function(n, i) { return Math.round(low[i] + (n - low[i]) * t); });
    } else if (fraction >= 1 - EDGE) {
        var t2 = (fraction - (1 - EDGE)) / EDGE;
        rgb = neutral.map(function(n, i) { return Math.round(n + (high[i] - n) * t2); });
    } else {
        rgb = neutral;
    }
    return 'rgb(' + rgb[0] + ',' + rgb[1] + ',' + rgb[2] + ')';
}
</script>
</body>
</html>
