<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sc" uri="urn:sctrading:tags" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>Best from here &mdash; SC Trading</title>
<link rel="stylesheet" href="${ctx}/assets/default.css?v=${v}">
<link rel="icon" href="${ctx}/assets/favicon.ico">
<meta http-equiv="refresh" content="1800">
<style>
.planner-filters { display: flex; flex-wrap: wrap; align-items: center; gap: .5rem; }
.planner-select {
    background: #2a2a2a; color: #ccc; border: 1px solid #3a3a3a;
    border-radius: 6px; padding: .4rem .6rem; font-size: .9rem;
}
.planner-select:focus { border-color: #006fdd; outline: none; }
input.planner-select { min-width: 18rem; }
.trades { width: 100%; border-collapse: separate; border-spacing: 2px 0; background: #1e1e1e; }
.trades thead th { background: #006fdd; color: #fff; font-size: .85rem; border-radius: 5px; padding: 5px; }
.trades tbody td { padding: .4rem .5rem; background: inherit; }
.trades tbody tr { background: #1e1e1e; }
.trades tbody tr:hover { background: #252525; }
.notice { color: #888; padding: .5rem 0; }
.muted { color: #888; }
.good { color: #b8e0b8; }
.num { text-align: right; white-space: nowrap; font-variant-numeric: tabular-nums; }
</style>
</head>
<body>

<nav class="main-nav">
  <a class="nav-tile" href="${ctx}/">Home</a>
  <a class="nav-tile" href="${ctx}/trades">Best trades</a>
  <a class="nav-tile" href="${ctx}/routes">Routes</a>
  <a class="nav-tile" href="${ctx}/market">Market depth</a>
  <a class="nav-tile" href="${ctx}/commodity">Commodity</a>
  <a class="nav-tile active" href="${ctx}/best-from">Best from here</a>
  <a class="nav-tile" href="${ctx}/chain">Chain planner</a>
  <a class="nav-tile" href="${ctx}/reporting">Reporting</a>
  <span class="nav-sep"></span>
  <a class="nav-tile" href="${ctx}/touchportal/">Touch Portal</a>
  <a class="nav-tile" href="${ctx}/about">About</a>
</nav>

<div class="rt-page">

<section class="rt-filters">
  <div class="planner-filters">
    <span class="rt-label">You are at</span>
    <input id="origin" class="planner-select" list="terminals" placeholder="pick a terminal" autocomplete="off">
    <span class="rt-label">Ship</span>
    <select id="ship" class="planner-select">
      <option value="0">any size</option>
      <c:forEach var="s" items="${ships}">
        <option value="${s.capacityScu}"><c:out value="${s.name}" /> &middot; ${s.capacityScu} SCU</option>
      </c:forEach>
    </select>
    <span class="rt-label">Range</span>
    <select id="range" class="planner-select">
      <option value="all">anywhere</option>
      <option value="system">same system</option>
      <option value="planet">same planet</option>
    </select>
  </div>
</section>

<div id="results"></div>

<datalist id="terminals">
  <c:forEach var="t" items="${terminals}"><option value="<c:out value='${t}' />"></c:forEach>
</datalist>

</div>

<script id="price-index" type="application/json">${priceIndex}</script>
<script src="${ctx}/assets/planner.js" defer></script>
<script src="${ctx}/assets/from.js" defer></script>
</body>
</html>
