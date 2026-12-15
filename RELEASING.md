# Releasing

`com.funnel-base:funnelbase-kmp` is released to Maven Central through the
[Central Portal](https://central.sonatype.com), with the account, namespace, signing key and
secrets funnelbase-android uses (its RELEASING.md, "Once, before the first release"; the same four
repository secrets are set here). **A version published there can never be changed or deleted**,
so the last step is a person's, not the workflow's.

## Before a release

The library names one version of each native SDK (`funnelbaseAndroid` and `funnelbaseIos` in
`gradle/libs.versions.toml`). Both must be released first: the Android one on Maven Central, the
iOS one as a tag of funnelbase-ios. The iOS version is matched exactly, so an app resolves the
SDK this release was tested with.

After raising either, or Kotlin:

```bash
./gradlew :funnelbase-kmp:testAndroidHostTest :funnelbase-kmp:iosSimulatorArm64Test
XCODEPROJ_PATH=demo/iosApp/TradeDemo.xcodeproj ./gradlew :demo:shared:integrateLinkagePackage
```

and run the demo on an emulator and a simulator against a backend: Kotlin's Swift package import
is Alpha, and a consuming app is the only real check of it.

## Every release

1. **One version, three places.** `VERSION_NAME` in `gradle.properties`, the install snippets in
   `README.md` and `docs/sdk-kmp.md`, and a new entry in `CHANGELOG.md`. The library puts no
   version of its own on the wire: events report the native SDK's.
2. **Merge that to `main`**, with checks green.
3. **Tag and push:** `git tag v0.1.0 && git push origin v0.1.0`. The `release` workflow checks
   the tag against `VERSION_NAME`, runs the tests on a Mac, uploads every publication signed to
   the Central Portal, and creates a GitHub release.
4. **Publish in the portal.** Deployments → the new deployment: check it validated and lists
   `funnelbase-kmp`, `funnelbase-kmp-android`, `funnelbase-kmp-iosarm64` and
   `funnelbase-kmp-iossimulatorarm64`, then **Publish**. This is the irreversible step.

Dropping a deployment in the portal instead of publishing it is how a bad upload is abandoned.
Fix, bump nothing, delete the tag and the GitHub release, and tag again.

## After a release

Once the version shows on Maven Central, raise `funnelbaseKmp` in `gradle/libs.versions.toml` to
it, in a pull request of its own: the demo builds against the released library by default.

Then the developer docs in the Funnelbase repository get the new version.

## Trying a build that is not released

`./gradlew publishToMavenLocal` puts every publication, unsigned, into `~/.m2`, where another
project can depend on it with `mavenLocal()` in its repositories.
