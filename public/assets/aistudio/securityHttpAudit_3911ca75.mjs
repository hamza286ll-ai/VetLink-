import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import superjson from "superjson";
import { createHash, randomUUID } from "node:crypto";
import { createConnection } from "mysql2/promise";
import { decodeJwt, SignJWT } from "jose";

if (process.env.MANUS_WEBDEV_TEST_ACTIVE !== "1") {
  throw new Error("Refusing to run: use manus-webdev-test isolated environment only.");
}
const baseUrl = process.env.MANUS_WEBDEV_TEST_BASE_URL;
if (!baseUrl || /localhost:3000|127\.0\.0\.1:3000/.test(baseUrl)) {
  throw new Error("Refusing to run against a resident Preview server.");
}
const roles = ["USER", "USER2", "PROVIDER", "PROVIDER2", "ADMIN"];
const cookieName = "webdev_app_session";
const previewTokens = {};
const tokens = {};
for (const role of roles) {
  const file = process.env[`MANUS_E2E_${role}_TOKEN_FILE`];
  if (!file) throw new Error(`Missing isolated ${role} token file.`);
  previewTokens[role] = (await readFile(file, "utf8")).trim();
  if (!previewTokens[role]) throw new Error(`Empty isolated ${role} token.`);
}
if (!process.env.DATABASE_URL) throw new Error("Isolated DATABASE_URL is required for session-storage assertions.");
const isolatedDb = await createConnection(process.env.DATABASE_URL);
const tokenDigest = token => createHash("sha256").update(token, "utf8").digest();

