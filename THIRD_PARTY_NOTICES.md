# Third-party notices

Code Shesh is not open source (see `LICENSE`). This file lists the third-party material in this repository and in the app built from it, and the licence each part keeps.

## Fonts

`app/src/main/res/font/` bundles two font families under the SIL Open Font License 1.1. The full licence texts ship with the app in `app/src/main/assets/licenses/`.

| Files | Family | Copyright | Licence text |
| --- | --- | --- | --- |
| `heebo_400.ttf`, `heebo_500.ttf`, `heebo_600.ttf`, `heebo_700.ttf` | Heebo 3.100 | Copyright 2014 The Heebo Project Authors (https://github.com/OdedEzer/heebo) | `OFL-Heebo.txt` |
| `jetbrains_mono_800.ttf`, a subset of JetBrains Mono ExtraBold | JetBrains Mono 2.304 | Copyright 2020 The JetBrains Mono Project Authors (https://github.com/JetBrains/JetBrainsMono) | `OFL-JetBrainsMono.txt` |

## Brand icons

`app/src/main/res/drawable/brand_*.xml` holds 14 brand icons from [Simple Icons](https://simpleicons.org) 16.40.0, converted from SVG to Android vector drawables with the same paths.

Simple Icons as a project is released under [CC0 1.0 Universal](https://creativecommons.org/publicdomain/zero/1.0/). As its [disclaimer](https://github.com/simple-icons/simple-icons/blob/develop/DISCLAIMER.md) says, that does not mean every icon in it is CC0, and an icon without licence data may still be under a licence. Icons that carry an explicit licence in the Simple Icons 16.40.0 data are not included here.

The brand names and logos are trademarks of their owners. The app shows an icon only to identify the service a saved code belongs to, and this implies no affiliation with or endorsement by the owner. A brand owner who wants an icon removed can ask through [shesh.net/contact](https://shesh.net/contact) or by opening an issue in this repository.

## Trademarks

The import screen names other authenticator apps so that users can find the format they export from. These names are trademarks of their owners and are used only to identify those products.

## Libraries in the app

The app links these libraries from Google's Maven repository and Maven Central. Each keeps its own licence.

| Libraries | Licence |
| --- | --- |
| AndroidX (Activity, AppCompat, Core, Lifecycle, Navigation) and Jetpack Compose (UI, Foundation, Material 3) | Apache License 2.0 |
| Kotlin standard library and kotlinx.coroutines | Apache License 2.0 |

## Build and test tools

These are used to build and test the app and do not ship in it.

| Tool | Licence |
| --- | --- |
| Gradle and the Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) | Apache License 2.0 |
| Android Gradle Plugin | Apache License 2.0 |
| Robolectric | MIT License |
| JUnit 4 | Eclipse Public License 1.0 |
| AndroidX Test and the Compose test libraries | Apache License 2.0 |
