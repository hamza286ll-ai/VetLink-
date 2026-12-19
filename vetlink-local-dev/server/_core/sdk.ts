import type { Request } from "express";
import { eq } from "drizzle-orm";
import type { AuthUserDto } from "@shared/types";
import { users } from "../../drizzle/schema";
import { getDb } from "../db";
import { readSessionCookie } from "./cookies";
import { ENV } from "./env";
import { getActiveSessionUserId } from "./sessionStore";
import { validateExternalServiceUrl } from "./urlSafety";

/**
 * Validates that an OAuth post-login redirect path is strictly a safe relative path.
 * Blocks protocol-relative URLs (//evil.com), external schemes (javascript:, https:), and backslashes.
 */
export function sanitizeReturnPath(raw: string | undefined): string {
  if (!raw || typeof raw !== "string") return "/";
  const trimmed = raw.trim();
  if (!trimmed.startsWith("/")) return "/";
  if (trimmed.startsWith("//") || trimmed.includes("\\")) return "/";
  try {
    const parsed = new URL(trimmed, "https://vetlink.invalid");
    if (parsed.origin !== "https://vetlink.invalid") return "/";
    return `${parsed.pathname}${parsed.search}${parsed.hash}`;
  } catch {
    return "/";
  }
}

export async function upsertAuthenticatedUser(input: {
  openId: string;
  name?: string | null;
  email?: string | null;
  loginMethod?: string | null;
}): Promise<AuthUserDto> {
  const db = getDb();
  const isConfiguredOwner = ENV.ownerOpenId.length > 0 && input.openId === ENV.ownerOpenId;

  const existing = await db
    .select({
      id: users.id,
      openId: users.openId,
      name: users.name,
      email: users.email,
      role: users.role,
      teamRole: users.teamRole,
      loginMethod: users.loginMethod,
    })
    .from(users)
    .where(eq(users.openId, input.openId))
    .limit(1);

  if (existing[0]) {
    await db
      .update(users)
      .set({
        lastSignedIn: new Date(),
        ...(input.name !== undefined ? { name: input.name } : {}),
        ...(input.email !== undefined ? { email: input.email } : {}),
        ...(input.loginMethod !== undefined ? { loginMethod: input.loginMethod } : {}),
      })
      .where(eq(users.id, existing[0].id));
    return {
      ...existing[0],
      name: input.name !== undefined ? input.name : existing[0].name,
      email: input.email !== undefined ? input.email : existing[0].email,
      loginMethod: input.loginMethod !== undefined ? input.loginMethod : existing[0].loginMethod,
    };
  }

  const [inserted] = await db.insert(users).values({
    openId: input.openId,
    name: input.name ?? null,
    email: input.email ?? null,
    loginMethod: input.loginMethod ?? null,
    role: isConfiguredOwner ? "admin" : "user",
    lastSignedIn: new Date(),
  });

  const userId = Number(inserted.insertId);
  return {
    id: userId,
    openId: input.openId,
    name: input.name ?? null,
    email: input.email ?? null,
    role: isConfiguredOwner ? "admin" : "user",
    teamRole: null,
    loginMethod: input.loginMethod ?? null,
  };
}

/**
 * Ordinary application requests authenticate EXCLUSIVELY via the
 * active opaque HttpOnly cookie session. Ordinary Authorization: Bearer tokens are rejected.
 */
export async function authenticateRequest(req: Request): Promise<{ user: AuthUserDto; sessionToken: string } | null> {
  const token = readSessionCookie(req);
  if (!token) return null;

  const userId = await getActiveSessionUserId(token);
  if (!userId) return null;

  const rows = await getDb()
    .select({
      id: users.id,
      openId: users.openId,
      name: users.name,
      email: users.email,
      role: users.role,
      teamRole: users.teamRole,
      loginMethod: users.loginMethod,
    })
    .from(users)
    .where(eq(users.id, userId))
    .limit(1);

  if (!rows[0]) return null;
  return { user: rows[0], sessionToken: token };
}

/**
 * Exchanges an OAuth authorization code with your configured independent OAuth identity provider.
 */
export async function exchangeOAuthCode(code: string): Promise<{
  openId: string;
  name: string | null;
  email: string | null;
  loginMethod: string;
}> {
  if (!ENV.oauthApiUrl || !ENV.appId) {
    throw new Error("OAuth endpoints are not configured");
  }
  const base = validateExternalServiceUrl(ENV.oauthApiUrl);
  const tokenUrl = new URL("/oauth/token", base);
  const response = await fetch(tokenUrl, {
    method: "POST",
    redirect: "error",
    signal: AbortSignal.timeout(10_000),
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      clientId: ENV.appId,
      grantType: "authorization_code",
      code,
    }),
  });
  if (!response.ok) {
    console.error(`[OAuth] Exchange failed with HTTP ${response.status}`);
    throw new Error("OAuth exchange failed");
  }
  const data = (await response.json()) as {
    openId?: unknown;
    name?: unknown;
    email?: unknown;
    loginMethod?: unknown;
  };
  if (typeof data.openId !== "string" || data.openId.length === 0 || data.openId.length > 64) {
    throw new Error("OAuth response missing valid identity");
  }
  return {
    openId: data.openId,
    name: typeof data.name === "string" ? data.name.slice(0, 200) : null,
    email: typeof data.email === "string" ? data.email.slice(0, 320) : null,
    loginMethod: typeof data.loginMethod === "string" ? data.loginMethod.slice(0, 64) : "vetlink_oauth",
  };
}
