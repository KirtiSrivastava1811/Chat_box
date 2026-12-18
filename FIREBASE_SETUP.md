# Chat box setup

The Android client targets the named Firestore database `chatbox` in the Firebase project configured by google-services.json. Run these commands in the project root with an authorized Google account.

```powershell
npx -y firebase-tools@latest login
npx -y firebase-tools@latest firestore:databases:list --project chat-box-4bd04
npx -y firebase-tools@latest firestore:locations --project chat-box-4bd04
```

Only create the database if absent. Check Mumbai availability and pricing first. If the database already exists, review its active rules before publishing any changes.

```powershell
npx -y firebase-tools@latest firestore:databases:create chatbox --project chat-box-4bd04 --location=asia-south1 --edition=enterprise --firestore-data-access=ENABLED --mongodb-compatible-data-access=DISABLED
npx -y firebase-tools@latest deploy --only firestore:rules --project chat-box-4bd04 --dry-run
```

After a successful dry run, publish the rules.

```powershell
npx -y firebase-tools@latest deploy --only firestore:rules --project chat-box-4bd04
```

## Verification

- Enable phone sign-in, allow India in SMS regions and register SHA-1 and SHA-256 from `.\gradlew.bat :app:signingReport` for the build used. Real SMS needs Blaze. Firebase fictional test numbers do not receive SMS.
- Sign in with two separate accounts on two devices. Save B's number on A. In Connect grant contact permission and select B. Check the correct number before sending. Other contacts stay on the device.
- Send in both directions, reopen the chat and check persistence. The chat list refreshes every 30 seconds. The open conversation fetches the latest 100 messages every 10 seconds. Check usage before scaling.
- Verify a third account cannot read the chat, list the directory, change membership or impersonate a sender. Verify only the sender can delete their message. Use test accounts and a rules emulator before public release.

## Rules review

Static review only. No deployment or emulator result is implied.

```json
{
  "score": 3,
  "summary": "Private user reads, fixed chat membership, server timestamps, sender checks, bounded immutable messages and parent checks. No public collection listing.",
  "findings": [
    {"check":"Contact discovery","severity":"moderate","issue":"Signed-in users can probe exact phone numbers for registration.","recommendation":"Move lookup behind an abuse-limited service with consent controls before public release."},
    {"check":"Storage abuse","severity":"moderate","issue":"A participant can send many messages.","recommendation":"Enforce server-side quotas before scaling."}
  ]
}
```

Messages are stored as plaintext in Firestore. This implementation does not provide end-to-end encryption.
