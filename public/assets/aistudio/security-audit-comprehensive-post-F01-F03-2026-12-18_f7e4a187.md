# VetLink — Comprehensive Security Audit (Post F-01 & F-03)

**Date:** 18 December 2026  
**Project:** `/home/ubuntu/vetlink`  
**Author:** Manus AI

## Verdict

No confirmed authorization bypass, SQL injection, cross-account data disclosure, or public provider DTO leak was reproduced in this audit. The isolated HTTP audit and all 117 Vitest tests passed. The audit did identify a browser-readable bearer session design and four production dependency advisory instances; several deployment controls remain unverified.

This was a read-only security review. No source code, migrations, application configuration, or dependencies were changed. No deployment or shared database was accessed. HTTP tests ran only on a fresh isolated TiDB instance with generated test identities and disposable records.

## Confirmed vulnerabilities and exposures

### CA-01 — Browser-readable bearer session credential

**Severity:** Medium  
**Affected paths:** `POST /api/session/exchange`; tRPC requests using `Authorization: Bearer`  
**Files:** `server/_core/oauth.ts:42-46`; `client/src/main.tsx:13-40, 74-103`; `server/_core/cookies.ts:3-5`

The Preview exchange response includes the opaque session token in JSON. The client persists that credential in `sessionStorage` and sends it as a Bearer token. The parallel cookie is `HttpOnly`, but the JavaScript-readable fallback is not. Any same-origin script execution or compromised dependency that runs in the app origin can read and exfiltrate the bearer token and use it until expiry or server-side revocation. This is a confirmed credential exposure design; this audit did not find or exploit an existing XSS source.

**Reproducible evidence:** Static trace from the exchange response into `sessionStorage`, then into the tRPC `Authorization` header. HTTP tests confirm the exchange returns a usable opaque token; no token value was retained or included here.

**Recommended remediation:** Prefer the HttpOnly cookie path and avoid returning the bearer token to JavaScript. If embedded Preview requires a bearer fallback, reduce its lifetime and scope, limit script execution with a tested CSP, and document the residual XSS impact. Reassess the fallback before release.

### CA-02 — Production dependency advisories in the installed dependency graph

**Severity:** Medium for two moderate advisories; Low for two low advisory instances  
**Affected components:** `streamdown` dependency tree in the browser bundle  
**Endpoints:** None directly; exposure depends on rendering caller-controlled or otherwise untrusted content through affected components.

A read-only `pnpm audit --prod --json` reported two moderate and two low vulnerable dependency instances among 540 production dependencies. `pnpm why` confirmed the installed paths and versions:

| Advisory | Package/version found | Severity | Evidence and applicability |
|---|---|---|---|
| GHSA-4fh9-h7wg-q85m / CVE-2025-66400 | `mdast-util-to-hast` 13.2.0, nested under `streamdown` / `react-markdown` | Medium | Advisory concerns unsanitized class names in rendered Markdown. The app contains `AIChatBox.tsx` using Streamdown; whether attacker-controlled Markdown can reach it was not established in this audit. Patched versions begin at 13.2.1. |
| GHSA-w5hq-g745-h8pq / CVE-2026-41907 | `uuid` 11.1.0 under `streamdown > mermaid` | Medium | Advisory concerns unchecked bounds when v3/v5/v6 write into caller-supplied buffers. No call from VetLink to those APIs was found, so application exploitability is unverified. Patched versions begin at 11.1.1. |
| GHSA-238p-pmpm-9mq7 / CVE-2026-103923 | `katex` 0.16.25 and 0.16.47, two nested paths | Low | Advisory concerns inherited renderer settings when prototype pollution already exists and attacker-controlled math is rendered. A prototype-pollution source and exploitable renderer path were not established. Patched versions begin at 0.18.2. |

**Impact:** The advisories identify known defects in packages shipped as production dependencies. The specific exploit preconditions and reachable attack paths in VetLink were not proven. This finding is verified as a dependency inventory/advisory match, not as a demonstrated application exploit.

