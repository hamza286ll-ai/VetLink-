import {
  binary,
  boolean,
  date,
  datetime,
  foreignKey,
  index,
  int,
  json,
  mysqlEnum,
  mysqlTable,
  text,
  timestamp,
  uniqueIndex,
  varchar,
} from "drizzle-orm/mysql-core";
import type { WorkingHours } from "@shared/types";

export const users = mysqlTable(
  "users",
  {
    id: int("id").autoincrement().primaryKey(),
    openId: varchar("openId", { length: 64 }).notNull().unique("users_openId_unique"),
    name: text("name"),
    email: varchar("email", { length: 320 }),
    loginMethod: varchar("loginMethod", { length: 64 }),
    teamRole: varchar("teamRole", { length: 64 }),
    role: mysqlEnum("role", ["user", "admin"]).notNull().default("user"),
    createdAt: timestamp("createdAt").notNull().defaultNow(),
    updatedAt: timestamp("updatedAt").notNull().defaultNow().onUpdateNow(),
    lastSignedIn: timestamp("lastSignedIn").notNull().defaultNow(),
  },
);

export const accountProfiles = mysqlTable("account_profiles", {
  id: int("id").autoincrement().primaryKey(),
  userId: int("userId")
    .notNull()
    .unique("account_profiles_userId_unique")
    .references(() => users.id, { onDelete: "cascade" }),
  accountType: mysqlEnum("accountType", ["owner", "provider"]).notNull(),
  createdAt: timestamp("createdAt").notNull().defaultNow(),
  updatedAt: timestamp("updatedAt").notNull().defaultNow().onUpdateNow(),
});

export const animals = mysqlTable(
  "animals",
  {
    id: int("id").autoincrement().primaryKey(),
    ownerUserId: int("ownerUserId")
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    name: varchar("name", { length: 120 }).notNull(),
    species: varchar("species", { length: 80 }).notNull(),
    breed: varchar("breed", { length: 120 }),
    animalType: mysqlEnum("animalType", ["pet", "livestock"]).notNull(),
    sex: mysqlEnum("sex", ["female", "male", "unknown"]).notNull().default("unknown"),
    birthDate: date("birthDate", { mode: "string" }),
    notes: text("notes"),
    createdAt: timestamp("createdAt").notNull().defaultNow(),
    updatedAt: timestamp("updatedAt").notNull().defaultNow().onUpdateNow(),
  },
  (table) => [
    // PA-08: enables composite FK from health_records guaranteeing owner consistency
    uniqueIndex("animals_id_ownerUserId_unique").on(table.id, table.ownerUserId),
  ],
);

export const healthRecords = mysqlTable(
  "health_records",
  {
    id: int("id").autoincrement().primaryKey(),
    animalId: int("animalId")
      .notNull()
      .references(() => animals.id, { onDelete: "cascade" }),
    ownerUserId: int("ownerUserId")
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    recordType: mysqlEnum("recordType", ["vaccination", "treatment", "visit"]).notNull(),
    title: varchar("title", { length: 180 }).notNull(),
    recordedAt: date("recordedAt", { mode: "string" }).notNull(),
    notes: text("notes"),
    professionalName: varchar("professionalName", { length: 160 }),
    createdAt: timestamp("createdAt").notNull().defaultNow(),
  },
  (table) => [
    // PA-08: composite FK enforces health_records.ownerUserId === animals.ownerUserId
    foreignKey({
      name: "health_records_animal_owner_fk",
      columns: [table.animalId, table.ownerUserId],
      foreignColumns: [animals.id, animals.ownerUserId],
    }).onDelete("cascade"),
  ],
);

