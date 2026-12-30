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
.from-card {
    max-width: 40rem; margin: 1rem auto; background: #1e1e1e;
    border-radius: 8px; padding: 1rem 1.25rem;
}
.from-row {
    display: flex; align-items: center; gap: .75rem;
    padding-bottom: .75rem; border-bottom: 1px solid #2a2a2a; margin-bottom: .75rem;
}
.from-row:last-child { border-bottom: none; margin-bottom: 0; padding-bottom: 0; }
.from-row label { font-size: .8rem; color: #888; white-space: nowrap; }
.from-select {
    background: #2a2a2a; color: #ccc; border: 1px solid #3a3a3a;
    border-radius: 6px; padding: .4rem .6rem; font-size: .9rem; flex: 1;
}
.from-select:focus { border-color: #006fdd; outline: none; }

/* Phase 1: commodity list */
#phase1 { max-width: 40rem; margin: 0 auto; }
.comm-header {
    display: flex; align-items: center; gap: .5rem;
    padding: .3rem .6rem; font-size: .75rem; color: #888;
}
.comm-header .ch-name { flex: 1; }
.comm-header .ch-inp { width: 5.5rem; text-align: right; }
.comm-list { display: flex; flex-direction: column; gap: .3rem; }
.comm-row {
    display: flex; align-items: center; gap: .5rem;
    padding: .45rem .6rem; background: #111; border-radius: 6px;
    border: 1px solid #2a2a2a; transition: opacity .15s;
}
.comm-row.off { opacity: .3; }
.comm-row input[type=checkbox] {
    width: 1.1rem; height: 1.1rem; flex-shrink: 0;
    cursor: pointer; accent-color: #4ab8ff;
}
.comm-row .comm-name {
    flex: 1; font-size: .9rem; white-space: nowrap;
    overflow: hidden; text-overflow: ellipsis; cursor: pointer;
}
.comm-row .comm-inp {
    background: #1a1a1a; color: white; border: 1px solid #333;
    border-radius: 4px; padding: .3rem .4rem; font-size: .85rem;
    width: 5.5rem; text-align: right; box-sizing: border-box;
}
.comm-row .comm-inp:focus { outline: none; border-color: #4ab8ff; }
.comm-row .inp-label { font-size: .75rem; color: #666; flex-shrink: 0; }
.find-btn {
    display: block; width: 100%; margin: .6rem auto 0;
    background: #1e7e34; color: white; border: none; border-radius: 6px;
    padding: .55rem; font-size: 1rem; cursor: pointer;
}
.find-btn:hover { background: #28a745; }

/* Phase 2: results */
#phase2 { max-width: 60rem; margin: 1rem auto 0; }
.trip-best {
    margin-bottom: 1.5rem; border: 1px solid #4ab8ff; border-radius: 8px;
    padding: .8rem 1rem; background: #0a1a2a;
}
.trip-best h3 {
    color: #4ab8ff; margin: 0 0 .6rem; font-size: 1.1rem;
    display: flex; justify-content: space-between; align-items: baseline;
}
.trip-best .trip-total { color: #7dff8a; font-weight: 600; font-size: 1.2rem; }
.alt-header {
    color: #888; font-size: .9rem; font-weight: normal;
    margin: 1.5rem 0 .5rem; border-top: 1px solid #333;
    padding-top: .8rem; letter-spacing: .05em;
}
.trip-alt { margin-bottom: 1.2rem; }
.trip-alt h3 {
    color: #4ab8ff; margin: 0 0 .4rem; font-size: .95rem;
    display: flex; justify-content: space-between; align-items: baseline;
    border-bottom: 1px solid #222; padding-bottom: .25rem;
}
.trip-alt .trip-total { color: #ffd966; font-weight: 600; }
.trip-table {
    width: 100%; border-collapse: separate; border-spacing: 2px 0;
    background: #1e1e1e; font-size: .85rem;
}
.trip-table thead th {
    background: #006fdd; color: #fff; font-size: .85rem;
    border-radius: 5px; padding: 5px; text-align: center; white-space: nowrap;
}
.trip-table tbody td { padding: .3rem .5rem; border-bottom: 1px solid #2a2a2a; }
.trip-table tbody tr:hover td { background: #1a1a1a; }
.profit { color: #7dff8a; font-weight: 600; }
.total-col { color: #ffd966; font-weight: 600; }
.scu-ok { color: #7dff8a; }
.scu-low { color: #ff9f43; }
.scu-none { color: #888; font-style: italic; }
.num { text-align: right; white-space: nowrap; font-variant-numeric: tabular-nums; }
.notice { color: #888; padding: .5rem 0; text-align: center; }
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

<div class="from-card">
  <div class="from-row">
    <label>You are at</label>
    <input id="origin" class="from-select" list="terminals" placeholder="pick a terminal" autocomplete="off">
  </div>
  <div class="from-row">
    <label>Ship</label>
    <select id="ship" class="from-select">
      <option value="0">any size</option>
      <c:forEach var="s" items="${ships}">
        <option value="${s.capacityScu}"><c:out value="${s.name}" /> &middot; ${s.capacityScu} SCU</option>
      </c:forEach>
    </select>
  </div>
  <div class="from-row">
    <label>Range</label>
    <select id="range" class="from-select">
      <option value="all">anywhere</option>
      <option value="system">same system</option>
      <option value="planet">same planet</option>
    </select>
  </div>
</div>

<div id="phase1"></div>
<div id="phase2"></div>

<datalist id="terminals">
  <c:forEach var="t" items="${terminals}"><option value="<c:out value='${t}' />"></c:forEach>
</datalist>

</div>

<script id="price-index" type="application/json">${priceIndex}</script>
<script src="${ctx}/assets/planner.js" defer></script>
<script src="${ctx}/assets/from.js" defer></script>
</body>
</html>