**Recommended remediation:** Review the advisories against actual `streamdown` content sources, then update to patched compatible transitive versions through a reviewed lockfile change. Add a dependency audit to release checks and regression tests for untrusted Markdown/math rendering.

## Potential vulnerabilities and hardening gaps

### PA-01 — No application-level security-header policy is visible

**Severity:** Low; deployment-dependent  
**Files:** `server/_core/index.ts:11-35`

The inspected Express bootstrap sets no CSP, HSTS, `X-Content-Type-Options`, referrer policy, or explicit frame policy. This establishes a source-level gap, not the final HTTP headers: the hosting edge may add them. Missing headers can reduce defense in depth against script injection, MIME confusion, or framing attacks.

**Evidence:** Static middleware review found no security-header middleware or explicit response-header policy. No published endpoint was probed.

**Recommended remediation:** Check the actual intended release response headers. Define the policy at the application or trusted edge. Preserve any required cross-site Preview iframe behavior when choosing CSP and frame directives.

### PA-02 — No visible rate limiting and large unauthenticated body parser limits

**Severity:** Medium; effective exposure depends on hosting/network controls  
**Files:** `server/_core/index.ts:14-16`

JSON and URL-encoded parsing allow bodies up to 50 MB before route authentication. No application-level request throttling was found in the reviewed server source. Repeated oversized requests or high-rate API calls could consume memory, CPU, database connections, or upstream quota.

**Evidence:** Static configuration shows the 50 MB parser limits and no rate-limit middleware. No load or resource-exhaustion testing was performed.

**Recommended remediation:** Set smaller route-appropriate body limits, require separate explicit upload paths if uploads are introduced, and apply rate limits at a trusted edge or application middleware for authentication-related and costly routes. Confirm platform-level limits before release.

### PA-03 — CSRF defense for cookie-authenticated mutations is not explicit

**Severity:** Low/Medium; exploitability unconfirmed  
**Files:** `server/_core/cookies.ts:3-5`; `client/src/main.tsx:99-104`; `server/_core/index.ts:11-29`; `server/_core/oauth.ts:23-28`

Session cookies use `SameSite=None` for embedded Preview. The client sends credentials with tRPC calls. No CSRF token or Origin/Referer validation was found for state-changing tRPC procedures. The exchange endpoint has a custom-header check, but that does not cover other mutations. Cross-origin JSON requests usually require a preflight, and the app has no permissive CORS policy; classic form requests may not satisfy tRPC's request format. No browser exploit was demonstrated, so this is a hardening concern rather than a confirmed CSRF bypass.

**Evidence:** Static review of cookie policy, fetch credentials, Express bootstrap, and exchange-header validation. No adversarial browser request was sent.

**Recommended remediation:** Add a documented CSRF defense suitable for the embedded OAuth cookie flow, such as strict Origin validation plus an anti-CSRF token or equivalent platform-supported same-site mechanism. Test cross-origin form and fetch attempts in a browser against an isolated environment.

### PA-04 — Possible sensitive upstream response data in logs

**Severity:** Low; upstream-dependent  
**Files:** `server/_core/notification.ts:99-112`; `server/_core/storageProxy.ts:58-60,73-75`

Notification and storage error paths log upstream response bodies or exception objects. The code does not establish whether these bodies can contain personal details, signed URLs, or other sensitive response data. Auth-related logging generally uses sanitized error classifications.

**Evidence:** Static inspection of those failure paths. Logs and live upstream responses were not accessed.

**Recommended remediation:** Log bounded status/error codes rather than complete upstream bodies. Ensure signed URLs, request headers, and user data are redacted.

### PA-05 — Development debug collector writes unauthenticated telemetry

**Severity:** Low; development-only and environment-limited  
**Files:** `vite.config.ts:77-147, 200-205`

Outside production, the Vite plugin injects a browser debug collector and accepts POST telemetry without visible authentication or a request-size limit. It writes console, network, and session-event payloads to local files; trimming occurs after writing. The configuration denies serving those files through Vite, which reduces direct exposure. If development Preview is reachable by untrusted users, telemetry can be injected and disk/CPU usage increased. The files were not read.

