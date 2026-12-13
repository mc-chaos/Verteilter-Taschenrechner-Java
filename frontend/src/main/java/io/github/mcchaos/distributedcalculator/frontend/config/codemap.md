# frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/config/

## Responsibility
Cross-cutting web configuration: baseline security headers for the JSON REST API.

## Design
- `SecurityHeadersFilter`: Spring `@Component` extending `OncePerRequestFilter`, applying headers to every request.
- Sets `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer` and `Cache-Control: no-store`.
- The Content-Security-Policy is deliberately not set here: it belongs to the static WebUI served by nginx (SPECS FR-27).

## Flow
Incoming `HttpServletRequest` → headers written on `HttpServletResponse` → `filterChain.doFilter(...)` → response out.

## Integration
- Registered automatically by Spring Boot in the servlet filter chain of the frontend application.
- Applies to all REST responses; independent of the `api` controllers.
