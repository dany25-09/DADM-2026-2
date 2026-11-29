# Implementation Plan — Reto 12: Google Sign-In con Firebase (Credential Manager)

Delegated Google authentication via Firebase Auth in the existing Jetpack Compose app
(`com.example.autenticacion`). Modern stack only: Credential Manager (`androidx.credentials`)
+ Google ID helper (`com.google.android.libraries.identity.googleid`) to get a Google ID
token, then `FirebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))`.
No `play-services-auth` `GoogleSignInClient` (deprecated 2024). No passwords, no local
credential storage.

## Design decisions (made during exploration; no design doc was provided)

- **Versions (verified via official release notes, Nov 2026):** `firebase-bom` **35.2.0**,
  `google-services` plugin **4.6.0**, `androidx.credentials` **1.6.0** (latest *stable*; 1.7.0 is
  alpha), `googleid` **1.2.1** (latest stable). Rationale: match the project's existing
  "latest stable via version catalog" posture; avoid alpha.
- **No `kotlinx-coroutines-play-services`.** The Credential Manager APIs are already `suspend`,
  so we call them from `viewModelScope`. The Firebase step uses `signInWithCredential(...)
  .addOnCompleteListener { }` instead of `.await()`, which removes the only reason to add that
  dependency. Fewer deps, simpler.
- **State holder = `AndroidViewModel` + `StateFlow<AuthUiState>`** (lifecycle
  `viewmodel-compose`). Rationale: the sign-in flow is an async coroutine that must survive
  recomposition and config changes; an Activity-held `remember` state would lose the in-flight
  call. `AndroidViewModel` gives the `Application` context that `CredentialManager.create` and
  `getString` need without leaking the Activity.
- **Build-without-real-Firebase constraint:** the `google-services` plugin fails configuration
  if `app/google-services.json` is missing, so we commit a syntactically valid *placeholder*
  with the real `package_name`/`applicationId` (`com.example.autenticacion`) and dummy ids. The
  plugin validates JSON shape and that a `client` entry matches the applicationId; it does not
  contact the network, so a well-formed dummy lets `:app:compileDebugKotlin` and Gradle sync
  pass. Real values are swapped in by the student per `SETUP.md`.
- **Web client id** lives in `strings.xml` as `default_web_client_id` with a TODO placeholder,
  read via `getString(R.string.default_web_client_id)`. Keeping it out of code lets the student
  configure it without touching Kotlin.
- **Package layout:** new `com.example.autenticacion.auth` package for the auth logic
  (`AuthViewModel`, `AuthUiState`) and a `SignInScreen` composable file; `MainActivity` only wires
  the theme + screen. Matches the task's "keep MainActivity minimal" instruction.

## Verification command (run from project root on Windows PowerShell)

```
.\gradlew.bat :app:compileDebugKotlin --warning-mode all
```

Expected: `BUILD SUCCESSFUL`. Kotlin compiles and the `google-services` plugin does NOT fail
configuration with the placeholder `google-services.json`. (`:app:assembleDebug` is the heavier
alternative if a full APK build is wanted.) Record the exact command and its result.

---

# Implementation Plan

- [ ] 1. Add the version catalog entries for Firebase, Credential Manager, Google ID and the
      Google Services plugin, matching the existing catalog style (versions in `[versions]`,
      libraries in `[libraries]`, plugin in `[plugins]`).
      Add to `[versions]`: `firebaseBom = "35.2.0"`, `credentials = "1.6.0"`,
      `googleid = "1.2.1"`, `googleServices = "4.6.0"`.
      Add to `[libraries]`:
      `firebase-bom = { group = "com.google.firebase", name = "firebase-bom", version.ref = "firebaseBom" }`,
      `firebase-auth = { group = "com.google.firebase", name = "firebase-auth" }` (no version — from BoM),
      `androidx-credentials = { group = "androidx.credentials", name = "credentials", version.ref = "credentials" }`,
      `androidx-credentials-play-services-auth = { group = "androidx.credentials", name = "credentials-play-services-auth", version.ref = "credentials" }`,
      `googleid = { group = "com.google.android.libraries.identity.googleid", name = "googleid", version.ref = "googleid" }`.
      Add to `[plugins]`:
      `google-services = { id = "com.google.gms.google-services", version.ref = "googleServices" }`,
      and `androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleRuntimeKtx" }` added to `[libraries]` (reuse existing `lifecycleRuntimeKtx = 2.11.1`).
      Files: `gradle/libs.versions.toml`
      Verify: part of the build in step 7; catalog alone is not independently runnable, so no separate command. (Completes with step 2/3 which reference these aliases.)

