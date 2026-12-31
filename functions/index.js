/**
 * SmartFix Cloud Functions
 *
 * Direct-dispatch order lifecycle guard (server side).
 *
 * Order status contract:
 *   PENDING_ASSIGNMENT   -> waiting for the customer to pick a technician
 *   PENDING_CONFIRMATION -> the customer picked a technician; that
 *                           technician has 2 minutes to accept or decline
 *   ASSIGNED             -> the technician accepted
 *
 * When the customer picks a technician, the app writes:
 *   technician                               = { id, name, phone, ... }
 *   status                                   = "PENDING_CONFIRMATION"
 *   timeline.pending_confirmation_at         = <ms epoch>
 *
 * This function releases expired PENDING_CONFIRMATION orders back to
 * PENDING_ASSIGNMENT so the customer can pick another technician from the
 * SAME order:
 *   status                             -> "PENDING_ASSIGNMENT"
 *   technician                         -> {} (snapshot cleared)
 *   declined_technician_ids            -> arrayUnion(technician.id)
 *   timeline.pending_confirmation_at   -> deleted
 *   timeline.accepted_at               -> deleted
 *
 * Every release write carries an updateTime precondition: if the order was
 * modified after the snapshot read (e.g. the technician accepted in the
 * last seconds of the window), the write is rejected and the order is left
 * untouched instead of being overwritten back to PENDING_ASSIGNMENT.
 *
 * The technician app runs its own 2-minute timer as the fast path; this
 * function is the authoritative fallback when the app is closed/offline.
 */
const { onSchedule } = require("firebase-functions/v2/scheduler");
const admin = require("firebase-admin");

admin.initializeApp();
const db = admin.firestore();

const STATUS_PENDING_CONFIRMATION = "PENDING_CONFIRMATION";
const STATUS_PENDING_ASSIGNMENT = "PENDING_ASSIGNMENT";
const CONFIRMATION_TIMEOUT_MS = 2 * 60 * 1000;

exports.releaseExpiredTechnicianOrders = onSchedule("every 1 minutes", async () => {
  const deadline = Date.now() - CONFIRMATION_TIMEOUT_MS;

  // Equality filter only — no composite index required; the timestamp age
  // check happens in memory.
  const snapshot = await db
    .collection("orders")
    .where("status", "==", STATUS_PENDING_CONFIRMATION)
    .limit(200)
    .get();

  let released = 0;
  let skipped = 0;

  for (const doc of snapshot.docs) {
    const order = doc.data();
    const pendingAt = order.timeline && order.timeline.pending_confirmation_at;
    if (typeof pendingAt !== "number" || pendingAt > deadline) continue;

    const technicianId = order.technician && order.technician.id;

    const updates = {
      status: STATUS_PENDING_ASSIGNMENT,
      technician: {},
      "timeline.pending_confirmation_at": admin.firestore.FieldValue.delete(),
      "timeline.accepted_at": admin.firestore.FieldValue.delete(),
      updated_at: Date.now(),
    };
    if (technicianId) {
      updates.declined_technician_ids = admin.firestore.FieldValue.arrayUnion(technicianId);
    }

    try {
      // lastUpdateTime precondition: the write fails if anything (an accept,
      // a decline, another run) touched this order after the snapshot read,
      // so a just-accepted order is never overwritten back to PENDING_ASSIGNMENT.
      await doc.ref.update(updates, { lastUpdateTime: doc.updateTime });
      released += 1;
    } catch (err) {
      skipped += 1;
      console.warn(
        `Skipped order ${doc.id} (changed after the snapshot read): ${err.message}`
      );
    }
  }

  if (released > 0) {
    console.log(
      `Released ${released} expired order(s) back to ${STATUS_PENDING_ASSIGNMENT}`
    );
  }
  if (skipped > 0) {
    console.log(`Skipped ${skipped} order(s) that changed after the snapshot read`);
  }
});
