# دليل تشغيل مشروع VetLink محليًا (بيئة معزولة بـ Docker و TiDB)

هذا الدليل موجّه لإعداد وتشغيل مشروع **VetLink** القائم (React 19 + Vite 7 + TypeScript + Express 4 + tRPC 11 + Drizzle ORM + TiDB) في **بيئة تطوير محلية معزولة بالكامل** باستخدام Docker و TiDB، مع الحفاظ على جميع تطبيقات الأمان وبنية المشروع دون استبدال قاعدة البيانات أو نظام المصادقة.

> **تنبيه مهم جدًا (الصدق والشفافية):**
> تم إعداد جميع ملفات التكوين داخل المجلد `vetlink-local-dev/` **دون تعديل** ملفات قالب Android في مساحة العمل الحالية، ودون اختلاق أي ملفات شفرة أو ترحيلات SQL مفقودة. كما لم يتم تشغيل Docker أو TiDB أو `pnpm install` أو `pnpm db:migrate` داخل هذه البيئة السحابية لأن الأرشيف الكامل (`VetLink_Migration_Complete.zip`) وبيئة Docker غير متاحين هنا — يجب تنفيذ خطوات التشغيل أدناه على جهاز محلي يحتوي على الأرشيف الكامل وDocker.

---

## 1. التصحيح الحرج المكتشف (إصدار pnpm)

أثناء فحص الملفات المرفوعة، تبيّن وجود عدم تطابق بين ملفين أساسيين:

- `package.json`: يُثبّت **`"packageManager": "pnpm@10.34.5"`**
- `Dockerfile` الأصلي (السطر 3): يحتوي على **`corepack prepare pnpm@10.18.0 --activate`**

**ما تم فعله:** تم تحديث كلٍ من `vetlink-local-dev/Dockerfile` و `vetlink-local-dev/Dockerfile.dev` لاستخدام **Node.js 22 LTS (`node:22-bookworm-slim`)** و **`pnpm@10.34.5`** مع تفعيل `COREPACK_ENABLE_STRICT=1` و `CI=1 pnpm install --frozen-lockfile`.

---

## 2. حالة الملفات (ما تم التحقق منه مقابل الملفات المفقودة/غير المدعومة)

### أ) ملفات حاسمة تم التحقق منها ومطابقة بصمتها (SHA-256)

تم التحقق الفعلي من **102 ملفًا** مرفوعًا داخل `/public/assets/aistudio/`، من بينها:

| الملف الأصلي المتوقع | الملف المرفوع | بصمة SHA-256 الموثّقة |
|---|---|---|
| `drizzle/meta/_journal.json` | `_journal_72877fec.json` | `72877feca95759f6d1bac05f9e3fa96a57da4d63ed1e2093d26d2809695789f5` |
| `drizzle/meta/0000_snapshot.json` | `0000_snapshot_e9facd72.json` | `e9facd72605b3ccc86a4a5cb2471971f59904a99b31a9894d220641bec55abfb` |
| `drizzle/meta/0001_snapshot.json` | `0001_snapshot_27e3268c.json` | `27e3268c1b4afa232d071cf8660ad864d8bd1c0cff9fa32feae8b65d89bb7f92` |
| `drizzle/meta/0002_snapshot.json` | `0002_snapshot_0191248c.json` | `0191248c1c7d5e8ad62b396a3e761904881a53de60ecda970a60c57a2ca021bd` |
| `drizzle/meta/0003_snapshot.json` | `0003_snapshot_73e08c25.json` | `73e08c2563303f3656840783cfec17a558510387b869e7d35c085fa8029a7816` |
| `package.json` | `package_051d6ca3.json` | `051d6ca3bdcbce2287002891bc33cc9d8fc7de7071e6afb5aa024052325f40ce` |
| `Dockerfile` | `Dockerfile_1f74828d` | `1f74828d6293c42ffefae4661ede54030e40fa9ce2843cac787ea73d4aca671d` |
| `scripts/securityHttpAudit.mjs` | `securityHttpAudit_3911ca75.mjs` | `3911ca75512c7fcf03849e58063490d5228aafa7b4d456d3330bc6bddc328eca` |
| `client/public/__manus__/debug-collector.js` | `debug-collector_f4bd6205.js` | `f4bd6205e3a9a34f8fc7b374cbaaca1fe08411742d6978e1c2a53885dd198161` |

كما تم رفع ملفات التوثيق والتقارير الأمنية السبعة وواجهات العميل (`Home.tsx`, `OwnerDashboard.tsx`, `ProviderDashboard.tsx`, `AdminDashboard.tsx`, `AnimalHealth.tsx`, `RequestService.tsx`, إلخ).

