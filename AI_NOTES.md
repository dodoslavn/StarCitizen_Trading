# AI notes — Java rewrite

Notes from rewriting the Node app as Java for Tomcat. Written for whoever
picks this up next, including a future AI session. Branch `java-rewrite`
holds the code; this file lives on `ai_notes`.

Not a changelog — the commit messages cover what changed. This is the
reasoning, the things that are not obvious from reading the code, and the
mistakes worth not repeating.

---

## 1. What it is

`StarCitizen_Trading_Java/` — four Maven modules producing two WARs for
Tomcat 10.1. Plain Jakarta Servlet/JSP. No application framework.

| Module | What it is | Ships as |
|---|---|---|
| `sctrading-core` | Domain, UEX client, market data, analysis. **No servlet dependency** | jar |
| `sctrading-webcommon` | Servlet glue shared by both apps | jar |
| `sctrading-web` | Public commodity site | `sctrading.war` |
| `sctrading-touchportal` | Tablet tools, its own application | `touchportal.war` |

The Node app in `StarCitizen_Trading/` is untouched and still what master
deploys.

### Why two applications

TouchPortal was asked for as its own codebase. They share `core` — the
analysis — and nothing else. Each runs its own refresh loop and holds its
own snapshot, so either can be restarted, redeployed or removed without the
other noticing.

The cost: both poll UEX independently, so running both is 2 requests/minute
instead of 1. Judged acceptable. If it ever matters, the fix is to move
`MarketService` into Tomcat's shared classpath so one instance serves both —
but that couples their lifecycles, which is the thing the split was for.

### Why core has no servlet dependency

It is the part worth testing, and keeping `jakarta.servlet` out of it means
the tests are plain JUnit with no container. The servlet glue that wanted to
live there went to `webcommon` instead. This boundary was broken once during
the build and restored — worth keeping.

---

## 2. Deployment

Two WARs into `webapps/`. But the libraries are a prerequisite:

```sh
sudo apt install libgoogle-gson-java \
                 libjakarta-standard-taglib-api-java \
                 libjakarta-standard-taglib-impl-java

cd /var/lib/tomcat10/lib
sudo ln -sf /usr/share/java/gson.jar .
sudo ln -sf /usr/share/java/jakarta-standard-taglib-api.jar .
sudo ln -sf /usr/share/java/jakarta-standard-taglib-impl.jar .
sudo systemctl restart tomcat10
```

**`apt install` alone is not enough.** `/usr/share/java` is not on Tomcat's
classpath. This was tested by removing the links: every context fails to
start with a listener error before serving a request. `${catalina.base}/lib/*.jar`
*is* on `common.loader`, which is why linking there works.

Symlinks rather than copies, so an `apt upgrade` reaches the apps on the next
restart. That is the whole point of using distribution packages — third-party
code gets patched on Debian's schedule instead of whenever someone notices a
pinned version in a POM.

The WARs therefore contain **no third-party jars at all**, only the two
project modules, and are about 190KB each.

### Configuration

Optional file `/etc/tomcat10/sctrading/sctrading.properties` (read first; it
carries `sentry.dsn`). Otherwise every setting has a default in
`sctrading-core/src/main/resources/sctrading.properties`, and any key can be
overridden by a system property or an environment variable (dots to
underscores, upper-cased). So `SCTRADING_VERSION=$(git rev-parse --short HEAD)`
in `setenv.sh` sets the version shown on `/about`, and nothing else needs a
file.

This is a deliberate simplification over the Node app, whose deploy script
had to write `config.json`. It became possible because the only
secret-bearing section — InfluxDB — turned out to be dead (see §4).

### Sentry

Server-side errors go through the real Sentry SDK (`io.sentry:sentry`), which
is a `provided` dependency: compiled against, not in the WAR. Tomcat mounts
`/var/lib/tomcat10/shared-libs` at `/WEB-INF/lib` (Rex `tomcat` module,
`/etc/tomcat10/context.xml`), and `/usr/share/java/sentry.jar` is kept current
there by a Rex updater. Each webapp has its own classloader, so its own SDK
state. `SentryReporter` disables the JVM-wide uncaught-exception handler and
shutdown hook (they would be shared across webapps) and degrades to "Sentry
disabled" if the jar is missing or the DSN is invalid, so it never blocks
startup. The browser Sentry JS bundle is separate and untouched.

**Probing hazard:** `Settings` reads `/etc/tomcat10/sctrading/sctrading.properties`
and the file wins over `-D`/env, so a probe on the AS2 host uses the real DSN
and sends events to production Bugsink.

### Jenkins

Job "Star Citizen/Build Tomcat app - SC-Trading" downloads the latest GitHub
release WAR and deploys it through the Tomcat manager as a parallel
deployment. Releases come from pushing a `v*` tag (GitHub Actions sets the
version from the tag). Known issue: the job's undeploy of `/sctrading` fails
("No context exists"), so old versions stay deployed next to the new one.

---

## 3. Design decisions that are not obvious

**`MarketSnapshot` is immutable.** The refresh thread builds an entirely new
one and swaps a single `AtomicReference`. That is why there is no
synchronisation anywhere else: a request reads one internally consistent set
of numbers for its whole lifetime, and cannot observe a half-updated market.
Do not add a setter to it.