- [ ] 2. Register the Google Services plugin at the root (applied false) so the app module can
      apply it.
      Add `alias(libs.plugins.google.services) apply false` to the `plugins { }` block in the root
      build file (alongside the existing `android.application` / `kotlin.compose` lines).
      Files: `build.gradle.kts`
      Verify: part of step 7 build.

- [ ] 3. Apply the Google Services plugin and add the new dependencies in the app module.
      In `plugins { }` add `alias(libs.plugins.google.services)`. In `dependencies { }` add:
      `implementation(platform(libs.firebase.bom))`, `implementation(libs.firebase.auth)`,
      `implementation(libs.androidx.credentials)`,
      `implementation(libs.androidx.credentials.play.services.auth)`,
      `implementation(libs.googleid)`,
      `implementation(libs.androidx.lifecycle.viewmodel.compose)`.
      Do NOT add `play-services-auth` and do NOT add `kotlinx-coroutines-play-services`.
      Files: `app/build.gradle.kts`
      Verify: part of step 7 build (this step will fail Gradle sync until step 4 supplies the
      placeholder `google-services.json`, so steps 3 and 4 land together before verifying).

- [ ] 4. Create the placeholder `google-services.json` so the plugin passes configuration
      without a real Firebase project. Use a well-formed structure whose `client_info.
      android_client_info.package_name` is exactly `com.example.autenticacion`, with clearly
      dummy `project_number`, `project_id`, `mobilesdkappid`, `current_key`, and one `oauth_client`
      entry. Mark it as a replaceable placeholder (the real file comes from Firebase per SETUP.md).
      Content:
      ```json
      {
        "project_info": {
          "project_number": "000000000000",
          "project_id": "autenticacion-placeholder",
          "storage_bucket": "autenticacion-placeholder.appspot.com"
        },
        "client": [
          {
            "client_info": {
              "mobilesdk_app_id": "1:000000000000:android:0000000000000000000000",
              "android_client_info": {
                "package_name": "com.example.autenticacion"
              }
            },
            "oauth_client": [
              {
                "client_id": "000000000000-placeholder.apps.googleusercontent.com",
                "client_type": 3
              }
            ],
            "api_key": [
              {
                "current_key": "AIzaSyPLACEHOLDER_REPLACE_WITH_REAL_KEY00"
              }
            ],
            "services": {
              "appinvite_service": {
                "other_platform_oauth_client": [
                  {
                    "client_id": "000000000000-placeholder.apps.googleusercontent.com",
                    "client_type": 3
                  }
                ]
              }
            }
          }
        ],
        "configuration_version": "1"
      }
      ```
      Files: `app/google-services.json`
      Verify: part of step 7 build — Gradle configuration with the plugin must not fail. If the
      dummy still fails plugin validation at verify time, keep the plugin applied, keep the file,
      and record the exact plugin error for the student in SETUP.md (fallback per task note).

