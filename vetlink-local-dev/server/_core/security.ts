import { createHash } from "node:crypto";
import net from "node:net";
import type { NextFunction, Request, Response } from "express";
import { sql } from "drizzle-orm";
import { CSRF_HEADER_NAME } from "@shared/const";
import { ENV } from "./env";
import { getDb } from "../db";

function normalizeIp(ip: string): string {
  return ip.startsWith("::ffff:") ? ip.slice(7) : ip;
}

function ipv4ToInt(ip: string): number | null {
  const parts = ip.split(".");
  if (parts.length !== 4) return null;
  let value = 0;
  for (const part of parts) {
    if (!/^\d+$/.test(part)) return null;
    const num = Number(part);
    if (num < 0 || num > 255) return null;
    value = ((value << 8) | num) >>> 0;
  }
  return value;
}

export function isIpInCidrList(rawIp: string | undefined, cidrs: string[]): boolean {
  if (!rawIp || cidrs.length === 0) return false;
  const ip = normalizeIp(rawIp.trim());

  for (const entry of cidrs) {
    const [baseRaw, prefixRaw] = entry.split("/");
    if (!baseRaw) continue;
    const base = normalizeIp(baseRaw.trim());

    if (!prefixRaw) {
      if (ip === base) return true;
      continue;
    }

    if (net.isIPv4(ip) && net.isIPv4(base)) {
      const prefix = Number.parseInt(prefixRaw, 10);
      if (!Number.isInteger(prefix) || prefix < 0 || prefix > 32) continue;
      const ipInt = ipv4ToInt(ip);
      const baseInt = ipv4ToInt(base);
      if (ipInt === null || baseInt === null) continue;
      const mask = prefix === 0 ? 0 : (0xffffffff << (32 - prefix)) >>> 0;
      if ((ipInt & mask) === (baseInt & mask)) return true;
    } else if (ip === base && prefixRaw === "128") {
      return true;
    }
  }
  return false;
}

/**
 * PA-03: Determines canonical request origin while trusting X-Forwarded-* headers
 * ONLY when the immediate TCP peer is explicitly listed in VETLINK_TRUST_PROXY_CIDRS.
 */
