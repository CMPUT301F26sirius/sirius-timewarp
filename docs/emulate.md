# Local Firebase Emulators

The Firebase Local Emulator Suite runs Authentication, Firestore, and Storage on your computer. Debug builds of the app connect to these local services; release builds use the configured Firebase project.

## Quick Start

1. Install the [dependencies](#dependencies).
2. From the repository root, start the emulators with the saved data:

   ```bash
   ./scripts/start-with-seed.sh
   ```

   If you don't have saved data yet, create it first with [`edit-seed.sh`](../scripts/edit-seed.sh).

3. Start an Android Studio phone emulator. In another terminal, forward the Firebase ports:

   ```bash
   ./scripts/connect-emulator.sh
   ```

4. Run the app's **debug** build on that Android emulator.
5. Open the [Emulator UI](http://localhost:4000) to inspect data.

Stop the Firebase emulators with Ctrl+C in the terminal running them.

## Run with Data

`start-with-seed.sh` imports the saved data from `firebase-seed-data/`. Changes made during this session are temporary and are **not exported** when you stop the emulators. They may affect what you see until the next restart, which reloads the saved data.

The Android emulator forwarding is per device. If you restart or reconnect the Android emulator, run `./scripts/connect-emulator.sh` again.

## Seed or Edit Data

Run this when you want to create an initial dataset or keep changes made during a session:

```bash
./scripts/edit-seed.sh
```

Use the app or Emulator UI to add, change, or remove test data. Stop the emulators with Ctrl+C; the script exports the resulting Auth, Firestore, and Storage data to `firebase-seed-data/`. The next run of `start-with-seed.sh` loads that saved dataset.

The seed directory is local development data. Only share or commit it if it contains safe, non-sensitive test data.

## View Data

While the emulators are running, open the [Firebase Emulator UI](http://localhost:4000):

- **Authentication** — emulator accounts
- **Firestore** — collections and documents
- **Storage** — uploaded files

## Debug Account Switching

In debug builds, the Account screen has a debug-account selector for viewing the app as a configured user. This changes the app's selected user ID, not the underlying Firebase Auth account. Only use it with local emulator data; debug emulator rules are intentionally permissive.

## Clear or Export Data

To clear the saved dataset, stop the emulators and remove the local seed directory:

```bash
rm -rf firebase-seed-data
```

The next `edit-seed.sh` run starts with empty emulator data; use the app to create a new dataset. To export or update the seed, run `edit-seed.sh` and stop it with Ctrl+C. The exported data is stored in `firebase-seed-data/`.

## Dependencies

- **Node.js 18 or later** — install from [nodejs.org](https://nodejs.org/); npm is included.
- **Java 21 or later** — Android Studio's bundled runtime is suitable. The Firebase scripts expect Android Studio at `/Applications/Android Studio.app`.
- **Firebase CLI** — install once from a terminal:

  ```bash
  npm install -g firebase-tools
  ```

- **Android Studio and Android SDK Platform-Tools** — install Android Studio from [developer.android.com/studio](https://developer.android.com/studio). Use **Tools → SDK Manager → SDK Tools** to install Platform-Tools (`adb`), and ensure `adb` is available on your PATH.

Check the CLI installation with `firebase --version`.

## References

- [Firebase Local Emulator Suite](https://firebase.google.com/docs/emulator-suite)
- [Connect to Firestore Emulator](https://firebase.google.com/docs/emulator-suite/connect_firestore)
- [Connect to Auth Emulator](https://firebase.google.com/docs/emulator-suite/connect_auth)
- [Connect to Storage Emulator](https://firebase.google.com/docs/emulator-suite/connect_storage)
