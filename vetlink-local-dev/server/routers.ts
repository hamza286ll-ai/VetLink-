import { z } from "zod";
import {
  ACCOUNT_TYPES,
  ANIMAL_SCOPES,
  ANIMAL_SEXES,
  ANIMAL_TYPES,
  HEALTH_RECORD_TYPES,
  SERVICE_CATEGORIES,
} from "@shared/const";
import { clearSessionCookie } from "./_core/cookies";
import { revokeAllSessionsForUser, revokeSessionByToken } from "./_core/sessionStore";
import { adminProcedure, protectedProcedure, publicProcedure, router } from "./_core/trpc";
import {
  addAnimalHealthRecordForOwner,
  chooseAccountType,
  createOwnerAnimal,
  createOwnerServiceRequest,
  getAccountProfile,
  getProviderDashboardData,
  getPublicVerifiedProviderProfile,
  listAnimalHealthRecordsForOwner,
  listOwnerAnimals,
  listOwnerServiceRequests,
  listPendingProviderApplications,
  listSharedHealthRecordsForProvider,
  requireOwnerAccount,
  requireProviderAccount,
  reviewProviderApplication,
  searchPublicVerifiedProviders,
  setOwnerProviderHealthAccess,
  submitProviderProfile,
  updateProviderRequestStatus,
} from "./vetlinkDb";

const dateOnlySchema = z.string().regex(/^\d{4}-\d{2}-\d{2}$/, "تنسيق التاريخ غير صالح.");
const positiveIntSchema = z.number().int().positive();
const workingHoursSchema = z
  .record(z.string().min(1).max(60), z.string().min(1).max(1000))
  .refine((obj) => Object.keys(obj).length <= 14, "عدد خانات ساعات العمل كبير جدًا.");

