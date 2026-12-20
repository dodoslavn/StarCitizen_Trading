# SCTrading

Star Citizen trading tool. Fetches live price data from [UEX Corp API](https://uexcorp.space/) and shows profitable trade routes.

## Deployment

Deploy `sctrading.war` to Tomcat 10. The app is available at `/sctrading/`.

Backend error reporting uses the Sentry Java SDK, which is **not** bundled in the WAR.
Tomcat must provide `sentry.jar` to the web app through the shared-libs resource
(`/var/lib/tomcat10/shared-libs/sentry.jar` mounted at `/WEB-INF/lib`, managed by Rex).
Without the jar the app still starts, with Sentry disabled.

## Configuration

Configuration is loaded via JNDI from a per-app Tomcat context file:

```
/etc/tomcat10/Catalina/localhost/sctrading.xml
```

Create this file (Tomcat does not create it automatically):

```xml
<?xml version="1.0" encoding="UTF-8"?>
<Context>
    <!-- Sentry / Bugsink error reporting — leave blank or omit to disable -->
    <Environment name="sentry.dsn"
                 value="https://<key>@<host>/<project-id>"
                 type="java.lang.String" override="false"/>
    <Environment name="sentry.environment"
                 value="production"
                 type="java.lang.String" override="false"/>
</Context>
```

All settings are optional. Any key omitted falls back to the bundled default.

### Full list of configurable keys

| Key | Default | Description |
|-----|---------|-------------|
| `sentry.dsn` | _(empty — disabled)_ | Sentry/Bugsink DSN for backend error reporting |
| `sentry.frontend-dsn` | falls back to `sentry.dsn` | DSN for browser-side error reporting (if different) |
| `sentry.environment` | `production` | Environment tag sent with errors |
| `uex.base-url` | `https://api.uexcorp.space/2.0` | UEX Corp API base URL |
| `http.timeout-ms` | `10000` | HTTP client timeout in milliseconds |
| `http.retries` | `3` | HTTP retry attempts on failure |
| `refresh.prices-minutes` | `1` | How often to refresh commodity prices |
| `refresh.reference-minutes` | `60` | How often to refresh terminals/locations |
| `refresh.capacity-minutes` | `30` | How often to refresh max inventory data |
| `display.stale-after-minutes` | `1440` | Age at which a price is considered stale (24 h) |
| `display.very-stale-after-minutes` | `4320` | Age at which a price is very stale (72 h) |
| `data.capacity-url` | _(GitHub Pages)_ | URL for max inventory JSON |
| `app.version` | `2.0.0` | Version string shown on the About page |

### Overriding a single value without editing the file

Any key can be overridden by a JVM system property, which takes precedence over the context file:

```
-Dsentry.environment=staging
```
