<%@ include file="head.jspf" %>
<body>
<h1 class="hub-title">SC Trading</h1>

<c:if test="${not ready}">
  <p class="notice">Market data is still loading &mdash; the tools will fill in shortly.</p>
</c:if>

<nav class="tiles">
  <a class="tile" href="${ctx}/touchportal/smart">
    <span class="tile-name">Routes</span>
    <span class="tile-hint">Best runs for your ship and wallet, ranked by aUEC per hour</span>
  </a>
  <a class="tile" href="${ctx}/touchportal/market">
    <span class="tile-name">Market depth</span>
    <span class="tile-hint">Which commodities the market can actually absorb</span>
  </a>
  <a class="tile" href="${ctx}/touchportal/best-from">
    <span class="tile-name">Best from here</span>
    <span class="tile-hint">Pick where you are, see where to take what you can buy</span>
  </a>
  <a class="tile" href="${ctx}/touchportal/chain">
    <span class="tile-name">Chain planner</span>
    <span class="tile-hint">Plan a multi-stop run and see every leg's trade</span>
  </a>
  <a class="tile" href="${ctx}/touchportal/stale">
    <span class="tile-name">Reporting</span>
    <span class="tile-hint">Terminals whose prices nobody has updated in a while</span>
  </a>
</nav>
</body>
</html>
