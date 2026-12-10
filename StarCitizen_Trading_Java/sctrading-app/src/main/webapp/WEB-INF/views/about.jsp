<%@ include file="layout-head.jspf" %>
    <body>

    <div class="about-page about-container">
        <h1>About SCTrading</h1>

        <div style="display:grid;grid-template-columns:auto 1fr;gap:0.3rem 1.5rem;margin-bottom:1.5rem">
            <c:if test="${not empty author}">
            <span style="color:#aaa">Author</span>      <span><c:out value="${author}" /></span>
            </c:if>
            <c:if test="${not empty contact}">
            <span style="color:#aaa">Contact</span>     <span><a href="mailto:<c:out value='${contact}' />"><c:out value="${contact}" /></a></span>
            </c:if>
            <span style="color:#aaa">Data</span>        <span><a href="https://uexcorp.space/" target="_blank" rel="noopener">UEX Corp API</a></span>
            <c:if test="${not empty sourceUrl}">
            <span style="color:#aaa">Source</span>      <span><a href="<c:out value='${sourceUrl}' />" target="_blank" rel="noopener"><c:out value="${sourceUrl}" /></a></span>
            </c:if>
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
