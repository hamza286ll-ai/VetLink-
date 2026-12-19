import net from "node:net";

const BLOCKED_EXACT_HOSTS = new Set([
  "localhost",
  "metadata.google.internal",
  "metadata.goog",
  "metadata",
]);

function normalizeHostname(raw: string): string {
  const trimmed = raw.trim().toLowerCase();
  if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
    return trimmed.slice(1, -1);
  }
  return trimmed.endsWith(".") ? trimmed.slice(0, -1) : trimmed;
}

function isDisallowedIpv4(ip: string): boolean {
  const parts = ip.split(".").map((p) => Number.parseInt(p, 10));
  if (parts.length !== 4 || parts.some((n) => !Number.isInteger(n) || n < 0 || n > 255)) {
    return true;
  }
  const [a, b] = parts;
  if (a === 0 || a === 10 || a === 127) return true;
  if (a === 100 && b !== undefined && b >= 64 && b <= 127) return true; // CGNAT 100.64.0.0/10
  if (a === 169 && b === 254) return true; // Link-local & cloud metadata 169.254.0.0/16
  if (a === 172 && b !== undefined && b >= 16 && b <= 31) return true; // Private 172.16.0.0/12
  if (a === 192 && b === 168) return true; // Private 192.168.0.0/16
  if (a !== undefined && a >= 224) return true; // Multicast & reserved
  return false;
}

function isDisallowedIpv6(ip: string): boolean {
  const lower = ip.toLowerCase();
  if (lower === "::" || lower === "::1") return true;
  if (lower.startsWith("::ffff:")) {
    const mapped = lower.slice(7);
    return net.isIPv4(mapped) ? isDisallowedIpv4(mapped) : true;
  }
  // Link-local fe80::/10, Unique-local fc00::/7, Multicast ff00::/8
  if (/^fe[89ab]/.test(lower)) return true;
  if (/^f[cd]/.test(lower)) return true;
  if (lower.startsWith("ff")) return true;
  return false;
}

export function isDisallowedHostname(rawHostname: string): boolean {
  const host = normalizeHostname(rawHostname);
  if (!host) return true;
  if (BLOCKED_EXACT_HOSTS.has(host)) return true;
  if (host.endsWith(".localhost") || host.endsWith(".local") || host.endsWith(".internal")) {
    return true;
  }
  if (net.isIPv4(host)) return isDisallowedIpv4(host);
  if (net.isIPv6(host)) return isDisallowedIpv6(host);
  return false;
}

/**
 * Validates an outbound external service base URL:
 * - Allows only http: or https: schemes (no file:, javascript:, data:, etc.)
 * - Rejects embedded credentials (user:pass@host)
 * - Blocks loopback, private, link-local, CGNAT, and cloud metadata hosts/IPs
 */
export function validateExternalServiceUrl(rawUrl: string): URL {
  const parsed = new URL(rawUrl);
  if (parsed.protocol !== "https:" && parsed.protocol !== "http:") {
    throw new Error("Unsupported external service protocol");
  }
  if (parsed.username || parsed.password) {
    throw new Error("Credentials are not permitted in service URL");
  }
  if (isDisallowedHostname(parsed.hostname)) {
    throw new Error("External service host is not permitted");
  }
  return parsed;
}

/**
 * Validates that a returned download/redirect URL uses only https: or http: schemes
 * and does not carry embedded credentials.
 */
export function sanitizeHttpUrl(rawUrl: string): string | null {
  try {
    const parsed = new URL(rawUrl);
    if (parsed.protocol !== "https:" && parsed.protocol !== "http:") return null;
    if (parsed.username || parsed.password) return null;
    if (isDisallowedHostname(parsed.hostname)) return null;
    return parsed.toString();
  } catch {
    return null;
  }
}
