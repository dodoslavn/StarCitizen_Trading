<%@ include file="layout-head.jspf" %>
    <body>
    <nav class="main-nav">
      <a class="nav-tile active" href="${ctx}/">Home</a>
      <a class="nav-tile" href="${ctx}/trades">Best trades</a>
      <a class="nav-tile" href="${ctx}/routes">Routes</a>
      <a class="nav-tile" href="${ctx}/market">Market depth</a>
      <a class="nav-tile" href="${ctx}/commodity">Commodity</a>
      <a class="nav-tile" href="${ctx}/best-from">Best from here</a>
      <a class="nav-tile" href="${ctx}/chain">Chain planner</a>
      <a class="nav-tile" href="${ctx}/reporting">Reporting</a>
      <span class="nav-sep"></span>
      <a class="nav-tile" href="${ctx}/touchportal/">Touch Portal</a>
      <a class="nav-tile" href="${ctx}/about">About</a>
    </nav>
    <div id="content"> <div id="panel_l"><table class="best"><tr><th>Commodity</th><th>Profit aUEC/SCU</th></tr>
<c:forEach var="t" items="${byValue}">
        <tr>
            <td><a href="#${fn:escapeXml(t.anchor)}"><c:out value="${t.commodity}" /></a></td>
            <td><c:out value="${t.spread.perScuReal}" /> (up to <c:out value="${t.spread.perScu}" />)</td>
        </tr>
</c:forEach>
    </table></div> <div id="panel_r"><table class="best"><tr><th>Commodity</th><th>Profit %</th></tr>
<c:forEach var="t" items="${byMargin}">
        <tr>
            <td><a href="#${fn:escapeXml(t.anchor)}"><c:out value="${t.commodity}" /></a></td>
            <td><c:out value="${t.spread.percentReal}" /> (up to <c:out value="${t.spread.percent}" />)</td>
        </tr>
</c:forEach>
    </table></div> <div id="main">
<c:forEach var="t" items="${tables}">
    <table class="commodity" id="${fn:escapeXml(t.anchor)}">
        <tr><th colspan="8" class="text-center"><c:out value="${t.commodity}" /><c:if test="${t.tradeable}"> ( <c:out value="${t.spread.perScu}" /> aUEC - <c:out value="${t.spread.percent}" />% )</c:if></th></tr>
        <c:if test="${not empty t.bestTrip}">
        <tr>
        <td colspan="2" title="Most profitable trip based on latest reported data">
            <c:out value="${t.bestTrip.buyLabel}" /> &#8594;
            <c:out value="${t.bestTrip.sellLabel}" />
        </td>
        <td colspan="2" class="text-right" title="Profit from the trip"><c:out value="${t.bestTrip.profitText}" /> aUEC</td>
        <td colspan="2" class="text-right" title="Amount of SCU to trade"><c:out value="${t.bestTrip.scuText}" /> SCU</td>
        <td colspan="2" class="text-right padding-right-1" title="Required aUEC investment">
            ( <c:out value="${t.bestTrip.investmentText}" /> aUEC )
        </td>
    </tr>
        </c:if>
        <c:if test="${not empty t.avgTrip}">
        <tr>
        <td colspan="2" title="Most profitable trip based on average data">
            <c:out value="${t.avgTrip.buyLabel}" /> &#8594;
            <c:out value="${t.avgTrip.sellLabel}" />
        </td>
        <td colspan="2" class="text-right" title="Profit from the trip">~ <c:out value="${t.avgTrip.profitText}" /> aUEC</td>
        <td colspan="2" class="text-right" title="Amount of SCU to trade">~ <c:out value="${t.avgTrip.scuText}" /> SCU</td>
        <td colspan="2" class="text-right padding-right-1" title="Required aUEC investment">
            ( ~ <c:out value="${t.avgTrip.investmentText}" /> aUEC )
        </td>
    </tr>
        </c:if>
        <c:if test="${t.depth.hasData}">
        <tr>
        <th colspan="2" title="How much of this commodity terminals will buy from you (current / avg / max SCU across ${t.depth.demandTerminals} terminals)">Total Demand</th>
        <th colspan="2" title="How much of this commodity you can buy from terminals (current / avg / max SCU across ${t.depth.supplyTerminals} terminals)">Total Supply</th>
        <th colspan="2" title="How much you can actually trade right now — limited by whichever side is smaller (current / max SCU)">Tradeable</th>
        <th colspan="2" title="Total market opportunity — tradeable SCU × best margin (current / max aUEC)">Market Potential</th>
    </tr>
    <tr class="market-depth-row">
        <td style="${t.depth.demandStyle}">${t.depth.demandText} SCU</td>
        <td style="${t.depth.demandPercentStyle}">${t.depth.demandPercent}</td>
        <td style="${t.depth.supplyStyle}">${t.depth.supplyText} SCU</td>
        <td style="${t.depth.supplyPercentStyle}">${t.depth.supplyPercent}</td>
        <td style="${t.depth.tradeableStyle}">${t.depth.tradeableText} SCU</td>
        <td style="${t.depth.tradeablePercentStyle}">${t.depth.tradeablePercent}</td>
        <td style="${t.depth.potentialStyle}">${t.depth.potentialText} aUEC</td>
        <td style="${t.depth.potentialPercentStyle}">${t.depth.potentialPercent}</td>
    </tr>
        </c:if>
        <tr>
            <td colspan="4">(you) Sell</td>
            <td colspan="4">(you) Buy</td>
        </tr>
        <tr>
            <td colspan="4">
                <sc:quoteTable rows="${t.sellRows}" label="Demand" />
            </td>
            <td colspan="4">
                <sc:quoteTable rows="${t.buyRows}" label="In stock" />
            </td>
        </tr>
    </table>
