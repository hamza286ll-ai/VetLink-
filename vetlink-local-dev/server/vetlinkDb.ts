import { TRPCError } from "@trpc/server";
import { and, asc, desc, eq, inArray, or, sql } from "drizzle-orm";
import type {
  AccountType,
  AnimalSex,
  AnimalType,
  HealthRecordType,
  PublicProviderDto,
  RequestStatus,
  ServiceCategory,
  WorkingHours,
} from "@shared/types";
import {
  accountProfiles,
  animals,
  healthRecords,
  providerProfiles,
  serviceRequests,
} from "../drizzle/schema";
import { getDb } from "./db";

const MAX_LIST_LIMIT = 100;
const DEFAULT_SEARCH_LIMIT = 24;
const MAX_SEARCH_LIMIT = 50;

/**
 * PA-06: Escapes SQL LIKE wildcards so caller input is matched literally.
 */
export function escapeLikePattern(value: string): string {
  return value.replaceAll("\\", "\\\\").replaceAll("%", "\\%").replaceAll("_", "\\_");
}

/**
 * F-01: Explicit allowlist of public provider columns.
 * Never returns userId, verificationStatus, reviewedBy, reviewNote, reviewedAt, createdAt, updatedAt.
 */
const PUBLIC_PROVIDER_COLUMNS = {
  id: providerProfiles.id,
  displayName: providerProfiles.displayName,
  serviceCategory: providerProfiles.serviceCategory,
  animalScope: providerProfiles.animalScope,
  location: providerProfiles.location,
  address: providerProfiles.address,
  contactPhone: providerProfiles.contactPhone,
  contactEmail: providerProfiles.contactEmail,
  description: providerProfiles.description,
  workingHours: providerProfiles.workingHours,
} as const;

export async function getAccountProfile(userId: number) {
  const rows = await getDb()
    .select({
      id: accountProfiles.id,
      userId: accountProfiles.userId,
      accountType: accountProfiles.accountType,
      createdAt: accountProfiles.createdAt,
      updatedAt: accountProfiles.updatedAt,
    })
    .from(accountProfiles)
    .where(eq(accountProfiles.userId, userId))
    .limit(1);
  return rows[0] ?? null;
}

export async function chooseAccountType(userId: number, accountType: AccountType) {
  const db = getDb();
  const existing = await getAccountProfile(userId);
  if (existing) {
    if (existing.accountType === accountType) return existing;
    if (existing.accountType === "provider") {
      const [profile] = await db
        .select({ verificationStatus: providerProfiles.verificationStatus })
        .from(providerProfiles)
        .where(eq(providerProfiles.userId, userId))
        .limit(1);
      if (profile?.verificationStatus === "verified") {
        throw new TRPCError({
          code: "CONFLICT",
          message: "لا يمكن تغيير نوع حساب مقدم خدمة موثّق.",
        });
      }
    }
    await db
      .update(accountProfiles)
      .set({ accountType })
      .where(eq(accountProfiles.userId, userId));
    return getAccountProfile(userId);
  }

  await db.insert(accountProfiles).values({ userId, accountType });
  return getAccountProfile(userId);
}

export async function requireOwnerAccount(userId: number) {
  const profile = await getAccountProfile(userId);
  if (!profile) {
    throw new TRPCError({
      code: "PRECONDITION_FAILED",
      message: "يرجى اختيار نوع الحساب أولًا.",
    });
  }
  if (profile.accountType !== "owner") {
    throw new TRPCError({
      code: "FORBIDDEN",
      message: "هذا الإجراء متاح لحساب مالك الحيوان فقط.",
    });
  }
  return profile;
}

export async function requireProviderAccount(userId: number) {
  const profile = await getAccountProfile(userId);
  if (!profile) {
    throw new TRPCError({
      code: "PRECONDITION_FAILED",
      message: "يرجى اختيار نوع الحساب أولًا.",
    });
  }
  if (profile.accountType !== "provider") {
    throw new TRPCError({
      code: "FORBIDDEN",
      message: "هذا الإجراء متاح لحساب مقدم الخدمة فقط.",
    });
  }
  return profile;
}

export async function listOwnerAnimals(ownerUserId: number) {
  return getDb()
    .select()
    .from(animals)
    .where(eq(animals.ownerUserId, ownerUserId))
    .orderBy(desc(animals.createdAt))
    .limit(MAX_LIST_LIMIT);
}

