import { describe, expect, it } from 'vitest';
import fs from 'node:fs';
import path from 'node:path';

/**
 * Static and structural verification tests for HIDAYA Firestore Security Rules
 * and blueprint schema alignment (matches security_spec.md Dirty Dozen invariants).
 */
describe('Firestore Security Rules & Blueprint Integrity', () => {
  const rulesPath = path.resolve(process.cwd(), 'firestore.rules');
  const blueprintPath = path.resolve(process.cwd(), 'firebase-blueprint.json');
  const rules = fs.readFileSync(rulesPath, 'utf8');
  const blueprint = JSON.parse(fs.readFileSync(blueprintPath, 'utf8'));

  it('uses rules_version = 2 and global default-deny catch-all', () => {
    expect(rules).toContain("rules_version = '2';");
    expect(rules).toContain('match /{document=**}');
    expect(rules).toContain('allow read, write: if false;');
  });

  it('requires verified email authentication and strict owner isolation on all user collections', () => {
    expect(rules).toContain('request.auth.token.email_verified == true');
    expect(rules).toContain('request.auth.uid == userId');
    expect(rules).toContain('allow list: if false;'); // /users root list denied
  });

  it('enforces validation blueprints, path ID checks, and server timestamp integrity', () => {
    expect(rules).toContain('isValidId(userId)');
    expect(rules).toContain('isValidUserProfile(');
    expect(rules).toContain('isValidUserSettings(');
    expect(rules).toContain('isValidUserProgress(');
    expect(rules).toContain('isValidUserFavorite(');
    expect(rules).toContain('isValidUserReminder(');
    expect(rules).toContain('isValidWorshipLog(');
    expect(rules).toContain('incoming().updatedAt == request.time');
    expect(rules).toContain('incoming().createdAt == existing().createdAt');
  });

  it('covers every Firestore collection declared in firebase-blueprint.json', () => {
    const paths = Object.keys(blueprint.firestore);
    expect(paths).toContain('/users/{userId}');
    expect(paths).toContain('/users/{userId}/settings/{settingDocId}');
    expect(paths).toContain('/users/{userId}/progress/{progressDocId}');
    expect(paths).toContain('/users/{userId}/favorites/{favoriteId}');
    expect(paths).toContain('/users/{userId}/reminders/{reminderId}');
    expect(paths).toContain('/users/{userId}/worshipLogs/{dateKey}');

    expect(rules).toContain('match /users/{userId}');
    expect(rules).toContain('match /settings/{settingDocId}');
    expect(rules).toContain('match /progress/{progressDocId}');
    expect(rules).toContain('match /favorites/{favoriteId}');
    expect(rules).toContain('match /reminders/{reminderId}');
    expect(rules).toContain('match /worshipLogs/{dateKey}');
  });
});
