export const COOKIE_NAME = "vetlink_session";
export const OAUTH_STATE_COOKIE_NAME = "__Host-vetlink_oauth_state";
export const OAUTH_STATE_COOKIE_FALLBACK = "vetlink_oauth_state";

export const CSRF_HEADER_NAME = "x-vetlink-csrf";

export const UNAUTHED_ERR_MSG = "Please login (10001)";
export const NOT_ADMIN_ERR_MSG = "You do not have required permission (10002)";

export const SERVICE_CATEGORIES = [
  "doctors",
  "pharmacies",
  "labs",
  "clinics",
  "home-visits",
  "livestock",
] as const;

export const ANIMAL_SCOPES = ["pets", "livestock", "both"] as const;
export const ANIMAL_TYPES = ["pet", "livestock"] as const;
export const ANIMAL_SEXES = ["female", "male", "unknown"] as const;
export const HEALTH_RECORD_TYPES = ["vaccination", "treatment", "visit"] as const;
export const REQUEST_STATUSES = [
  "requested",
  "accepted",
  "declined",
  "completed",
  "cancelled",
] as const;
export const VERIFICATION_STATUSES = ["pending", "verified", "rejected"] as const;
export const ACCOUNT_TYPES = ["owner", "provider"] as const;
