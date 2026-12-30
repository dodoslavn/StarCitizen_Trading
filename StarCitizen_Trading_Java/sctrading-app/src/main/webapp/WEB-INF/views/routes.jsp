<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sc" uri="urn:sctrading:tags" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>Routes &mdash; SC Trading</title>
<link rel="stylesheet" href="${ctx}/assets/default.css?v=${v}">
<link rel="icon" href="${ctx}/assets/favicon.ico">
<meta http-equiv="refresh" content="300">
</head>
<body>

<nav class="main-nav">
  <a class="nav-tile" href="${ctx}/">Home</a>
  <a class="nav-tile" href="${ctx}/trades">Best trades</a>
  <a class="nav-tile active" href="${ctx}/routes">Routes</a>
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
    <span class="rt-label">Sort</span>
    <a class="rt-chip ${filters.sort eq 'hour' ? 'on' : ''}"   href="${ctx}/${filters.linkWith('sort','hour')}">aUEC/h</a>
    <a class="rt-chip ${filters.sort eq 'profit' ? 'on' : ''}" href="${ctx}/${filters.linkWith('sort','profit')}">profit</a>
    <a class="rt-chip ${filters.sort eq 'roi' ? 'on' : ''}"    href="${ctx}/${filters.linkWith('sort','roi')}">ROI</a>
  </div>

  <div class="rt-filter-group">
    <span class="rt-label">System</span>
    <a class="rt-chip ${empty filters.system ? 'on' : ''}" href="${ctx}/${filters.linkWith('system','')}">any</a>
    <c:forEach var="s" items="${systems}">
      <a class="rt-chip ${filters.system eq s ? 'on' : ''}"
         href="${ctx}/${filters.linkWith('system', s)}"><c:out value="${s}" /></a>
    </c:forEach>
  </div>

  <div class="rt-filter-group">
    <span class="rt-label">Only</span>
    <a class="rt-chip ${filters.safeOnly ? 'on' : ''}"
       href="${ctx}/${filters.linkToggling('safe', filters.safeOnly)}">safe</a>
    <a class="rt-chip ${filters.sameSystemOnly ? 'on' : ''}"
       href="${ctx}/${filters.linkToggling('same', filters.sameSystemOnly)}">same system</a>
  </div>

  <div class="rt-filter-group">
    <span class="rt-label">Ship</span>
    <a class="rt-chip ${empty filters.shipSlug ? 'on' : ''}" href="${ctx}/${filters.linkWith('ship','')}">any</a>
    <c:if test="${not empty ship}">
      <span class="rt-chip on"><c:out value="${ship.name}" /> &middot; ${ship.capacityScu} SCU</span>
    </c:if>
    <details class="rt-picker">
      <summary class="rt-chip">choose&hellip;</summary>
      <div class="rt-picker-body">
        <c:forEach var="s" items="${ships}">
          <a class="rt-chip small" href="${ctx}/${filters.linkWith('ship', s.slug)}"
             title="<c:out value="${s.manufacturer}" /> &middot; ${s.capacityScu} SCU">
            <c:out value="${s.name}" /> <span class="rt-muted">${s.capacityScu}</span>
          </a>
        </c:forEach>
      </div>
    </details>
  </div>

  <form class="rt-filter-group" method="get" action="${ctx}/routes">
    <c:if test="${not empty filters.shipSlug}"><input type="hidden" name="ship" value="${filters.shipSlug}"></c:if>
    <c:if test="${not empty filters.system}"><input type="hidden" name="system" value="<c:out value='${filters.system}' />"></c:if>
    <c:if test="${filters.sort ne 'hour'}"><input type="hidden" name="sort" value="${filters.sort}"></c:if>
    <c:if test="${filters.safeOnly}"><input type="hidden" name="safe" value="1"></c:if>
    <c:if test="${filters.sameSystemOnly}"><input type="hidden" name="same" value="1"></c:if>
    <span class="rt-label">Wallet</span>
    <input class="rt-wallet" type="number" name="wallet" min="0" inputmode="numeric"
           placeholder="unlimited" value="${filters.wallet > 0 ? filters.wallet : ''}">
    <button class="rt-chip" type="submit">apply</button>
  </form>
</section>

<c:choose>
  <c:when test="${empty routes}">
    <p class="rt-notice">Nothing profitable fits those filters.</p>
  </c:when>
  <c:otherwise>
    <table class="rt-table">
      <thead>
        <tr>
          <th>Commodity</th>
          <th>Buy at</th>
          <th>Sell at</th>
          <th class="num">Margin aUEC</th>
          <th class="num">Volume SCU</th>
          <th class="num">Investment aUEC</th>
          <th class="num">Profit aUEC</th>
          <th class="num">ROI %</th>
          <th class="num">Trip min</th>
          <th class="num">aUEC/h</th>
          <th>Risk</th>
          <th>Data</th>
        </tr>
      </thead>
      <tbody>
        <c:forEach var="r" items="${routes}">
          <tr>
            <td class="rt-commodity"><c:out value="${r.commodity}" /></td>
            <td class="rt-loc"><c:out value="${r.buyAt.label}" /></td>
            <td class="rt-loc"><c:out value="${r.sellAt.label}" /></td>
            <td class="num">${sc:round(r.marginPerScu())}</td>
            <td class="num">${sc:round(r.quantityScu)}</td>
            <td class="num">${sc:round(r.investment)}</td>
            <td class="num rt-good">${sc:round(r.profit)}</td>
            <td class="num">${sc:decimals(r.roiPercent, 1)}%</td>
            <td class="num rt-muted">${sc:duration(r.tripMinutes)}</td>
            <td class="num rt-highlight">${sc:round(r.profitPerHour)}</td>
            <td style="color: ${r.riskBand.colour}">${r.riskBand.label}</td>
            <td style="color: ${r.confidence.colour}">${r.confidence.label}</td>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </c:otherwise>
</c:choose>

</div>
</body>
</html>
