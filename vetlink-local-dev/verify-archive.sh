#!/usr/bin/env bash
# =============================================================================
# VetLink — Read-Only Archive & Environment Verification Script
# =============================================================================
# يفحص هذا السكربت اكتمال ملفات المشروع المستخرج وتوافق إصدار Node.js و pnpm
# ومطابقة Dockerfile مع package.json، ويطبع بصمات SHA-256 دون تعديل أي ملف.
# =============================================================================
set -u

MISSING=0
WARNINGS=0

echo "=== 1) فحص إصدارات الأدوات المحلية ==="
if command -v node >/dev/null 2>&1; then
  NODE_VER="$(node -v)"
  echo "  [OK] Node.js: ${NODE_VER}"
  if ! printf '%s\n' "${NODE_VER}" | grep -qE '^v22\.'; then
    echo "  [WARN] يوصى باستخدام Node.js 22 LTS (22.12+؛ البيئة الموثقة: 22.23.4)."
    WARNINGS=$((WARNINGS + 1))
  fi
else
  echo "  [INFO] Node.js غير مثبت على المضيف (طبيعي إذا كنت ستشغل داخل Docker فقط)."
fi

if command -v pnpm >/dev/null 2>&1; then
  PNPM_VER="$(pnpm -v)"
  echo "  [OK] pnpm: ${PNPM_VER}"
  if [ "${PNPM_VER}" != "10.34.5" ]; then
    echo "  [WARN] الإصدار المثبّت في package.json هو pnpm@10.34.5 (الحالي: ${PNPM_VER})."
    WARNINGS=$((WARNINGS + 1))
  fi
else
  echo "  [INFO] pnpm غير مثبت على المضيف (سيُفعّل تلقائيًا داخل Docker عبر Corepack)."
fi

echo ""
echo "=== 2) التحقق من تطابق إصدار pnpm بين package.json و Dockerfile ==="
if [ -f "package.json" ]; then
  PKG_PNPM="$(grep -oE 'pnpm@[0-9]+\.[0-9]+\.[0-9]+' package.json | head -n1 || true)"
  echo "  package.json packageManager: ${PKG_PNPM:-غير موجود}"
else
  echo "  [MISSING] package.json"
  PKG_PNPM=""
  MISSING=$((MISSING + 1))
fi

for df in Dockerfile Dockerfile.dev; do
  if [ -f "${df}" ]; then
    DF_PNPM="$(grep -oE 'pnpm@[0-9]+\.[0-9]+\.[0-9]+' "${df}" | head -n1 || true)"
    echo "  ${df}: ${DF_PNPM:-غير موجود}"
    if [ -n "${PKG_PNPM}" ] && [ -n "${DF_PNPM}" ] && [ "${PKG_PNPM}" != "${DF_PNPM}" ]; then
      echo "  [WARN] عدم تطابق في ${df}! المتوقع ${PKG_PNPM} لكن الموجود ${DF_PNPM}."
      WARNINGS=$((WARNINGS + 1))
    fi
  else
    echo "  [MISSING] ${df}"
    MISSING=$((MISSING + 1))
  fi
done

echo ""
echo "=== 3) فحص الملفات الأساسية المطلوبة لتشغيل VetLink ==="
REQUIRED_FILES=(
  "package.json"
  "pnpm-lock.yaml"
  "pnpm-workspace.yaml"
  "patches/wouter@3.7.1.patch"
  "tsconfig.json"
  "vite.config.ts"
  "vitest.config.ts"
  "drizzle.config.ts"
  "drizzle/schema.ts"
  "drizzle/relations.ts"
  "drizzle/meta/_journal.json"
  "drizzle/meta/0000_snapshot.json"
  "drizzle/meta/0001_snapshot.json"
  "drizzle/meta/0002_snapshot.json"
  "drizzle/meta/0003_snapshot.json"
  "drizzle/meta/0004_snapshot.json"
  "drizzle/meta/0005_snapshot.json"
  "drizzle/0000_initial_users.sql"
  "drizzle/0001_vetlink_workflows.sql"
  "drizzle/0002_owner_provider_record_access.sql"
  "drizzle/0003_revocable_sessions.sql"
  "drizzle/0004_shared_rate_limit_counters.sql"
  "drizzle/0005_health_record_owner_integrity.sql"
  "server/_core/index.ts"
  "server/db.ts"
  "server/vetlinkDb.ts"
  "server/routers.ts"
  "server/storage.ts"
  "shared/const.ts"
  "shared/types.ts"
  "client/src/const.ts"
  "client/src/platform.d.ts"
  "client/src/_core/hooks/useAuth.ts"
  "client/src/lib/trpc.ts"
  "client/src/lib/serviceCatalog.ts"
  "client/src/lib/utils.ts"
  ".env.example"
)

for f in "${REQUIRED_FILES[@]}"; do
  if [ -e "${f}" ]; then
    echo "  [OK] ${f}"
  else
    echo "  [MISSING] ${f}"
    MISSING=$((MISSING + 1))
  fi
done

echo ""
echo "=== 4) بصمات SHA-256 للملفات الحساسة الموجودة ==="
HASH_TARGETS=(
  "package.json"
  "pnpm-lock.yaml"
  "Dockerfile"
  "drizzle/meta/_journal.json"
  "drizzle/meta/0000_snapshot.json"
  "drizzle/meta/0001_snapshot.json"
  "drizzle/meta/0002_snapshot.json"
  "drizzle/meta/0003_snapshot.json"
  "drizzle/meta/0004_snapshot.json"
  "drizzle/meta/0005_snapshot.json"
  "drizzle/0000_initial_users.sql"
  "drizzle/0001_vetlink_workflows.sql"
  "drizzle/0002_owner_provider_record_access.sql"
  "drizzle/0003_revocable_sessions.sql"
  "drizzle/0004_shared_rate_limit_counters.sql"
  "drizzle/0005_health_record_owner_integrity.sql"
  "scripts/securityHttpAudit.mjs"
  "client/public/__manus__/debug-collector.js"
)

if command -v sha256sum >/dev/null 2>&1; then
  for h in "${HASH_TARGETS[@]}"; do
    if [ -f "${h}" ]; then
      sha256sum "${h}"
    fi
  done
elif command -v shasum >/dev/null 2>&1; then
  for h in "${HASH_TARGETS[@]}"; do
    if [ -f "${h}" ]; then
      shasum -a 256 "${h}"
    fi
  done
else
  echo "  [INFO] لم يُعثر على sha256sum أو shasum."
fi

echo ""
echo "=== 5) الخلاصة ==="
echo "  الملفات المفقودة: ${MISSING}"
echo "  التحذيرات: ${WARNINGS}"
if [ "${MISSING}" -gt 0 ]; then
  echo "  النتيجة: الأرشيف غير مكتمل بعد — تأكد من استخراج VetLink_Migration_Complete.zip كاملًا."
  exit 1
fi
if [ "${WARNINGS}" -gt 0 ]; then
  echo "  النتيجة: الملفات موجودة لكن توجد تحذيرات تحتاج مراجعة قبل التشغيل."
  exit 0
fi
echo "  النتيجة: جاهز للانتقال إلى خطوة إعداد .env وتشغيل Docker Compose."
