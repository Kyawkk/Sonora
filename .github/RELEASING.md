# Releasing Sonora

Releases are built and published by `.github/workflows/release.yml`.

## One-time setup (repository → Settings → Secrets and variables → Actions)

| Secret | Value |
|---|---|
| `SONORA_KEYSTORE_BASE64` | your release keystore, base64 encoded: `base64 -i app/sonora-test.jks \| pbcopy` (macOS) |
| `SONORA_STORE_PASSWORD` | keystore password |
| `SONORA_KEY_ALIAS` | key alias |
| `SONORA_KEY_PASSWORD` | key password |

Use the same keystore for every release: Android only installs an update if it is signed with the same key.

## Publishing a version

```
git tag v1.0.0
git push origin v1.0.0
```

(or Actions → Release → Run workflow, and type `1.0.0`). The workflow builds the signed APK and
attaches `Sonora-1.0.0.apk`, its `.sha256`, and the R8 mapping to a GitHub release with generated notes.
Versions with a suffix (`1.1.0-beta.1`) are marked pre-release.

`versionName` comes from the tag; `versionCode` = major × 10000 + minor × 100 + patch (1.0.0 → 10000).