export const providerProfiles = mysqlTable("provider_profiles", {
  id: int("id").autoincrement().primaryKey(),
  userId: int("userId")
    .notNull()
    .unique("provider_profiles_userId_unique")
    .references(() => users.id, { onDelete: "cascade" }),
  displayName: varchar("displayName", { length: 160 }).notNull(),
  serviceCategory: mysqlEnum("serviceCategory", [
    "doctors",
    "pharmacies",
    "labs",
    "clinics",
    "home-visits",
    "livestock",
  ]).notNull(),
  animalScope: mysqlEnum("animalScope", ["pets", "livestock", "both"]).notNull(),
  location: varchar("location", { length: 120 }).notNull(),
  address: varchar("address", { length: 255 }),
  contactPhone: varchar("contactPhone", { length: 40 }).notNull(),
  contactEmail: varchar("contactEmail", { length: 320 }),
  description: text("description"),
  workingHours: json("workingHours").$type<WorkingHours | null>(),
  verificationStatus: mysqlEnum("verificationStatus", ["pending", "verified", "rejected"])
    .notNull()
    .default("pending"),
  reviewedBy: int("reviewedBy").references(() => users.id, { onDelete: "set null" }),
  reviewNote: varchar("reviewNote", { length: 500 }),
  reviewedAt: datetime("reviewedAt"),
  createdAt: timestamp("createdAt").notNull().defaultNow(),
  updatedAt: timestamp("updatedAt").notNull().defaultNow().onUpdateNow(),
});

export const serviceRequests = mysqlTable("service_requests", {
  id: int("id").autoincrement().primaryKey(),
  ownerUserId: int("ownerUserId")
    .notNull()
    .references(() => users.id, { onDelete: "cascade" }),
  providerId: int("providerId").references(() => providerProfiles.id, { onDelete: "set null" }),
  animalId: int("animalId").references(() => animals.id, { onDelete: "set null" }),
  serviceCategory: mysqlEnum("serviceCategory", [
    "doctors",
    "pharmacies",
    "labs",
    "clinics",
    "home-visits",
    "livestock",
  ]).notNull(),
  location: varchar("location", { length: 120 }).notNull(),
  description: text("description").notNull(),
  preferredAt: datetime("preferredAt"),
  requestStatus: mysqlEnum("requestStatus", [
    "requested",
    "accepted",
    "declined",
    "completed",
    "cancelled",
  ])
    .notNull()
    .default("requested"),
  providerHealthAccessGranted: boolean("providerHealthAccessGranted").notNull().default(false),
  createdAt: timestamp("createdAt").notNull().defaultNow(),
  updatedAt: timestamp("updatedAt").notNull().defaultNow().onUpdateNow(),
});

// F-03: opaque revocable server-side sessions (stores SHA-256 digest only)
export const userSessions = mysqlTable(
  "user_sessions",
  {
    tokenHash: binary("tokenHash", { length: 32 }).primaryKey(),
    userId: int("userId")
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    createdAt: timestamp("createdAt").notNull().defaultNow(),
    expiresAt: datetime("expiresAt").notNull(),
    revokedAt: datetime("revokedAt"),
  },
  (table) => [
    index("user_sessions_userId_idx").on(table.userId),
    index("user_sessions_expiresAt_idx").on(table.expiresAt),
  ],
);

// F-03: one-shot Preview JWT replay ledger (intentionally no FK so replay block persists)
export const previewSessionExchanges = mysqlTable(
  "preview_session_exchanges",
  {
    tokenHash: binary("tokenHash", { length: 32 }).primaryKey(),
    consumedAt: timestamp("consumedAt").notNull().defaultNow(),
    expiresAt: datetime("expiresAt").notNull(),
  },
  (table) => [index("preview_session_exchanges_expiresAt_idx").on(table.expiresAt)],
);

// PA-02: durable shared rate-limit counters across instances/restarts
export const rateLimitCounters = mysqlTable(
  "rate_limit_counters",
  {
    bucketKey: varchar("bucketKey", { length: 191 }).primaryKey(),
    scope: varchar("scope", { length: 32 }).notNull(),
    hitCount: int("hitCount").notNull().default(1),
    windowStart: datetime("windowStart").notNull(),
    expiresAt: datetime("expiresAt").notNull(),
    updatedAt: timestamp("updatedAt").notNull().defaultNow().onUpdateNow(),
  },
  (table) => [index("rate_limit_counters_expiresAt_idx").on(table.expiresAt)],
);
