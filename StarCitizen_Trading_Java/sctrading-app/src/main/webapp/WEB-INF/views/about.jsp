<%@ include file="layout-head.jspf" %>
    <body>
    <nav class="main-nav">
      <a class="nav-tile" href="${ctx}/">Home</a>
      <a class="nav-tile" href="${ctx}/trades">Best trades</a>
      <a class="nav-tile" href="${ctx}/routes">Routes</a>
      <a class="nav-tile" href="${ctx}/market">Market depth</a>
      <a class="nav-tile" href="${ctx}/commodity">Commodity</a>
      <a class="nav-tile" href="${ctx}/best-from">Best from here</a>
      <a class="nav-tile" href="${ctx}/chain">Chain planner</a>
      <a class="nav-tile" href="${ctx}/reporting">Reporting</a>
      <span class="nav-sep"></span>
      <a class="nav-tile" href="${ctx}/touchportal/">Touch Portal</a>
      <a class="nav-tile active" href="${ctx}/about">About</a>
    </nav>

    <div class="about-page about-container">
        <h1>About SCTrading</h1>

        <div style="display:grid;grid-template-columns:auto 1fr;gap:0.3rem 1.5rem;margin-bottom:1.5rem">
            <span style="color:#aaa">Data</span>        <span><a href="https://uexcorp.space/" target="_blank" rel="noopener">UEX Corp API</a></span>
        </div>

        <div style="margin-bottom:1.5rem">
            <div style="display:flex;justify-content:space-between;margin-bottom:0.4rem;font-size:0.85rem;color:#aaa">
                <span>Max inventory coverage</span>
                <span style="color:#fff">${coverage}%</span>
            </div>
            <div style="background:#2e2e2e;border-radius:0.25rem;height:6px;overflow:hidden">
                <div style="width:${coverage}%;height:100%;background:#006fdd;border-radius:0.25rem"></div>
            </div>
        </div>

        <div style="margin-bottom:1.5rem;font-size:0.9rem;color:#aaa">
            <div>Game version: <c:out value="${empty gameVersion ? 'unknown' : gameVersion}" /></div>
            <div>Commodities: ${commodityCount} &nbsp;&middot;&nbsp; Terminals: ${terminalCount}</div>
        </div>

        <p class="footer-text">Version <c:out value="${version}" /></p>
    </div>
    </body>
</html>
