const MIN_SESSION_TTL_SECONDS = 300; // 5 minutes
const MAX_SESSION_TTL_SECONDS = 2_592_000; // 30 days
const DEFAULT_SESSION_TTL_SECONDS = 43_200; // 12 hours

const DEFAULT_JSON_BODY_LIMIT = 256 * 1024; // 256 KiB
const MAX_JSON_BODY_LIMIT = 1024 * 1024; // 1 MiB
const DEFAULT_URLENCODED_BODY_LIMIT = 32 * 1024; // 32 KiB
const MAX_URLENCODED_BODY_LIMIT = 128 * 1024; // 128 KiB

function parsePositiveInt(raw: string | undefined, fallback: number, min: number, max: number): number {
  if (!raw) return fallback;
  const parsed = Number.parseInt(raw, 10);
  if (!Number.isFinite(parsed) || parsed < min) return fallback;
  return Math.min(parsed, max);
}

/**
 * Validates session secret strength without ever echoing the value.
 * Requires >= 32 UTF-8 bytes and >= 16 distinct byte values and rejects trivial placeholders.
 */
export function validateSessionSecret(secret: string | undefined): { valid: boolean; reason?: string } {
  if (!secret || secret.trim().length === 0) {
    return { valid: false, reason: "VETLINK_SESSION_SECRET is missing." };
  }
  const bytes = Buffer.from(secret, "utf8");
  if (bytes.length < 32) {
    return { valid: false, reason: "VETLINK_SESSION_SECRET does not meet minimum length requirements." };
  }
  const distinct = new Set<number>(bytes);
  if (distinct.size < 16) {
    return { valid: false, reason: "VETLINK_SESSION_SECRET does not meet minimum diversity requirements." };
  }
  const lower = secret.toLowerCase();
  if (lower.includes("replace_with") || lower.includes("change_me") || lower.includes("example")) {
    return { valid: false, reason: "VETLINK_SESSION_SECRET contains an unreplaced placeholder." };
  }
  return { valid: true };
}

export function assertSessionSecret(secret: string | undefined = process.env.VETLINK_SESSION_SECRET): string {
  const check = validateSessionSecret(secret);
  if (!check.valid || !secret) {
    throw new Error(check.reason ?? "Invalid session secret configuration.");
  }
  return secret;
}

export const ENV = {
  nodeEnv: process.env.NODE_ENV ?? "development",
  isProduction: process.env.NODE_ENV === "production",
  port: parsePositiveInt(process.env.PORT, 3000, 1, 65535),
  databaseUrl: process.env.DATABASE_URL ?? "",
  sessionSecret: process.env.VETLINK_SESSION_SECRET ?? "",
  appId: process.env.VETLINK_APP_ID ?? "",
  oauthApiUrl: process.env.VETLINK_OAUTH_API_URL ?? "",
  oauthPortalUrl: process.env.VETLINK_OAUTH_PORTAL_URL ?? "",
  serviceApiUrl: process.env.VETLINK_API_URL ?? "",
  serviceApiKey: process.env.VETLINK_API_KEY ?? "",
  ownerOpenId: process.env.OWNER_OPEN_ID ?? "",
  storageGatewayMode: process.env.VETLINK_STORAGE_GATEWAY_MODE ?? "strict_public_only",
  sessionTtlSeconds: parsePositiveInt(
    process.env.VETLINK_SESSION_TTL_SECONDS,
    DEFAULT_SESSION_TTL_SECONDS,
    MIN_SESSION_TTL_SECONDS,
    MAX_SESSION_TTL_SECONDS,
  ),
  trustProxyCidrs: (process.env.VETLINK_TRUST_PROXY_CIDRS ?? "")
    .split(",")
    .map((entry) => entry.trim())
    .filter(Boolean),
  jsonBodyLimit: parsePositiveInt(
    process.env.VETLINK_JSON_BODY_LIMIT,
    DEFAULT_JSON_BODY_LIMIT,
    1024,
    MAX_JSON_BODY_LIMIT,
  ),
  urlencodedBodyLimit: parsePositiveInt(
    process.env.VETLINK_URLENCODED_BODY_LIMIT,
    DEFAULT_URLENCODED_BODY_LIMIT,
    1024,
    MAX_URLENCODED_BODY_LIMIT,
  ),
  authRateMax: parsePositiveInt(process.env.VETLINK_AUTH_RATE_MAX, 12, 1, 1000),
  searchRateMax: parsePositiveInt(process.env.VETLINK_SEARCH_RATE_MAX, 60, 1, 5000),
  mutationRateMax: parsePositiveInt(process.env.VETLINK_MUTATION_RATE_MAX, 120, 1, 5000),
  apiRateMax: parsePositiveInt(process.env.VETLINK_API_RATE_MAX, 300, 1, 10000),
};
