import { OAUTH_STATE_COOKIE_FALLBACK, OAUTH_STATE_COOKIE_NAME } from "@shared/const";

function safeRelativeReturnPath(raw?: string): string {
  if (!raw || typeof raw !== "string") return "/";
  const trimmed = raw.trim();
  if (!trimmed.startsWith("/") || trimmed.startsWith("//") || trimmed.includes("\\")) return "/";
  try {
    const parsed = new URL(trimmed, window.location.origin);
    if (parsed.origin !== window.location.origin) return "/";
    return `${parsed.pathname}${parsed.search}${parsed.hash}`;
  } catch {
    return "/";
  }
}

function generateNonce(): string {
  const bytes = new Uint8Array(24);
  crypto.getRandomValues(bytes);
  return btoa(String.fromCharCode(...bytes))
    .replaceAll("+", "-")
    .replaceAll("/", "_")
    .replaceAll("=", "");
}

function toBase64Url(input: string): string {
  const utf8 = new TextEncoder().encode(input);
  let binary = "";
  for (const byte of utf8) binary += String.fromCharCode(byte);
  return btoa(binary).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "");
}

/**
 * Starts login with your configured independent OAuth portal using a random state nonce
 * stored in a Secure SameSite=Lax cookie (__Host- prefixed over HTTPS) and a safe relative return path.
 */
export function startLogin(returnPath?: string): void {
  const config = window.__VETLINK_CONFIG__;
  if (!config?.oauthPortalUrl || !config.appId) {
    throw new Error("OAuth configuration is unavailable.");
  }

  const safePath = safeRelativeReturnPath(returnPath ?? window.location.pathname + window.location.search);
  const state = toBase64Url(JSON.stringify({ nonce: generateNonce(), returnPath: safePath }));
  const isHttps = window.location.protocol === "https:";
  const cookieName = isHttps ? OAUTH_STATE_COOKIE_NAME : OAUTH_STATE_COOKIE_FALLBACK;
  const secureFlag = isHttps ? "; Secure" : "";
  document.cookie = `${cookieName}=${state}; Path=/; SameSite=Lax; Max-Age=600${secureFlag}`;

  const redirectUri = `${window.location.origin}/api/oauth/callback`;
  const portalBase = new URL(config.oauthPortalUrl);
  if (
    (portalBase.protocol !== "https:" && portalBase.protocol !== "http:") ||
    portalBase.username ||
    portalBase.password
  ) {
    throw new Error("OAuth portal URL is invalid.");
  }
  const url = new URL("/authorize", portalBase);
  url.searchParams.set("client_id", config.appId);
  url.searchParams.set("redirect_uri", redirectUri);
  url.searchParams.set("state", state);
  url.searchParams.set("response_type", "code");
  window.location.assign(url.toString());
}
