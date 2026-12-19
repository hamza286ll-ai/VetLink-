import "dotenv/config";
import fs from "node:fs";
import path from "node:path";
import express, { type NextFunction, type Request, type Response } from "express";
import { createExpressMiddleware } from "@trpc/server/adapters/express";
import { sql } from "drizzle-orm";
import { createContext } from "./context";
import { assertSessionSecret, ENV } from "./env";
import { registerOAuthRoutes } from "./oauth";
import {
  apiRateLimitMiddleware,
  csrfProtectionMiddleware,
  sameOriginCorsGuard,
  securityHeadersMiddleware,
} from "./security";
import { appRouter } from "../routers";
import { getDb } from "../db";

async function startServer() {
  // Fail fast on missing/weak session secret before accepting traffic
  assertSessionSecret(ENV.sessionSecret);

  const app = express();
  app.disable("x-powered-by");

  // Security headers & CSP on all responses
  app.use(securityHeadersMiddleware);

  // Reject cross-origin preflights without ACAO
  app.use("/api", sameOriginCorsGuard);

  // Origin + custom header CSRF protection for state-changing API requests
  app.use("/api", csrfProtectionMiddleware);

  // Durable TiDB-backed rate limiting (fail closed with HTTP 503 if DB unreachable)
  app.use("/api", apiRateLimitMiddleware);

  // Bounded body parsers (defaults: 256 KiB JSON / 32 KiB URL-encoded)
  app.use(express.json({ limit: ENV.jsonBodyLimit }));
  app.use(express.urlencoded({ extended: false, limit: ENV.urlencodedBodyLimit }));

  // Sanitized body-parser error handling
  app.use((err: { type?: string; status?: number }, _req: Request, res: Response, next: NextFunction) => {
    if (err && (err.type === "entity.too.large" || err.status === 413)) {
      res.status(413).json({ error: "Request body too large" });
      return;
    }
    if (err && err.status === 400) {
      res.status(400).json({ error: "Invalid request body" });
      return;
    }
    next(err);
  });

  // Public non-secret VetLink browser runtime config only
  app.get("/api/config.js", (_req: Request, res: Response) => {
    const publicConfig = {
      appId: ENV.appId || undefined,
      oauthPortalUrl: ENV.oauthPortalUrl || undefined,
    };
    const serialized = JSON.stringify(publicConfig)
      .replaceAll("<", "\\u003c")
      .replaceAll(">", "\\u003e")
      .replaceAll("&", "\\u0026")
      .replaceAll("\u2028", "\\u2028")
      .replaceAll("\u2029", "\\u2029");
    res.setHeader("Content-Type", "application/javascript; charset=utf-8");
    res.setHeader("Cache-Control", "no-store");
    res.send(`window.__VETLINK_CONFIG__ = ${serialized};`);
  });

  // Health endpoint verifies DB connectivity
  app.get("/api/health", async (_req: Request, res: Response) => {
    try {
      await getDb().execute(sql`SELECT 1`);
      res.status(200).json({ status: "ok" });
    } catch {
      res.status(503).json({ status: "unavailable" });
    }
  });

  // Independent OAuth callback
  registerOAuthRoutes(app);

  // tRPC API router
  app.use(
    "/api/trpc",
    createExpressMiddleware({
      router: appRouter,
      createContext,
    }),
  );

  // Frontend serving: Vite middleware in development, built static bundle in production
  if (!ENV.isProduction) {
    const { createServer: createViteServer } = await import("vite");
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: "spa",
    });
    app.use(vite.middlewares);
  } else {
    const publicDir = path.resolve(process.cwd(), "dist/public");
    if (fs.existsSync(publicDir)) {
      const indexPath = path.resolve(publicDir, "index.html");
      app.use(express.static(publicDir, { index: false }));
      app.get("*", (req: Request, res: Response, next: NextFunction) => {
        if (req.path.startsWith("/api/")) {
          next();
          return;
        }
        if (!indexPath.startsWith(publicDir + path.sep)) {
          res.status(403).end();
          return;
        }
        res.sendFile(indexPath);
      });
    }
  }

  // Fallback sanitized error handler — never leaks stack traces or secrets
  app.use((_err: unknown, _req: Request, res: Response, _next: NextFunction) => {
    res.status(500).json({ error: "Internal server error" });
  });

  app.listen(ENV.port, "0.0.0.0", () => {
    console.log(`[VetLink] Server listening on port ${ENV.port} (${ENV.nodeEnv})`);
  });
}

startServer().catch((error: unknown) => {
  const message = error instanceof Error ? error.message : "Startup failed";
  console.error(`[VetLink] Fatal startup error: ${message}`);
  process.exit(1);
});
