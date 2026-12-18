# Ledgerly

A privacy-first personal finance and expense ledger Android app built with **Kotlin** and **Jetpack Compose (Material 3)**.

Ledgerly does **not** store user financial records in a central developer database. Instead, each user authenticates with **Google Sign-In** (via Firebase Authentication & Jetpack Credential Manager) and stores their own encrypted-in-transit ledger vault privately inside their personal **Google Drive App Data folder (`drive.appdata`)**.

---

## Key Features

- **Per-User Cloud Vault (`drive.appdata`):** Transactions, profile details, PIN hash, and currency preference sync to `ledgerly_vault.json` inside the user's hidden Google Drive app data folder. Only the signed-in user's account holds the data.
- **Multiple Currency Support:** Switch seamlessly between **INR (`₹`)**, **USD (`$`)**, **EUR (`€`)**, **GBP (`£`)**, **AED**, **SGD (`S$`)**, **AUD (`A$`)**, **CAD (`C$`)**, and **JPY (`¥`)** in **Account → Currency**. Formatting updates across Dashboard, Transactions, Recent Activity, SMS Import, Add/Edit Entry, `.xlsx` exports, and email reports, and syncs to your Drive vault.
- **Privacy Controls & PIN Lock:**
  - Overall balance can be masked by default and unlocked with a 4–6 digit PIN (stored as a salted SHA-256 hash).
  - Independent visibility toggles for Dashboard **Earned**, **This Month Credit**, and **Last Month Credit**.
  - Explicit user-triggered Google Sign-In on launch (no silent auto-login).
- **On-Device Bank SMS Scanner:** Optional `READ_SMS` integration parses debit/credit alerts across multiple currencies (`₹`, `Rs.`, `INR`, `$`, `USD`, `€`, `EUR`, `£`, `GBP`, `AED`, `S$`, `A$`, `C$`, `¥`) and filters out OTP/promotional messages with duplicate detection.
- **Excel (`.xlsx`) & Optional Email Reports:** Generates valid OOXML `.xlsx` workbooks locally (save or share via Android `FileProvider`). Users can optionally enter their own **Resend** API key to email reports directly from the app.

---

## Project Architecture & Identifiers

- **Package Name (`applicationId`):** `com.teraglob.ledgerly`
- **Kotlin Namespace:** `com.example` (defined in `app/build.gradle.kts`)
- **Min / Target SDK:** `minSdk = 24`, `targetSdk = 37`
- **UI & State:** Jetpack Compose + Material 3, Navigation Compose, `StateFlow` + `ViewModel`
- **Auth & Storage:** Firebase Auth (Google ID token via `CredentialManager`), Google Identity Services `AuthorizationClient` (`drive.appdata`), local JSON cache (`LocalVaultStore`), `ResendApiKeyStore`

---

## Firebase & Google Cloud Setup Guide

If you clone or fork this repository, follow these steps to connect the app to your own Firebase and Google Cloud project.

