import type { Request, Response } from "express";
import type { AuthUserDto } from "@shared/types";
import { authenticateRequest } from "./sdk";

export interface TrpcContext {
  req: Request;
  res: Response;
  user: AuthUserDto | null;
  sessionToken: string | null;
}

export async function createContext({
  req,
  res,
}: {
  req: Request;
  res: Response;
}): Promise<TrpcContext> {
  let auth: { user: AuthUserDto; sessionToken: string } | null = null;
  try {
    auth = await authenticateRequest(req);
  } catch {
    auth = null;
  }

  return {
    req,
    res,
    user: auth?.user ?? null,
    sessionToken: auth?.sessionToken ?? null,
  };
}
