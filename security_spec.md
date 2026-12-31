# HIDAYA Security Specification & Payload-First TDD

## 1. Data Invariants
1. **Strict Ownership Isolation**: Every document under `/users/{userId}` and its subcollections (`settings`, `progress`, `favorites`, `reminders`, `worshipLogs`) can only be read, created, updated, or deleted by the authenticated owner whose `request.auth.uid == userId` and `request.auth.token.email_verified == true`.
2. **No Cross-User Scraping**: Blanket `allow list` without owner verification is forbidden. Listing `/users` root collection is completely denied; listing subcollections requires `request.auth.uid == userId && resource.data.userId == request.auth.uid`.
3. **Strict Schema & Key Containment**: All writes validate `keys().hasAll(...) && keys().hasOnly(...)` on `create`, and `affectedKeys().hasOnly(...)` inside explicit action branches on `update`, blocking shadow fields such as `role` or `isAdmin`.
4. **Temporal & Immutable Field Integrity**: `createdAt` and `uid`/`userId` are immutable after creation; `createdAt` and `updatedAt` must equal `request.time`.
5. **Volumetric Bounds**: Every string has `.size()` bounds; every array has `.size() <= MAX` bounds; every document ID matches `^[a-zA-Z0-9_\\-]+$` and `<= 128` chars.
6. **Health Ping**: `/test/connection` is read-only (`allow get: if true; allow list, write: if false;`) for SDK connectivity validation.

## 2. The "Dirty Dozen" Attack Payloads (All Must Return PERMISSION_DENIED)
1. Unauthenticated read of `/users/userA`.
2. Authenticated User B attempting `get` on `/users/userA`.
3. Authenticated User B attempting `list` on `/users/userA/favorites`.
4. Authenticated User A creating `/users/userA` with `uid: "userB"` (Identity spoofing).
5. Authenticated User A creating `/users/userA` with shadow field `isAdmin: true` (Privilege escalation).
6. Authenticated User A creating `/users/userA` with unverified email (`email_verified: false`).
7. Authenticated User A creating `/users/userA/favorites/fav1` with a 2KB oversized `id` string (ID poisoning).
8. Authenticated User A creating `/users/userA/settings/preferences` with `language: "fr"` (Invalid enum).
9. Authenticated User A updating `/users/userA` attempting to mutate `createdAt` (Immortal field mutation).
10. Authenticated User A updating `/users/userA/progress/tracker` with `lastReadSurah: 999` (Out-of-bounds integer > 114).
11. Authenticated User A creating `/users/userA/worshipLogs/2026-11-25` with > 5 items in `prayersCompleted` (Unbounded array injection).
12. Authenticated User A writing to an unlisted collection `/admins/userA` (Global default-deny safety net).
