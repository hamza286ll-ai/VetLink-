# VetLink — Migration Guide for Google AI Studio

This guide accompanies the source export `VetLink_Migration_Complete.zip`. It describes how to work with the exported code; it does not migrate hosting, identity, integrations, or database records. No runtime secrets or real data belong in the export.

## 1. Architecture

VetLink is a TypeScript full-stack web application. The browser client is React 19 with Vite, Tailwind CSS, React Query, and tRPC. The server is Express 4 with tRPC, Drizzle ORM, and `mysql2`. Shared TypeScript types and schemas are in `shared/`; database schema and ordered SQL migrations are in `drizzle/`.

The current application is designed for a MySQL-compatible TiDB database. It uses database-backed opaque, revocable sessions and database-backed shared rate-limit counters. It is not a Firebase/Supabase/PostgreSQL project, and this export does not convert the existing schema or data to another database.

## 2. Frameworks and principal dependencies

- Node.js / TypeScript; package manager: pnpm.
- React 19, Vite 7, Tailwind CSS 4.
- Express 4, tRPC 11, Zod, React Query.
- Drizzle ORM and `mysql2` for MySQL-compatible TiDB.
- Vitest for tests.
- Streamdown/Markdown, KaTeX and Mermaid are present in the client dependency tree.
- AWS SDK packages support storage-related code paths; Manus Forge proxy integrations also exist.

The exact dependency graph and patched dependency overrides are preserved in `package.json`, `pnpm-lock.yaml`, and `pnpm-workspace.yaml`.

## 3. Toolchain and installation

The project pins **pnpm 10.34.5** through `packageManager`. Use **Node.js 22 LTS (22.12 or later)**; the last recorded verification environment used Node.js 22.23.4. The manifest does not currently declare an `engines` range, so these are project-tested migration recommendations rather than a manifest-enforced range.

```sh
corepack enable
corepack prepare pnpm@10.34.5 --activate
pnpm install --frozen-lockfile
cp .env.example .env
```

Edit the local `.env` with values from approved secret-management systems. `.env.example` contains placeholders only. Never copy production credentials into an AI prompt, source file, ticket, or committed file.

## 4. Environment variables

Required for the complete current server:

- `DATABASE_URL`: MySQL-compatible TiDB connection URL for the intended environment.
- `MANUS_JWT_SECRET`: unique random secret material; the application rejects secrets shorter than 32 UTF-8 bytes or with low byte diversity. The placeholder is not usable.
- `MANUS_PROJECT_ID`: Manus application/project identifier used by the existing authentication integration.
- `MANUS_OAUTH_API_URL` and `MANUS_OAUTH_PORTAL_URL`: existing Manus OAuth endpoints used by login.

Required only for corresponding Manus-proxied integration features:

- `MANUS_API_URL` and `MANUS_API_KEY`: Manus Forge/proxy endpoint and server credential used by Maps, LLM, notification, and storage integrations.
- `MANUS_API_BROWSER_KEY`: public/browser-side API value if the configured Manus platform requires it. Treat it as browser-visible; never place a server credential here.
- `OWNER_OPEN_ID`: optional trusted project-owner identity used by owner/admin integration logic. Only configure an explicitly authorized identity.

Optional controls/defaults:

