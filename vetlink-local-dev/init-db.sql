-- =============================================================================
-- VetLink — Local Isolated TiDB Bootstrap SQL (init-db.sql)
-- =============================================================================
-- تنبيه مهم:
-- 1) هذا الملف مخصص لبيئة التطوير المحلية المعزولة فقط.
-- 2) لا يستبدل هذا الملف ملفات الترحيل الرسمية (Drizzle migrations):
--    0000_initial_users.sql .. 0005_health_record_owner_integrity.sql
--    يجب تشغيل `pnpm db:migrate` بعد إنشاء قاعدة البيانات.
-- 3) لا توجد بيانات أو سجلات مستخدمين أو حيوانات في هذا الملف.
-- =============================================================================

CREATE DATABASE IF NOT EXISTS `vetlink_dev`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS `vetlink_test`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- قالب إنشاء مستخدم تطبيق بصلاحيات محدودة (موصى به حتى في التطوير المحلي)
-- استبدل CHANGE_ME_LOCAL_DB_PASSWORD بكلمة مرور عشوائية محلية مطابقة لملف .env،
-- ثم أزل علامة التعليق (--) وشغّل الأوامر على TiDB المحلي فقط.
-- -----------------------------------------------------------------------------
-- CREATE USER IF NOT EXISTS 'vetlink_app'@'%' IDENTIFIED BY 'CHANGE_ME_LOCAL_DB_PASSWORD';
-- GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, DROP, REFERENCES
--   ON `vetlink_dev`.* TO 'vetlink_app'@'%';
-- GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, DROP, REFERENCES
--   ON `vetlink_test`.* TO 'vetlink_app'@'%';
-- FLUSH PRIVILEGES;