- [ ] 5. Add the Web client id string and sign-in UI strings to `strings.xml`, and keep
      `app_name`. Add `default_web_client_id` as a TODO placeholder plus Spanish UI strings.
      Add:
      `<string name="default_web_client_id" translatable="false">TODO_REEMPLAZAR_WEB_CLIENT_ID.apps.googleusercontent.com</string>`,
      `<string name="sign_in_title">Reto 12 — Autenticación con Google</string>`,
      `<string name="sign_in_google">Iniciar sesión con Google</string>`,
      `<string name="sign_out">Cerrar sesión</string>`,
      `<string name="auth_success">Autenticación exitosa</string>`,
      `<string name="auth_failed">Autenticación fallida</string>`.
      Files: `app/src/main/res/values/strings.xml`
      Verify: part of step 7 build (resources must compile).

- [ ] 6. Add the `INTERNET` permission to the manifest (needed for the Firebase/Google network
      calls; the template manifest currently has no permissions).
      Add `<uses-permission android:name="android.permission.INTERNET" />` as a direct child of
      `<manifest>` before `<application>`.
      Files: `app/src/main/AndroidManifest.xml`
      Verify: part of step 7 build (manifest must merge).

- [ ] 7. Create the auth state holder: `AuthUiState` and `AuthViewModel` in a new `auth` package.
      `AuthUiState` is a sealed/data model exposing: signed-out, in-progress, signed-in (holds
      display name + email), and error (holds a Spanish message). `AuthViewModel` extends
      `AndroidViewModel`, holds `FirebaseAuth.getInstance()` and `CredentialManager.create(app)`,
      exposes `StateFlow<AuthUiState>`, and has three methods:
      (a) `signIn(activityContext)` — build `GetGoogleIdOption` with
      `setServerClientId(app.getString(R.string.default_web_client_id))` and
      `setFilterByAuthorizedAccounts(false)`, wrap in `GetCredentialRequest`, call
      `credentialManager.getCredential(activityContext, request)` inside `viewModelScope.launch`
      with try/catch on `GetCredentialException` (map cancel/no-credential to the
      "Autenticación fallida" state), extract the token via
      `GoogleIdTokenCredential.createFrom(result.credential.data).idToken`, then
      `firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
      .addOnCompleteListener { }` to set success (with `currentUser.displayName` / `.email`) or
      failure state;
      (b) `signOut(activityContext)` — `firebaseAuth.signOut()` then
      `credentialManager.clearCredentialState(ClearCredentialStateRequest(...))`, return to
      signed-out;
      (c) `refreshFromCurrentUser()` — on init, if `firebaseAuth.currentUser != null` start in the
      signed-in state.
      Imports to use: `androidx.credentials.*`,
      `androidx.credentials.exceptions.GetCredentialException`,
      `com.google.android.libraries.identity.googleid.GetGoogleIdOption`,
      `com.google.android.libraries.identity.googleid.GoogleIdTokenCredential`,
      `com.google.firebase.auth.FirebaseAuth`, `com.google.firebase.auth.GoogleAuthProvider`.
      Files: `app/src/main/java/com/example/autenticacion/auth/AuthViewModel.kt`
      (may also hold `AuthUiState` in the same file).
      Verify: part of step 9 build (`compileDebugKotlin`).

- [ ] 8. Create the Compose sign-in screen that renders from `AuthUiState`.
      `SignInScreen` composable: centered column with the title (`sign_in_title`). When
      signed-out/error: show the `sign_in_google` button (calls `viewModel.signIn`) and, on error,
      the `auth_failed` message (optionally with reason). When in-progress: show a
      `CircularProgressIndicator`. When signed-in: show `auth_success`, the user's display
      name/email, and a `sign_out` button (calls `viewModel.signOut`). Collect state with
      `collectAsStateWithLifecycle()` and obtain the `Context` via `LocalContext.current` to pass
      the activity context into the view model calls. Use Material3 components and the existing
      `AutenticacionTheme`. No password field anywhere.
      Files: `app/src/main/java/com/example/autenticacion/auth/SignInScreen.kt`
      Verify: part of step 9 build.

