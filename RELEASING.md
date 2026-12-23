# Releasing Code Shesh for Android

A release is one version of the app, published in two forms from the same build:

- an **app bundle** (`code-shesh-<version>.aab`) for Google Play, signed with the **upload key**;
- a **universal APK** (`code-shesh-<version>.apk`) for installs outside the store, signed with the **app signing key**.

Google Play signs the APKs it delivers with its copy of the same app signing key, so an install from Play and an install from the APK can update each other, as long as the version code goes up. Both files come from the Release workflow. Nothing is built or signed on a personal machine.

## 1. The version pull request

Each release starts with a small pull request into `main`:

1. Set the new version in `VERSION`: three numbers, `MAJOR.MINOR.PATCH`, with no suffix. Pre-release versions do not exist here.
2. In `CHANGELOG.md`, rename `## [Unreleased]` to `## [<version>] - <date>` and add a new `## [Unreleased]` above it, with empty `### he` and `### en` headings. The section needs at least one bullet under `### he` and one under `### en`. Its bullets become the release notes.
3. Add the Play "what's new" text, at most 500 characters, as `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` and `fastlane/metadata/android/iw-IL/changelogs/<versionCode>.txt`.

The version code is derived from the version: `major * 1000000 + minor * 1000 + patch`. For example, 1.4.2 is 1004002. Minor and patch go up to 999. Google Play accepts each version code once, so every upload to Play, including a fix during a test track, needs a new version and its own version pull request.

## 2. Running the release

1. In GitHub, open Actions, choose **Release**, and run it on `main`. Runs from any other branch do nothing.
2. The `build` job builds the bundle and the APK without access to any key. Its unsigned files are kept for one day. If the approval comes later than that, run the workflow again.
3. The `release` job waits for approval in the `android-release` environment. Approve it after checking that the run's commit is the one you mean to release.
4. The job then refuses the release if the tag `v<version>` or a release or draft for it exists already, or if the version is not above every earlier release. It signs both files, verifies both signatures, checks that each was signed by the expected certificate, and creates a **draft** release `v<version>` with the two files and the notes from `CHANGELOG.md`.

Two runs never work at the same time: a second run waits for the first. GitHub keeps only one waiting run, so a third run replaces the waiting one.

If the job fails after it created the draft, the draft may hold only one file. Delete that draft and run the workflow again. Before you publish any draft, check that it has both files.

## 3. Publishing

1. Download the `.aab` from the draft release and upload it to a track in Google Play Console. Play does not accept automated uploads before the first manual one.
2. Publish the draft release once the version is out on Play. Publishing creates the tag `v<version>` on the release's commit and makes the APK public, so the first release is published only after the checks below.

The first release has extra steps. Do them in this order.

### First release only

1. **Create the app in Play Console** with the package name `shesh.net`, the `applicationId` in `app/build.gradle.kts`. The package name is permanent after the first upload. The Kotlin package `net.shesh.android` is the code namespace, not the package name, and does not change.
2. **Use our own app signing key.** In Play App Signing, choose to use your own key and to export and upload it from a Java keystore. Play Console offers the PEPK tool and an encryption key for this. Upload the encrypted app signing key that PEPK produces, and the upload key's certificate when Play asks for it.
3. **Hybrid signing.** Google Play can add a "quantum-ready hybrid" signature for Android 17 and later. Android treats that as a change of signing key, and once Play stops allowing the old key, a Play install on Android 17 or later can no longer take our APK as an update. Decide at app creation:
   - **A (recommended):** turn hybrid signing off for our key, if Play Console allows it, so that updates work in both directions on every Android version.
   - **B:** keep it. Android 17 and later then get the post-quantum signature, but there a Play install cannot take our APK as an update. Updates from our APK to Play keep working.
   - **C:** if Play forces hybrid signing and the check below fails, publish Play's own signed universal APK (App bundle explorer, "Download a signed, universal APK") outside the store instead of ours. That works in both directions but depends on Google for every APK.
4. **Check compatibility before the first APK goes public.** After the first bundle reaches a test track:
   - Play Console's App integrity page shows the app signing certificate's SHA-256 equal to `ANDROID_APP_SIGNING_CERT_SHA256`, and the upload certificate's equal to `ANDROID_UPLOAD_CERT_SHA256`.
   - Play Console confirms that hybrid signing is off for this app. If it is on, or you cannot tell, keep the APK unpublished and take the decision above, whatever the tests below show.
   - An APK that Play delivers (from App bundle explorer, or from a device that installed the test track) passes `apksigner verify --verbose --print-certs` with our app signing certificate.
   - On a test device, updates work in both directions with the codes still in place. Play offers an update only to a higher `versionCode`, so use three versions that go up, such as three patch releases: install our APK of the first, let the Play test track update it to the second, then install our APK of the third over the Play install.

## 4. The signing keys

