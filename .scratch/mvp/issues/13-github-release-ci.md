# 13: Automated signed Release APK via GitHub Actions

**What to build:** GitHub Actions workflow triggered on `v*` tags and `workflow_dispatch` that runs tests, builds and signs the release APK (using keystore credentials from GitHub Secrets), and publishes a GitHub Release with the `.apk` attached.

**Blocked by:** 01

**Status:** resolved

- [x] Workflow runs unit tests and builds a signed release APK on `v*` tag push or manual `workflow_dispatch`
- [x] Keystore and signing credentials are read from GitHub Actions Secrets with no secrets committed to the repo
- [x] GitHub Release is created automatically with the signed `.apk` attached