**Three refresh schedules, not one.** Reference data (terminals, systems,
ships) changes on game patches, prices every minute, measured capacities a
few times a day. The Node app refetched on the fastest cycle, so a failed
price fetch could cost the terminal list. Here a price failure leaves
everything else standing.

**UEX's field naming is confined to `UexMapper`.** Their fields are named
from the *player's* perspective: `price_buy` is what the player pays,
`price_sell` what they receive. So profit is `sellPrice - buyPrice`, which
looks inverted if you read the names as the terminal's side. Everything
downstream of the mapper sees domain types where this cannot be misread.
This is the single easiest thing to get wrong in this codebase.

**`StockLevel` distinguishes measured from inferred capacity.** A capacity
observed in price history is not the same claim as one derived from UEX's
0–7 status tier, and the UI marks the latter with a tilde. A capacity of `0`
means "unknown" and must never render as a real limit. There is also a quirk
worth keeping: a terminal holding more than was ever recorded raises its own
capacity, because reporting 180% full would be nonsense.

**Filters are links, not forms.** Every control on the TouchPortal route
finder is a plain link carrying the whole filter state. The pages need no
scripting, each view is a URL that can be bookmarked or pinned to a
TouchPortal button, and the back button behaves. Only the two planners run
JavaScript, because they recompute on each edit and a round trip per
keystroke would be worse.

**One route finder, not two.** The Node app had a "best routes" page and a
separate "smart routes" page that ranked the same trades by different rules
and disagreed with each other. Here picking a ship is just another filter;
leaving it unset gives what the old first page showed.

---

## 4. What was found in the Node app

Things discovered while porting. Each would have been shipped wrong by a
faithful translation.

**Dead code that looks live.** Two things are exported, tested, and never
rendered:

- `utils/formatters.js` `getStockUsageClass` (returns
  `stock-orange`/`green`/`red`). The real row tinting is
  `stock-available`/`medium`/`depleted`, computed inline in
  `views/commodities.js` with different thresholds.
- `views/layout.js` `about`. The live page comes from
  `handlers/aboutHandler.js` — different layout, **GPL v2 not MIT**, and a
  coverage bar.

**InfluxDB has no consumer.** `touchportal-market.js` accepts `restockStats`,
assigns it, and never reads it — left behind when the Restock column was
removed. So `services/influx.js` is reachable but pointless, and the whole
integration can go.

**Route rows are not escaped.** `views/touchportal.js` interpolates terminal
names into HTML raw, contradicting the project's own rule in `CLAUDE.md` that
community-submitted UEX strings are untrusted. Worth fixing in the Node app
while it is still in service.

**Where the route logic actually lives.** Not in `services/trading.js` as the
layout implies — `calculateBestRoutes` is in `views/touchportal.js`,
`calculateSmartRoutes` in `views/touchportal-smart.js`, `calculateProfit` in
`views/commodities.js`.

---

## 5. Java and Tomcat gotchas hit

**Jakarta EL cannot read records or enums.** EL 5.0 resolves a property by
looking for `getFoo()`; records and enums here expose `foo()`. Fixed with
`ValueELResolver`, registered at context startup.

The failure mode is the part to remember: a missing *record* property throws
and shows a 500, but a missing *enum* property **renders as empty text**. The
routes page returned HTTP 200 with every risk and confidence badge silently
colourless. Status codes were not enough — the markup had to be checked.

**`Map.of` / `Set.of` / `List.of` throw on a null-key lookup.** Not `false`,
not `null` — `NullPointerException`. This bit three separate times during the
Spring iteration (an unknown terminal has no system; an absent query
parameter). Easy to hit when porting from JavaScript, where the equivalent
lookup quietly yields `undefined`. Null-guard, or use a `HashMap`.

**Real UEX values overflow `int`.** `scu_sell_avg` was observed at 4.3
billion and a confirmed capacity at 8.7 billion. All SCU figures are `long`.

**`mvn package` leaves orphaned classes, and Tomcat unpacks over the old
exploded directory.** A deleted class can survive both. A removed controller
kept answering requests until a `clean` build *and* `rm -rf webapps/<app>/`.
When something you deleted still responds, this is why.

**JSP whitespace trimming eats separators.** `class="${a} ${b}"` rendered as
`stock-goodstale` — the space between two adjacent expressions vanished.
Compose such strings in Java, not in the view.

---

## 6. How it was checked

While the Spring version still aimed at output parity, pages were diffed
against live production rather than eyeballed: tag sequences, every table
cell, `data-val` attributes and colour values. The main page matched at
32,176 tags / 11,320 cells / 2,598 row classes. That method caught real bugs
a visual pass would not have, and is worth reusing if parity ever matters
again.

The current code is a redesign, so output parity no longer applies. It is
verified by 40 unit tests over the analysis, plus browser checks of the
interactive paths — the planners' filters and caps, and a multi-stop chain.

To try a WAR without disturbing the shared Tomcat on this VM (it also hosts
`tomcatdovecotuseradmin` and `zabbix-forwarder`), make a scratch
`CATALINA_BASE` under `~/mess/` on a high port. `makebase.sh` does not
populate `conf/`; copy it from the real instance.

---

## 7. Open items

- **Old parallel versions** stay deployed after a release (§2, Jenkins).
- **Test coverage** is 40 tests over `core`. There are none over the servlet
  or view layer; the browser checks cover that ground manually.
- **Both apps poll UEX separately** (§1).
- **The Node app's unescaped route rows** are still live (§4).