export async function createOwnerAnimal(
  ownerUserId: number,
  input: {
    name: string;
    species: string;
    breed?: string;
    animalType: AnimalType;
    sex: AnimalSex;
    birthDate?: string;
    notes?: string;
  },
): Promise<number> {
  const [inserted] = await getDb().insert(animals).values({
    ownerUserId,
    name: input.name,
    species: input.species,
    breed: input.breed ?? null,
    animalType: input.animalType,
    sex: input.sex,
    birthDate: input.birthDate ?? null,
    notes: input.notes ?? null,
  });
  return Number(inserted.insertId);
}

async function assertAnimalOwnedByUser(animalId: number, ownerUserId: number) {
  const rows = await getDb()
    .select({ id: animals.id })
    .from(animals)
    .where(and(eq(animals.id, animalId), eq(animals.ownerUserId, ownerUserId)))
    .limit(1);
  if (!rows[0]) {
    throw new TRPCError({ code: "NOT_FOUND", message: "الحيوان غير موجود أو لا يتبع حسابك." });
  }
}

export async function listAnimalHealthRecordsForOwner(ownerUserId: number, animalId: number) {
  await assertAnimalOwnedByUser(animalId, ownerUserId);
  return getDb()
    .select()
    .from(healthRecords)
    .where(and(eq(healthRecords.animalId, animalId), eq(healthRecords.ownerUserId, ownerUserId)))
    .orderBy(desc(healthRecords.recordedAt), desc(healthRecords.id))
    .limit(MAX_LIST_LIMIT);
}

export async function addAnimalHealthRecordForOwner(
  ownerUserId: number,
  input: {
    animalId: number;
    recordType: HealthRecordType;
    title: string;
    recordedAt: string;
    notes?: string;
    professionalName?: string;
  },
): Promise<number> {
  await assertAnimalOwnedByUser(input.animalId, ownerUserId);
  const [inserted] = await getDb().insert(healthRecords).values({
    animalId: input.animalId,
    ownerUserId,
    recordType: input.recordType,
    title: input.title,
    recordedAt: input.recordedAt,
    notes: input.notes ?? null,
    professionalName: input.professionalName ?? null,
  });
  return Number(inserted.insertId);
}

export async function listOwnerServiceRequests(ownerUserId: number) {
  return getDb()
    .select()
    .from(serviceRequests)
    .where(eq(serviceRequests.ownerUserId, ownerUserId))
    .orderBy(desc(serviceRequests.createdAt), desc(serviceRequests.id))
    .limit(MAX_LIST_LIMIT);
}

export async function createOwnerServiceRequest(
  ownerUserId: number,
  input: {
    providerId?: number;
    animalId?: number;
    serviceCategory: ServiceCategory;
    location: string;
    description: string;
    preferredAt?: string;
  },
): Promise<number> {
  const db = getDb();
  if (input.animalId !== undefined) {
    await assertAnimalOwnedByUser(input.animalId, ownerUserId);
  }
  if (input.providerId !== undefined) {
    const provider = await db
      .select({ id: providerProfiles.id })
      .from(providerProfiles)
      .where(
        and(
          eq(providerProfiles.id, input.providerId),
          eq(providerProfiles.verificationStatus, "verified"),
        ),
      )
      .limit(1);
    if (!provider[0]) {
      throw new TRPCError({
        code: "NOT_FOUND",
        message: "مقدم الخدمة غير متاح أو غير موثّق.",
      });
    }
  }

  const [inserted] = await db.insert(serviceRequests).values({
    ownerUserId,
    providerId: input.providerId ?? null,
    animalId: input.animalId ?? null,
    serviceCategory: input.serviceCategory,
    location: input.location,
    description: input.description,
    preferredAt: input.preferredAt ? new Date(input.preferredAt) : null,
    requestStatus: "requested",
    providerHealthAccessGranted: false,
  });
  return Number(inserted.insertId);
}

export async function setOwnerProviderHealthAccess(
  ownerUserId: number,
  requestId: number,
  granted: boolean,
): Promise<boolean> {
  const db = getDb();
  const [result] = await db
    .update(serviceRequests)
    .set({ providerHealthAccessGranted: granted })
    .where(
      and(
        eq(serviceRequests.id, requestId),
        eq(serviceRequests.ownerUserId, ownerUserId),
        eq(serviceRequests.requestStatus, "accepted"),
      ),
    );

  if (Number(result.affectedRows ?? 0) === 0) {
    throw new TRPCError({
      code: "PRECONDITION_FAILED",
      message: "لا يمكن تعديل صلاحية مشاركة السجل لهذا الطلب.",
    });
  }
  return true;
}

