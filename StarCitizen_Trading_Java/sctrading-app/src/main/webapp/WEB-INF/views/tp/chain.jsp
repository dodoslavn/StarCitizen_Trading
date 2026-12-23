<%@ include file="head.jspf" %>
<body>
<nav class="crumbs"><a href="${ctx}/touchportal/">&larr; Tools</a> <span>Chain planner</span></nav>

<section class="filters">
  <div class="filter-row">
    <span class="filter-label">Ship</span>
    <select id="ship" class="select">
      <option value="0">any size</option>
      <c:forEach var="s" items="${ships}">
        <option value="${s.capacityScu}"><c:out value="${s.name}" /> &middot; ${s.capacityScu} SCU</option>
      </c:forEach>
    </select>
    <button class="chip" type="button" id="add-stop">add stop</button>
  </div>
  <div class="filter-row" id="stops"></div>
</section>

<div id="legs"></div>

<datalist id="terminals">
  <c:forEach var="t" items="${terminals}"><option value="<c:out value='${t}' />"></c:forEach>
</datalist>

<script id="price-index" type="application/json">${priceIndex}</script>
<script src="${ctx}/assets/planner.js" defer></script>
<script src="${ctx}/assets/chain.js" defer></script>
</body>
</html>
