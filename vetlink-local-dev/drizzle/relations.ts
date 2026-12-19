import { relations } from "drizzle-orm";
import {
  accountProfiles,
  animals,
  healthRecords,
  providerProfiles,
  serviceRequests,
  userSessions,
  users,
} from "./schema";

export const usersRelations = relations(users, ({ one, many }) => ({
  accountProfile: one(accountProfiles, {
    fields: [users.id],
    references: [accountProfiles.userId],
  }),
  providerProfile: one(providerProfiles, {
    fields: [users.id],
    references: [providerProfiles.userId],
  }),
  animals: many(animals),
  healthRecords: many(healthRecords),
  serviceRequests: many(serviceRequests),
  sessions: many(userSessions),
}));

export const animalsRelations = relations(animals, ({ one, many }) => ({
  owner: one(users, {
    fields: [animals.ownerUserId],
    references: [users.id],
  }),
  healthRecords: many(healthRecords),
  serviceRequests: many(serviceRequests),
}));

export const healthRecordsRelations = relations(healthRecords, ({ one }) => ({
  animal: one(animals, {
    fields: [healthRecords.animalId],
    references: [animals.id],
  }),
  owner: one(users, {
    fields: [healthRecords.ownerUserId],
    references: [users.id],
  }),
}));

export const providerProfilesRelations = relations(providerProfiles, ({ one, many }) => ({
  user: one(users, {
    fields: [providerProfiles.userId],
    references: [users.id],
  }),
  reviewer: one(users, {
    fields: [providerProfiles.reviewedBy],
    references: [users.id],
  }),
  serviceRequests: many(serviceRequests),
}));

export const serviceRequestsRelations = relations(serviceRequests, ({ one }) => ({
  owner: one(users, {
    fields: [serviceRequests.ownerUserId],
    references: [users.id],
  }),
  provider: one(providerProfiles, {
    fields: [serviceRequests.providerId],
    references: [providerProfiles.id],
  }),
  animal: one(animals, {
    fields: [serviceRequests.animalId],
    references: [animals.id],
  }),
}));
