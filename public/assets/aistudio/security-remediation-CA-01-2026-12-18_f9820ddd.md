# VetLink CA-01 Remediation Report — 18 December 2026

## Scope and disposition

**Scope:** Remove JavaScript-readable VetLink session bearer credentials, use the existing `webdev_app_session` Secure/HttpOnly cookie for OAuth and Preview sessions, and preserve server-side expiry and revocation.

**Disposition:** The CA-01 implementation is complete for the VetLink application-controlled login/session paths: no opaque VetLink session bearer is returned in the Preview exchange JSON, stored by the client in `sessionStorage`, or sent as an app-level `Authorization: Bearer` credential. Server-side session validation remains in place. Verification is **partially complete** because the isolated HTTP harness verified Preview exchange and session behavior, but a live external OAuth-provider callback and actual embedded-browser third-party-cookie behavior were not exercised. No CA-02 or other remediation was started.

## Changes made

- `server/_core/oauth.ts`
  - Added the Preview exchange endpoint that reads the platform Preview credential from the `webdev_app_session` cookie, requires `X-VetLink-Session-Exchange: 1`, rejects consumed/replayed credentials, creates a server-side session, and sets that session only as the `webdev_app_session` cookie.
  - Exchange JSON contains status/expiry metadata only; it does not contain `sessionToken` or `token`. Response is `Cache-Control: no-store`.
  - OAuth callback continues exchanging the provider identity for a VetLink server-side session and sets it in the existing cookie with a server-derived expiry. It does not return the VetLink session token in JSON.
- `server/_core/sdk.ts`
  - Ordinary protected application requests now authenticate only through the active server-side session cookie. Ordinary Bearer sessions are rejected.
  - Preserved platform-signed authorization only for the existing `/api/scheduled/` callback path; this is a separate platform ticket flow, not the VetLink session bearer fallback.
- `server/routers.ts`
  - Logout revokes the authenticated cookie session; it no longer revokes based on an application Bearer token.
- `client/src/main.tsx`
  - Removed `sessionStorage["manus-cookie"]` access and the client Bearer-header injection.
  - Preview exchange and tRPC requests use cookies with credentials enabled. App rendering waits for Preview exchange completion.
- `client/src/_core/hooks/useAuth.ts`
  - Removed obsolete session-token cleanup from `sessionStorage` on logout.
- `server/auth.teamRole.test.ts`
  - Updated Preview-auth fixtures to use the cookie, added a check that ordinary app Bearer credentials are rejected, and aligned legacy invalid-session diagnostics with opaque sessions.
- `server/securityHttpAudit.mjs`
  - Updated isolated HTTP regression audit to exchange the Preview credential through a cookie and assert token absence from JSON, cookie attributes, no-store behavior, hashed session storage, rejected ordinary Bearer sessions, expiry, logout, logout-all, and replay rejection.

No database schema or migration was added as part of this CA-01 phase. Tests used isolated ephemeral test databases only. No deployment or shared/production database operation occurred.

## Verification performed

| Check | Result | Evidence |
|---|---|---|
| TypeScript | **PASS** | `pnpm check` completed successfully (`tsc --noEmit`). |
| Full Vitest suite | **PASS** | Isolated `manus-webdev-test run --empty-db --setup 'pnpm db:migrate' -- pnpm test`: **7 test files, 118 tests passed**. |
| Direct HTTP security audit | **PASS** | Isolated `manus-webdev-test run --empty-db --setup 'pnpm db:migrate' --server 'pnpm dev' --with-auth --auth-roles 'admin,user,user2,provider,provider2' -- node server/securityHttpAudit.mjs`: all assertions passed. |
| Production build | **PASS with existing warnings** | `pnpm build` succeeded. Vite reported the existing platform config script bundling notice and a chunk-size warning; server bundle completed. |
| Client source scan | **PASS for targeted token sinks** | Search across client and auth entry points found no `sessionStorage`, `manus-cookie`, app Bearer-header injection, or VetLink session token storage. Test-only mentions remain in regression assertions. |
| Cookie/exchange checks | **PASS** | Isolated HTTP tests confirmed no `sessionToken`/`token` in exchange response; cookie includes `HttpOnly`, `Secure`, `SameSite=None`, and `Path=/`; exchange response is `no-store`. |
| Session lifecycle | **PASS** | Isolated HTTP tests confirmed active use, expiration rejection, logout revocation, logout-all revocation of current and other sessions, and Preview token replay rejection. |
| Authorization regression | **PASS** | The HTTP audit confirmed ordinary Bearer attempts are unauthorized and retained owner/provider isolation checks passed. |
| OAuth provider callback | **Not end-to-end tested** | Callback implementation was inspected and remains cookie-only, but no external OAuth-provider login was performed in the isolated run. |
| Real embedded browser Preview | **Not browser-tested** | HTTP harness validates server/cookie protocol, not browser third-party-cookie acceptance. |

The initial test run identified a stale unit-test expectation that an opaque cookie session should emit a JWT-specific expiry diagnostic. The fixture/assertion was corrected for the opaque-session design and the full suite then passed. This was a test expectation adjustment, not an application-code workaround.

## Limitations and residual considerations

- Preview exchange depends on the platform presenting its Preview credential as the `webdev_app_session` cookie. A browser that blocks third-party cookies may not provide it in an embedded Preview; in that case the app should remain unauthenticated rather than fall back to a JavaScript-visible VetLink bearer token. `SameSite=None; Secure` makes the cookie eligible but does not override browser policy.
- Actual OAuth-provider redirect/callback success was not demonstrated with an external account. The code path still issues only the HttpOnly session cookie; an end-to-end provider test remains desirable before release.
- The existing platform scheduled-callback ticket authorization remains as a distinct, route-limited exception under `/api/scheduled/`; it is not used for normal application authentication.
- `localStorage["manus-runtime-user-info"]` stores user/display information only, not a VetLink session token. Other local storage for UI preferences is unrelated to authentication.
- Git status contains multiple pre-existing/unrelated VetLink changes and untracked project files from earlier work. They were preserved and not reverted or included in this CA-01 implementation scope. This phase added the report and made only the CA-01 changes listed above; nothing was committed or deployed.

## Final status

**CA-01: Implementation resolved; end-to-end verification partially complete** due to the external OAuth callback and browser third-party-cookie behaviors not being exercised. The tested app-managed flows no longer expose the VetLink session bearer in JavaScript-readable storage or application API responses. Server-side expiry, revocation, logout-all, and Preview replay protection passed isolated tests.

**Stopped after CA-01. No CA-02 or other remediation was begun.**