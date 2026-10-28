# Third-party notices

Bundled fonts are unmodified upstream files, used offline:

- Instrument Serif, Copyright 2022 The Instrument Serif Project Authors. SIL Open Font License 1.1. [Upstream](https://github.com/google/fonts/tree/main/ofl/instrumentserif). License included in `app/src/main/assets/licenses/InstrumentSerif-OFL.txt`.
- DM Sans, Copyright 2014 The DM Sans Project Authors. SIL Open Font License 1.1. [Upstream](https://github.com/google/fonts/tree/main/ofl/dmsans). License included in `app/src/main/assets/licenses/DMSans-OFL.txt`.

Exact font repository revision and SHA-256 digests: `docs/font-sources.json`. Both licenses are packaged in the APK's assets.

The application uses AndroidX Core, Activity, Lifecycle, Jetpack Compose, and Material 3 from the Android Open Source Project, under Apache License 2.0. It uses Kotlin and Kotlin coroutines from JetBrains under Apache License 2.0. [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0.txt) is included in `app/src/main/assets/licenses/Apache-2.0.txt`. Android SDK and build tools are not bundled in the source archive. Gradle Wrapper is under Apache License 2.0.

Test-only dependencies include JUnit 4 (EPL 1.0), Robolectric (MIT), and AndroidX Test (Apache 2.0); they are not runtime application features. Dependency versions are pinned in the Gradle scripts. Review transitive dependency notices before store distribution.

No third-party photos or illustrations are bundled. Background artwork is rendered by application code. No license for the original Still source is selected on behalf of the product owner.
