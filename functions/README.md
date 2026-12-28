# SmartFix Cloud Functions

Server-side guard for the **Direct Dispatch** confirmation window.

## Contract

When a customer picks a technician, the app sets the order to
`PENDING_CONFIRMATION` and stamps `timeline.pending_confirmation_at`.
The technician has **2 minutes** to accept or decline.

- The technician app runs a client-side 2-minute timer per incoming order
  (fast path, exact UX).
- `releaseExpiredTechnicianOrders` (scheduled every minute) is the
  authoritative fallback for technicians whose app is closed or offline.
  It moves expired orders back to `PENDING_ASSIGNMENT` so the customer can
  pick another technician from the same order, records the expired
  technician in `declined_technician_ids`, and clears the technician
  snapshot + deadline.

All transitions are guarded by the status check (client + server), so a
double decline / double accept is always a safe no-op or a clear error.

## Deploy

Cloud Functions v2 require the **Blaze plan** (a billing account must be
linked to the Firebase project — the function itself stays inside the
free quota for this workload; the plan is needed only to enable deploys).

```bash
npm --prefix functions install
firebase deploy --only functions --project <PROJECT_ID>
```

After deploying, watch the first runs in:

```bash
firebase functions:log
```

## Notes

- `declined_technician_ids` on the order document is consumed by the
  customer side to exclude technicians who already declined/timed out
  from the pick-again list (to be wired with the technicians list screen).
- The customer notification ("your technician declined, pick another")
  needs the customer's `fcm_token` in `users/{uid}` + a follow-up Cloud
  Function trigger; not included in this pass.
- No composite Firestore index is required by this function: the query
  filters only on `status` (single-field index) and checks the timestamp
  age in memory.
