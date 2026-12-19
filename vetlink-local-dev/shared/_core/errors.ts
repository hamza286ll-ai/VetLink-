export class AppHttpError extends Error {
  public readonly statusCode: number;

  constructor(statusCode: number, message: string) {
    super(message);
    this.name = "AppHttpError";
    this.statusCode = statusCode;
  }
}

export function isDuplicateEntryError(error: unknown): boolean {
  if (!error || typeof error !== "object") return false;
  const record = error as { code?: unknown; errno?: unknown; cause?: unknown };
  if (record.code === "ER_DUP_ENTRY" || record.errno === 1062) return true;
  if (record.cause && record.cause !== error) return isDuplicateEntryError(record.cause);
  return false;
}
