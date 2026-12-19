import { ENV } from "./env";
import { sanitizeHttpUrl, validateExternalServiceUrl } from "./urlSafety";

const UPSTREAM_TIMEOUT_MS = 10_000;

function isValidStorageKey(key: string): boolean {
  if (!key || key.length > 512) return false;
  if (key.startsWith("/") || key.includes("..") || key.includes("\\")) return false;
  if (/[\u0000-\u001f\u007f]/.test(key)) return false;
  return true;
}

/**
 * Storage proxy helper targeting your configured independent storage API,
 * blocking redirects and internal/metadata hosts, and logging only bounded status codes.
 */
export async function getStorageSignedUrl(key: string): Promise<string | null> {
  if (!ENV.serviceApiUrl || !ENV.serviceApiKey) {
    return null;
  }
  if (ENV.storageGatewayMode !== "strict_public_only" && ENV.storageGatewayMode !== "allow_private") {
    throw new Error("Invalid storage gateway mode");
  }
  if (!isValidStorageKey(key)) {
    throw new Error("Invalid storage object key");
  }

  try {
    const base = validateExternalServiceUrl(ENV.serviceApiUrl);
    const url = new URL("/v1/storage/downloadUrl", base);
    url.searchParams.set("path", key);

    const response = await fetch(url, {
      method: "GET",
      redirect: "error",
      signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS),
      headers: {
        Authorization: `Bearer ${ENV.serviceApiKey}`,
      },
    });

    if (!response.ok) {
      console.warn(`[StorageProxy] Upstream request failed (HTTP ${response.status})`);
      return null;
    }

    const body = (await response.json()) as { url?: unknown };
    if (typeof body.url !== "string") return null;
    return sanitizeHttpUrl(body.url);
  } catch {
    console.warn("[StorageProxy] Upstream request failed (network_error)");
    return null;
  }
}
