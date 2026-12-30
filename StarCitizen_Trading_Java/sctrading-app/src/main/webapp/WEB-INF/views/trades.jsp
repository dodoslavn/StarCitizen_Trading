<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sc" uri="urn:sctrading:tags" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>Best Trades &mdash; ${scu} SCU &mdash; SC Trading</title>
<link rel="stylesheet" href="${ctx}/assets/default.css?v=${v}">
<link rel="icon" href="${ctx}/assets/favicon.ico">
<meta http-equiv="refresh" content="300">
<style>
#trades-table th { cursor: pointer; white-space: nowrap; user-select: none; }
#trades-table th .si { font-size: .75rem; opacity: .8; }
</style>
</head>
<body>

<nav class="main-nav">
  <a class="nav-tile" href="${ctx}/">Home</a>
  <a class="nav-tile active" href="${ctx}/trades?scu=${scu}">Best trades</a>
  <a class="nav-tile" href="${ctx}/routes">Routes</a>
  <a class="nav-tile" href="${ctx}/market">Market depth</a>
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
    <span class="rt-label">SCU</span>
    <c:if test="${scu > 10}">
      <a class="rt-chip" href="${ctx}/trades?scu=${scu - 10}${not empty system ? '&system='.concat(system) : ''}">&minus;10</a>
    </c:if>
    <c:if test="${scu > 100}">
      <a class="rt-chip" href="${ctx}/trades?scu=${scu - 100}${not empty system ? '&system='.concat(system) : ''}">&minus;100</a>
    </c:if>
    <span class="rt-chip on">${scu} SCU</span>
    <a class="rt-chip" href="${ctx}/trades?scu=${scu + 10}${not empty system ? '&system='.concat(system) : ''}">&plus;10</a>
    <a class="rt-chip" href="${ctx}/trades?scu=${scu + 100}${not empty system ? '&system='.concat(system) : ''}">&plus;100</a>
    <form class="rt-filter-group" method="get" action="${ctx}/trades" style="display:inline-flex;align-items:center;gap:.35rem">
      <c:if test="${not empty system}"><input type="hidden" name="system" value="<c:out value='${system}' />"></c:if>
      <input class="rt-wallet" type="number" name="scu" min="1" max="10000" inputmode="numeric"
             placeholder="SCU" value="${scu}" style="width:5rem">
      <button class="rt-chip" type="submit">go</button>
    </form>
  </div>

  <div class="rt-filter-group">
    <span class="rt-label">System</span>
    <a class="rt-chip ${empty system ? 'on' : ''}" href="${ctx}/trades?scu=${scu}">any</a>
    <c:forEach var="s" items="${systems}">
      <a class="rt-chip ${system eq s ? 'on' : ''}"
         href="${ctx}/trades?scu=${scu}&system=${s}"><c:out value="${s}" /></a>
    </c:forEach>
  </div>
</section>

<p style="text-align:center; color:#666; margin: -.25rem 0 .5rem; font-size:.8rem;">Click column to sort &middot; Shift+click to add secondary sort</p>

<c:choose>
  <c:when test="${empty routes}">
    <p class="rt-notice">No profitable trades for ${scu} SCU.</p>
  </c:when>
  <c:otherwise>
    <table class="rt-table" id="trades-table">
      <thead>
        <tr>
          <th onclick="handleSort(0,event)">Commodity <span class="si"></span></th>
          <th onclick="handleSort(1,event)">Buy at <span class="si"></span></th>
          <th onclick="handleSort(2,event)">Sell at <span class="si"></span></th>
          <th class="num" onclick="handleSort(3,event)" title="Sell price minus buy price per SCU">Margin aUEC <span class="si"></span></th>
          <th class="num" onclick="handleSort(4,event)">Volume SCU <span class="si"></span></th>
          <th class="num" onclick="handleSort(5,event)">Investment aUEC <span class="si"></span></th>
          <th class="num" onclick="handleSort(6,event)">Profit aUEC <span class="si">&#x2193;</span></th>
          <th class="num" onclick="handleSort(7,event)" title="Profit as percentage of investment">ROI % <span class="si"></span></th>
          <th onclick="handleSort(8,event)">Risk <span class="si"></span></th>
          <th onclick="handleSort(9,event)">Data <span class="si"></span></th>
        </tr>
      </thead>
      <tbody id="trades-body">
        <c:forEach var="r" items="${routes}">
          <tr>
            <td data-val="${fn:escapeXml(r.commodity())}" class="rt-commodity"><c:out value="${r.commodity}" /></td>
            <td data-val="${fn:escapeXml(r.buyAt().label())}"><c:out value="${r.buyAt.label}" /></td>
            <td data-val="${fn:escapeXml(r.sellAt().label())}"><c:out value="${r.sellAt.label}" /></td>
            <td class="num" data-val="${r.marginPerScu()}">${sc:round(r.marginPerScu())}</td>
            <td class="num" data-val="${r.quantityScu()}">${sc:round(r.quantityScu)}</td>
            <td class="num" data-val="${r.investment()}">${sc:round(r.investment)}</td>
            <td class="num rt-good" data-val="${r.profit()}">${sc:round(r.profit)}</td>
            <td class="num" data-val="${r.roiPercent()}">${sc:decimals(r.roiPercent, 1)}%</td>
            <td data-val="${r.survival()}" style="color: ${r.riskBand.colour}">${r.riskBand.label}</td>
            <td data-val="${r.confidence().multiplier()}" style="color: ${r.confidence.colour}">${r.confidence.label}</td>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </c:otherwise>
</c:choose>

</div>

<script>
var sortKeys = [{col: 6, dir: -1}];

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
    var tbody = document.getElementById('trades-body');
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
    var ths = document.querySelectorAll('#trades-table th');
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
</script>
</body>
</html>
