# Third-party notices

Code Shesh is not open source (see `LICENSE`). This file lists the third-party material in this repository and in the app built from it, and the licence each part keeps.

## Fonts

`app/src/main/res/font/` bundles two font families under the SIL Open Font License 1.1. The full licence texts ship with the app in `app/src/main/assets/licenses/`.

| Files | Family | Copyright | Licence text |
| --- | --- | --- | --- |
| `heebo_400.ttf`, `heebo_500.ttf`, `heebo_600.ttf`, `heebo_700.ttf` | Heebo 3.100 | Copyright 2014 The Heebo Project Authors (https://github.com/OdedEzer/heebo) | `OFL-Heebo.txt` |
| `jetbrains_mono_800.ttf`, a subset of JetBrains Mono ExtraBold | JetBrains Mono 2.304 | Copyright 2020 The JetBrains Mono Project Authors (https://github.com/JetBrains/JetBrainsMono) | `OFL-JetBrainsMono.txt` |

## Brand icons

`app/src/main/assets/brands/simple-icons.txt` holds 3,221 brand icons from [Simple Icons](https://simpleicons.org) 16.40.0, the set that the Code Shesh desktop app ships in `ui/assets/brands/` at [CodeShesh/desktop](https://github.com/CodeShesh/desktop) commit `4208757`. Each line is an icon's name and the path data of the icon of the same name in that release. The only change is that arc commands are written with every flag spelled out, which draws the same shape.

`app/src/main/assets/brands/colours.txt` gives each of those icons the brand's official colour from the data file of the same Simple Icons release, and marks the icons that are drawn in the text colour instead, because their colour would disappear on a light or on a dark row. `app/src/main/assets/brands/full-colour.txt` holds two logos that one colour cannot draw, Google and Microsoft, in several colours. It is generated from the drawings in `tools/brand-art/`, and the Google logo replaces the Simple Icons icon of the same name.

Simple Icons as a project is released under [CC0 1.0 Universal](https://creativecommons.org/publicdomain/zero/1.0/). As its [disclaimer](https://github.com/simple-icons/simple-icons/blob/develop/DISCLAIMER.md) says, that does not mean every icon in it is CC0, and an icon without licence data may still be under a licence. Icons that carry an explicit licence in the Simple Icons 16.40.0 data are not included here.

The brand names and logos are trademarks of their owners. The app shows an icon only to identify the service a saved code belongs to, and this implies no affiliation with or endorsement by the owner. A brand owner who wants an icon removed can ask through [shesh.net/contact](https://shesh.net/contact) or by opening an issue in this repository.

## Trademarks

The import screen names other authenticator apps so that users can find the format they export from. These names are trademarks of their owners and are used only to identify those products.

## Libraries in the app

The app links these libraries from Google's Maven repository and Maven Central. Each keeps its own licence.

| Libraries | Licence |
| --- | --- |
| AndroidX (Activity, AppCompat, Biometric, Camera, Core, Lifecycle, Navigation) and Jetpack Compose (UI, Foundation, Material 3) | Apache License 2.0 |
| Kotlin standard library, kotlinx.coroutines and kotlinx.serialization | Apache License 2.0 |
| OkHttp and Okio | Apache License 2.0 |
| Java Native Access (JNA) | Apache License 2.0, one of the two licences it offers |

## Native library

`libshesh_android.so` is built in `rust/` from the shared core at [CodeShesh/core](https://github.com/CodeShesh/core), at the commit that `rust/shesh-android/Cargo.toml` names. The core is Code Shesh's own code under the same terms as this repository, and its own `THIRD_PARTY_NOTICES.md` lists what it uses.

The Rust standard library is compiled into it under the MIT License or the Apache License 2.0.

`rust/Cargo.lock` holds 220 crates from crates.io, the build-tool ones included. Each crate keeps its own licence; the licence texts ship with each crate's source on crates.io.

Licences, as each crate declares them:

| Crates | Licence expression |
| ---: | --- |
| 104 | `MIT OR Apache-2.0` |
| 34 | `Apache-2.0 OR MIT` |
| 18 | `MIT` |
| 18 | `Unicode-3.0` |
| 9 | `MIT/Apache-2.0` |
| 9 | `MPL-2.0` |
| 4 | `Unlicense OR MIT` |
| 3 | `BSD-3-Clause` |
| 3 | `Apache-2.0 WITH LLVM-exception OR Apache-2.0 OR MIT` |
| 2 | `Zlib` |
| 2 | `MIT OR Zlib OR Apache-2.0` |
| 2 | `BSD-3-Clause OR Apache-2.0` |
| 2 | `BSD-2-Clause OR Apache-2.0 OR MIT` |
| 2 | `MIT OR Apache-2.0 OR Zlib` |
| 1 | `0BSD OR MIT OR Apache-2.0` |
| 1 | `Zlib OR Apache-2.0 OR MIT` |
| 1 | `Apache-2.0` |
| 1 | `MIT OR Apache-2.0 OR BSD-1-Clause` |
| 1 | `MIT OR Apache-2.0 OR LGPL-2.1-or-later` |
| 1 | `(MIT OR Apache-2.0) AND ISC` |
| 1 | `Apache-2.0 WITH LLVM-exception` |
| 1 | `(MIT OR Apache-2.0) AND Unicode-3.0` |

### UniFFI (MPL-2.0)

The native library is built with these UniFFI crates, version 0.33.0, which are licensed under the Mozilla Public License 2.0:

- `uniffi`
- `uniffi_core`
- `uniffi_macros`
- `uniffi_internal_macros`
- `uniffi_meta`
- `uniffi_pipeline`

They are used unmodified. Their source code is available at https://github.com/mozilla/uniffi-rs (tag `v0.33.0`) and on crates.io, and the licence text is at https://mozilla.org/MPL/2.0/. The crates `uniffi_bindgen`, `uniffi_parse_rs` and `uniffi_udl`, under the same licence, only generate the Kotlin bindings at build time and are not part of the app.

## Build and test tools

These are used to build and test the app and do not ship in it.

| Tool | Licence |
| --- | --- |
| Gradle and the Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) | Apache License 2.0 |
| Android Gradle Plugin | Apache License 2.0 |
| Rust toolchain and cargo-ndk | Apache License 2.0 or MIT License |
| Android NDK | Android Software Development Kit License |
| MockWebServer | Apache License 2.0 |
| Robolectric | MIT License |
| JUnit 4 | Eclipse Public License 1.0 |
| AndroidX Test and the Compose test libraries | Apache License 2.0 |
