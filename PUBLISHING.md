# Preparing a Maven Central release

Coordinates: `io.github.guoyujie666:wear-compose-m3-square:0.1.1`. This repository is configured for **local staging only**. No Gradle task sends files to Sonatype; this keeps testing/building separate from the irreversible release action. Publishing requirements and manual upload instructions:
[Central requirements](https://central.sonatype.org/publish/requirements/), [Portal upload](https://central.sonatype.org/publish/publish-portal-upload/).

## Validate an unsigned draft

From the repository root, using JDK 21, Android SDK 37.1 and Python 3:

```sh
./gradlew :indicator:testDebugUnitTest :indicator:assembleRelease :sample:assembleDebug
./gradlew :indicator:publishReleasePublicationToCentralStagingRepository
./gradlew -PuseStagedMaven=true :sample:compileDebugKotlin
python3 tools/central_bundle.py
```

The first publication stages the AGP release AAR, POM, Gradle module metadata,
source JAR and API documentation JAR under `build/central-staging/io/github/guoyujie666/wear-compose-m3-square/0.1.1/`.
The consumer command resolves **only** the staged Maven module from this repository,
not the indicator project. The packaging script validates the files and computes
checksums. Its **unsigned** ZIP is for inspection, not Central upload.

## Sign before manually uploading

Use an existing, verified OpenPGP key controlled by the authorized maintainer.
Never commit or paste private keys, passphrases or publishing tokens in source.
The default build does not require signing. Only an explicit `-PcentralSign=true`
enables Gradle signing with either:

* A locally configured GPG key and its normal secure pinentry flow (`useGpgCmd`).
  Select the intended key through standard Gradle `signing.gnupg.*` settings in
  your personal Gradle user-home properties, not in the project's checked-in files.
* An ASCII-armored secret key injected securely as `MAVEN_SIGNING_KEY`, with
  `MAVEN_SIGNING_PASSWORD` and optional `MAVEN_SIGNING_KEY_ID` supplied securely.
  Import the corresponding public key into the local verification keyring.

Use a fresh staging directory to avoid stale files from an older build. The following
commands create a signed draft and verify each detached signature locally:

```sh
./gradlew -PcentralSign=true :indicator:publishReleasePublicationToCentralStagingRepository
python3 tools/central_bundle.py --signed
```

If Gradle's signing implementation leaves a particular metadata file unsigned,
create its detached ASCII-armored signature locally with the same authorized key,
then run the validation again. The script rejects missing or invalid signatures.
Ensure the matching public key is discoverable using a supported public keyserver
as described in [Central's GPG guide](https://central.sonatype.org/publish/requirements/gpg/).

The signed ZIP under `build/central/` may then be uploaded by the maintainer
to the verified namespace in Central Portal. Wait for validation and review its
contents before explicitly choosing to publish. Maven Central releases are immutable;
do not publish a placeholder or an unverified artifact.

Only after publication and successful external resolution should users rely on
`implementation("io.github.guoyujie666:wear-compose-m3-square:0.1.1")` from Maven Central.