### 1. Create a Firebase Project
1. Open the [Firebase Console](https://console.firebase.google.com/).
2. Click **Add project** (or **Create a project**) and complete the wizard.

### 2. Register the Android App & Keystore Fingerprints
1. In Firebase Project Overview, click **Add app → Android**.
2. Enter the **Android package name**:
   ```text
   com.teraglob.ledgerly
   ```
   *(If you rename `applicationId` in `app/build.gradle.kts`, register your new package name instead.)*
3. Obtain the **SHA-1** and **SHA-256** fingerprints of your signing keystores using `keytool`:

   **Debug Keystore** (used by `./gradlew assembleDebug` / `debugConfig`):
   ```bash
   keytool -list -v \
     -keystore debug.keystore \
     -alias androiddebugkey \
     -storepass android \
     -keypass android
   ```

   **Release / Upload Keystore** (used for `.aab` builds):
   ```bash
   keytool -list -v \
     -keystore my-upload-key.jks \
     -alias upload
   ```

4. Add the SHA-1 (and SHA-256) fingerprints in **Firebase Console → Project Settings → Your apps → SHA certificate fingerprints**.

> **Important for Google Play Releases:** When using **Google Play App Signing**, Google re-signs your app with an app signing key. After creating your app in Google Play Console, copy the **App signing key certificate** SHA-1 and SHA-256 from **Play Console → Setup → App signing** and add them to Firebase as well.

### 3. Add `google-services.json`
1. From Firebase **Project Settings → Your apps**, download `google-services.json`.
2. Place it at:
   ```text
   app/google-services.json
   ```
   *(For public repository safety, `app/google-services.json` is listed in `.gitignore`. A sanitized template is committed at `app/google-services.json.example` for reference and secretless CI builds.)*
3. Verify the file contains:
   - Your Android package (`com.teraglob.ledgerly`) with an Android OAuth client (`"client_type": 1`).
   - A Web OAuth client (`"client_type": 3`) in `oauth_client`. The Google Services Gradle plugin uses this entry to auto-generate `R.string.default_web_client_id`, which `CredentialManager` requires for Google Sign-In.

### 4. Enable Google Sign-In in Firebase Authentication
1. In Firebase Console, go to **Build → Authentication → Get started**.
2. Open the **Sign-in method** tab.
3. Select **Google**, toggle **Enable**, set your **Project support email**, and click **Save**.

> **Note:** Ledgerly does not use Cloud Firestore or Firebase Storage for user ledgers—only Firebase Authentication is required on the Firebase side.

### 5. Enable Google Drive API & Configure OAuth Consent (`drive.appdata`)
Because Ledgerly stores each user's vault in their own Google Drive App Data folder (`https://www.googleapis.com/auth/drive.appdata`), configure the Google Cloud project linked to your Firebase project:

1. Open the [Google Cloud Console](https://console.cloud.google.com/) and select the same project.
2. Go to **APIs & Services → Library**, search for **Google Drive API**, and click **Enable**.
3. Open **APIs & Services → OAuth consent screen** (or **Google Auth Platform**):
   - Choose **External** user type.
   - Fill in **App name** (`Ledgerly`), **User support email**, and **Developer contact information**.
   - Under **Data Access / Scopes**, add:
     ```text
     https://www.googleapis.com/auth/drive.appdata
     ```
     *(This restricted-scope-friendly app-folder permission only lets Ledgerly read/write its own hidden app data folder; it cannot access users' personal Drive files.)*
   - While Publishing Status is **Testing**, add your Google account(s) under **Audience → Test users**.
   - Before releasing to all users, submit the OAuth consent screen for verification and move Publishing Status to **In production**.
4. Under **APIs & Services → Credentials** (or **Clients**), confirm you have:
   - **Android OAuth 2.0 Client ID** matching `com.teraglob.ledgerly` + each SHA-1 (debug, upload, and Play App Signing).
   - **Web application OAuth 2.0 Client ID** matching the `"client_type": 3` client in `app/google-services.json`.

> **Fixing `"Access blocked: App has not completed the Google verification process"`:**
> This screen appears when requesting the `drive.appdata` OAuth scope if your Google Cloud OAuth Consent Screen is either:
> - **In Testing** and the signed-in email is not listed under **Google Auth Platform → Audience → Test users**, **OR**
> - **In Production** without having completed **Google OAuth App Verification** for `https://www.googleapis.com/auth/drive.appdata`.
>
> **For testing now:** Keep **Publishing status** set to **Testing** and add your Google account(s) under **Audience → Test users**.
> **For public release:** Complete **Google Auth Platform → Verification Center** (Privacy Policy URL, authorized domain, scope justification, and demo video) before publishing to **In production**.

---

## Secrets & Resend Email Configuration

**No API keys or secrets are stored in this repository.**

- `.env.example` intentionally contains no secret keys.
- Direct email delivery of Excel reports uses **user-provided Resend API keys**:
  1. Each user can generate a free API key at [resend.com](https://resend.com).
  2. Enter the key during setup or anytime under **Account → Resend API Key**.
  3. The key is saved strictly locally on the user's device via `ResendApiKeyStore` (`SharedPreferences`) and is never synced or committed to source control.
  4. Saving and sharing `.xlsx` files on the device work completely without a Resend key.

Never commit `.env`, `my-upload-key.jks`, or private API keys to Git.

---

## Building & Testing Locally

### Debug APK
```bash
./gradlew :app:assembleDebug
```

### Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Signed Release App Bundle (`.aab`)
Set your upload keystore environment variables (referenced in `app/build.gradle.kts` without hardcoding credentials) and run:
```bash
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew :app:bundleRelease
```

---

## Google Play Store Publishing Checklist

Before submitting Ledgerly to Google Play:

1. **Application ID & Versioning:** Verify `applicationId` (`com.teraglob.ledgerly`), `versionCode`, and `versionName` in `app/build.gradle.kts`.
2. **Play App Signing SHA-1/SHA-256:** Add Google Play's App Signing certificates to Firebase and Google Cloud OAuth clients so Sign-In and Drive Sync work on Play Store downloads.
3. **Permissions Review (`AndroidManifest.xml`):**
   - `android.permission.INTERNET` — Required for Google Sign-In, Google Drive `appDataFolder` sync, and optional Resend email sending.
   - `android.permission.READ_SMS` — Used only when the user explicitly grants permission to scan bank transaction alerts on-device.
     - *Play Store Note:* `READ_SMS` is a restricted permission on Google Play and requires completing the **Permissions Declaration Form** with a strong core-functionality justification (and a short demonstration video) or removing `READ_SMS` if you plan to distribute a manual-entry-only build.
4. **Privacy Policy & Data Safety:**
   - Host a public **Privacy Policy** URL and link it in Google Play Console (and optionally inside the app).
   - Disclose in **Play Console → Data Safety** that user ledger data is stored in the user's personal Google Drive `appDataFolder`, SMS scanning (if included) is processed strictly on-device, and optional Resend email delivery transmits the generated report only when triggered by the user with their own API key.

---

## GitHub Actions: Admin-Only APK Publishing

This repository includes `.github/workflows/publish-apk.yml`, a manual (`workflow_dispatch`) workflow that builds, signs, and publishes the release APK to GitHub Releases.

### How Admin-Only Access Is Enforced

1. **GitHub Role Verification (`verify-admin` job):** Checks the triggering user via GitHub's `collaborators/{actor}/permission` API and immediately fails unless their repository permission is `admin` (non-admin collaborators and external users are blocked).
2. **Optional Username Allowlist (`ALLOWED_RELEASE_ADMINS`):** You can optionally set a repository variable `ALLOWED_RELEASE_ADMINS` (comma-separated GitHub usernames) to restrict publishing even among multiple admins.
3. **Protected `release-admin` Environment:** The `publish-apk` job runs inside the `release-admin` GitHub Environment so signing secrets are isolated behind admin review/branch rules.

### One-Time Repository Setup

1. Create a release keystore with alias `upload` (matching `app/build.gradle.kts`) if you do not have one yet:
   ```bash
   keytool -genkeypair -v \
     -keystore my-upload-key.jks \
     -alias upload \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Base64-encode your keystore:
   ```bash
   base64 -w 0 my-upload-key.jks
   ```
3. In GitHub **Settings → Environments**, create an environment named `release-admin`:
   - Enable **Required reviewers** and add only the repository admin(s).
   - Under **Environment secrets**, add:
     - `RELEASE_KEYSTORE_BASE64` — Base64 string of `my-upload-key.jks`
     - `RELEASE_STORE_PASSWORD` — Keystore password
     - `RELEASE_KEY_PASSWORD` — Key password for alias `upload`
     - `GOOGLE_SERVICES_JSON_BASE64` *(required when `app/google-services.json` is gitignored in a public repo)* — Base64 string of `app/google-services.json`
4. To publish an APK: open **Actions → Publish Signed APK (Admin Only) → Run workflow**, enter a `release_tag` (e.g. `v1.0.0`), and approve the `release-admin` deployment if prompted.

---

## Public Repository Configuration & Security Checklist

This repository is pre-configured to stay safe when set to **Public** on GitHub:

### Included Repository Safeguards
- **`.gitignore`:** Excludes `app/google-services.json`, `*.jks`, `*.keystore`, `*.p12`, `.env`, `.env.*` (keeping `.env.example`), `*.apk`, and `*.aab`.
- **`app/google-services.json.example`:** Placeholder Firebase config so contributors and CI can run unit tests/debug builds with zero real credentials.
- **`.github/workflows/ci.yml`:** Runs unit tests and debug APK assembly on pushes/PRs using read-only `contents: read` permissions and zero secrets (so external forks/PRs cannot access secrets).
- **`.github/workflows/publish-apk.yml`:** Manual `workflow_dispatch`-only workflow enforcing `admin` collaborator permission + the protected `release-admin` Environment.
- **`.github/dependabot.yml` & `SECURITY.md`:** Weekly Gradle/Actions dependency updates and private vulnerability reporting guidelines.

### Recommended GitHub Settings Before Making Repo Public
1. **Untrack `app/google-services.json` if previously committed:**
   ```bash
   git rm --cached app/google-services.json
   git commit -m "chore: stop tracking google-services.json for public repo"
   ```
   *(If you already pushed a private `google-services.json` or keystore in earlier Git history, rotate to a fresh Firebase project / keystore or rewrite Git history before switching visibility to Public.)*
2. **Protect `main` (Settings → Branches → Add branch protection rule):**
   - Enable **Require a pull request before merging** and **Require approvals**.
   - Enable **Require status checks to pass before merging** and select `Unit Tests & Debug Build` (`ci.yml`).
   - Disable force pushes and deletions.
3. **Restrict `release-admin` Environment (Settings → Environments → `release-admin`):**
   - Add **Required reviewers** (admin accounts only).
   - Set **Deployment branches and tags** to **Selected branches and tags** → `main` only.
4. **Enable Security Features (Settings → Code security and analysis):**
   - Enable **Private vulnerability reporting**, **Dependabot alerts**, **Secret scanning**, and **Push protection**.
   - Under **Settings → Actions → General**, set **Fork pull request workflows from outside collaborators** to require approval.

