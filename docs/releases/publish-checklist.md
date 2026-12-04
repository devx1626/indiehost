# Publish checklist

Releases are published **manually** with `gh release create`. Automation only checks
readiness; it never signs, tags, commits, pushes or publishes anything. The workflow has
`contents: read` only and adds no publishing credentials.

## Readiness gate

The `Android` workflow (`.github/workflows/android.yml`) has a `publish-readiness` job.
Trigger it from the Actions tab with **Run workflow** and supply the `version` input:

```
version: 0.5.0
```

The input must be a plain version (`major.minor.patch`, with an optional `-`/`+` suffix). It
is validated before being used in a file path, so path traversal is rejected. A manual run
also runs the `build` and `checks` jobs first; the gate depends on `checks`.

The gate fails with an actionable `::error::` message and a job summary if any of these are
not true:

1. The required `checks` job result is `success` (host tests, purity/hygiene gates and the
   debug APK all passed).
2. `docs/releases/<version>.md` exists and is non-empty.
3. That notes file contains a `SHA-256` line with a 64-character hex digest.
4. `versionName` in `app/build.gradle.kts` equals the requested `version`.

On success the job summary lists what was validated and the remaining manual steps below.
On push and pull-request events the gate is skipped; `checks` stays the required
aggregator.

## Manual publish steps

Do these locally, after the readiness gate is green and the signed APK's digest matches the
notes. Nothing here is automated.

1. **Build and sign the release APK locally.** Release signing is opt-in and the keystore is
   never committed. Supply `INDIEHOST_KEYSTORE`, `INDIEHOST_STORE_PASSWORD`,
   `INDIEHOST_KEY_PASSWORD` and optionally `INDIEHOST_KEY_ALIAS` in the local environment,
   then build with `gradle :app:assembleRelease`. Do not add these values to CI or to the
   repository.

2. **Verify the digest.** Compute `sha256sum <signed-apk>` and confirm it exactly matches the
   `SHA-256:` value in `docs/releases/<version>.md`. If it differs, update the notes with the
   digest of the exact APK you are publishing before continuing.

3. **Create and push the tag** (this is a deliberate, manual push):

   ```bash
   git tag -a v0.5.0 -m 'Release 0.5.0'
   git push origin v0.5.0
   ```

4. **Create the release** with the signed APK attached and the checked-in notes:

   ```bash
   gh release create v0.5.0 path/to/signed.apk \
     --notes-file docs/releases/0.5.0.md \
     --title 'IndieHost 0.5.0'
   ```

5. **Verify on GitHub** that the tag points at the intended commit, the APK is attached and
   the published notes show the matching SHA-256.

No step above is performed by the workflow. The gate does not create tags, releases,
commits or pushes, and it does not require a write token.
