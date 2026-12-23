<%@ include file="head.jspf" %>
<body>
<nav class="crumbs"><a href="${ctx}/touchportal/">&larr; Tools</a> <span>Best from here</span></nav>

<section class="filters">
  <div class="filter-row">
    <span class="filter-label">You are at</span>
    <input id="origin" class="select" list="terminals" placeholder="pick a terminal" autocomplete="off">
  </div>
  <div class="filter-row">
    <span class="filter-label">Ship</span>
    <select id="ship" class="select">
      <option value="0">any size</option>
      <c:forEach var="s" items="${ships}">
        <option value="${s.capacityScu}"><c:out value="${s.name}" /> &middot; ${s.capacityScu} SCU</option>
      </c:forEach>
    </select>
    <span class="filter-label">Range</span>
    <select id="range" class="select">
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

<script id="price-index" type="application/json">${priceIndex}</script>
<script src="${ctx}/assets/planner.js" defer></script>
<script src="${ctx}/assets/from.js" defer></script>
</body>
</html>
