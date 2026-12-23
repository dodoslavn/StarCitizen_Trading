<%@ include file="head.jspf" %>
<body>
<meta http-equiv="refresh" content="1800">

<nav class="crumbs"><a href="${ctx}/touchportal/">&larr; Tools</a> <span>Market depth</span></nav>

<section class="filters">
  <div class="filter-row">
    <span class="filter-label">System</span>
    <a class="chip ${empty system ? 'on' : ''}" href="${ctx}/touchportal/market">any</a>
    <c:forEach var="s" items="${systems}">
      <a class="chip ${system eq s ? 'on' : ''}"
         href="${ctx}/touchportal/market?system=${s}"><c:out value="${s}" /></a>
    </c:forEach>
  </div>
</section>

<p class="muted lead">
  Tradeable is the smaller of supply and demand &mdash; a run is capped by
  whichever side runs out first.
</p>

<table class="depth">
  <thead>
    <tr>
      <th>Commodity</th>
      <th class="num">Margin</th>
      <th class="num">Return</th>
      <th class="num">Supply</th>
      <th class="num">Demand</th>
      <th class="num">Tradeable</th>
      <th class="num">Opportunity</th>
    </tr>
  </thead>
  <tbody>
    <c:forEach var="d" items="${rows}">
      <tr>
        <td><c:out value="${d.commodity}" /></td>
        <td class="num">${sc:round(d.margin)}</td>
        <td class="num">${sc:decimals(d.marginPercent, 1)}%</td>
        <td class="num" title="${d.supplyTerminals} terminals">
          ${sc:round(d.supplyNow)}
          <span class="muted">${sc:percent(d.supplyFillPercent)}</span>
        </td>
        <td class="num" title="${d.demandTerminals} terminals">
          ${sc:round(d.demandNow)}
          <span class="muted">${sc:percent(d.demandFillPercent)}</span>
        </td>
        <td class="num">${sc:round(d.tradeableNow)}</td>
        <td class="num good">${sc:round(d.potentialNow)}</td>
      </tr>
    </c:forEach>
  </tbody>
</table>
</body>
</html>