- `NODE_ENV` (`development`/`production`) and `PORT` (default 3000).
- `VETLINK_SESSION_TTL_SECONDS` (default 43200 seconds, constrained by application validation).
- `VETLINK_TRUST_PROXY_CIDRS` (unset means forwarded headers are not trusted; set exact proxy IPs/CIDRs only).
- `VETLINK_JSON_BODY_LIMIT` (default 256 KiB; cap 1 MiB), `VETLINK_URLENCODED_BODY_LIMIT` (default 32 KiB; cap 128 KiB).
- `VETLINK_AUTH_RATE_MAX`, `VETLINK_SEARCH_RATE_MAX`, `VETLINK_MUTATION_RATE_MAX`, `VETLINK_API_RATE_MAX` (per-window request ceilings; mutation default is 120/minute).
- `VETLINK_ENABLE_DEBUG_COLLECTOR` (default false; do not enable on a publicly reachable development server without access controls).
- `MANUS_STORAGE_GATEWAY_MODE` (prefer `strict_public_only` where compatible with the product's storage use).
- `MANUS_ANALYTICS_ENDPOINT` and `MANUS_ANALYTICS_WEBSITE_ID` are optional analytics settings if the deployment uses them.

The test harness may inject `MANUS_WEBDEV_TEST_*` variables; these are harness controls, not normal deployment settings.

## 5. Database setup and migration order

Provision an isolated MySQL-compatible TiDB database and a least-privilege application user through the intended infrastructure process. Use a disposable database for test runs. Do not point a local development command at production: the `predev` package script runs `pnpm db:migrate` automatically before `pnpm dev`.

Migration files and order are represented by `drizzle/meta/_journal.json`:

1. `0000_initial_users.sql`
2. `0001_vetlink_workflows.sql`
3. `0002_owner_provider_record_access.sql`
4. `0003_revocable_sessions.sql`
5. `0004_shared_rate_limit_counters.sql`
6. `0005_health_record_owner_integrity.sql`

On an empty, disposable, correctly configured database:

```sh
pnpm db:migrate
```

The dialect is MySQL in `drizzle.config.ts`. Review generated SQL and take appropriate backups before any real environment migration. The application uses server-side authorization; **this project does not claim TiDB/MySQL RLS enforcement**. The composite foreign key in migration 0005 enforces health-record/animal ownership consistency at the database constraint level.

No database contents, user records, animal records, or health records are included in the ZIP. No migration is executed by this export task.

## 6. Development, build, and run

```sh
pnpm dev          # runs predev migration, then starts Express/Vite development server
pnpm dev:static   # Vite frontend only; not a replacement for the API server
pnpm check        # TypeScript no-emit check
pnpm test         # Vitest suite; database-backed tests require an isolated TiDB DATABASE_URL
pnpm build        # production client build and bundled server entry
pnpm start        # runs dist/index.js in production mode
```

When running tests outside Manus, provision a fresh disposable TiDB/MySQL-compatible test database and set `DATABASE_URL` to that database before `pnpm test`. The Manus-specific `manus-webdev-test` harness used for recorded isolated verification may not be available in Google AI Studio. Do not reuse shared or production database credentials for tests.

## 7. Authentication and session design

Normal login uses Manus OAuth. The server validates the OAuth state nonce, obtains user identity from the OAuth service, and establishes a VetLink session in an HttpOnly cookie. Preview authentication exchanges a platform identity once for an opaque VetLink session. Session secrets are generated cryptographically; only digests are stored. Session activity, expiry, logout, and logout-all are checked server-side. The browser does not receive the VetLink session bearer token in the exchange response or store it in JavaScript-readable storage.

The current OAuth callback and Preview identity verification call Manus-specific services. Supplying an unrelated identity provider is not a drop-in configuration change; it requires a separately designed, reviewed integration and regression tests. This export does not alter authentication.

## 8. External integrations

The application contains integrations for:

- Manus OAuth and Preview identity verification.
- Manus Forge APIs for Maps, LLM, notifications, storage presigning/proxy, and related platform services.
- Optional analytics configuration.
- TiDB/MySQL database service.

A standalone environment must either retain authorized compatible service endpoints and credentials or separately replace the integration adapters. Google AI Studio is a development environment, not by itself a replacement for the Node server, MySQL/TiDB database, OAuth service, Forge APIs, or a production hosting platform. No such replacement is included here.

## 9. Known limitations and unfinished security verification

Refer to the included security audit and remediation reports for detailed evidence. As of the latest report:

- The debug collector is off by default and limits/redacts telemetry, but it is unauthenticated if explicitly enabled; do not expose it on a public development host.
- Dedicated hostile Mermaid/SVG browser payload testing and adversarial browser CSRF testing remain outstanding; only isolated HTTP CSRF checks, Markdown/KaTeX rendering regressions, and a basic Chromium RTL/rendering smoke test were recorded.
- Deployment-edge security headers, CORS behavior, trusted-proxy configuration, TLS/HSTS, and production secret provisioning were not inspected.
- Live external OAuth, notification, storage, Maps, and LLM behavior was not verified in this export task.
- Build output has existing non-fatal Vite warnings about the platform config script bundling and a large client chunk.
- No RLS claim is made for TiDB/MySQL.

## 10. Manus-specific dependencies and assumptions

The source includes references to Manus runtime globals/configuration and Manus OAuth/Forge endpoints. The Vite debug collector integration uses a project-owned public script at `client/public/__manus__/debug-collector.js`; its server plugin is disabled unless explicitly enabled. Some runtime/testing helpers (including `manus-webdev-test`) are Manus-environment-specific and are not guaranteed to exist in Google AI Studio.

The export excludes generated Manus starter metadata and `.manus-logs` because they are runtime artifacts and logs may contain sensitive information. Source-level integration adapters are retained. There is no automatic migration of project IDs, OAuth clients, secrets, storage buckets, database instances, or hosting configuration.

## 11. Export safety

The archive is a source/configuration export, not a production snapshot. `.env`, credential files, Git history, dependency installations, build outputs, caches, logs, and temporary runtime data are excluded. The accompanying `.env.example` contains placeholder values only. Verify the SHA-256 file after download and perform your own secret review before importing or sharing the project further.
