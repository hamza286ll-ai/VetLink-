export interface VetLinkPublicConfig {
  appId?: string;
  oauthPortalUrl?: string;
}

declare global {
  interface Window {
    __VETLINK_CONFIG__?: VetLinkPublicConfig;
  }
}