- [ ] 9. Rewire `MainActivity` to host `SignInScreen` instead of `Greeting`; delete the demo
      `Greeting`/`GreetingPreview`. Inside `setContent { AutenticacionTheme { Scaffold { padding ->
      SignInScreen(viewModel = viewModel(), modifier = Modifier.padding(padding)) } } }` using
      `androidx.lifecycle.viewmodel.compose.viewModel`. Keep `enableEdgeToEdge()`.
      Files: `app/src/main/java/com/example/autenticacion/MainActivity.kt`
      Verify: from project root run
      `.\gradlew.bat :app:compileDebugKotlin --warning-mode all` — expect `BUILD SUCCESSFUL`
      with the placeholder `google-services.json` (no plugin configuration failure). Record the
      exact command and result. This is the task's required verification and the gate for the
      whole implementation.

- [ ] 10. Write `SETUP.md` (in Spanish) with the student steps to make auth actually work.
      Cover, in order: (1) crear proyecto en Firebase y registrar app Android con el paquete
      `com.example.autenticacion`; (2) habilitar Google como proveedor en Firebase Authentication;
      (3) descargar el `google-services.json` real y reemplazar el placeholder en
      `app/google-services.json`; (4) copiar el **Web client ID** (OAuth client "Web client (auto
      created by Google Service)") en `default_web_client_id` dentro de `strings.xml`; (5) obtener
      el SHA-1 de depuración con `.\gradlew.bat signingReport` y agregarlo en la configuración de
      la app Android en Firebase. Mention that the placeholder lets the project build/sync but
      real sign-in requires these steps. Concise and accurate.
      Files: `SETUP.md`
      Verify: no build impact; confirm the file exists and the five steps are present and
      consistent with the resource/file names used in the plan (`app/google-services.json`,
      `default_web_client_id`).

## Verification result (recorded)

Command run from project root (Windows PowerShell):

```
.\gradlew.bat :app:compileDebugKotlin --warning-mode all
```

Result: **BUILD SUCCESSFUL in 56s**. Kotlin compiles and the `google-services` plugin does NOT
fail configuration with the placeholder `app/google-services.json`.

### Version correction vs. the original design decisions

The initially planned "latest stable" versions (`firebase-bom 35.2.0`, `credentials 1.6.0`,
`googleid 1.2.1`, `google-services 4.6.0`) FAILED `:app:compileDebugKotlin` with:
`Module was compiled with an incompatible version of Kotlin. The binary version of its metadata
is 2.4.0, expected version is 2.2.0` (the project's Kotlin is 2.2.10, which reads metadata up to
2.3.0, but `firebase-auth-25.0.0` and `googleid-1.2.1` ship Kotlin 2.4.0 metadata).

Lower-risk fix (avoids bumping the project Kotlin/Compose toolchain): pin the auth libraries to
releases built with compatible Kotlin metadata. Final working versions:
`firebaseBom = "33.7.0"`, `credentials = "1.3.0"`, `googleid = "1.1.1"`,
`googleServices = "4.4.2"`. The Credential Manager + Google ID + Firebase
`GoogleAuthProvider.getCredential` APIs used in the code are all present in these versions, so the
implementation is unchanged — only the versions moved.

## Notes / assumptions

- AGP 9 (`compileSdk { version = release(37) }`) + Gradle 9.6 + configuration cache
  (`org.gradle.configuration-cache=true`) are in use. The `google-services` plugin 4.6.0 is
  compatible with AGP 9 per the Nov 2026 Firebase release-notes table. If the configuration cache
  trips on the plugin during verify, re-run the verify command with `--no-configuration-cache`
  and record that in the result — this is a verification detail, not a plan change.
- `google-services.json` is intentionally committed (it is only a placeholder); `app/.gitignore`
  ignores only `/build`, so the file will be tracked as intended.
- No AGENTS.md / CONTRIBUTING / `.kiro/steering` files exist in the repo, so there are no extra
  contribution constraints beyond standard Gradle/Android conventions.
