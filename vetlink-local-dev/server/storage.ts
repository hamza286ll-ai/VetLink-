import { getStorageSignedUrl } from "./_core/storageProxy";

export async function resolveStorageUrl(key: string): Promise<string | null> {
  return getStorageSignedUrl(key);
}
