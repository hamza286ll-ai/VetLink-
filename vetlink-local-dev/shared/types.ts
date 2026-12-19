import type {
  ACCOUNT_TYPES,
  ANIMAL_SCOPES,
  ANIMAL_SEXES,
  ANIMAL_TYPES,
  HEALTH_RECORD_TYPES,
  REQUEST_STATUSES,
  SERVICE_CATEGORIES,
  VERIFICATION_STATUSES,
} from "./const";

export type ServiceCategory = (typeof SERVICE_CATEGORIES)[number];
export type AnimalScope = (typeof ANIMAL_SCOPES)[number];
export type AnimalType = (typeof ANIMAL_TYPES)[number];
export type AnimalSex = (typeof ANIMAL_SEXES)[number];
export type HealthRecordType = (typeof HEALTH_RECORD_TYPES)[number];
export type RequestStatus = (typeof REQUEST_STATUSES)[number];
export type VerificationStatus = (typeof VERIFICATION_STATUSES)[number];
export type AccountType = (typeof ACCOUNT_TYPES)[number];
export type SiteRole = "user" | "admin";

export type WorkingHours = Record<string, string>;

/**
 * F-01 allowlisted public provider DTO.
 * Internal fields (userId, verificationStatus, reviewedBy, reviewNote, reviewedAt, timestamps)
 * MUST never be included here.
 */
export interface PublicProviderDto {
  id: number;
  displayName: string;
  serviceCategory: ServiceCategory;
  animalScope: AnimalScope;
  location: string;
  address: string | null;
  contactPhone: string;
  contactEmail: string | null;
  description: string | null;
  workingHours: WorkingHours | null;
}

export interface AuthUserDto {
  id: number;
  openId: string;
  name: string | null;
  email: string | null;
  role: SiteRole;
  teamRole: string | null;
  loginMethod: string | null;
}
