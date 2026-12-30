<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sc" uri="urn:sctrading:tags" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>Chain planner &mdash; SC Trading</title>
<link rel="stylesheet" href="${ctx}/assets/default.css?v=${v}">
<link rel="icon" href="${ctx}/assets/favicon.ico">
<meta http-equiv="refresh" content="1800">
<style>
.chain-card {
    max-width: 40rem; margin: 1rem auto; background: #1e1e1e;
    border-radius: 8px; padding: 1rem 1.25rem;
}
.chain-ship {
    display: flex; align-items: center; gap: .75rem;
    padding-bottom: .75rem; border-bottom: 1px solid #2a2a2a; margin-bottom: .75rem;
}
.chain-ship label { font-size: .8rem; color: #888; }
.chain-ship select {
    background: #2a2a2a; color: #ccc; border: 1px solid #3a3a3a;
    border-radius: 6px; padding: .4rem .6rem; font-size: .9rem; flex: 1;
}
.chain-ship select:focus { border-color: #006fdd; outline: none; }
.chain-stops { display: flex; flex-direction: column; }
.chain-stop {
    display: flex; align-items: center; gap: .5rem; position: relative;
    padding-left: 1.75rem;
}
.chain-stop .dot {
    position: absolute; left: 0; width: 1.25rem; height: 1.25rem;
    border-radius: 50%; background: #006fdd; color: #fff;
    font-size: .65rem; font-weight: 600; display: flex;
    align-items: center; justify-content: center; z-index: 1;
}
.chain-stop .line {
    position: absolute; left: .55rem; top: 1.25rem; bottom: -1rem;
    width: 2px; background: #333;
}
.chain-stop:last-of-type .line { display: none; }
.chain-stop input {
    flex: 1; background: #2a2a2a; color: #ccc; border: 1px solid #3a3a3a;
    border-radius: 6px; padding: .45rem .6rem; font-size: .9rem;
}
.chain-stop input:focus { border-color: #006fdd; outline: none; }
.chain-stop input::placeholder { color: #555; }
.chain-stop .remove {
    background: none; border: none; color: #555; cursor: pointer;
    font-size: 1rem; padding: .2rem .4rem; border-radius: 4px; line-height: 1;
}
.chain-stop .remove:hover { color: #ff8080; background: #2e2020; }
.chain-spacer { height: 1rem; }
.chain-actions { display: flex; gap: .5rem; margin-top: .5rem; }
.chain-add, .chain-clear {
    flex: 1; background: transparent; border: 1px dashed #3a3a3a; border-radius: 6px;
    color: #888; cursor: pointer; padding: .45rem; font-size: .85rem;
    text-align: center; transition: all .12s ease;
}
.chain-add:hover { border-color: #006fdd; color: #ccc; }
.chain-clear:hover { border-color: #ff8080; color: #ff8080; }
.trades { border-collapse: separate; border-spacing: 2px 0; background: #1e1e1e; margin: 0 auto; }
.trades thead th { background: #006fdd; color: #fff; font-size: .85rem; border-radius: 5px; padding: 5px; text-align: center; }
.trades tbody td { padding: .4rem .5rem; background: inherit; }
.trades tbody tr { background: #1e1e1e; }
.trades tbody tr:hover { background: #252525; }
#legs { margin: 0 auto; }
.chain-results { white-space: nowrap; }
.action-buy { color: #ffd866; font-weight: 600; }
.action-sell { color: #a9dc76; font-weight: 600; }
.hops-good { color: #a9dc76; }
.hops-bad { color: #ff9966; }
.scu-ok { color: #a9dc76; }
.scu-low { color: #ff9966; }
.scu-none { color: #666; }
.counter-terminal { color: #aaa; font-size: .85rem; max-width: 12rem; overflow: hidden; text-overflow: ellipsis; }
.notice { color: #888; padding: .5rem 0; text-align: center; }
.muted { color: #888; text-align: center; }
.good { color: #b8e0b8; }
.num { text-align: right; white-space: nowrap; font-variant-numeric: tabular-nums; }
.leg-block { margin-bottom: 1.5rem; }
.leg-block h2 { font-size: 1rem; color: #4ab8ff; margin: .5rem 0; text-align: center; }
.arrow { color: #888; }
.total { font-size: 1rem; margin: 0 0 1rem; text-align: center; }
</style>
</head>
<body>

<nav class="main-nav">
  <a class="nav-tile" href="${ctx}/">Home</a>
  <a class="nav-tile" href="${ctx}/trades">Best trades</a>
  <a class="nav-tile" href="${ctx}/routes">Routes</a>
  <a class="nav-tile" href="${ctx}/market">Market depth</a>
  <a class="nav-tile" href="${ctx}/commodity">Commodity</a>
  <a class="nav-tile" href="${ctx}/best-from">Best from here</a>
  <a class="nav-tile active" href="${ctx}/chain">Chain planner</a>
  <a class="nav-tile" href="${ctx}/reporting">Reporting</a>
  <span class="nav-sep"></span>
  <a class="nav-tile" href="${ctx}/touchportal/">Touch Portal</a>
  <a class="nav-tile" href="${ctx}/about">About</a>
</nav>

<div class="rt-page">

<div class="chain-card">
  <div class="chain-ship">
    <label>Ship</label>
    <select id="ship">
      <option value="0">any size</option>
      <c:forEach var="s" items="${ships}">
        <option value="${s.capacityScu}"><c:out value="${s.name}" /> &middot; ${s.capacityScu} SCU</option>
      </c:forEach>
    </select>
  </div>
  <div class="chain-stops" id="stops"></div>
  <div class="chain-actions">
    <button class="chain-add" type="button" id="add-stop">+ add stop</button>
    <button class="chain-clear" type="button" id="clear-stops">clear all</button>
  </div>
</div>

<div id="legs"></div>

<datalist id="terminals">
  <c:forEach var="t" items="${terminals}"><option value="<c:out value='${t}' />"></c:forEach>
</datalist>

</div>

<script id="price-index" type="application/json">${priceIndex}</script>
<script src="${ctx}/assets/planner.js" defer></script>
<script src="${ctx}/assets/chain.js" defer></script>
</body>
</html>
