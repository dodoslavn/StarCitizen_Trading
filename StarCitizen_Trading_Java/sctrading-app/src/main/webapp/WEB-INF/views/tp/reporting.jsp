<%@ include file="head.jspf" %>
<body>
<meta http-equiv="refresh" content="600">

<nav class="crumbs"><a href="${ctx}/touchportal/">&larr; Tools</a> <span>Reporting</span></nav>

<section class="filters">
  <div class="filter-row">
    <span class="filter-label">System</span>
    <a class="chip ${empty system ? 'on' : ''}"
       href="${ctx}/touchportal/stale${includeKiosks ? '?kiosks=1' : ''}">any</a>
    <c:forEach var="s" items="${systems}">
      <a class="chip ${system eq s ? 'on' : ''}"
         href="${ctx}/touchportal/stale?system=${s}${includeKiosks ? '&kiosks=1' : ''}"><c:out value="${s}" /></a>
    </c:forEach>
  </div>
  <div class="filter-row">
    <span class="filter-label">Kiosks</span>
    <%-- Single-item kiosks are hidden by default; they are almost never
         updated and are rarely worth a detour. --%>
    <a class="chip ${includeKiosks ? 'on' : ''}"
       href="${ctx}/touchportal/stale?${empty system ? '' : 'system='}${system}${includeKiosks ? '' : (empty system ? 'kiosks=1' : '&kiosks=1')}">
      ${includeKiosks ? 'shown' : 'hidden'}
    </a>
  </div>
</section>

<p class="muted lead">
  ${terminalCount} terminals, oldest data first. Reporting prices at the red
  ones is worth the most to everyone else.
</p>

<div class="columns">
  <c:forEach var="group" items="${groups}">
    <section class="column">
      <h2>
        <c:out value="${group.key}" />
        <span class="muted">${fn:length(group.value)}</span>
      </h2>
      <ul class="terminals">
        <c:forEach var="t" items="${group.value}">
          <li class="terminal ${t.urgency.cssClass}">
            <span class="t-name" title="<c:out value='${t.terminal.location.trail}' />">
              <c:out value="${t.terminal.name}" />
            </span>
            <span class="t-date">${t.lastUpdatedLabel}</span>
          </li>
        </c:forEach>
      </ul>
    </section>
  </c:forEach>
</div>
</body>
</html>
