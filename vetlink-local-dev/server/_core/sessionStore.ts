import { createHash, randomBytes } from "node:crypto";
import { and, eq, isNull, sql } from "drizzle-orm";
import { userSessions } from "../../drizzle/schema";
import { getDb } from "../db";
import { ENV } from "./env";

export function generateOpaqueSessionToken(): string {
  // 32 cryptographically random bytes encoded as 43-char base64url (opaque, non-JWT)
  return randomBytes(32).toString("base64url");
}

export function hashTokenDigest(token: string): Buffer {
  return createHash("sha256").update(token, "utf8").digest();
}

export function computeSessionExpiry(now = new Date()): Date {
  return new Date(now.getTime() + ENV.sessionTtlSeconds * 1000);
}

/**
 * Creates a new opaque revocable server-side session storing only its SHA-256 digest.
 */
export async function createServerSession(userId: number): Promise<{ token: string; expiresAt: Date }> {
  const token = generateOpaqueSessionToken();
  const tokenHash = hashTokenDigest(token);
  const expiresAt = computeSessionExpiry();

  await getDb().insert(userSessions).values({
    tokenHash,
    userId,
    expiresAt,
  });

  return { token, expiresAt };
}

export async function getActiveSessionUserId(token: string): Promise<number | null> {
  if (!/^[A-Za-z0-9_-]{43}$/.test(token)) {
    return null;
  }
  const tokenHash = hashTokenDigest(token);
  const rows = await getDb()
    .select({ userId: userSessions.userId })
    .from(userSessions)
    .where(
      and(
        eq(userSessions.tokenHash, tokenHash),
        isNull(userSessions.revokedAt),
        sql`${userSessions.expiresAt} > NOW()`,
      ),
    )
    .limit(1);

  return rows[0]?.userId ?? null;
}

export async function revokeSessionByToken(token: string): Promise<boolean> {
  if (!/^[A-Za-z0-9_-]{43}$/.test(token)) return false;
  const tokenHash = hashTokenDigest(token);
  const [result] = await getDb()
    .update(userSessions)
    .set({ revokedAt: new Date() })
    .where(and(eq(userSessions.tokenHash, tokenHash), isNull(userSessions.revokedAt)));

  return Number(result.affectedRows ?? 0) > 0;
}

export async function revokeAllSessionsForUser(userId: number): Promise<void> {
  await getDb()
    .update(userSessions)
    .set({ revokedAt: new Date() })
    .where(and(eq(userSessions.userId, userId), isNull(userSessions.revokedAt)));
}
