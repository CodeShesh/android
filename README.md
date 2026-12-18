# Code Shesh for Android

Your two-factor codes on your Android phone: encrypted, offline, and in sync with your Code Shesh account.

![The Code Shesh Android app showing a list of codes](.github/assets/codes-en.png)

Code Shesh is a two-factor authentication (2FA) manager. The Android app keeps your one-time codes (TOTP) in an encrypted vault on your phone and works without a network connection. When you connect it to your Code Shesh account, it keeps the codes in sync with the website, the desktop app, the browser extension and your phones.

Code Shesh is a 2FA hub, not a password manager: it stores the second factor, never your passwords.

## Main features

- **Encrypted local vault**, opened with your vault password or your phone's screen lock.
- **Works offline.** Codes are generated on your phone, so they work with no network and no account.
- **Account sync.** Connect to your Code Shesh account to sync codes and folders, see the codes your organization shares with you, and choose which phone numbers hear a code on an incoming call.
- **Add codes your way.** Scan a QR code, pick a QR image, paste an `otpauth://` link, or type the details.
- **Import and export** from and to other authenticator apps.
- **Folders and search** to keep a long list in order.
- **Hebrew and English**, with right-to-left layout, and light, dark and system themes.

## Installation

The app is not released yet. It will be available on Google Play. The current build is a preview: it runs on sample data that it keeps only in memory, so the data is gone once Android stops the app, and it does not connect to a server. It keeps only its own settings, such as the theme and the language.

## Common questions

**Do I need an account?**
No. The app works fully offline. An account adds sync with your other devices and your organization.

**What happens if I forget my vault password?**
The vault cannot be opened without it, and nobody can reset it. Codes you synced to your account stay in the account.

**Is this a password manager?**
No. Code Shesh stores two-factor codes only.

**How do I report a bug or get help?**
Contact us through the form at <https://shesh.net/contact>. To report a security vulnerability, follow [SECURITY.md](SECURITY.md).

## Documents

- [SECURITY.md](SECURITY.md): how to report a vulnerability.
- [CHANGELOG.md](CHANGELOG.md): changes in each version.

<details>
<summary>Stack</summary>

- Kotlin and Jetpack Compose with Material 3, styled after the Code Shesh desktop app.
- Navigation Compose, AndroidX Lifecycle view models and AppCompat per-app languages.
- The shared Code Shesh core (CodeShesh/core) behind the `SheshCore` interface; until it is connected, an in-memory fake.
- Gradle in a pinned build container (`tools/build.Dockerfile`).
- Tests: JUnit and Robolectric.

</details>

## Licence and credits

Copyright (c) Code Shesh. All rights reserved. The source is published so that it can be read; no licence is granted beyond viewing and forking on GitHub. See [LICENSE](LICENSE).

The Heebo and JetBrains Mono fonts, brand icons and libraries come from third parties and keep their own terms: see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
