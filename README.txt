MALLOW MUNCH - Android app (VSZANZ)

The game is app/src/main/assets/index.html (runs offline, fonts bundled).

Build on GitHub (no Android Studio needed)
  Every push to "main" (or Actions > Build Mallow Munch for Google Play >
  Run workflow) builds a signed app-release.aab. Download it from the run
  page under "Artifacts" (it comes as a .zip - unzip to get the .aab).
  Needs 4 repository secrets: KEYSTORE_BASE64, KEYSTORE_PASSWORD,
  KEY_ALIAS, KEY_PASSWORD (see signing-secrets.txt, kept separately).

Updating
  Replace index.html, raise versionCode by 1 in app/build.gradle,
  commit to main, download the new .aab, upload to Play Console.

App ID: com.vszanz.mallowmunch (permanent)