### ب) الملفات المفقودة التي أُعيد بناؤها داخل `vetlink-local-dev/`

تم إعادة بناء **جميع** ملفات الخادم والمخطط والترحيلات وملفات الإعداد والعميل الناقصة اعتمادًا على لقطات Drizzle المرفوعة (`0000`–`0003_snapshot_*.json`) وسجل `_journal.json` وصفحات الواجهة وتقارير المراجعة الأمنية و`securityHttpAudit_3911ca75.mjs`:

1. **إعدادات المشروع والاختبار:** `pnpm-workspace.yaml` (مع overrides الأمنية لـ CA-02)، `drizzle.config.ts`، `vite.config.ts` (مع تعطيل debug collector افتراضيًا)، `vitest.config.ts`.
2. **قاعدة البيانات والترحيلات:** `drizzle/schema.ts`، `drizzle/relations.ts`، ترحيلات SQL كاملة `0000`–`0005`، ولقطتا `drizzle/meta/0004_snapshot.json` و`0005_snapshot.json`.
3. **الطبقة المشتركة (`shared/`):** `const.ts`، `types.ts`، `_core/errors.ts`.
4. **الخادم الأساسي (`server/_core/`):** `env.ts`، `cookies.ts`، `security.ts`، `sessionStore.ts`، `sdk.ts`، `oauth.ts`، `trpc.ts`، `context.ts`، `diagnosticSanitizer.ts`، `notification.ts`، `storageProxy.ts`، `index.ts`.
5. **منطق الأعمال والاختبارات (`server/`):** `db.ts`، `vetlinkDb.ts`، `routers.ts`، `storage.ts`، `securityControls.test.ts`.
6. **ملفات العميل الناقصة (`client/src/`):** `platform.d.ts`، `const.ts`، `_core/hooks/useAuth.ts`، `hooks/useComposition.ts`، `hooks/usePersistFn.ts`، `lib/trpc.ts`، `lib/serviceCatalog.ts`، `lib/utils.ts`.

> **ملحوظة أمان وشفافية:** هذه الملفات **معاد بناؤها** (ليست نسخة بايت-مقابل-بايت من `VetLink_Migration_Complete.zip`). يبقى ملفّان فقط **لا يجوز اختلاقهما يدويًا** لضمان النزاهة التشفيرية:
> - **`pnpm-lock.yaml`**: خذه من الأرشيف الأصلي أو ولّده مرة واحدة محليًا عبر `pnpm install` مع التحقق بـ `pnpm audit --prod`.
> - **`patches/wouter@3.7.1.patch`**: خذه من الأرشيف الأصلي إن كان مفعّلًا في إعدادات `pnpm`.
> - **`.env`**: أنشئه محليًا من `.env.example` مع أسرارك المحلية فقط.

---

## 3. المتطلبات المسبقة

- **Docker Desktop** (على Windows/macOS) أو **Docker Engine + Docker Compose v2** (على Linux).
- أرشيف **`VetLink_Migration_Complete.zip`** الأصلي ومستخرَج في مجلد محلي على جهازك.
- (اختياري) أداة `openssl` لتوليد سر جلسة عشوائي آمن، أو استخدام Node داخل Docker.

> ملاحظة للمؤسس: إذا كنت تدير المشروع من الهاتف، يمكنك تنفيذ هذه الخطوات عبر **GitHub Codespaces** أو جهاز حاسوب/خادم تطوير خاص معزول — لا تشارك ملف `.env` أو أي مفاتيح حقيقية في أي محادثة أو مستودع عام.

---

## 4. محتويات حزمة `vetlink-local-dev/`

| الملف | الوظيفة |
|---|---|
| `Dockerfile` | بناء إنتاجي متعدد المراحل (`node:22-bookworm-slim` + `pnpm@10.34.5`) يعمل بمستخدم غير جذري `USER node` |
| `Dockerfile.dev` | صورة تطوير محلية متطابقة مع `Node.js 22` و `pnpm@10.34.5` |
| `docker-compose.yml` | بيئة معزولة تشمل `tidb` (`pingcap/tidb:v8.5.3` بوضع Unistore)، وفحص صحة `tidb-health` عبر `busybox:stable`، وخدمة `app`، بالإضافة إلى ملفّي تعريف `test` و `prod` |
| `.dockerignore` | يمنع تسريب `.env` والمفاتيح والسجلات و`node_modules` إلى سياق البناء |
| `.env.example` | قالب متغيرات البيئة الكامل (قيم وهمية placeholders فقط) |
| `init-db.sql` | ينشئ قاعدتي البيانات `vetlink_dev` و `vetlink_test` بترميز `utf8mb4` مع قالب مستخدم محدود الصلاحيات |
| `verify-archive.sh` | سكربت فحص للقراءة فقط يتحقق من اكتمال الملفات وتطابق `pnpm` ويطبع بصمات SHA-256 |
| `README-LOCAL-DEV.md` | هذا الدليل |

