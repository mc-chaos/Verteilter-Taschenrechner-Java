# WebUI (nginx)

[README](../../README.md) → [docs/index.md](../../docs/index.md) →
**services/webui**

nginx is the sole public entry point of the WebUI. It terminates TLS on
8443 and serves the static UI, proxies the frontend API and the IdP paths.

## Files

- `nginx.conf` - the nginx configuration, including the internal metrics
  listener.
- `idp-proxy.conf`, `frontend-proxy.conf` - upstream snippets included by
  the locations.
- `entrypoint.sh` - TLS material, nginx start and certificate renewal.
- `index.html`, `app.css`, `app.js`, `otel.js` - the static UI.
- `Containerfile` - builds the image.

## Internal performance metrics

nginx exposes its performance counters via the `stub_status` module on an
internal endpoint:

- **Endpoint:** `http://<webui>:8081/stub_status` (plain HTTP, inside the
  compose network `calc-net`).
- **Purpose:** the OpenTelemetry collector scrapes the counters (active
  connections, accepted and handled requests, reading/writing/waiting) so
  that nginx performance becomes observable as metrics.
- **Not public:** compose publishes only `8443:8443`. Port 8081 is bound
  inside the container and is not reachable from outside the compose
  network; the public 8443 entry point serves no counters.

The counters are cumulative since the nginx worker start; a collector
derives rates from them.
