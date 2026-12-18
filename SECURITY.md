# Security Policy

## Architecture & Credential Handling

- **No committed secrets or keystores:** API keys, release signing keystores (`*.jks`, `*.keystore`), `.env`, and Firebase configuration (`app/google-services.json`) are excluded via `.gitignore`.
- **Private per-user data storage:** Ledgerly does not operate a central developer database for user financial records. User ledgers sync only to each user's private Google Drive App Data folder (`drive.appdata`) and local device cache.
- **User-supplied Resend keys:** Optional email export keys are entered by the user at runtime and stored locally on-device (`ResendApiKeyStore`).
- **Admin-only release workflow:** Signed release APKs are built exclusively via `.github/workflows/publish-apk.yml` (`workflow_dispatch`), gated by repository `admin` role checks and the protected `release-admin` GitHub Environment. Public pull requests run `.github/workflows/ci.yml` with read-only permissions and zero secrets.

## Reporting a Vulnerability

If you discover a security vulnerability in Ledgerly, **please do not open a public GitHub issue**.

Instead:
1. Open the repository's **Security** tab on GitHub and click **Report a vulnerability** (GitHub Private Vulnerability Reporting), **or**
2. Contact the repository maintainer privately with steps to reproduce, affected files/versions, and potential impact.

We will acknowledge reports promptly and coordinate a fix before public disclosure.
