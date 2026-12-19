import { initializeApp } from "firebase-admin/app";
import { FieldValue, Timestamp, getFirestore } from "firebase-admin/firestore";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { getMessaging } from "firebase-admin/messaging";
import * as logger from "firebase-functions/logger";

initializeApp();

const DATABASE_ID = "ai-studio-android-0db1a855-4968-4afb-8ac4-d88e69020dcc";
const INACTIVITY_LIMIT_MS = 30 * 60 * 1000; // 30 minutes
const MAX_MATCH_DISTANCE_KM = 15.0;

function haversineDistanceKm(
  lat1: number,
  lon1: number,
  lat2: number,
  lon2: number,
): number {
  const earthRadiusKm = 6371.0;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const rLat1 = (lat1 * Math.PI) / 180;
  const rLat2 = (lat2 * Math.PI) / 180;

  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(rLat1) * Math.cos(rLat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
  const c = 2 * Math.asin(Math.min(1, Math.sqrt(a)));
  return earthRadiusKm * c;
}

/**
 * Scheduled Cloud Function:
 * Automatically sets `isAvailable = false` and `status = "offline"` for any vet who:
 * 1) has not sent a heartbeat (`lastOnlineAt`) for more than 30 minutes, OR
 * 2) has an expired `autoOffAt` timer (1 hour / 3 hours).
 */
export const autoOfflineInactiveVets = onSchedule("every 5 minutes", async () => {
  const db = getFirestore(DATABASE_ID);
  const nowMs = Date.now();
  const inactivityCutoff = Timestamp.fromMillis(nowMs - INACTIVITY_LIMIT_MS);
  const nowTimestamp = Timestamp.fromMillis(nowMs);

  const onlineSnapshot = await db
    .collection("vets")
    .where("isAvailable", "==", true)
    .get();

  if (onlineSnapshot.empty) {
    logger.info("No online vets found to inspect.");
    return;
  }

  const batch = db.batch();
  let updatedCount = 0;

  for (const doc of onlineSnapshot.docs) {
    const data = doc.data();
    const lastOnlineAt = data.lastOnlineAt as Timestamp | undefined;
    const autoOffAt = data.autoOffAt as Timestamp | undefined;

    const isInactive =
      !lastOnlineAt || lastOnlineAt.toMillis() < inactivityCutoff.toMillis();
    const isTimerExpired =
      autoOffAt != null && autoOffAt.toMillis() <= nowTimestamp.toMillis();

    if (isInactive || isTimerExpired) {
      batch.update(doc.ref, {
        isAvailable: false,
        status: "offline",
        previousStatus: "offline",
        autoOffAt: null,
        updatedAt: FieldValue.serverTimestamp(),
      });
      updatedCount += 1;
    }
  }

  if (updatedCount > 0) {
    await batch.commit();
  }

  logger.info("autoOfflineInactiveVets completed", {
    inspected: onlineSnapshot.size,
    setOffline: updatedCount,
  });
});

/**
 * Firestore Trigger (requires FCM enabled in Firebase Console):
 * When an owner creates a new request, notifies ONLY verified, available vets
 * within 15 km. Offline and busy vets are NEVER spammed.
 */
export const notifyAvailableVetsOnRequest = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "requests/{requestId}",
  },
  async (event) => {
    const snapshot = event.data;
    if (!snapshot) return;

    const requestData = snapshot.data();
    if (requestData.status !== "open") {
      // Scheduled requests wait until the vet goes online.
      return;
    }

    const ownerLat = Number(requestData.ownerLatitude);
    const ownerLon = Number(requestData.ownerLongitude);
    if (!Number.isFinite(ownerLat) || !Number.isFinite(ownerLon)) return;

    const db = getFirestore(DATABASE_ID);
    const eligibleVets = await db
      .collection("vets")
      .where("isVerified", "==", true)
      .where("isAvailable", "==", true)
      .where("status", "==", "available")
      .get();

    const matchedVetIds: string[] = [];
    const tokens: string[] = [];

    for (const vetDoc of eligibleVets.docs) {
      const vet = vetDoc.data();
      const vetLat = Number(vet.latitude);
      const vetLon = Number(vet.longitude);
      if (!Number.isFinite(vetLat) || !Number.isFinite(vetLon)) continue;

      const distKm = haversineDistanceKm(ownerLat, ownerLon, vetLat, vetLon);
      if (distKm <= MAX_MATCH_DISTANCE_KM) {
        matchedVetIds.push(vetDoc.id);
        // Optional FCM token stored in a private server-only subcollection/doc:
        const tokenDoc = await db
          .collection("vets")
          .doc(vetDoc.id)
          .collection("private")
          .doc("messaging")
          .get();
        const fcmToken = tokenDoc.data()?.fcmToken;
        if (typeof fcmToken === "string" && fcmToken.length > 0) {
          tokens.push(fcmToken);
        }
      }
    }

    if (tokens.length > 0) {
      await getMessaging().sendEachForMulticast({
        tokens,
        notification: {
          title: "طلب خدمة بيطرية جديد بالقرب منك",
          body: `طلب في منطقة ${String(requestData.region ?? "")} ضمن نطاق 15 كم.`,
        },
        data: {
          requestId: event.params.requestId,
          type: "new_vet_request",
        },
      });
    }

    logger.info("notifyAvailableVetsOnRequest completed", {
      requestId: event.params.requestId,
      matchedVets: matchedVetIds.length,
      tokensNotified: tokens.length,
    });
  },
);