---

## 5. خطوات التشغيل بالتفصيل

### الخطوة 1: استخراج الأرشيف ونسخ ملفات التكوين

1. استخرج `VetLink_Migration_Complete.zip` إلى مجلد محلي (مثل `vetlink/`).
2. انسخ جميع الملفات الموجودة داخل `vetlink-local-dev/` إلى **جذر مجلد `vetlink/`** (استبدل `Dockerfile` القديم بالنسخة المصحّحة إلى `pnpm@10.34.5` بعد حفظ نسخة احتياطية منه إن رغبت).

```bash
cp vetlink-local-dev/Dockerfile \
   vetlink-local-dev/Dockerfile.dev \
   vetlink-local-dev/docker-compose.yml \
   vetlink-local-dev/.dockerignore \
   vetlink-local-dev/.env.example \
   vetlink-local-dev/init-db.sql \
   vetlink-local-dev/verify-archive.sh \
   /path/to/vetlink/
cd /path/to/vetlink
```

### الخطوة 2: التحقق من سلامة الأرشيف واكتماله قبل التشغيل

```bash
bash verify-archive.sh
```

- تأكد أن عدد الملفات المفقودة `0` وأن إصدار `pnpm` متطابق في `package.json` و`Dockerfile` و`Dockerfile.dev` (`pnpm@10.34.5`).
- قارن بصمات `SHA-256` المطبوعة بالبصمات المرفقة في ملف التحقق الأصلي.

### الخطوة 3: إنشاء ملف `.env` وتوليد سر جلسة آمن

```bash
cp .env.example .env
openssl rand -hex 32
```

افتح ملف `.env` وعدّل القيم التالية فقط على جهازك:

1. ضع ناتج `openssl rand -hex 32` في **`MANUS_JWT_SECRET`** (الخادم يرفض البدء إذا كان السر أقل من 32 بايت UTF-8 أو ضعيف التنوع).
2. اضبط **`DATABASE_URL`**:
   - إذا أنشأت مستخدم التطبيق `vetlink_app` في الخطوة التالية، استخدم كلمة مرورك المحلية نفسها:
     `mysql://vetlink_app:YOUR_LOCAL_PASSWORD@tidb:4000/vetlink_dev`
   - للتجربة المحلية السريعة جدًا على الشبكة المعزولة فقط: `mysql://root@tidb:4000/vetlink_dev` (مقبول فقط محليًا داخل Docker المعزول وغير مسموح به إطلاقًا في أي بيئة مشتركة أو إنتاجية).
3. أبقِ **`VETLINK_ENABLE_DEBUG_COLLECTOR=false`** و **`VETLINK_TRUST_PROXY_CIDRS=`** (فارغًا).
4. **مهم:** تسجيل الدخول الفعلي عبر Manus OAuth يحتاج `MANUS_PROJECT_ID` و`MANUS_OAUTH_API_URL` و`MANUS_OAUTH_PORTAL_URL` صالحة. بدونها سيعمل الخادم والصفحات العامة وفحص الصحة لكن مسارات OAuth الخارجية لن تكتمل.

### الخطوة 4: تشغيل قاعدة بيانات TiDB المحلية المعزولة فقط

```bash
docker compose up -d tidb tidb-health
docker compose ps
```

انتظر حتى تظهر حالة `tidb-health` كـ **`healthy`**. جميع المنافذ مربوطة فقط بـ `127.0.0.1` (`4000` لبروتوكول MySQL و`10080` لواجهة الحالة).

> لماذا أُضيف `tidb-health`؟ لأن صور TiDB الرسمية المصغّرة قد لا تحتوي على `wget` أو `curl`، لذا يفحص الـ sidecar (`busybox:stable`) جاهزية `http://127.0.0.1:10080/status` دون تعديل صورة TiDB.

### الخطوة 5: إنشاء قاعدتي البيانات `vetlink_dev` و `vetlink_test`

يمكنك تشغيل `init-db.sql` باستخدام عميل `mysql` (إن كان مثبتًا على المضيف) أو عبر حاوية مؤقتة داخل الشبكة المعزولة:

```bash
docker run --rm -i --network vetlink-local-dev_vetlink_isolated \
  mysql:8.0 mysql -h tidb -P 4000 -u root < init-db.sql
```

