# syntax=docker/dockerfile:1.7
# Production multi-stage Dockerfile for VetLink
# Fixes pnpm mismatch from original Dockerfile (10.18.0 -> 10.34.5 to match package.json)

FROM node:22-bookworm-slim AS base
ENV COREPACK_ENABLE_STRICT=1 \
    PNPM_HOME="/pnpm" \
    PATH="/pnpm:$PATH"
WORKDIR /app
RUN corepack enable && corepack prepare pnpm@10.34.5 --activate

# --- Dependencies & Build Stage ---
FROM base AS builder
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
COPY patches ./patches
RUN CI=1 pnpm install --frozen-lockfile
COPY . .
RUN pnpm build

# --- Production Dependencies Stage ---
FROM base AS prod-deps
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
COPY patches ./patches
RUN CI=1 pnpm install --prod --frozen-lockfile

# --- Minimal Production Runtime Stage ---
FROM node:22-bookworm-slim AS runtime
WORKDIR /app
ENV NODE_ENV=production \
    PORT=3000

COPY --from=prod-deps --chown=node:node /app/node_modules ./node_modules
COPY --from=builder --chown=node:node /app/package.json ./package.json
COPY --from=builder --chown=node:node /app/dist ./dist
COPY --from=builder --chown=node:node /app/drizzle ./drizzle

USER node
EXPOSE 3000

HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
  CMD node -e "fetch('http://127.0.0.1:' + (process.env.PORT || 3000) + '/api/health').then((r) => process.exit(r.ok ? 0 : 1)).catch(() => process.exit(1))"

CMD ["node", "dist/index.js"]