const ok = (label, condition) => {
  assert.ok(condition, label);
  console.log(`PASS ${label}`);
};
const healthResponse = await fetch(new URL("/api/health", baseUrl));
const csp = healthResponse.headers.get("content-security-policy") ?? "";
assert.equal(healthResponse.status, 200);
assert.match(csp, /default-src 'self'/);
assert.match(csp, /object-src 'none'/);
assert.match(csp, /frame-ancestors 'self'/);
assert.equal(healthResponse.headers.get("x-content-type-options"), "nosniff");
assert.equal(healthResponse.headers.get("referrer-policy"), "strict-origin-when-cross-origin");
ok("API response includes configured CSP and security headers", true);
const corsPreflight = await fetch(new URL("/api/trpc/accounts.chooseType", baseUrl), {
  method: "OPTIONS",
  headers: { Origin: "https://attacker.invalid", "Access-Control-Request-Method": "POST", "Access-Control-Request-Headers": "content-type,x-vetlink-csrf" },
});
assert.equal(corsPreflight.status, 403);
assert.equal(corsPreflight.headers.get("access-control-allow-origin"), null);
ok("cross-origin CORS preflight is rejected without ACAO", true);
const csrfEndpoint = new URL("/api/session/exchange", baseUrl);
for (const [label, headers, body, contentType] of [
  ["cross-origin HTML form", { Origin: "https://attacker.invalid" }, "x=1", "application/x-www-form-urlencoded"],
  ["cross-origin fetch", { Origin: "https://attacker.invalid", "Content-Type": "application/json", "X-VetLink-CSRF": "1" }, "{}", "application/json"],
  ["missing Origin", { "Content-Type": "application/json", "X-VetLink-CSRF": "1" }, "{}", "application/json"],
  ["malformed Origin", { Origin: "null/evil", "Content-Type": "application/json", "X-VetLink-CSRF": "1" }, "{}", "application/json"],
]) {
  const response = await fetch(csrfEndpoint, {
    method: "POST",
    headers: { ...headers, "Content-Type": contentType },
    body,
  });
  assert.equal(response.status, 403, `${label} must fail the origin/header CSRF gate`);
  ok(`${label} is rejected`, true);
}
const spoofedForwarded = await fetch(csrfEndpoint, {
  method: "POST",
  headers: {
    Origin: "https://attacker.invalid", "Content-Type": "application/json", "X-VetLink-CSRF": "1",
    "X-Forwarded-Host": "attacker.invalid", "X-Forwarded-Proto": "https",
  },
  body: "{}",
});
assert.equal(spoofedForwarded.status, 403, "untrusted forwarded headers must not make attacker Origin canonical");
ok("spoofed forwarded host/protocol do not bypass CSRF validation", true);
const oversizedBody = await fetch(new URL("/api/trpc/accounts.chooseType", baseUrl), {
  method: "POST",
  headers: { Origin: new URL(baseUrl).origin, "X-VetLink-CSRF": "1", "Content-Type": "application/json" },
  body: JSON.stringify({ payload: "x".repeat(300 * 1024) }),
});
assert.equal(oversizedBody.status, 413, "JSON above the configured cap must be rejected");
assert.deepEqual(await oversizedBody.json(), { error: "Request body too large" });
ok("oversized JSON is rejected with a sanitized 413", true);
async function call(role, path, kind, input, expectedCode) {
  const url = new URL(`/api/trpc/${path}`, baseUrl);
  const init = { method: kind === "query" ? "GET" : "POST", headers: { Cookie: `${cookieName}=${tokens[role]}` } };
  if (kind !== "query") {
    init.headers.Origin = new URL(baseUrl).origin;
    init.headers["X-VetLink-CSRF"] = "1";
  }
  const encoded = JSON.stringify(superjson.serialize(input));
  if (kind === "query") {
    if (input !== undefined) url.searchParams.set("input", encoded);
  } else {
    init.headers["Content-Type"] = "application/json";
    init.body = encoded;
  }
  const response = await fetch(url, init);
  let body;
  try { body = await response.json(); } catch { body = null; }
  if (expectedCode) {
    const error = body?.error?.json ?? body?.error;
    const code = error?.data?.code ?? error?.code;
    assert.equal(code, expectedCode, `${role} ${path}: expected ${expectedCode}, got HTTP ${response.status} ${JSON.stringify(body)}`);
    console.log(`PASS ${role} ${path} -> ${expectedCode}`);
    return { response, body };
  }
  assert.ok(response.ok, `${role} ${path}: HTTP ${response.status} ${JSON.stringify(body)}`);
  const result = body?.result?.data;
  const data = result && typeof result === "object" && Object.hasOwn(result, "json") ? superjson.deserialize(result) : result;
  console.log(`PASS ${role} ${path}`);
  return { response, body, data };
}
async function expectMissingMutation(role, path, input) {
  const url = new URL(`/api/trpc/${path}`, baseUrl);
  const response = await fetch(url, {
    method: "POST",
    headers: { Cookie: `${cookieName}=${tokens[role]}`, "Content-Type": "application/json", Origin: new URL(baseUrl).origin, "X-VetLink-CSRF": "1" },
    body: JSON.stringify(superjson.serialize(input)),
  });
  let body;
  try { body = await response.json(); } catch { body = null; }
  assert.equal(response.status, 404, `${role} ${path}: route should not exist, got HTTP ${response.status} ${JSON.stringify(body)}`);
  console.log(`PASS ${role} ${path} absent (HTTP 404)`);
}
async function expectAnonymousRejected(path) {
  const response = await fetch(new URL(`/api/trpc/${path}`, baseUrl));
  const body = await response.json();
  const code = body?.error?.json?.data?.code;
  assert.equal(code, "UNAUTHORIZED", `${path}: anonymous access should be denied`);
  console.log(`PASS anonymous ${path} -> UNAUTHORIZED`);
}