export async function getOwnProviderProfile(userId: number) {
  const rows = await getDb()
    .select()
    .from(providerProfiles)
    .where(eq(providerProfiles.userId, userId))
    .limit(1);
  return rows[0] ?? null;
}

export async function submitProviderProfile(
  userId: number,
  input: {
    displayName: string;
    serviceCategory: ServiceCategory;
    animalScope: "pets" | "livestock" | "both";
    location: string;
    address?: string;
    contactPhone: string;
    contactEmail?: string;
    description?: string;
    workingHours?: WorkingHours;
  },
) {
  const db = getDb();
  const existing = await getOwnProviderProfile(userId);
  if (existing) {
    if (existing.verificationStatus === "verified") {
      throw new TRPCError({
        code: "CONFLICT",
        message: "لا يمكن تعديل بيانات ملف موثّق من خلال نموذج التقديم.",
      });
    }
    await db
      .update(providerProfiles)
      .set({
        displayName: input.displayName,
        serviceCategory: input.serviceCategory,
        animalScope: input.animalScope,
        location: input.location,
        address: input.address ?? null,
        contactPhone: input.contactPhone,
        contactEmail: input.contactEmail ?? null,
        description: input.description ?? null,
        workingHours: input.workingHours ?? null,
        verificationStatus: "pending",
        reviewedBy: null,
        reviewNote: null,
        reviewedAt: null,
      })
      .where(and(eq(providerProfiles.id, existing.id), eq(providerProfiles.userId, userId)));
    const updated = await getOwnProviderProfile(userId);
    if (!updated) throw new TRPCError({ code: "INTERNAL_SERVER_ERROR", message: "تعذر تحديث الملف." });
    return updated;
  }

  await db.insert(providerProfiles).values({
    userId,
    displayName: input.displayName,
    serviceCategory: input.serviceCategory,
    animalScope: input.animalScope,
    location: input.location,
    address: input.address ?? null,
    contactPhone: input.contactPhone,
    contactEmail: input.contactEmail ?? null,
    description: input.description ?? null,
    workingHours: input.workingHours ?? null,
    verificationStatus: "pending",
  });
  const created = await getOwnProviderProfile(userId);
  if (!created) throw new TRPCError({ code: "INTERNAL_SERVER_ERROR", message: "تعذر إنشاء الملف." });
  return created;
}

export async function getProviderDashboardData(userId: number) {
  const profile = await getOwnProviderProfile(userId);
  if (!profile) {
    return { profile: null, requests: [] };
  }
  const requests =
    profile.verificationStatus === "verified"
      ? await getDb()
          .select()
          .from(serviceRequests)
          .where(eq(serviceRequests.providerId, profile.id))
          .orderBy(desc(serviceRequests.createdAt), desc(serviceRequests.id))
          .limit(MAX_LIST_LIMIT)
      : [];
  return { profile, requests };
}

export async function updateProviderRequestStatus(
  userId: number,
  requestId: number,
  nextStatus: Exclude<RequestStatus, "requested" | "cancelled">,
): Promise<boolean> {
  const profile = await getOwnProviderProfile(userId);
  if (!profile || profile.verificationStatus !== "verified") {
    throw new TRPCError({ code: "FORBIDDEN", message: "يتطلب هذا الإجراء ملف مقدم خدمة موثّقًا." });
  }

  const allowedPrior: RequestStatus[] =
    nextStatus === "completed" ? ["accepted"] : ["requested"];

  const [result] = await getDb()
    .update(serviceRequests)
    .set({
      requestStatus: nextStatus,
      ...(nextStatus === "declined" ? { providerHealthAccessGranted: false } : {}),
    })
    .where(
      and(
        eq(serviceRequests.id, requestId),
        eq(serviceRequests.providerId, profile.id),
        inArray(serviceRequests.requestStatus, allowedPrior),
      ),
    );

  if (Number(result.affectedRows ?? 0) === 0) {
    throw new TRPCError({
      code: "CONFLICT",
      message: "لا يمكن تحديث حالة هذا الطلب حاليًا.",
    });
  }
  return true;
}