*(لإنشاء المستخدم محدود الصلاحيات `vetlink_app`، أزل علامة التعليق `--` من آخر ملف `init-db.sql` وضع كلمة مرور محلية قوية مطابقة لـ `.env` قبل التشغيل.)*

### الخطوة 6: تشغيل الترحيلات الرسمية ثم خادم التطوير

```bash
docker compose up --build app
```

- **انتبه:** ملف `package.json` يحتوي على `"predev": "pnpm db:migrate"`. عند تشغيل `app`، سينتظر جاهزية `tidb:10080/status` ثم يشغّل **`pnpm db:migrate`** تلقائيًا لتطبيق الترحيلات الستة (`0000` إلى `0005`) بالترتيب، ثم يبدأ خادم التطوير على:
  **`http://127.0.0.1:3000`**
- **تحذير أمني:** لا تشغّل `pnpm dev` أبدًا إذا كان `DATABASE_URL` يشير إلى أي قاعدة بيانات إنتاجية أو مشتركة.

إذا أردت التحقق من فحص النوع والترحيلات يدويًا:

```bash
docker compose exec app pnpm db:migrate
docker compose exec app pnpm check
```

### الخطوة 7: تشغيل الاختبارات على قاعدة بيانات اختبار مؤقتة في الذاكرة (`tidb-test`)

```bash
docker compose --profile test up -d tidb-test tidb-test-health
docker run --rm -i --network vetlink-local-dev_vetlink_isolated \
  mysql:8.0 mysql -h tidb-test -P 4000 -u root < init-db.sql

docker compose run --rm --no-deps \
  -e DATABASE_URL="mysql://root@tidb-test:4000/vetlink_test" \
  app sh -c "pnpm db:migrate && pnpm test"
```

### الخطوة 8: تجربة البناء الإنتاجي (اختياري)

```bash
docker compose --profile prod up --build app-prod
```

يعمل البناء الإنتاجي على **`http://127.0.0.1:3001`** بمستخدم `USER node` وبمتغير `NODE_ENV=production` و`VETLINK_ENABLE_DEBUG_COLLECTOR=false`.

### الخطوة 9: إيقاف البيئة وتنظيفها

```bash
# إيقاف الحاويات مع حفظ بيانات TiDB المحلية
docker compose --profile test --profile prod down

# إيقاف الحاويات وحذف بيانات TiDB المحلية بالكامل (بدء من الصفر)
docker compose --profile test --profile prod down -v
```

---

## 6. ملاحظات أمنية وتشغيلية مهمة

1. **فحص الصحة `/api/health`:** تمر جميع مسارات `/api/*` عبر `apiSecurityControls` التي تستعلم من جدول `rate_limit_counters` وتُرجع **HTTP 503** (fail-closed) إذا لم تكن TiDB جاهزة أو لم تُطبَّق الترحيلات بعد.
2. **أمان `securityHttpAudit.mjs`:** هذا الملف **موجود وموثّق** ضمن الملفات المرفوعة (`securityHttpAudit_3911ca75.mjs`). يرفض السكربت العمل إلا إذا ضُبط `MANUS_WEBDEV_TEST_ACTIVE=1` وكان العنوان **ليس** `localhost:3000` أو `127.0.0.1:3000`، ويتطلب ملفات رموز اختبار معزولة (`MANUS_E2E_{USER,USER2,PROVIDER,PROVIDER2,ADMIN}_TOKEN_FILE`) و`DATABASE_URL` و`MANUS_JWT_SECRET`.
3. **جامع بيانات التصحيح (`debug-collector.js`):** مرفوع وموثّق (`debug-collector_f4bd6205.js`) ويرسل إلى `/__manus__/logs`. يبقى معطّلًا افتراضيًا (`VETLINK_ENABLE_DEBUG_COLLECTOR=false`) ويجب **عدم تفعيله** على أي خادم متاح للشبكة العامة.
4. **عدم وجود ادعاء RLS على TiDB/MySQL:** يعتمد VetLink على التحقق من الصلاحيات في الخادم (server-side authorization) مع القيد المركّب في الترحيل `0005_health_record_owner_integrity.sql` لضمان اتساق ملكية السجلات الصحية والحيوانات.
5. **المكاملات الخارجية غير المشمولة:** استضافة الإنتاج، وManus OAuth الفعلي، وManus Forge APIs (الخرائط، LLM، الإشعارات، التخزين) ليست جزءًا من بيئة Docker المحلية؛ يجب توفير إعداداتها المعتمدة أو استبدال محولاتها في مرحلة هندسية منفصلة ومراجعة.