export const appRouter = router({
  auth: router({
    me: publicProcedure.query(({ ctx }) => ctx.user),
    logout: publicProcedure.mutation(async ({ ctx }) => {
      if (ctx.sessionToken) {
        await revokeSessionByToken(ctx.sessionToken);
      }
      clearSessionCookie(ctx.res);
      return { success: true };
    }),
    logoutAll: protectedProcedure.mutation(async ({ ctx }) => {
      await revokeAllSessionsForUser(ctx.user.id);
      clearSessionCookie(ctx.res);
      return { success: true };
    }),
  }),

  accounts: router({
    mine: protectedProcedure.query(({ ctx }) => getAccountProfile(ctx.user.id)),
    chooseType: protectedProcedure
      .input(z.object({ accountType: z.enum(ACCOUNT_TYPES) }))
      .mutation(({ ctx, input }) => chooseAccountType(ctx.user.id, input.accountType)),
    ownerDashboard: protectedProcedure.query(async ({ ctx }) => {
      await requireOwnerAccount(ctx.user.id);
      const [pets, requests] = await Promise.all([
        listOwnerAnimals(ctx.user.id),
        listOwnerServiceRequests(ctx.user.id),
      ]);
      return { pets, requests };
    }),
  }),

  animals: router({
    list: protectedProcedure.query(async ({ ctx }) => {
      await requireOwnerAccount(ctx.user.id);
      return listOwnerAnimals(ctx.user.id);
    }),
    create: protectedProcedure
      .input(
        z.object({
          name: z.string().trim().min(1).max(120),
          species: z.string().trim().min(1).max(80),
          breed: z.string().trim().max(120).optional(),
          animalType: z.enum(ANIMAL_TYPES),
          sex: z.enum(ANIMAL_SEXES).default("unknown"),
          birthDate: dateOnlySchema.optional(),
          notes: z.string().trim().max(2000).optional(),
        }),
      )
      .mutation(async ({ ctx, input }) => {
        await requireOwnerAccount(ctx.user.id);
        return createOwnerAnimal(ctx.user.id, input);
      }),
    healthRecords: protectedProcedure
      .input(z.object({ animalId: positiveIntSchema }))
      .query(async ({ ctx, input }) => {
        await requireOwnerAccount(ctx.user.id);
        return listAnimalHealthRecordsForOwner(ctx.user.id, input.animalId);
      }),
    addHealthRecord: protectedProcedure
      .input(
        z.object({
          animalId: positiveIntSchema,
          recordType: z.enum(HEALTH_RECORD_TYPES),
          title: z.string().trim().min(1).max(180),
          recordedAt: dateOnlySchema,
          notes: z.string().trim().max(3000).optional(),
          professionalName: z.string().trim().max(160).optional(),
        }),
      )
      .mutation(async ({ ctx, input }) => {
        await requireOwnerAccount(ctx.user.id);
        return addAnimalHealthRecordForOwner(ctx.user.id, input);
      }),
    // Note: updateHealthRecord / deleteHealthRecord are intentionally absent (verified HTTP 404).
  }),

  services: router({
    search: publicProcedure
      .input(
        z
          .object({
            serviceCategory: z.enum(SERVICE_CATEGORIES).optional(),
            location: z.string().trim().max(120).optional(),
            search: z.string().trim().max(120).optional(),
            limit: z.number().int().min(1).max(50).optional(),
            offset: z.number().int().min(0).max(500).optional(),
          })
          .optional(),
      )
      .query(({ input }) => searchPublicVerifiedProviders(input ?? {})),
    profile: publicProcedure
      .input(z.object({ providerId: positiveIntSchema }))
      .query(({ input }) => getPublicVerifiedProviderProfile(input.providerId)),
  }),

  serviceRequests: router({
    create: protectedProcedure
      .input(
        z.object({
          providerId: positiveIntSchema.optional(),
          animalId: positiveIntSchema.optional(),
          serviceCategory: z.enum(SERVICE_CATEGORIES),
          location: z.string().trim().min(1).max(120),
          description: z.string().trim().min(5).max(4000),
          preferredAt: z.string().datetime().optional(),
        }),
      )
      .mutation(async ({ ctx, input }) => {
        await requireOwnerAccount(ctx.user.id);
        return createOwnerServiceRequest(ctx.user.id, input);
      }),
    mine: protectedProcedure.query(async ({ ctx }) => {
      await requireOwnerAccount(ctx.user.id);
      return listOwnerServiceRequests(ctx.user.id);
    }),
    setProviderHealthAccess: protectedProcedure
      .input(
        z.object({
          requestId: positiveIntSchema,
          granted: z.boolean(),
        }),
      )
      .mutation(async ({ ctx, input }) => {
        await requireOwnerAccount(ctx.user.id);
        return setOwnerProviderHealthAccess(ctx.user.id, input.requestId, input.granted);
      }),
  }),

  providers: router({
    mine: protectedProcedure.query(async ({ ctx }) => {
      await requireProviderAccount(ctx.user.id);
      const { profile } = await getProviderDashboardData(ctx.user.id);
      return profile;
    }),
    dashboard: protectedProcedure.query(async ({ ctx }) => {
      await requireProviderAccount(ctx.user.id);
      return getProviderDashboardData(ctx.user.id);
    }),
    submit: protectedProcedure
      .input(
        z.object({
          displayName: z.string().trim().min(2).max(160),
          serviceCategory: z.enum(SERVICE_CATEGORIES),
          animalScope: z.enum(ANIMAL_SCOPES),
          location: z.string().trim().min(2).max(120),
          address: z.string().trim().max(255).optional(),
          contactPhone: z.string().trim().min(5).max(40),
          contactEmail: z.string().trim().email().max(320).optional(),
          description: z.string().trim().max(3000).optional(),
          workingHours: workingHoursSchema.optional(),
        }),
      )
      .mutation(async ({ ctx, input }) => {
        await requireProviderAccount(ctx.user.id);
        return submitProviderProfile(ctx.user.id, input);
      }),
    updateRequest: protectedProcedure
      .input(
        z.object({
          requestId: positiveIntSchema,
          status: z.enum(["accepted", "declined", "completed"]),
        }),
      )
      .mutation(async ({ ctx, input }) => {
        await requireProviderAccount(ctx.user.id);
        return updateProviderRequestStatus(ctx.user.id, input.requestId, input.status);
      }),
    healthRecords: protectedProcedure
      .input(z.object({ requestId: positiveIntSchema }))
      .query(async ({ ctx, input }) => {
        await requireProviderAccount(ctx.user.id);
        return listSharedHealthRecordsForProvider(ctx.user.id, input.requestId);
      }),
  }),

  admin: router({
    providerApplications: adminProcedure.query(() => listPendingProviderApplications()),
    reviewProvider: adminProcedure
      .input(
        z.object({
          providerId: positiveIntSchema,
          decision: z.enum(["verified", "rejected"]),
          note: z.string().trim().max(500).optional(),
        }),
      )
      .mutation(({ ctx, input }) =>
        reviewProviderApplication(ctx.user.id, input.providerId, input.decision, input.note),
      ),
  }),
});

export type AppRouter = typeof appRouter;