async function exchangePreviewToken(previewToken, extraBody = {}) {
  const response = await fetch(new URL("/api/session/exchange", baseUrl), {
    method: "POST",
    headers: { Cookie: `${cookieName}=${previewToken}`, "Content-Type": "application/json", Origin: new URL(baseUrl).origin, "X-VetLink-CSRF": "1", "X-VetLink-Session-Exchange": "1" },
    body: JSON.stringify(extraBody),
  });
  let body;
  try { body = await response.json(); } catch { body = null; }
  return { response, body };
}
async function newPreviewToken(role) {
  const claims = decodeJwt(previewTokens[role]);
  assert.ok(typeof claims.openId === "string" && typeof claims.appId === "string", "isolated Preview JWT has identity claims");
  assert.ok(process.env.MANUS_JWT_SECRET, "isolated JWT signing secret is available");
  return new SignJWT({ openId: claims.openId, appId: claims.appId, name: typeof claims.name === "string" ? claims.name : "Test User" })
    .setProtectedHeader({ alg: "HS256", typ: "JWT" })
    .setIssuedAt()
    .setExpirationTime("5m")
    .setJti(randomUUID())
    .sign(new TextEncoder().encode(process.env.MANUS_JWT_SECRET));
}
async function expectBearerUnauthorized(token, path, label) {
  const response = await fetch(new URL(`/api/trpc/${path}`, baseUrl), { headers: { Authorization: `Bearer ${token}` } });
  const body = await response.json();
  const code = body?.error?.json?.data?.code ?? body?.error?.data?.code;
  assert.equal(code, "UNAUTHORIZED", `${label}: expected UNAUTHORIZED, got HTTP ${response.status} ${JSON.stringify(body)}`);
  console.log(`PASS ${label} -> UNAUTHORIZED`);
}
async function expectCookieUnauthorized(token, path, label) {
  const response = await fetch(new URL(`/api/trpc/${path}`, baseUrl), { headers: { Cookie: `${cookieName}=${token}` } });
  const body = await response.json();
  const code = body?.error?.json?.data?.code ?? body?.error?.data?.code;
  assert.equal(code, "UNAUTHORIZED", `${label}: expected UNAUTHORIZED, got HTTP ${response.status} ${JSON.stringify(body)}`);
  console.log(`PASS ${label} -> UNAUTHORIZED`);
}
async function expectPreviewReplay(token, label) {
  const { response, body } = await exchangePreviewToken(token);
  assert.equal(response.status, 409, `${label}: expected replay rejection, got ${response.status} ${JSON.stringify(body)}`);
  console.log(`PASS ${label} -> HTTP 409`);
}
async function makeSession(role, previewToken, body = {}) {
  const { response, body: result } = await exchangePreviewToken(previewToken, body);
  assert.equal(response.status, 200, `${role} exchange: HTTP ${response.status} ${JSON.stringify(result)}`);
  assert.equal(result?.authenticated, true, `${role} exchange authenticated`);
  assert.equal(result?.exchanged, true, `${role} exchange is one-shot`);
  assert.equal(Object.hasOwn(result ?? {}, "sessionToken"), false, `${role} exchange omits sessionToken from JSON`);
  assert.equal(Object.hasOwn(result ?? {}, "token"), false, `${role} exchange omits token from JSON`);
  const setCookie = response.headers.get("set-cookie") ?? "";
  const tokenMatch = setCookie.match(new RegExp(`${cookieName}=([^;]+)`));
  assert.ok(tokenMatch, `${role} exchange sets the session cookie`);
  assert.match(setCookie, /;\s*HttpOnly/i, `${role} session cookie is HttpOnly`);
  assert.match(setCookie, /;\s*Secure/i, `${role} session cookie is Secure`);
  assert.match(setCookie, /;\s*SameSite=None/i, `${role} session cookie supports embedded Preview`);
  assert.match(setCookie, /;\s*Path=\//i, `${role} session cookie is scoped to root`);
  assert.match(response.headers.get("cache-control") ?? "", /no-store/i, `${role} exchange response is not cacheable`);
  const sessionToken = tokenMatch[1];
  assert.match(sessionToken, /^[A-Za-z0-9_-]{43}$/, `${role} session has 32 random bytes in base64url`);
  assert.equal(sessionToken.includes("."), false, `${role} session is not a JWT`);
  const [rows] = await isolatedDb.execute("SELECT tokenHash, userId FROM user_sessions WHERE tokenHash = ?", [tokenDigest(sessionToken)]);
  assert.equal(rows.length, 1, `${role} SHA-256 session hash is persisted`);
  assert.equal(Buffer.compare(rows[0].tokenHash, tokenDigest(sessionToken)), 0, `${role} database contains the hash, not the bearer`);
  return sessionToken;
}

async function callPublic(path, input) {
  const url = new URL(`/api/trpc/${path}`, baseUrl);
  url.searchParams.set("input", JSON.stringify(superjson.serialize(input)));
  const response = await fetch(url);
  const body = await response.json();
  assert.ok(response.ok, `anonymous ${path}: HTTP ${response.status} ${JSON.stringify(body)}`);
  const result = body?.result?.data;
  const data = result && typeof result === "object" && Object.hasOwn(result, "json") ? superjson.deserialize(result) : result;
  return data;
}

const publicProviderKeys = [
  "id", "displayName", "serviceCategory", "animalScope", "location", "address",
  "contactPhone", "contactEmail", "description", "workingHours",
].sort();
const internalProviderKeys = ["userId", "verificationStatus", "reviewedBy", "reviewNote", "reviewedAt", "createdAt", "updatedAt"];
function assertPublicProviderDto(provider, label) {
  assert.deepEqual(Object.keys(provider).sort(), publicProviderKeys, `${label}: response must contain only the public DTO fields`);
  for (const key of internalProviderKeys) assert.equal(Object.hasOwn(provider, key), false, `${label}: internal field ${key} must not be returned`);
}

const a = "USER", b = "USER2", p = "PROVIDER", p2 = "PROVIDER2", admin = "ADMIN";
const csrfAttempt = await fetch(new URL("/api/session/exchange", baseUrl), {
  method: "POST", headers: { Cookie: `${cookieName}=${previewTokens[a]}`, "Content-Type": "application/json", Origin: new URL(baseUrl).origin }, body: "{}",
});
assert.equal(csrfAttempt.status, 403, "exchange rejects requests without the same-origin custom header");
ok("Preview exchange requires the same-origin custom header", csrfAttempt.status === 403);
for (const role of roles) tokens[role] = await makeSession(role, previewTokens[role]);
ok("Preview JWTs exchange once for opaque sessions with SHA-256-only storage", roles.every(role => tokens[role].split(".").length === 1));
await expectPreviewReplay(previewTokens[a], "Preview JWT replay after exchange");
await expectBearerUnauthorized(previewTokens[a], "animals.list", "consumed Preview JWT is rejected on protected routes");
await expectBearerUnauthorized(tokens[a], "animals.list", "opaque VetLink bearer session is rejected");
await expectAnonymousRejected("animals.list");
await expectAnonymousRejected("serviceRequests.mine");
await call(a, "accounts.chooseType", "mutation", { accountType: "owner" });
await call(b, "accounts.chooseType", "mutation", { accountType: "owner" });
await call(a, "accounts.chooseType", "mutation", { accountType: "admin" }, "BAD_REQUEST");
await call(p, "accounts.chooseType", "mutation", { accountType: "provider" });
await call(p2, "accounts.chooseType", "mutation", { accountType: "provider" });
await call(b, "accounts.mine", "query", undefined);
await call(a, "auth.me", "query", undefined);
const bClaims = decodeJwt(previewTokens[b]);
const forgedBSession = await makeSession(b, await newPreviewToken(b), { userId: 1, openId: decodeJwt(previewTokens[admin]).openId, role: "admin", accountType: "admin" });
const originalBSession = tokens[b];
tokens[b] = forgedBSession;
const bIdentity = await call(b, "auth.me", "query", undefined);
ok("client-supplied role, userId and openId do not alter exchanged identity or site role", bIdentity.data.openId === bClaims.openId && bIdentity.data.role !== "admin");
await call(b, "auth.logout", "mutation", undefined);
await expectCookieUnauthorized(forgedBSession, "accounts.mine", "logout revokes the current server-side session");
tokens[b] = originalBSession;
await call(a, "animals.list", "query", undefined);
await call(b, "animals.list", "query", undefined);
await call(a, "admin.providerApplications", "query", undefined, "FORBIDDEN");
await call(admin, "admin.providerApplications", "query", undefined);

const animal = await call(a, "animals.create", "mutation", {
  name: "TEST ONLY animal A", species: "TEST ONLY species", animalType: "pet", sex: "unknown",
});
const animalId = animal.data;
assert.ok(Number.isInteger(animalId) && animalId > 0, "A animal id returned");
await call(a, "animals.addHealthRecord", "mutation", {
  animalId, recordType: "vaccination", title: "TEST ONLY record A", recordedAt: "2025-01-02",
});
const aRecords = await call(a, "animals.healthRecords", "query", { animalId });
const record = aRecords.data.find(row => row.title === "TEST ONLY record A");
assert.ok(record?.id, "A can read own record");
await call(b, "animals.healthRecords", "query", { animalId }, "NOT_FOUND");
await call(b, "animals.addHealthRecord", "mutation", {
  animalId, recordType: "treatment", title: "TEST ONLY unauthorized B write", recordedAt: "2025-01-03",
}, "NOT_FOUND");
await expectMissingMutation(a, "animals.updateHealthRecord", { recordId: record.id, patch: { title: "TEST ONLY A edit" } });
await expectMissingMutation(b, "animals.updateHealthRecord", { recordId: record.id, patch: { title: "TEST ONLY B edit", ownerUserId: "USER2" } });
await expectMissingMutation(a, "animals.deleteHealthRecord", { recordId: record.id });
await expectMissingMutation(b, "animals.deleteHealthRecord", { recordId: record.id });
const afterAttack = await call(a, "animals.healthRecords", "query", { animalId });
assert.equal(afterAttack.data.filter(row => row.id === record.id).length, 1, "A record remains intact after B attempts");

await call(b, "serviceRequests.create", "mutation", {
  animalId, serviceCategory: "doctors", location: "TEST ONLY Khartoum", description: "TEST ONLY foreign animal request",
}, "NOT_FOUND");
const profile1 = await call(p, "providers.submit", "mutation", {
  displayName: "TEST ONLY Provider One", serviceCategory: "doctors", animalScope: "pets",
  location: "TEST ONLY Khartoum", contactPhone: "+249000000001", description: "TEST ONLY",
});
const profile2 = await call(p2, "providers.submit", "mutation", {
  displayName: "TEST ONLY Provider Two", serviceCategory: "clinics", animalScope: "pets",
  location: "TEST ONLY Omdurman", contactPhone: "+249000000002", description: "TEST ONLY",
});
const provider1Id = profile1.data.id;
const provider2Id = profile2.data.id;
await call(a, "admin.reviewProvider", "mutation", { providerId: provider1Id, decision: "verified" }, "FORBIDDEN");
await call(admin, "admin.reviewProvider", "mutation", { providerId: provider1Id, decision: "verified", note: "TEST ONLY" });
await call(admin, "admin.reviewProvider", "mutation", { providerId: provider2Id, decision: "verified", note: "TEST ONLY" });
const mine1 = await call(p, "providers.mine", "query", undefined);
const mine2 = await call(p2, "providers.mine", "query", undefined);
ok("providers.mine is scoped to the caller's own profile", mine1.data.id === provider1Id && mine2.data.id === provider2Id);
await call(p, "providers.dashboard", "query", undefined);
const publicResults = await call(a, "services.search", "query", { search: "TEST ONLY Provider" });
ok("public service search returns only the verified test providers", publicResults.data.some(row => row.id === provider1Id) && publicResults.data.some(row => row.id === provider2Id));
for (const provider of publicResults.data.filter(row => row.id === provider1Id || row.id === provider2Id)) assertPublicProviderDto(provider, "authenticated services.search");
const anonymousResults = await callPublic("services.search", { search: "TEST ONLY Provider" });
ok("anonymous public search preserves provider results", anonymousResults.some(row => row.id === provider1Id) && anonymousResults.some(row => row.id === provider2Id));
for (const provider of anonymousResults.filter(row => row.id === provider1Id || row.id === provider2Id)) assertPublicProviderDto(provider, "anonymous services.search");
const anonymousProfile = await callPublic("services.profile", { providerId: provider1Id });
assertPublicProviderDto(anonymousProfile, "anonymous services.profile");
ok("anonymous provider profile returns the same public DTO without internal fields", anonymousProfile.id === provider1Id && anonymousProfile.displayName === "TEST ONLY Provider One");

const request = await call(a, "serviceRequests.create", "mutation", {
  providerId: provider1Id, animalId, serviceCategory: "doctors", location: "TEST ONLY Khartoum",
  description: "TEST ONLY request owned by A",
});
const requestId = request.data;
const bRequests = await call(b, "serviceRequests.mine", "query", undefined);
ok("B cannot list A's service request", !bRequests.data.some(row => row.id === requestId));
const p2Dashboard = await call(p2, "providers.dashboard", "query", undefined);
ok("provider 2 cannot list provider 1's request", !p2Dashboard.data.requests.some(row => row.id === requestId));
await call(b, "serviceRequests.setProviderHealthAccess", "mutation", { requestId, granted: true }, "PRECONDITION_FAILED");
await call(p, "providers.healthRecords", "query", { requestId }, "FORBIDDEN");
await call(p, "providers.updateRequest", "mutation", { requestId, status: "accepted" });
await call(p2, "providers.updateRequest", "mutation", { requestId, status: "declined" }, "CONFLICT");
await call(p, "providers.healthRecords", "query", { requestId }, "FORBIDDEN");
await call(b, "providers.dashboard", "query", undefined, "FORBIDDEN");
await call(b, "serviceRequests.setProviderHealthAccess", "mutation", { requestId, granted: true }, "PRECONDITION_FAILED");
await call(p, "serviceRequests.setProviderHealthAccess", "mutation", { requestId, granted: true }, "FORBIDDEN");
await call(a, "serviceRequests.setProviderHealthAccess", "mutation", { requestId, granted: true });
const shared = await call(p, "providers.healthRecords", "query", { requestId });
ok("only the assigned provider receives A's record after consent", shared.data.some(row => row.id === record.id));
await call(p2, "providers.healthRecords", "query", { requestId }, "FORBIDDEN");
await call(p, "animals.healthRecords", "query", { animalId }, "FORBIDDEN");
await call(p, "animals.addHealthRecord", "mutation", {
  animalId, recordType: "visit", title: "TEST ONLY provider write", recordedAt: "2025-01-04",
}, "FORBIDDEN");
await call(a, "serviceRequests.setProviderHealthAccess", "mutation", { requestId, granted: false });
await call(p, "providers.healthRecords", "query", { requestId }, "FORBIDDEN");
await call(admin, "animals.healthRecords", "query", { animalId }, "PRECONDITION_FAILED");

const expiredToken = tokens[b];
await isolatedDb.execute("UPDATE user_sessions SET expiresAt = DATE_SUB(NOW(), INTERVAL 1 SECOND) WHERE tokenHash = ?", [tokenDigest(expiredToken)]);
await expectCookieUnauthorized(expiredToken, "accounts.mine", "expired session is rejected");

const provider2Token = tokens[p2];
await call(p2, "auth.logout", "mutation", undefined);
await expectCookieUnauthorized(provider2Token, "providers.dashboard", "logout prevents reuse of a revoked session");

const secondAToken = await makeSession(a, await newPreviewToken(a));
const firstAToken = tokens[a];
const logoutAll = await call(a, "auth.logoutAll", "mutation", undefined);
ok("revoke-all reports successful server-side invalidation", logoutAll.data.success === true);
await expectCookieUnauthorized(firstAToken, "animals.list", "revoke-all invalidates the current session");
await expectCookieUnauthorized(secondAToken, "animals.list", "revoke-all invalidates other sessions for the same user");
await expectPreviewReplay(previewTokens[a], "a consumed Preview JWT remains non-replayable after logout-all");

let receivedRateLimit = false;
for (let index = 0; index < 14; index++) {
  const attempt = await exchangePreviewToken(await newPreviewToken(a));
  if (attempt.response.status === 429) {
    receivedRateLimit = true;
    break;
  }
  assert.equal(attempt.response.status, 200, `valid exchange ${index + 1} was unexpectedly blocked`);
}
assert.equal(receivedRateLimit, true, "auth endpoint must return 429 when its shared quota is exceeded");
ok("repeated valid Preview exchanges are throttled with HTTP 429", receivedRateLimit);

await isolatedDb.end();
console.log("HTTP security audit completed: all assertions passed; all records/users are TEST ONLY in the isolated database.");
