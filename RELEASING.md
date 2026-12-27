# Releasing

Releases publish `kotlin-textmate-core` and `kotlin-textmate-compose` to Maven Central.
Pushing a `v*` tag triggers [`.github/workflows/release.yml`](.github/workflows/release.yml),
which publishes the tagged commit and creates a GitHub release. The publish job waits for
manual approval on the protected `maven-central` environment.

## One-time setup

Configure these in the repository's `maven-central` environment
(Settings → Environments → `maven-central`):

1. Add a **required reviewer** so the publish waits for a click.
2. Add four **environment secrets**:

   | Secret | Value |
   |---|---|
   | `MAVEN_CENTRAL_USERNAME` | Central Portal user token name |
   | `MAVEN_CENTRAL_PASSWORD` | Central Portal user token value |
   | `SIGNING_KEY` | ASCII-armored GPG private key: `gpg --export-secret-keys --armor <KEY_ID>` |
   | `SIGNING_PASSWORD` | passphrase for that key |

   Generate the Central Portal token at <https://central.sonatype.com> → Account → Generate User Token.

## Choosing the version

For every release, compare the previous published release tag with the commit
you intend to tag. The current `-SNAPSHOT` version is provisional.

```bash
git fetch origin main --tags
previous=$(gh release view --json tagName --jq .tagName)
candidate=$(git rev-parse origin/main)
git log --oneline "$previous..$candidate"
git diff --stat "$previous" "$candidate"
git diff "$previous" "$candidate" -- core/api/core.api compose-ui/api/compose-ui.api
```

Review the implementation and tests for changes in behavior, dependencies and
Android requirements that the API dumps cannot show. Use a patch increment for
compatible fixes and a minor increment for new compatible functionality.
Call out any incompatible changes and explain the migration when choosing the
version. Record the user-facing changes in the release notes.

## Cutting a release

1. Make sure `main` is green and the Central Portal token behind `MAVEN_CENTRAL_USERNAME`/`MAVEN_CENTRAL_PASSWORD` has not expired. Portal tokens expire on the date chosen when they are generated.
2. [Choose the version](#choosing-the-version) from the changes since the previous release. Set `VERSION_NAME` in `gradle.properties` to that version and update the install coordinates in `README.md`.
3. Commit as `Release X.Y.Z`.
4. Tag and push:

   ```bash
   git tag -a vX.Y.Z -m "Release X.Y.Z"
   git push origin main vX.Y.Z
   ```

5. Approve the `maven-central` deployment in the Actions run. The workflow verifies the tag matches `VERSION_NAME`, refuses `-SNAPSHOT`, publishes, and creates the GitHub release.
6. Watch the deployment at <https://central.sonatype.com/publishing/deployments>. Sync to `repo1.maven.org` lands within minutes to a couple of hours.
7. Open the next development version: set `VERSION_NAME` to the next `-SNAPSHOT`, commit as `Prepare next development version`, and push.

## Notes

- `VERSION_NAME` is the single source of truth; `TextMateGrammar.VERSION` is generated from it at build time.
- The publish is irreversible — Maven Central coordinates cannot be reused or unpublished.
- If the publish step fails with `Upload failed: {"error":{"message":"Invalid token"}}`, nothing was uploaded. Generate a new token at <https://central.sonatype.com/usertoken>, update both secrets, and re-run the failed job; the tag stays as is.
- To publish from a machine instead of CI, run `./gradlew publishAndReleaseToMavenCentral` with the same credentials as local Gradle properties.
