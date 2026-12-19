import type { Request } from "express";
import { describe, expect, it } from "vitest";
import { validateSessionSecret } from "./_core/env";
import { isExactOriginMatch, isIpInCidrList, resolveCanonicalOrigin } from "./_core/security";
import { sanitizeReturnPath } from "./_core/sdk";
import { isDisallowedHostname, sanitizeHttpUrl, validateExternalServiceUrl } from "./_core/urlSafety";
import { escapeLikePattern } from "./vetlinkDb";

describe("Session secret strength", () => {
  it("rejects missing, short, repetitive, and placeholder secrets", () => {
    expect(validateSessionSecret(undefined).valid).toBe(false);
    expect(validateSessionSecret("short-secret").valid).toBe(false);
    expect(validateSessionSecret("a".repeat(64)).valid).toBe(false);
    expect(validateSessionSecret("REPLACE_WITH_64_HEX_CHARS_FROM_OPENSSL_RAND_HEX_32").valid).toBe(false);
  });

  it("accepts high-diversity >= 32-byte secrets", () => {
    const strong = "9f4c2a8e1b7d3065c8a1f2e4d9b60372a5e8c1d4f7b29036e8a4c7d1f2b50938";
    expect(validateSessionSecret(strong).valid).toBe(true);
  });
});

describe("Origin and trusted proxy CIDR checks", () => {
  it("enforces exact origin matching and rejects null/malformed/cross-origin", () => {
    expect(isExactOriginMatch("https://vetlink.local", "https://vetlink.local")).toBe(true);
    expect(isExactOriginMatch("https://attacker.invalid", "https://vetlink.local")).toBe(false);
    expect(isExactOriginMatch("null", "https://vetlink.local")).toBe(false);
    expect(isExactOriginMatch("null/evil", "https://vetlink.local")).toBe(false);
    expect(isExactOriginMatch(undefined, "https://vetlink.local")).toBe(false);
  });

  it("matches immediate peer IP strictly inside configured trusted CIDRs", () => {
    expect(isIpInCidrList("127.0.0.1", ["127.0.0.1/32"])).toBe(true);
    expect(isIpInCidrList("::ffff:127.0.0.1", ["127.0.0.0/8"])).toBe(true);
    expect(isIpInCidrList("10.0.0.5", ["127.0.0.1/32"])).toBe(false);
    expect(isIpInCidrList("127.0.0.1", [])).toBe(false);
  });

  it("rejects Host headers with userinfo, slashes, or whitespace", () => {
    const makeReq = (host: string) =>
      ({ headers: { host }, socket: { remoteAddress: "203.0.113.10" }, secure: true }) as unknown as Request;
    expect(resolveCanonicalOrigin(makeReq("vetlink.example"), [])).toBe("https://vetlink.example");
    expect(resolveCanonicalOrigin(makeReq("evil.example@vetlink.example"), [])).toBeNull();
    expect(resolveCanonicalOrigin(makeReq("vetlink.example/path"), [])).toBeNull();
    expect(resolveCanonicalOrigin(makeReq("vetlink.example\\evil"), [])).toBeNull();
  });
});

describe("LIKE wildcard escaping & safe OAuth return path", () => {
  it("escapes backslash, percent, and underscore characters", () => {
    expect(escapeLikePattern("100%_test\\x")).toBe("100\\%\\_test\\\\x");
  });

  it("blocks open redirects and allows same-origin relative paths", () => {
    expect(sanitizeReturnPath("/dashboard?tab=1")).toBe("/dashboard?tab=1");
    expect(sanitizeReturnPath("//attacker.invalid/phish")).toBe("/");
    expect(sanitizeReturnPath("https://attacker.invalid/phish")).toBe("/");
    expect(sanitizeReturnPath("javascript:alert(1)")).toBe("/");
    expect(sanitizeReturnPath("/\\attacker.invalid")).toBe("/");
  });
});

describe("Outbound URL safety & internal-host blocking", () => {
  it("blocks loopback, private, link-local, metadata, IPv6, and unsafe schemes", () => {
    expect(isDisallowedHostname("127.0.0.1")).toBe(true);
    expect(isDisallowedHostname("0.0.0.0")).toBe(true);
    expect(isDisallowedHostname("169.254.169.254")).toBe(true);
    expect(isDisallowedHostname("169.254.170.2")).toBe(true);
    expect(isDisallowedHostname("100.64.0.1")).toBe(true);
    expect(isDisallowedHostname("::1")).toBe(true);
    expect(isDisallowedHostname("::ffff:127.0.0.1")).toBe(true);
    expect(isDisallowedHostname("fe80::1")).toBe(true);
    expect(isDisallowedHostname("fc00::1")).toBe(true);
    expect(isDisallowedHostname("metadata.google.internal")).toBe(true);
    expect(isDisallowedHostname("api.example.com")).toBe(false);

    expect(() => validateExternalServiceUrl("http://169.254.169.254/latest/meta-data/")).toThrow();
    expect(() => validateExternalServiceUrl("file:///etc/passwd")).toThrow();
    expect(() => validateExternalServiceUrl("https://user:pass@api.example.com")).toThrow();
    expect(validateExternalServiceUrl("https://api.example.com").origin).toBe("https://api.example.com");

    expect(sanitizeHttpUrl("javascript:alert(1)")).toBeNull();
    expect(sanitizeHttpUrl("data:text/html,<script>alert(1)</script>")).toBeNull();
    expect(sanitizeHttpUrl("http://127.0.0.1/secret")).toBeNull();
    expect(sanitizeHttpUrl("https://cdn.example.com/file.pdf")).toBe("https://cdn.example.com/file.pdf");
  });
});
