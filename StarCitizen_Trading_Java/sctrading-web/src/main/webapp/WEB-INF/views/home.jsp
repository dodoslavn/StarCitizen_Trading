<%@ include file="layout-head.jspf" %>
<body>
<meta http-equiv="refresh" content="1800">

<nav class="topbar">
  <a href="${ctx}/" class="current">Commodities</a>
  <a href="${ctx}/about">About</a>
</nav>

<div class="layout">

  <aside class="panel">
    <h2>Best spread</h2>
    <table class="rank">
      <thead><tr><th>Commodity</th><th>aUEC/SCU</th></tr></thead>
      <tbody>
        <c:forEach var="t" items="${byValue}">
          <tr>
            <td><a href="#${t.anchor}"><c:out value="${t.commodity}" /></a></td>
            <td class="num">${t.spread.perScu}</td>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </aside>

  <main class="commodities">
    <c:forEach var="t" items="${tables}">
      <section class="commodity" id="${t.anchor}">
        <h2>
          <c:out value="${t.commodity}" />
          <c:if test="${t.tradeable}">
            <span class="spread">${t.spread.perScu} aUEC/SCU &middot; ${t.spread.percent}%</span>
          </c:if>
        </h2>

        <c:if test="${t.tradeable}">
          <p class="route">
            Buy <c:out value="${t.spread.buyAt}" /> &rarr; sell <c:out value="${t.spread.sellAt}" />
          </p>
        </c:if>

        <div class="sides">
          <%-- The player sells into these terminals. --%>
          <div class="side">
            <h3>Sell to</h3>
            <sc:quoteTable rows="${t.sellRows}" />
          </div>

          <%-- And buys from these. --%>
          <div class="side">
            <h3>Buy from</h3>
            <sc:quoteTable rows="${t.buyRows}" />
          </div>
        </div>
      </section>
    </c:forEach>
  </main>

  <aside class="panel">
    <h2>Best margin</h2>
    <table class="rank">
      <thead><tr><th>Commodity</th><th>%</th></tr></thead>
      <tbody>
        <c:forEach var="t" items="${byMargin}">
          <tr>
            <td><a href="#${t.anchor}"><c:out value="${t.commodity}" /></a></td>
            <td class="num">${t.spread.percent}</td>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </aside>

</div>

<script src="${ctx}/assets/site.js" defer></script>
</body>
</html>
