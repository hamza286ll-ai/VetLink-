const test = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const HOST = '127.0.0.1';
const PORT = 8085;

function baseVetDoc(uid, overrides = {}) {
  const now = new Date();
  return {
    ownerUid: uid,
    displayName: 'د. أحمد محمود',
    region: 'الخرطوم',
    specialty: 'طب بيطري عام',
    isAvailable: false,
    status: 'offline',
    previousStatus: 'offline',
    isVerified: false,
    latitude: 15.5007,
    longitude: 32.5599,
    autoOffMode: 'manual',
    onlineSecondsToday: 0,
    requestsReceivedToday: 0,
    requestsMissedToday: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function baseRequestDoc(ownerId, overrides = {}) {
  const now = new Date();
  return {
    ownerId,
    region: 'الخرطوم',
    categoryId: 'doctors',
    description: 'فحص دوري وتطعيم لحيوان أليف',
    ownerLatitude: 15.5007,
    ownerLongitude: 32.5599,
    status: 'scheduled',
    scheduledFor: new Date(now.getTime() + 24 * 60 * 60 * 1000),
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test('Firestore security rules for VetLink availability and requests', async (t) => {
  const rules = fs.readFileSync('firestore.rules', 'utf8');
  const testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: HOST,
      port: PORT,
    },
  });

  try {
    await testEnv.clearFirestore();

    const unauthDb = testEnv.unauthenticatedContext().firestore();
    const vet1Db = testEnv.authenticatedContext('vet_1').firestore();
    const vet2Db = testEnv.authenticatedContext('vet_2').firestore();
    const ownerDb = testEnv.authenticatedContext('owner_1').firestore();

    await t.test('unauthenticated reads and writes are denied', async () => {
      await assertFails(unauthDb.collection('vets').doc('vet_1').get());
      await assertFails(unauthDb.collection('vets').doc('vet_1').set(baseVetDoc('vet_1')));
      await assertFails(unauthDb.collection('requests').doc('req_1').get());
    });

    await t.test('vet can create own unverified profile and cannot self-verify', async () => {
      await assertFails(
        vet1Db.collection('vets').doc('vet_1').set(baseVetDoc('vet_1', { isVerified: true }))
      );
      await assertFails(
        vet1Db.collection('vets').doc('vet_2').set(baseVetDoc('vet_2'))
      );
      await assertSucceeds(
        vet1Db.collection('vets').doc('vet_1').set(baseVetDoc('vet_1'))
      );
    });

    await t.test('vet can toggle own availability and autoOffAt, never another vet or isVerified', async () => {
      const now = new Date();
      await assertSucceeds(
        vet1Db.collection('vets').doc('vet_1').update({
          isAvailable: true,
          status: 'available',
          previousStatus: 'available',
          availableSince: now,
          lastOnlineAt: now,
          autoOffMode: 'one_hour',
          autoOffAt: new Date(now.getTime() + 60 * 60 * 1000),
          updatedAt: now,
        })
      );

      // Consistency invariant: offline/busy cannot advertise isAvailable == true
      await assertFails(
        vet1Db.collection('vets').doc('vet_1').update({
          isAvailable: true,
          status: 'offline',
          updatedAt: now,
        })
      );

      // Consultation Busy state
      await assertSucceeds(
        vet1Db.collection('vets').doc('vet_1').update({
          isAvailable: false,
          status: 'busy',
          previousStatus: 'available',
          updatedAt: now,
        })
      );

      // Clearing autoOffAt with null is permitted
      await assertSucceeds(
        vet1Db.collection('vets').doc('vet_1').update({
          isAvailable: false,
          status: 'offline',
          previousStatus: 'offline',
          autoOffAt: null,
          autoOffMode: 'manual',
          updatedAt: now,
        })
      );

      // Cannot escalate isVerified
      await assertFails(
        vet1Db.collection('vets').doc('vet_1').update({
          isVerified: true,
          updatedAt: now,
        })
      );

      // Another vet cannot update vet_1
      await assertFails(
        vet2Db.collection('vets').doc('vet_1').update({
          isAvailable: false,
          status: 'offline',
          updatedAt: now,
        })
      );
    });

    await t.test('owner list query must filter verified vets; unfiltered list denied', async () => {
      await testEnv.withSecurityRulesDisabled(async (ctx) => {
        await ctx.firestore().collection('vets').doc('vet_verified').set(
          baseVetDoc('vet_verified', {
            isVerified: true,
            isAvailable: true,
            status: 'available',
            previousStatus: 'available',
          })
        );
      });

      await assertFails(ownerDb.collection('vets').get());
      await assertSucceeds(
        ownerDb.collection('vets').where('isVerified', '==', true).get()
      );
      await assertFails(ownerDb.collection('vets').doc('vet_1').get());
      await assertSucceeds(ownerDb.collection('vets').doc('vet_verified').get());
    });

    await t.test('owner creates scheduled request, can cancel, terminal lock blocks post-update', async () => {
      const now = new Date();
      await assertSucceeds(
        ownerDb.collection('requests').doc('req_1').set(baseRequestDoc('owner_1'))
      );

      await assertFails(vet2Db.collection('requests').doc('req_1').get());

      await assertSucceeds(
        ownerDb.collection('requests').doc('req_1').update({
          status: 'cancelled',
          updatedAt: now,
        })
      );

      await assertFails(
        ownerDb.collection('requests').doc('req_1').update({
          status: 'open',
          updatedAt: now,
        })
      );
    });

    await t.test('assigned vet can confirm arrival, send raised final price, and complete request', async () => {
      const now = new Date();
      await assertSucceeds(
        ownerDb.collection('requests').doc('req_2').set(
          baseRequestDoc('owner_1', {
            status: 'open',
            assignedVetId: 'vet_1',
            vetConfirmedEnRoute: false,
            vetPriceNote: '',
          })
        )
      );
      // Over raised cap (250,000) must fail
      await assertFails(
        vet1Db.collection('requests').doc('req_2').update({
          status: 'accepted',
          quotedPriceSdg: 300000,
          vetConfirmedEnRoute: true,
          vetPriceNote: 'مبلغ أعلى من السقف',
          updatedAt: now,
        })
      );
      // Valid raised price sent by assigned vet
      await assertSucceeds(
        vet1Db.collection('requests').doc('req_2').update({
          status: 'accepted',
          quotedPriceSdg: 85000,
          vetConfirmedEnRoute: true,
          vetPriceNote: 'في الطريق إليك خلال 20 دقيقة',
          updatedAt: now,
        })
      );
      // Owner cannot tamper with quotedPriceSdg
      await assertFails(
        ownerDb.collection('requests').doc('req_2').update({
          status: 'cancelled',
          quotedPriceSdg: 1000,
          updatedAt: now,
        })
      );
      await assertSucceeds(
        vet1Db.collection('requests').doc('req_2').update({
          status: 'completed',
          updatedAt: now,
        })
      );
      await assertFails(
        vet1Db.collection('requests').doc('req_2').update({
          status: 'cancelled',
          updatedAt: now,
        })
      );
    });
  } finally {
    await testEnv.cleanup();
  }
});
