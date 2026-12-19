import { createHash, timingSafeEqual } from "node:crypto";
import type { Express, Request, Response } from "express";
import { clearOAuthStateCookies, readOAuthStateCookie, setSessionCookie } from "./cookies";
import { ENV } from "./env";
import { exchangeOAuthCode, sanitizeReturnPath, upsertAuthenticatedUser } from "./sdk";
import { createServerSession } from "./sessionStore";

function safeStringEqual(a: string, b: string): boolean {
  const hashA = createHash("sha256").update(a, "utf8").digest();
  const hashB = createHash("sha256").update(b, "utf8").digest();
  return timingSafeEqual(hashA, hashB);
}

/**
 * Registers independent cookie-only OAuth callback route.
 * Never returns opaque VetLink session tokens in JSON responses.
 */
export function registerOAuthRoutes(app: Express): void {
  app.get("/api/oauth/callback", async (req: Request, res: Response) => {
    res.setHeader("Cache-Control", "no-store");

    if (!ENV.oauthApiUrl || !ENV.appId) {
      res.status(501).json({ error: "OAuth provider is not configured" });
      return;
    }

    const code = typeof req.query.code === "string" ? req.query.code : "";
    const state = typeof req.query.state === "string" ? req.query.state : "";
    const expectedState = readOAuthStateCookie(req);
    clearOAuthStateCookies(res);

    if (!code || !state || !expectedState || !safeStringEqual(state, expectedState)) {
      res.status(403).json({ error: "Invalid OAuth state" });
      return;
    }

    let returnPath = "/";
    try {
      const decoded = JSON.parse(Buffer.from(state, "base64url").toString("utf8")) as {
        returnPath?: unknown;
      };
      if (typeof decoded.returnPath === "string") {
        returnPath = sanitizeReturnPath(decoded.returnPath);
      }
    } catch {
      returnPath = "/";
    }

    try {
      const identity = await exchangeOAuthCode(code);
      const user = await upsertAuthenticatedUser(identity);
      const { token, expiresAt } = await createServerSession(user.id);
      setSessionCookie(res, token, expiresAt);
      res.redirect(302, returnPath);
    } catch {
      res.status(502).json({ error: "Authentication callback failed" });
    }
  });
}
