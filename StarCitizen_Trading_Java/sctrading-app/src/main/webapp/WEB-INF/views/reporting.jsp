<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sc" uri="urn:sctrading:tags" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>Reporting &mdash; SC Trading</title>
<link rel="stylesheet" href="${ctx}/assets/default.css?v=${v}">
<link rel="icon" href="${ctx}/assets/favicon.ico">
<meta http-equiv="refresh" content="600">
<style>
.rpt-columns {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(18rem, 1fr));
    gap: .75rem;
    margin-top: .75rem;
}
.rpt-column { background: #1e1e1e; border-radius: 8px; padding: .6rem; }
.rpt-column h2 {
    font-size: .9rem; color: #4ab8ff;
    border-bottom: 1px solid #2e2e2e; padding-bottom: .3rem;
    display: flex; justify-content: space-between; margin: 0 0 .4rem;
}
.rpt-column h2 .count { color: #888; font-weight: normal; }
.rpt-list { list-style: none; margin: 0; padding: 0; }
.rpt-item {
    display: flex; justify-content: space-between; gap: .5rem;
    padding: .3rem .2rem; border-bottom: 1px solid #1a1a1a; font-size: .85rem;
}
.rpt-item:last-child { border-bottom: none; }
.rpt-name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rpt-date { color: #888; white-space: nowrap; }
.rpt-item.fresh, .rpt-item.fresh .rpt-date { color: #555; }
.rpt-item.normal { color: #f0f0f0; }
.rpt-item.aging, .rpt-item.aging .rpt-date { color: #ffb366; }
.rpt-item.urgent, .rpt-item.urgent .rpt-date { color: #ff8080; }
.rpt-lead { color: #888; font-size: .85rem; margin: 0; }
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
  <a class="nav-tile" href="${ctx}/chain">Chain planner</a>
  <a class="nav-tile active" href="${ctx}/reporting">Reporting</a>
  <span class="nav-sep"></span>
  <a class="nav-tile" href="${ctx}/touchportal/">Touch Portal</a>
  <a class="nav-tile" href="${ctx}/about">About</a>
</nav>

<div class="rt-page">

<section class="rt-filters">
  <div class="rt-filter-group">
    <span class="rt-label">System</span>
    <a class="rt-chip ${empty system ? 'on' : ''}"
       href="${ctx}/reporting${includeKiosks ? '?kiosks=1' : ''}">any</a>
    <c:forEach var="s" items="${systems}">
      <a class="rt-chip ${system eq s ? 'on' : ''}"
         href="${ctx}/reporting?system=${s}${includeKiosks ? '&kiosks=1' : ''}"><c:out value="${s}" /></a>
    </c:forEach>
  </div>
  <div class="rt-filter-group">
    <span class="rt-label">Kiosks</span>
    <a class="rt-chip ${includeKiosks ? 'on' : ''}"
       href="${ctx}/reporting?${empty system ? '' : 'system='}${system}${includeKiosks ? '' : (empty system ? 'kiosks=1' : '&kiosks=1')}">
      ${includeKiosks ? 'shown' : 'hidden'}
    </a>
  </div>
</section>

<p class="rpt-lead">
  ${terminalCount} terminals, oldest data first. Reporting prices at the red
  ones is worth the most to everyone else.
</p>

<div class="rpt-columns">
  <c:forEach var="group" items="${groups}">
    <section class="rpt-column">
      <h2>
        <c:out value="${group.key}" />
        <span class="count">${fn:length(group.value)}</span>
      </h2>
      <ul class="rpt-list">
        <c:forEach var="t" items="${group.value}">
          <li class="rpt-item ${t.urgency.cssClass}">
            <span class="rpt-name" title="<c:out value='${t.terminal.location.trail}' />">
              <c:out value="${t.terminal.name}" />
            </span>
            <span class="rpt-date">${t.lastUpdatedLabel}</span>
          </li>
        </c:forEach>
      </ul>
    </section>
  </c:forEach>
</div>

</div>
</body>
</html>