**Evidence:** Static review of the plugin and route. No requests were sent to the development collector.

**Recommended remediation:** Disable the collector in shared or externally reachable Preview, or add payload limits and access controls. Do not log authorization headers, session identifiers, health details, or other user data.

### PA-06 — Search wildcard semantics and lack of result pagination

**Severity:** Low  
**Files:** `server/vetlinkDb.ts:90-100`

Search and location values are parameterized, so this is not SQL injection. They are interpolated into `LIKE` patterns without escaping `%` and `_`, and results have no explicit limit or pagination. Wildcard queries can broaden searches and return a large provider set, increasing database and response work.

**Evidence:** Static query review. HTTP tests confirmed public search and the explicit provider allowlist, but did not load-test large result sets.

**Recommended remediation:** Escape wildcard characters when literal search is intended and add bounded pagination/result limits.

### PA-07 — Provider review can report success after a concurrent lost update

**Severity:** Low  
**Files:** `server/vetlinkDb.ts:114-124`

The review operation reads a pending row, then conditionally updates only rows still pending. It returns `true` without checking affected rows. The conditional update prevents overwriting a completed decision, but concurrent reviewers can receive a success result even when their update changed no row.

**Evidence:** Static transaction/query flow. Concurrency was not exercised.

**Recommended remediation:** Check the conditional update's affected-row count and return conflict when it is zero.

### PA-08 — Database lacks a composite owner/animal consistency constraint

**Severity:** Informational / defense in depth  
**Files:** `drizzle/schema.ts:94-104`

`health_records` has independent foreign keys to `animals.id` and `users.id`; the schema does not enforce that the record's `ownerUserId` equals the referenced animal's `ownerUserId`. Current creation and reads check ownership in application code, and the HTTP cross-account tests passed. A future write path that omits that check could store an inconsistent association.

**Evidence:** Schema inspection plus current application predicates at `server/vetlinkDb.ts:148-168`. No inconsistent row was created.

**Recommended remediation:** Consider a composite database constraint or a transaction/query design that maintains the relationship, subject to a separately approved migration review.

### PA-09 — Session signing-secret strength is not enforced in application code

**Severity:** Low; deployment configuration-dependent  
**Files:** `server/_core/env.ts:2-5`; `server/_core/sdk.ts:356-360`

The SDK rejects a missing session signing secret but does not enforce a minimum length or entropy. The secret value was not read. A weak configured secret could allow forgery of the upstream Preview JWTs accepted for one-time exchange, although the resulting VetLink session remains server-side and revocable.

**Evidence:** Static validation logic only; configuration and secret material were not inspected.

**Recommended remediation:** Require a documented minimum entropy/length at startup and rotate any weak secret using the platform secret manager. Do not print secret values in diagnostics.

### PI-01 — CORS policy is implicit rather than documented

**Severity:** Informational  
**Files:** `server/_core/index.ts:11-29`

No CORS middleware or explicit allowed-origin policy appears in the app. This is not evidence of permissive CORS; no `Access-Control-Allow-Origin: *` behavior was found. The hosting edge may independently control headers.

**Recommended remediation:** Document the intended same-origin policy and verify it at the intended release edge. If cross-origin access is needed, allow only named origins and required methods/headers.

## Passed security checks

