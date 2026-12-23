# Test the Huni 0.9.27 in-app update

The tests below check an update from a lower `versionCode` (52) to 53. Android only accepts
an update when both APKs use the same package name (`com.remycamiguel.huni`) and the same
signing key. A debug APK cannot update a release APK because debug uses its own key and ID.

## 1. Build or get the APKs

1. Build the release APKs for all flavors:
   `./gradlew assembleFossRelease assembleGmsRelease assembleIzzyRelease`
2. Sign the APKs with the release key. The release workflow does this and uploads:
   `Huni.apk`, `Huni-with-Google-Cast.apk`, `Huni-izzy.apk`, their `.sha256` files, and
   `mapping-foss.txt`, `mapping-gms.txt`, `mapping-izzy.txt`.
3. Keep the signed 0.9.26 (52) APK from the GitHub release `v0.9.26` for the same flavor.
   Do not use an APK with a different key.

For a local lower-version test, you can also use a temporary build with
`versionCode = 52` and sign it with the same release key. Do not commit that change.

## 2. Install the old version

1. Uninstall any existing Huni build that uses another key.
2. Install `v0.9.26` `Huni.apk` (foss, versionCode 52).
3. Open Huni and skip or finish onboarding.

## 3. Test the launch prompt and Check for updates

1. Make sure the phone has internet access and that GitHub has a stable `v0.9.27` release.
   The release must contain the matching APK and its `.sha256` file.
2. Open Huni. After startup, the update dialog appears with version `0.9.27` and release
   notes. Tap **Later**.
3. Open **Settings → Updates**. Tap **Check for updates**. The same version and notes appear
   with **Update** and **Later**.
4. Close and reopen Huni on the same day. Huni must use its daily cache, not call GitHub
   again, and must not show the prompt after you tapped Later.
5. Tap **Check for updates** again. This forced check must contact GitHub.

## 4. Test the in-app download

1. Tap **Update**. Keep Huni open.
2. Check the progress dialog: it shows the percent and the downloaded size.
3. Tap **Cancel** during the download. The state changes to cancelled. Tap **Retry**.
4. Start the download again and let it finish. Huni then checks:
   - SHA-256 checksum
   - package name
   - signing certificate
   - higher `versionCode` (53 > 52)
5. On a fresh install, Android asks to allow installs from Huni. Tap **Open settings**,
   enable **Allow from this source**, return to Huni, and continue.
6. Android shows its install confirmation screen. Tap **Install**. The app closes or
   restarts and Settings → Updates shows version `0.9.27 (53)`.

## 5. Test error cases

- **Offline:** turn on airplane mode, then tap **Check for updates**. Huni shows the offline
  message and does not crash.
- **Low storage:** fill the storage until less than the APK size is free, then tap
  **Update**. Huni stops before downloading and shows the storage message.
- **Bad checksum:** replace the `.sha256` asset in a test release with a wrong value. Huni
  removes the file and shows the checksum message.
- **Wrong asset:** publish a test release without a matching flavor/ABI APK. Huni shows
  "This release has no APK for this build and device."
- **Install denied:** on the Android confirmation screen, tap Cancel. Huni shows a failed
  install message with **Retry**.

## 6. Test the IzzyOnDroid build

1. Install `Huni-izzy.apk` (versionCode 53).
2. Open **Settings → Updates**. The screen says that updates come from the app store and
   shows no check or download button.
3. Confirm that no update request is sent on launch.

## 7. Test the player three-dot menu

1. Play a song and open the expanded player.
2. Tap the three-dot button. The player menu opens without a crash.
3. Tap **Add to playlist**. The playlist dialog opens normally.
4. Repeat on the queue screen and with the **Listen together** and **Details** actions.
