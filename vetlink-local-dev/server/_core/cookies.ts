import { parse as parseCookieHeader } from "cookie";
import type { Request, Response } from "express";
import { COOKIE_NAME, OAUTH_STATE_COOKIE_FALLBACK, OAUTH_STATE_COOKIE_NAME } from "@shared/const";

export function readCookie(req: Request, name: string): string | undefined {
  const raw = req.headers.cookie;
  if (!raw) return undefined;
  const parsed = parseCookieHeader(raw);
  return parsed[name];
}

export function readSessionCookie(req: Request): string | undefined {
  return readCookie(req, COOKIE_NAME);
}

/**
 * CA-01 / F-03: Sets the opaque VetLink session strictly as an HttpOnly cookie.
 * Never returns the token to JavaScript.
 */
export function setSessionCookie(res: Response, token: string, expiresAt: Date): void {
  const maxAgeSeconds = Math.max(0, Math.floor((expiresAt.getTime() - Date.now()) / 1000));
  const serialized = [
    `${COOKIE_NAME}=${encodeURIComponent(token)}`,
    "HttpOnly",
    "Secure",
    "SameSite=None",
    "Path=/",
    `Max-Age=${maxAgeSeconds}`,
    `Expires=${expiresAt.toUTCString()}`,
  ].join("; ");
  res.append("Set-Cookie", serialized);
}

export function clearSessionCookie(res: Response): void {
  const serialized = [
    `${COOKIE_NAME}=`,
    "HttpOnly",
    "Secure",
    "SameSite=None",
    "Path=/",
    "Max-Age=0",
    "Expires=Thu, 01 Jan 1970 00:00:00 GMT",
  ].join("; ");
  res.append("Set-Cookie", serialized);
}

export function readOAuthStateCookie(req: Request): string | undefined {
  return readCookie(req, OAUTH_STATE_COOKIE_NAME) ?? readCookie(req, OAUTH_STATE_COOKIE_FALLBACK);
}

export function clearOAuthStateCookies(res: Response): void {
  for (const name of [OAUTH_STATE_COOKIE_NAME, OAUTH_STATE_COOKIE_FALLBACK]) {
    res.append(
      "Set-Cookie",
      `${name}=; HttpOnly; Secure; SameSite=Lax; Path=/; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT`,
    );
  }
}