There are two keys, as Google recommends. Each is an RSA 4096 key in its own PKCS12 keystore, protected by one password. PKCS12 uses the store password for the key too.

| Key | Signs | Where it lives | If it is lost | If it leaks |
| --- | --- | --- | --- | --- |
| App signing key (alias `app-signing`) | The APK outside the store. Google Play holds a copy, uploaded once through PEPK, and signs its own APKs with it. | The `android-release` environment, the owner's offline backup, and Google Play | Play keeps working with its copy, and Play updates still install over existing APK installs, because they carry the same certificate. What is lost is our own signing: no new APK outside the store can be built. | Anyone with it can sign an update that every APK install accepts. Treat it like the most sensitive secret of the project. |
| Upload key (alias `upload`) | The app bundle uploaded to Play | The `android-release` environment and the owner's offline backup | Ask Google for an upload key reset in Play Console (Play App Signing, "Request upload key reset") with a new upload certificate. The app signing key is not affected. | The same reset. An attacker still needs access to the Play Console account to upload anything. |

- The keystores and their passwords are never committed. `.gitignore` excludes `*.p12`, `*.jks` and `*.keystore`.
- The passwords live in the owner's password manager, never next to the keystore backup.
- GitHub never shows a secret again after it is saved. An administrator can replace it, not read it.
- Only the `release` job reads the keys, and only after the environment's reviewer approved the run. Within it, only the signing step receives them, through its environment. `tools/sign-release.sh` decodes the keystores into a private temporary folder that is deleted when the step ends, passes the passwords to `jarsigner` and `apksigner` through environment variables, and prints only certificate fingerprints.

### The environment `android-release`

| Setting | Value |
| --- | --- |
| Required reviewers | The owner. "Prevent self-review" off, because the owner both starts and approves a release. |
| Allow administrators to bypass configured protection rules | Off |
| Deployment branches and tags | Selected branches: `main` only |
| Secret `ANDROID_UPLOAD_KEYSTORE` | The upload keystore file, base64 encoded |
| Secret `ANDROID_UPLOAD_KEYSTORE_PASSWORD` | Its password |
| Secret `ANDROID_APP_SIGNING_KEYSTORE` | The app signing keystore file, base64 encoded |
| Secret `ANDROID_APP_SIGNING_KEYSTORE_PASSWORD` | Its password |
| Variable `ANDROID_UPLOAD_CERT_SHA256` | The upload certificate's SHA-256 fingerprint |
| Variable `ANDROID_APP_SIGNING_CERT_SHA256` | The app signing certificate's SHA-256 fingerprint |

The two fingerprints are public. The workflow compares each signature with them, so a swapped or wrong keystore stops the release before anything is published.

## 5. Checking an APK

Anyone can check that an APK is ours with `apksigner` from the Android SDK build tools:

```sh
apksigner verify --print-certs code-shesh-<version>.apk
```

The line `Signer #1 certificate SHA-256 digest` must match the app signing certificate's fingerprint, which will be listed here after the first release.

## 6. The store listing

The Play listing lives in `fastlane/metadata/android/` in fastlane's layout, for `en-US` and `iw-IL` (Play's code for Hebrew): the title, the short and full descriptions, the "what's new" texts, the icon, the feature graphic and phone screenshots. `ListingMetadataTest` checks Play's limits.

The icon and the feature graphics are drawn from `tools/store-art/` (`icon.svg`, `feature-graphic-<locale>.html`, with the app's own fonts). To render them again, take screenshots with a headless Chrome or Edge at the exact size, using an empty temporary profile folder, then remove the alpha channel from the feature graphics, which Play requires. In PowerShell, from the repository root:

```powershell
$chrome = "C:\Program Files\Google\Chrome\Application\chrome.exe"
$profileDir = "<an empty temporary folder>"
$listing = "$PWD\fastlane\metadata\android"
foreach ($locale in "en-US", "iw-IL") {
  & $chrome --headless --hide-scrollbars --force-device-scale-factor=1 "--user-data-dir=$profileDir" --window-size=1024,500 "--screenshot=$listing\$locale\images\featureGraphic.png" "$PWD\tools\store-art\feature-graphic-$locale.html" | Out-Null
}
& $chrome --headless --hide-scrollbars --force-device-scale-factor=1 "--user-data-dir=$profileDir" --window-size=512,512 "--screenshot=$listing\en-US\images\icon.png" "$PWD\tools\store-art\icon.svg" | Out-Null
Copy-Item "$listing\en-US\images\icon.png" "$listing\iw-IL\images\icon.png"
```

Then convert both `featureGraphic.png` files to RGB and both `icon.png` files to RGBA, because Play wants the graphic without an alpha channel and the icon with one. For example, with Pillow: `Image.open(path).convert("RGB").save(path)`, and `"RGBA"` for the icons.

Phone screenshots come from the release build on an emulator at 1080x1920, with sample codes under made-up names and `example.com` accounts, in both languages and both themes.
