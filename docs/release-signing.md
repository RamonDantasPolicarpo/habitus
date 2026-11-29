# Release Signing Setup

## 1. Generate a Release Keystore

```bash
keytool -genkey -v -keystore release.keystore -alias habitus -keyalg RSA -keysize 2048 -validity 10000
```

Encode the keystore to Base64 (never commit `release.keystore` to git):

```bash
base64 -w 0 release.keystore
```

## 2. Configure GitHub Repository Secrets

Add these four secrets under **Settings > Secrets and variables > Actions**:

| Secret | Description |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded contents of `release.keystore` |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias (e.g. `habitus`) |
| `KEY_PASSWORD` | Key password |

The `.github/workflows/release.yml` workflow decodes `KEYSTORE_BASE64` to `app/release.keystore`, passes the credentials via `HABITUS_*` environment variables to `assembleRelease`, and removes the temporary keystore afterward.