</c:forEach>
    </div></div>
    <div id="sc-tooltip"></div>
    <script>
    (function () {
        var tip    = document.getElementById('sc-tooltip');
        var active = null;
        var pinned = null;

        var index = {};

        function parsePrice(text) {
            if (!text) return 0;
            var s = text + '';
            var avg = s.match(/\(~([\d\s]+)\)/);
            var raw = avg ? avg[1] : s.split('(')[0];
            return parseInt(raw.replace(/\s/g, '')) || 0;
        }

        function buildIndex() {
            document.querySelectorAll('table.commodity').forEach(function (table) {
                var h = table.querySelector('th.text-center');
                if (!h) return;
                var commodity = h.textContent.trim().split(' (')[0];
                var inner = table.querySelectorAll('td[colspan="4"] > table');
                if (inner.length < 2) return;

                [inner[0], inner[1]].forEach(function (t, i) {
                    var side = i === 0 ? 'sell' : 'buy';
                    t.querySelectorAll('tr').forEach(function (row) {
                        var td = row.querySelector('td[data-tname]');
                        if (!td) return;
                        var tname = td.dataset.tname;
                        var cells = row.querySelectorAll('td');
                        var price = parsePrice(cells[1] && cells[1].textContent);
                        if (!index[tname]) index[tname] = { buy: {}, sell: {} };
                        if (price > 0) index[tname][side][commodity] = price;
                    });
                });
            });
        }

        function computeTrades(pinnedName, hoverName, excludeCommodity) {
            if (pinnedName === hoverName) return '';
            var P = index[pinnedName];
            var H = index[hoverName];
            if (!P || !H) return '';

            var bring = [], take = [];

            Object.keys(P.buy).forEach(function (c) {
                if (c === excludeCommodity) return;
                var sp = H.sell[c];
                if (sp && sp > P.buy[c]) bring.push({ c: c, profit: sp - P.buy[c] });
            });
            Object.keys(H.buy).forEach(function (c) {
                if (c === excludeCommodity) return;
                var sp = P.sell[c];
                if (sp && sp > H.buy[c]) take.push({ c: c, profit: sp - H.buy[c] });
            });

            if (!bring.length && !take.length) return '';

            bring.sort(function (a, b) { return b.profit - a.profit; });
            take.sort(function (a, b) { return b.profit - a.profit; });

            function fmtNum(n) {
                return ('' + n).replace(/\B(?=(\d{3})+(?!\d))/g, ' ') + ' aUEC/SCU';
            }
            function fmt(list) {
                return list.slice(0, 6).map(function (x) {
                    return x.c + ' ( ~ ' + fmtNum(x.profit) + ' )';
                }).join('\n  ');
            }

            var lines = [];
            if (bring.length) lines.push('\nBuyable at ' + pinnedName + ', sell here:\n  ' + fmt(bring));
            if (take.length)  lines.push('\nBuyable here, sell at ' + pinnedName + ':\n  ' + fmt(take));
            return lines.join('\n');
        }

        function show(el) {
            active = el;
            var text = el.dataset.tip || '';
            var tname = el.dataset.tname;

            var tr = el.parentElement;
            if (tr) {
                var colorText = '';
                if (tr.classList.contains('very-stale')) {
                    colorText = 'Color: dark gray (outdated data)';
                } else if (tr.classList.contains('stale')) {
                    colorText = 'Color: light gray (older data)';
                } else {
                    var ct = el.closest('table.commodity');
                    var its = ct ? ct.querySelectorAll('td[colspan] > table') : [];
                    var isSell = its.length >= 1 && its[0].contains(el);
                    if (tr.classList.contains('stock-available')) {
                        colorText = isSell ? 'Color: green (high demand)' : 'Color: green (well stocked)';
                    } else if (tr.classList.contains('stock-medium')) {
                        colorText = isSell ? 'Color: orange (moderate demand)' : 'Color: orange (moderate stock)';
                    } else if (tr.classList.contains('stock-depleted')) {
                        colorText = isSell ? 'Color: red (demand met)' : 'Color: red (low stock)';
                    }
                }
                if (colorText) text += '\n' + colorText;
            }
            if (el.dataset.loc) text += '\n' + el.dataset.loc;

            if (pinned && tname) {
                var ct = el.closest('table.commodity');
                var cth = ct ? ct.querySelector('th.text-center') : null;
                var curCommodity = cth ? cth.textContent.trim().split(' (')[0] : null;
                var trades = computeTrades(pinned, tname, curCommodity);
                if (trades) text += '\n' + trades;
            }
            tip.textContent = text;
            tip.style.display = 'block';

            var rect = el.getBoundingClientRect();
            var sY = window.scrollY || document.documentElement.scrollTop;
            var sX = window.scrollX || document.documentElement.scrollLeft;
            tip.style.top  = (rect.bottom + sY + 6) + 'px';
            tip.style.left = Math.min(rect.left + sX, sX + window.innerWidth - 336) + 'px';
        }

        function hide() { active = null; tip.style.display = 'none'; }

        function handlePin(el) {
            var tname = el.dataset.tname;
            document.querySelectorAll('[data-tname].sc-pinned').forEach(function (t) { t.classList.remove('sc-pinned'); });
            if (pinned === tname) {
                pinned = null;
            } else {
                pinned = tname;
                el.classList.add('sc-pinned');
            }
        }

        var hovered = null;
        var hoverTimer = null;
        document.addEventListener('mouseover', function (e) {
            var el = e.target.closest('[data-tname]');
            if (el === hovered) return;
            hovered = el;
            clearTimeout(hoverTimer);
            if (el) hoverTimer = setTimeout(function () { if (hovered === el) show(el); }, 350);
            else hide();
        });
        document.addEventListener('mouseout', function (e) {
            var el = e.target.closest('[data-tname]');
            if (el && !el.contains(e.relatedTarget)) { clearTimeout(hoverTimer); hovered = null; hide(); }
        });
        document.addEventListener('click', function (e) {
            var el = e.target.closest('[data-tname]');
            if (el) { handlePin(el); show(el); }
        });
        document.addEventListener('touchstart', function (e) {
            var el = e.target.closest('[data-tname]');
            if (el) {
                e.preventDefault();
                handlePin(el);
                show(el);
            } else {
                hide();
            }
        }, { passive: false });

        buildIndex();
    })();
    </script>
    </body>
</html>
