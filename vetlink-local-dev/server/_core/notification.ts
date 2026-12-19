import { ENV } from "./env";
import { validateExternalServiceUrl } from "./urlSafety";

const UPSTREAM_TIMEOUT_MS = 10_000;

/**
 * Sends owner notifications to your configured independent notification gateway.
 * Logs only bounded HTTP status or generic error codes (never bodies, credentials, or PII).
 */
export async function notifyOwner(payload: { title: string; content: string }): Promise<boolean> {
  if (!ENV.serviceApiUrl || !ENV.serviceApiKey) {
    return false;
  }

  try {
    const base = validateExternalServiceUrl(ENV.serviceApiUrl);
    const endpoint = new URL("/v1/notifications/send", base);
    const response = await fetch(endpoint, {
      method: "POST",
      redirect: "error",
      signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS),
      headers: {
        Authorization: `Bearer ${ENV.serviceApiKey}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        title: payload.title.slice(0, 120),
        content: payload.content.slice(0, 2000),
      }),
    });

    if (!response.ok) {
      console.warn(`[Notification] Upstream rejected request (HTTP ${response.status})`);
      return false;
    }
    return true;
  } catch {
    console.warn("[Notification] Upstream request failed (network_error)");
    return false;
  }
}