export function resolveCanonicalOrigin(req: Request, trustProxyCidrs = ENV.trustProxyCidrs): string | null {
  const peerIp = req.socket.remoteAddress;
  const trustedProxy = isIpInCidrList(peerIp, trustProxyCidrs);

  const rawHost = trustedProxy
    ? (String(req.headers["x-forwarded-host"] ?? "").split(",")[0]?.trim() || req.headers.host)
    : req.headers.host;

  if (!rawHost || typeof rawHost !== "string") return null;
  const host = rawHost.trim();
  if (!host || /[@/\\?#\s\u0000-\u001f\u007f]/.test(host)) return null;

  const rawProto = trustedProxy
    ? (String(req.headers["x-forwarded-proto"] ?? "").split(",")[0]?.trim().toLowerCase() || (req.secure ? "https" : "http"))
    : (req.secure ? "https" : "http");

  const proto = rawProto === "https" ? "https" : "http";
  try {
    const parsed = new URL(`${proto}://${host}`);
    if (parsed.username || parsed.password) return null;
    return parsed.origin;
  } catch {
    return null;
  }
}

export function isExactOriginMatch(originHeader: string | undefined, expectedOrigin: string | null): boolean {
  if (!originHeader || !expectedOrigin) return false;
  if (originHeader === "null") return false;
  try {
    const parsed = new URL(originHeader);
    if (parsed.protocol !== "http:" && parsed.protocol !== "https:") return false;
    return parsed.origin === expectedOrigin && originHeader === parsed.origin;
  } catch {
    return false;
  }
}

/**
 * PA-01: Application-level security headers and CSP.
 */
export function securityHeadersMiddleware(req: Request, res: Response, next: NextFunction): void {
  const scriptSrc = ENV.isProduction
    ? "script-src 'self'"
    : "script-src 'self' 'unsafe-inline'";

  const csp = [
    "default-src 'self'",
    scriptSrc,
    "style-src 'self' 'unsafe-inline'",
    "img-src 'self' data: https:",
    "font-src 'self' data:",
    "connect-src 'self'",
    "object-src 'none'",
    "base-uri 'self'",
    "form-action 'self'",
    "frame-ancestors 'self'",
  ].join("; ");

  res.setHeader("Content-Security-Policy", csp);
  res.setHeader("X-Content-Type-Options", "nosniff");
  res.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
  res.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=(), payment=()");

  const trustedProxy = isIpInCidrList(req.socket.remoteAddress, ENV.trustProxyCidrs);
  const proto = trustedProxy
    ? String(req.headers["x-forwarded-proto"] ?? "").split(",")[0]?.trim().toLowerCase()
    : req.secure
      ? "https"
      : "http";
  if (ENV.isProduction && proto === "https") {
    res.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
  }

  next();
}

/**
 * PI-01: Strict same-origin policy — rejects cross-origin preflights without ACAO.
 */
export function sameOriginCorsGuard(req: Request, res: Response, next: NextFunction): void {
  const origin = typeof req.headers.origin === "string" ? req.headers.origin : undefined;
  if (req.method === "OPTIONS") {
    const canonical = resolveCanonicalOrigin(req);
    if (!origin || !isExactOriginMatch(origin, canonical)) {
      res.status(403).json({ error: "Cross-origin preflight rejected" });
      return;
    }
    res.status(204).end();
    return;
  }
  next();
}

/**
 * PA-03: Strict CSRF gate for state-changing API requests.
 */
export function csrfProtectionMiddleware(req: Request, res: Response, next: NextFunction): void {
  const method = req.method.toUpperCase();
  if (method === "GET" || method === "HEAD" || method === "OPTIONS") {
    next();
    return;
  }
  const origin = typeof req.headers.origin === "string" ? req.headers.origin : undefined;
  const canonical = resolveCanonicalOrigin(req);
  if (!isExactOriginMatch(origin, canonical)) {
    res.status(403).json({ error: "Invalid request origin" });
    return;
  }
  const csrfHeader = req.headers[CSRF_HEADER_NAME];
  if (csrfHeader !== "1") {
    res.status(403).json({ error: "Missing CSRF header" });
    return;
  }
  next();
}

function classifyRateScope(req: Request): { scope: string; max: number; windowSeconds: number } {
  const path = req.path;
  if (path.startsWith("/session/exchange") || path.startsWith("/oauth/")) {
    return { scope: "auth", max: ENV.authRateMax, windowSeconds: 60 };
  }
  if (path.startsWith("/trpc/services.search") || path.startsWith("/trpc/services.profile")) {
    return { scope: "search", max: ENV.searchRateMax, windowSeconds: 60 };
  }
  if (req.method !== "GET" && req.method !== "HEAD" && req.method !== "OPTIONS") {
    return { scope: "mutation", max: ENV.mutationRateMax, windowSeconds: 60 };
  }
  return { scope: "api", max: ENV.apiRateMax, windowSeconds: 60 };
}

function clientRateKey(req: Request, scope: string): string {
  const trustedProxy = isIpInCidrList(req.socket.remoteAddress, ENV.trustProxyCidrs);
  const peer = trustedProxy
    ? (String(req.headers["x-forwarded-for"] ?? "").split(",")[0]?.trim() || req.socket.remoteAddress || "unknown")
    : (req.socket.remoteAddress || "unknown");
  const digest = createHash("sha256").update(`${scope}:${normalizeIp(peer)}`, "utf8").digest("hex");
  return `${scope}:${digest.slice(0, 40)}`;
}

/**
 * PA-02: Durable shared rate limiting backed by TiDB `rate_limit_counters`.
 * Fails closed (HTTP 503) if database storage is unavailable or unmigrated.
 */
export async function apiRateLimitMiddleware(req: Request, res: Response, next: NextFunction): Promise<void> {
  const { scope, max, windowSeconds } = classifyRateScope(req);
  const bucketKey = clientRateKey(req, scope);

  try {
    const db = getDb();
    const decision = await db.transaction(async (tx) => {
      // Opportunistic bounded cleanup of expired counters
      await tx.execute(
        sql`DELETE FROM rate_limit_counters WHERE expiresAt < NOW() LIMIT 200`,
      );

      await tx.execute(sql`
        INSERT INTO rate_limit_counters (bucketKey, scope, hitCount, windowStart, expiresAt)
        VALUES (${bucketKey}, ${scope}, 0, NOW(), DATE_ADD(NOW(), INTERVAL ${windowSeconds} SECOND))
        ON DUPLICATE KEY UPDATE bucketKey = bucketKey
      `);

      const [rows] = (await tx.execute(sql`
        SELECT
          hitCount,
          (expiresAt <= NOW()) AS isExpired,
          GREATEST(1, TIMESTAMPDIFF(SECOND, NOW(), expiresAt)) AS retryAfter
        FROM rate_limit_counters
        WHERE bucketKey = ${bucketKey}
        FOR UPDATE
      `)) as unknown as [Array<{ hitCount: number; isExpired: number; retryAfter: number }>];

      const row = rows[0];
      if (!row) {
        throw new Error("Rate limit bucket unavailable");
      }

      if (Number(row.isExpired) === 1) {
        await tx.execute(sql`
          UPDATE rate_limit_counters
          SET hitCount = 1, windowStart = NOW(), expiresAt = DATE_ADD(NOW(), INTERVAL ${windowSeconds} SECOND)
          WHERE bucketKey = ${bucketKey}
        `);
        return { allowed: true, retryAfter: 0 };
      }

      const nextCount = Number(row.hitCount) + 1;
      if (nextCount > max) {
        return { allowed: false, retryAfter: Math.max(1, Number(row.retryAfter) || 1) };
      }

      await tx.execute(sql`
        UPDATE rate_limit_counters SET hitCount = ${nextCount} WHERE bucketKey = ${bucketKey}
      `);
      return { allowed: true, retryAfter: 0 };
    });

    if (!decision.allowed) {
      res.setHeader("Retry-After", String(decision.retryAfter));
      res.status(429).json({ error: "Too many requests" });
      return;
    }

    next();
  } catch {
    // Fail closed — never bypass security controls when storage is down
    res.status(503).json({ error: "Service temporarily unavailable" });
  }
}