export async function listSharedHealthRecordsForProvider(userId: number, requestId: number) {
  const profile = await getOwnProviderProfile(userId);
  if (!profile || profile.verificationStatus !== "verified") {
    throw new TRPCError({ code: "FORBIDDEN", message: "غير مسموح بالوصول إلى السجل." });
  }

  const [request] = await getDb()
    .select()
    .from(serviceRequests)
    .where(eq(serviceRequests.id, requestId))
    .limit(1);

  if (
    !request ||
    request.providerId !== profile.id ||
    request.requestStatus !== "accepted" ||
    !request.providerHealthAccessGranted ||
    !request.animalId
  ) {
    throw new TRPCError({ code: "FORBIDDEN", message: "لا توجد موافقة صالحة لقراءة هذا السجل." });
  }

  return getDb()
    .select()
    .from(healthRecords)
    .where(
      and(
        eq(healthRecords.animalId, request.animalId),
        eq(healthRecords.ownerUserId, request.ownerUserId),
      ),
    )
    .orderBy(desc(healthRecords.recordedAt), desc(healthRecords.id))
    .limit(MAX_LIST_LIMIT);
}

/**
 * F-01 & PA-06: Public verified provider search returning strictly allowlisted DTO fields,
 * escaped LIKE patterns, bounded limit, and deterministic ordering.
 */
export async function searchPublicVerifiedProviders(filters: {
  serviceCategory?: ServiceCategory;
  location?: string;
  search?: string;
  limit?: number;
  offset?: number;
}): Promise<PublicProviderDto[]> {
  const conditions = [eq(providerProfiles.verificationStatus, "verified")];

  if (filters.serviceCategory) {
    conditions.push(eq(providerProfiles.serviceCategory, filters.serviceCategory));
  }
  if (filters.location && filters.location !== "كل المناطق") {
    const escaped = `%${escapeLikePattern(filters.location)}%`;
    conditions.push(sql`${providerProfiles.location} LIKE ${escaped} ESCAPE '\\\\'`);
  }
  if (filters.search) {
    const escaped = `%${escapeLikePattern(filters.search)}%`;
    const searchCond = or(
      sql`${providerProfiles.displayName} LIKE ${escaped} ESCAPE '\\\\'`,
      sql`${providerProfiles.location} LIKE ${escaped} ESCAPE '\\\\'`,
      sql`COALESCE(${providerProfiles.description}, '') LIKE ${escaped} ESCAPE '\\\\'`,
    );
    if (searchCond) conditions.push(searchCond);
  }

  const limit = Math.min(Math.max(filters.limit ?? DEFAULT_SEARCH_LIMIT, 1), MAX_SEARCH_LIMIT);
  const offset = Math.max(filters.offset ?? 0, 0);

  return getDb()
    .select(PUBLIC_PROVIDER_COLUMNS)
    .from(providerProfiles)
    .where(and(...conditions))
    .orderBy(asc(providerProfiles.displayName), asc(providerProfiles.id))
    .limit(limit)
    .offset(offset);
}

export async function getPublicVerifiedProviderProfile(
  providerId: number,
): Promise<PublicProviderDto | null> {
  const rows = await getDb()
    .select(PUBLIC_PROVIDER_COLUMNS)
    .from(providerProfiles)
    .where(
      and(
        eq(providerProfiles.id, providerId),
        eq(providerProfiles.verificationStatus, "verified"),
      ),
    )
    .limit(1);
  return rows[0] ?? null;
}

export async function listPendingProviderApplications() {
  return getDb()
    .select()
    .from(providerProfiles)
    .where(eq(providerProfiles.verificationStatus, "pending"))
    .orderBy(asc(providerProfiles.createdAt), asc(providerProfiles.id))
    .limit(MAX_LIST_LIMIT);
}

/**
 * PA-07: Conditional update requiring status === 'pending' and checking affectedRows.
 */
export async function reviewProviderApplication(
  reviewerUserId: number,
  providerId: number,
  decision: "verified" | "rejected",
  note?: string,
): Promise<boolean> {
  const [result] = await getDb()
    .update(providerProfiles)
    .set({
      verificationStatus: decision,
      reviewedBy: reviewerUserId,
      reviewNote: note ? note.trim().slice(0, 500) : null,
      reviewedAt: new Date(),
    })
    .where(
      and(
        eq(providerProfiles.id, providerId),
        eq(providerProfiles.verificationStatus, "pending"),
      ),
    );

  if (Number(result.affectedRows ?? 0) === 0) {
    throw new TRPCError({
      code: "CONFLICT",
      message: "تمت مراجعة هذا الطلب مسبقًا أو أنه غير موجود.",
    });
  }
  return true;
}
