<%@ include file="layout-head.jspf" %>
<body>
<nav class="topbar">
  <a href="${ctx}/">Commodities</a>
  <a href="${ctx}/about" class="current">About</a>
</nav>

<main class="card prose">
  <h1>About SC Trading</h1>

  <dl class="facts">
    <dt>Author</dt><dd>Dodoslav Novak</dd>
    <dt>Contact</dt><dd><a href="mailto:admin@dodoslav.eu">admin@dodoslav.eu</a></dd>
    <dt>Data</dt><dd><a href="https://uexcorp.space/" rel="noopener" target="_blank">UEX Corp API</a></dd>
    <dt>Source</dt>
    <dd><a href="https://github.com/dodoslavn/StarCitizen_Trading" rel="noopener" target="_blank">GitHub</a> &middot; GPL v2</dd>
  </dl>

  <h2>Current data</h2>
  <dl class="facts">
    <dt>Game version</dt><dd><c:out value="${empty gameVersion ? 'unknown' : gameVersion}" /></dd>
    <dt>Commodities</dt><dd>${commodityCount}</dd>
    <dt>Terminals</dt><dd>${terminalCount}</dd>
  </dl>

  <p class="muted">
    Terminal capacities are measured from reported history where possible and
    estimated otherwise. Estimates are marked with a tilde.
  </p>
  <div class="meter" role="img" aria-label="Measured capacity coverage ${coverage} percent">
    <div class="meter-fill" style="width: ${coverage}%"></div>
  </div>
  <p class="muted">${coverage}% of commodity/terminal pairs have a measured capacity.</p>

  <p class="footnote">&copy; 2026 &middot; version <c:out value="${version}" /></p>
</main>
</body>
</html>
