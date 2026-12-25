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

    <div class="about-page" style="max-width:60rem; margin:1.5rem auto; padding:0 1rem">

      <h1 style="color:#4ab8ff; font-size:1.5rem; margin:0 0 .25rem">SC Trading</h1>
      <p style="color:#888; font-size:.85rem; margin:0 0 1.5rem">Star Citizen commodity trading tools</p>

      <div style="display:grid; grid-template-columns:repeat(auto-fit, minmax(8rem, 1fr)); gap:.75rem; margin-bottom:1.5rem">
        <div style="background:#1e1e1e; border-radius:8px; padding:.75rem; text-align:center">
          <div style="font-size:1.5rem; font-weight:600; color:#4ab8ff; font-variant-numeric:tabular-nums">${commodityCount}</div>
          <div style="font-size:.75rem; color:#888; margin-top:.15rem">Commodities</div>
        </div>
        <div style="background:#1e1e1e; border-radius:8px; padding:.75rem; text-align:center">
          <div style="font-size:1.5rem; font-weight:600; color:#4ab8ff; font-variant-numeric:tabular-nums">${terminalCount}</div>
          <div style="font-size:.75rem; color:#888; margin-top:.15rem">Terminals</div>
        </div>
        <div style="background:#1e1e1e; border-radius:8px; padding:.75rem; text-align:center">
          <div style="font-size:1.5rem; font-weight:600; color:#4ab8ff; font-variant-numeric:tabular-nums">${shipCount}</div>
          <div style="font-size:.75rem; color:#888; margin-top:.15rem">Ships</div>
        </div>
        <div style="background:#1e1e1e; border-radius:8px; padding:.75rem; text-align:center">
          <div style="font-size:1.5rem; font-weight:600; color:#4ab8ff; font-variant-numeric:tabular-nums">${systemCount}</div>
          <div style="font-size:.75rem; color:#888; margin-top:.15rem">Systems</div>
        </div>
        <div style="background:#1e1e1e; border-radius:8px; padding:.75rem; text-align:center">
          <div style="font-size:1.5rem; font-weight:600; color:#4ab8ff; font-variant-numeric:tabular-nums">${quoteCount}</div>
          <div style="font-size:.75rem; color:#888; margin-top:.15rem">Price quotes</div>
        </div>
      </div>

      <div style="display:grid; grid-template-columns:1fr 1fr; gap:.75rem; margin-bottom:1.5rem">
        <div style="background:#1e1e1e; border-radius:8px; padding:1rem">
          <div style="font-size:.8rem; color:#888; margin-bottom:.5rem">Inventory coverage</div>
          <div style="display:flex; align-items:baseline; gap:.5rem; margin-bottom:.5rem">
            <span style="font-size:1.8rem; font-weight:600; color:${coverage >= 80 ? '#8fd68f' : coverage >= 50 ? '#ffb366' : '#ff8080'}">${coverage}%</span>
            <span style="font-size:.8rem; color:#888">of terminal stock levels tracked</span>
          </div>
          <div style="background:#2e2e2e; border-radius:4px; height:6px; overflow:hidden">
            <div style="width:${coverage}%; height:100%; background:${coverage >= 80 ? '#8fd68f' : coverage >= 50 ? '#ffb366' : '#ff8080'}; border-radius:4px; transition:width .5s"></div>
          </div>
        </div>
        <div style="background:#1e1e1e; border-radius:8px; padding:1rem">
          <div style="font-size:.8rem; color:#888; margin-bottom:.5rem">Game version</div>
          <div style="font-size:1.8rem; font-weight:600; color:#f0f0f0"><c:out value="${empty gameVersion ? '—' : gameVersion}" /></div>
          <div style="font-size:.8rem; color:#888; margin-top:.25rem">Star Citizen live</div>
        </div>
      </div>

      <div style="display:grid; grid-template-columns:1fr 1fr; gap:.75rem; margin-bottom:1.5rem">
        <div style="background:#1e1e1e; border-radius:8px; padding:1rem">
          <h2 style="font-size:.9rem; color:#4ab8ff; margin:0 0 .75rem; border-bottom:1px solid #2e2e2e; padding-bottom:.4rem">Tools</h2>
          <div style="display:flex; flex-direction:column; gap:.4rem; font-size:.85rem">
            <a href="${ctx}/trades" style="color:#ccc; text-decoration:none">Best trades <span style="color:#555">&mdash; profit-sorted routes by SCU</span></a>
            <a href="${ctx}/routes" style="color:#ccc; text-decoration:none">Routes <span style="color:#555">&mdash; AI-ranked by aUEC/h</span></a>
            <a href="${ctx}/market" style="color:#ccc; text-decoration:none">Market depth <span style="color:#555">&mdash; supply, demand, opportunity</span></a>
            <a href="${ctx}/commodity" style="color:#ccc; text-decoration:none">Commodity <span style="color:#555">&mdash; sweep planner per commodity</span></a>
            <a href="${ctx}/best-from" style="color:#ccc; text-decoration:none">Best from here <span style="color:#555">&mdash; trades from your location</span></a>
            <a href="${ctx}/chain" style="color:#ccc; text-decoration:none">Chain planner <span style="color:#555">&mdash; multi-stop route builder</span></a>
            <a href="${ctx}/reporting" style="color:#ccc; text-decoration:none">Reporting <span style="color:#555">&mdash; stale terminal data</span></a>
          </div>
        </div>
        <div style="background:#1e1e1e; border-radius:8px; padding:1rem">
          <h2 style="font-size:.9rem; color:#4ab8ff; margin:0 0 .75rem; border-bottom:1px solid #2e2e2e; padding-bottom:.4rem">Data &amp; credits</h2>
          <div style="display:flex; flex-direction:column; gap:.4rem; font-size:.85rem">
            <div style="color:#ccc">Market data <span style="color:#555">&mdash;</span> <a href="https://uexcorp.space/" target="_blank" rel="noopener" style="color:#4da6ff">UEX Corp API</a></div>
            <div style="color:#ccc">Touch Portal <span style="color:#555">&mdash; tablet companion interface</span></div>
            <div style="color:#ccc">Backend <span style="color:#555">&mdash; Java / Jakarta Servlet / Tomcat</span></div>
          </div>
        </div>
      </div>

      <p style="text-align:center; color:#555; font-size:.8rem; margin:0">v<c:out value="${version}" /></p>

    </div>
    </body>
</html>