- **F-01 public provider data:** `server/vetlinkDb.ts:39-64,90-106` defines and selects an explicit public field allowlist. The isolated HTTP audit passed public search/profile tests and checked that internal fields were absent.
- **Authentication and F-03 sessions:** `server/_core/sessionStore.ts:27-48,88-117` uses 32 cryptographic random bytes, stores SHA-256 digests, checks active/revoked/expiry state, and supports revocation. The audited default lifetime is 12 hours, configurable from 5 minutes to 30 days.
- **Preview replay:** digest uniqueness and transactionally coupled consumption/session creation are in `server/_core/sessionStore.ts:51-71`; HTTP replay attempts were rejected with 409. Consumed JWTs were rejected on protected routes.
- **OAuth state and redirect:** `server/_core/oauth.ts:60-100` checks the callback nonce against a one-time cookie and constrains post-login return paths. `client/src/const.ts:19-31` creates a random nonce and `__Host-` secure cookie. OAuth provider behavior and a live external login were not tested.
- **Authorization and IDOR:** isolated direct HTTP tests confirmed that user B could not read user A's health records or requests. Provider access required assignment, verified provider status, accepted request, and explicit owner consent. Ordinary users were denied administrator operations.
- **Input validation and SQL injection:** API inputs use Zod length/type/enumeration constraints in `server/routers.ts:11-50,85-173`. Database conditions use Drizzle parameterized expressions. No raw user-derived SQL construction was identified in the reviewed business paths.
- **Unsafe HTML rendering:** source search found no direct `innerHTML`, `outerHTML`, `eval`, or `document.write` use. One `dangerouslySetInnerHTML` site builds chart CSS in `client/src/components/ui/chart.tsx:70-99`; no route from untrusted user input to that style object was identified.
- **Account and admin boundaries:** protected and admin procedure middleware is defined in `server/_core/trpc.ts:13-45`. Site administrator role is stored separately from owner/provider account type. The isolated HTTP audit rejected non-admin calls to admin routes.
- **Session revocation/expiration:** direct HTTP audit passed logout, replay-after-logout, expired-session rejection, and logout-all checks.
- **API destructive operations:** the HTTP audit confirmed health-record update/delete routes are absent (404); the current router exposes no direct record update/delete procedure.
- **Tests:** all 7 Vitest files passed, totaling 117 tests. The isolated HTTP security audit completed with all assertions passed. It exercised anonymous/authenticated access, cross-account boundaries, provider consent, admin access, F-01 DTO fields, Preview replay, logout, expiry, and revoke-all.
- **No user-facing upload endpoint:** no VetLink user file-upload route or multipart parser was found in the inspected application routes. Storage helpers exist, but deployment storage-proxy routing and real private-storage behavior were not exercised.
- **No permissive CORS setup found:** the app does not configure an open CORS middleware in inspected source. Runtime edge headers remain unverified.

## Untested areas

- No production deployment or hosting-edge response headers were inspected.
- OAuth state handling was statically reviewed, but no live third-party OAuth login, provider outage, account-linking collision, or password-change/deactivation scenario was exercised.
- No adversarial browser test for CSRF or XSS was run. The HTTP suite is not a substitute for browser enforcement behavior.
- No stress, body-size, concurrency, rate-limit, or resource-exhaustion testing was performed.
- Dependency advisories were checked with `pnpm audit` and local dependency paths; reachability and exploitability were not tested.
- No actual user file-upload route was found; storage gateway integration and private-file authorization were not tested against deployment infrastructure.
- Application error behavior was exercised only through the isolated tests. External notification, storage, and other Forge-service failures were not triggered.
- TiDB/MySQL does not provide a demonstrated RLS boundary here. Data authorization relies on server-side checks; this report makes no RLS claim.

## Recommended remediation order

1. Decide whether the Preview JavaScript bearer fallback can be removed; otherwise reduce exposure and document the XSS risk.
2. Resolve the production dependency advisories after confirming which Markdown/math/diagram inputs are untrusted and reachable.
3. Confirm release-edge security headers, rate limits, request-body limits, and same-origin policy; then add explicit CSRF defense for cookie-authenticated state changes.
4. Review telemetry and upstream error logging for sensitive payloads, particularly in shared Preview environments.
5. Add pagination and wildcard escaping to public search, fix concurrent review result reporting, and consider a database integrity constraint for health-record ownership.
6. Enforce session signing-secret strength at startup and confirm secret-management policy without exposing secret material.

## References

[1]: https://github.com/advisories/GHSA-4fh9-h7wg-q85m "mdast-util-to-hast unsanitized class attribute advisory"
[2]: https://github.com/advisories/GHSA-w5hq-g745-h8pq "uuid buffer bounds advisory"
[3]: https://github.com/advisories/GHSA-238p-pmpm-9mq7 "KaTeX inherited renderer settings advisory"
