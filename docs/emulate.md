# Firebase Local Emulator Setup

This guide explains how to run Timewarp with Firebase emulators locally on your development machine.

## Overview

The Firebase Local Emulator Suite emulates:
- **Firebase Authentication** (port 9099) — anonymous user accounts
- **Cloud Firestore** (port 8080) — database collections and documents
- **Cloud Storage** (port 9199) — image files
- **Emulator UI** (port 4000) — visual inspection and management of all data

The app automatically connects to emulators in **debug builds** and to production Firebase in **release builds**.

## Prerequisites

- **Node.js 18+** — `node --version` to verify
- **Java 21+** — Android Studio's bundled Java works
- **Firebase CLI** — installed globally (provided)

## Quick Start

### First Run: Create Seed Data

```bash
# Start emulators and prepare for data population
./scripts/emulate.sh
```

1. Start an Android Studio emulator, then forward the emulator service ports:
   ```bash
   ./scripts/connect-emulator.sh
   ```

2. Build and run the app on that emulator from Android Studio. Use it to register, create campsites, lotteries, and reservations.

3. When done, press **Ctrl+C** in the Firebase terminal. Data is **automatically saved** to `firebase-seed-data/`.

### Subsequent Runs: Use Seed Data

```bash
# Start with the saved seed data (read-only)
./scripts/seed.sh
```

This runs emulators in **read-only mode** — changes made in the app are **not saved** when you stop the emulators. This is ideal for:
- **Development** — consistent, reproducible test data
- **Demo** — showing fixed app state without accidents
- **CI/CD** — automated testing with predictable data

### Edit Seed Data

To modify seed data, use the edit mode script:

```bash
./scripts/emulate.sh
```

Changes made in the app will be saved when you press **Ctrl+C**.

## Project Configuration

| Setting | Value |
|---------|-------|
| **Project ID** | `timewarp-a1a7b` |
| **Config File** | `firebase.emulator.json` |
| **Seed Data** | `firebase-seed-data/` |
| **Java** | Android Studio bundled (auto-set by scripts) |

## Viewing Data

While emulators are running, open **http://localhost:4000** in your browser:

### Authentication Tab
View all registered users (anonymous accounts in this app).

### Firestore Tab
Inspect collections:
- `users` — user profiles
- `campsite` — campsite listings
- `lottery` — lottery entries
- `reservation` — campsite reservations
- `notification` — user notifications
- `rating` — campsite ratings
- `message` — user messages
- `images` — image metadata

### Storage Tab
View uploaded images and their files.

## Debug Account Switching

In debug builds, the Account screen includes a **Debug account** dropdown. It defaults to the configured campsite owner UID (`VetUGtgcgJIZlt6ldRVgSHz5eapG`). Entrant and Admin options are visible but disabled until their user IDs are configured in `FirebaseAuthRepository`.

This switches the app's selected user ID only; it does not switch the underlying Firebase Auth account. The local emulator's permissive rules allow this for development. Deleting while impersonating removes the selected app user's profile and related data, then clears the selection while keeping the underlying anonymous Firebase Auth account signed in.

## Common Tasks

### Clear All Data

```bash
# Delete the seed data directory
rm -rf firebase-seed-data/

# Start fresh
./scripts/emulate.sh
```

### Export Data for Sharing

Seed data is stored in `firebase-seed-data/` as JSON. Commit this to git for team collaboration:

```bash
git add firebase-seed-data/
git commit -m "Add Firebase seed data"
```

**Note:** Only commit non-sensitive test data. Never commit production user information.

### Run App Against Production

Release builds automatically connect to production Firebase:

```bash
# Android Studio: Build → Select Release
# Or via gradle: ./gradlew assembleRelease
```

Debug builds always use emulators when installed.

## Troubleshooting

### Emulators Won't Start
```
Error: JAVA_HOME not set or Java not found
```
The scripts automatically use Android Studio's Java. Ensure Android Studio is installed at `/Applications/Android Studio.app`.

### App Can't Connect to Emulators
- Ensure Firebase emulators are running: http://localhost:4000 should load.
- Start the Android Studio emulator, then run `./scripts/connect-emulator.sh`.
- Run the app as a **debug build** from Android Studio.
- If you just changed the emulator configuration, rebuild and reinstall the debug app.
- ADB forwarding is per-device and is removed when the emulator disconnects; rerun the helper after reconnecting.
- This setup is for an Android Studio emulator. A physical phone needs a different host address and network/firewall setup.

### Cleartext Traffic Errors
Debug builds include a network security policy allowing HTTP (cleartext) traffic to the local emulator endpoints. This is **debug-only** and not used in release builds.

### Data Isn't Persisting
If using `./scripts/seed.sh`, data is intentionally **read-only**. Use `./scripts/emulate.sh` to save changes.

## Technical Details

### How Emulator Detection Works

The app checks `BuildConfig.DEBUG` at initialization:

```kotlin
// In FirebaseModule.kt
if (BuildConfig.DEBUG) {
    firestore.useEmulator("127.0.0.1", 8080)
    auth.useEmulator("127.0.0.1", 9099)
    storage.useEmulator("127.0.0.1", 9199)
}
```

Android's `adb reverse` forwards these device loopback ports to the Mac. This keeps the Firebase emulators bound to local interfaces instead of exposing the permissive development rules to other devices on the network.

### Security Rules

The local emulator rules (in `firestore.emulator.rules` and `storage.emulator.rules`) are **permissive for development**:

```
match /{document=**} {
  allow read, write: if true;
}
```

Production rules (deployed via Firebase Console) are separate and secure.

## Next Steps

- Run `./scripts/emulate.sh` to create your first seed dataset
- Run `./scripts/connect-emulator.sh` after starting the Android emulator
- Browse **http://localhost:4000** to understand the data structure
- Use `./scripts/seed.sh` during development for fast, consistent iterations

## References

- [Firebase Local Emulator Suite](https://firebase.google.com/docs/emulator-suite)
- [Connect to Firestore Emulator](https://firebase.google.com/docs/emulator-suite/connect_firestore)
- [Connect to Auth Emulator](https://firebase.google.com/docs/emulator-suite/connect_auth)
- [Connect to Storage Emulator](https://firebase.google.com/docs/emulator-suite/connect_storage)
