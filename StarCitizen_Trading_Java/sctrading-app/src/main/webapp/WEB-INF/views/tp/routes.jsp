<%@ include file="head.jspf" %>
<body>
<meta http-equiv="refresh" content="300">

<nav class="crumbs"><a href="${ctx}/touchportal/">&larr; Tools</a> <span>Routes</span></nav>

<%-- Every control is a link carrying the whole filter state, so the page
     needs no scripting and each view is a bookmarkable URL. --%>
<section class="filters">

  <div class="filter-row">
    <span class="filter-label">Sort</span>
    <a class="chip ${filters.sort eq 'hour' ? 'on' : ''}"   href="${ctx}/${filters.linkWith('sort','hour')}">per hour</a>
    <a class="chip ${filters.sort eq 'profit' ? 'on' : ''}" href="${ctx}/${filters.linkWith('sort','profit')}">profit</a>
    <a class="chip ${filters.sort eq 'roi' ? 'on' : ''}"    href="${ctx}/${filters.linkWith('sort','roi')}">return</a>
  </div>

  <div class="filter-row">
    <span class="filter-label">System</span>
    <a class="chip ${empty filters.system ? 'on' : ''}" href="${ctx}/${filters.linkWith('system','')}">any</a>
    <c:forEach var="s" items="${systems}">
      <a class="chip ${filters.system eq s ? 'on' : ''}"
         href="${ctx}/${filters.linkWith('system', s)}"><c:out value="${s}" /></a>
    </c:forEach>
  </div>

  <div class="filter-row">
    <span class="filter-label">Only</span>
    <a class="chip ${filters.safeOnly ? 'on' : ''}"
       href="${ctx}/${filters.linkToggling('safe', filters.safeOnly)}">safe systems</a>
    <a class="chip ${filters.sameSystemOnly ? 'on' : ''}"
       href="${ctx}/${filters.linkToggling('same', filters.sameSystemOnly)}">one system</a>
  </div>

  <div class="filter-row">
    <span class="filter-label">Ship</span>
    <a class="chip ${empty filters.shipSlug ? 'on' : ''}" href="${ctx}/${filters.linkWith('ship','')}">any</a>
    <c:if test="${not empty ship}">
      <span class="chip on"><c:out value="${ship.name}" /> &middot; ${ship.capacityScu} SCU</span>
    </c:if>
    <details class="picker">
      <summary class="chip">choose&hellip;</summary>
      <div class="picker-body">
        <c:forEach var="s" items="${ships}">
          <a class="chip small" href="${ctx}/${filters.linkWith('ship', s.slug)}"
             title="<c:out value="${s.manufacturer}" /> &middot; ${s.capacityScu} SCU">
            <c:out value="${s.name}" /> <span class="muted">${s.capacityScu}</span>
          </a>
        </c:forEach>
      </div>
    </details>
  </div>

  <form class="filter-row" method="get" action="${ctx}/touchportal/smart">
    <%-- Hidden fields keep the other filters when the wallet is applied. --%>
    <c:if test="${not empty filters.shipSlug}"><input type="hidden" name="ship" value="${filters.shipSlug}"></c:if>
    <c:if test="${not empty filters.system}"><input type="hidden" name="system" value="<c:out value='${filters.system}' />"></c:if>
    <c:if test="${filters.sort ne 'hour'}"><input type="hidden" name="sort" value="${filters.sort}"></c:if>
    <c:if test="${filters.safeOnly}"><input type="hidden" name="safe" value="1"></c:if>
    <c:if test="${filters.sameSystemOnly}"><input type="hidden" name="same" value="1"></c:if>
    <span class="filter-label">Wallet</span>
    <input class="wallet" type="number" name="wallet" min="0" inputmode="numeric"
           placeholder="unlimited" value="${filters.wallet > 0 ? filters.wallet : ''}">
    <button class="chip" type="submit">apply</button>
  </form>

</section>

<c:choose>
  <c:when test="${empty routes}">
    <p class="notice">Nothing profitable fits those filters. Try widening the ship or wallet.</p>
  </c:when>
  <c:otherwise>
    <ol class="routes">
      <c:forEach var="r" items="${routes}">
        <li class="route">
          <div class="route-head">
            <span class="commodity"><c:out value="${r.commodity}" /></span>
            <span class="per-hour">${sc:round(r.profitPerHour)} <small>aUEC/h</small></span>
          </div>

          <div class="legs">
            <div class="leg">
              <span class="leg-label">buy</span>
              <span class="leg-where"><c:out value="${r.buyAt.label}" /></span>
              <span class="leg-price">${sc:num(r.buyPrice)}</span>
            </div>
            <div class="leg">
              <span class="leg-label">sell</span>
              <span class="leg-where"><c:out value="${r.sellAt.label}" /></span>
              <span class="leg-price">${sc:num(r.sellPrice)}</span>
            </div>
          </div>

          <div class="route-facts">
            <span><b>${sc:round(r.quantityScu)}</b> SCU</span>
            <span>costs <b>${sc:round(r.investment)}</b></span>
            <span>makes <b class="good">${sc:round(r.profit)}</b></span>
            <span>${sc:decimals(r.roiPercent, 1)}% return</span>
            <span>${sc:duration(r.tripMinutes)}</span>
            <c:if test="${showRisked}">
              <span class="warn">${sc:round(r.capitalAtRisk)} at risk</span>
            </c:if>
          </div>

          <div class="badges">
            <span class="badge" style="color: ${r.riskBand.colour}"
                  title="Estimated chance of completing the run">${r.riskBand.label}</span>
            <span class="badge" style="color: ${r.confidence.colour}"
                  title="How recent the underlying prices are">${r.confidence.label}</span>
            <c:if test="${r.crossesSystems}"><span class="badge muted">crosses systems</span></c:if>
          </div>
        </li>
      </c:forEach>
    </ol>
  </c:otherwise>
</c:choose>
</body>
</html>
