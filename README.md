# SafeReach

Native Android personal safety app from the studio **ZeroCatch**.

**ZeroCatch** is the studio / developer brand. **SafeReach** is the public app name (`SafeReach by ZeroCatch`).

- Package / applicationId: `eu.zerocatch.safety` (kept unchanged so existing installs and tests stay seamless)
- Display name: `SafeReach` in `app/src/main/res/values/strings.xml` (`app_name`)
- 100% free safety features, no ads, no accounts, no analytics, no crash-reporting SDKs
- Contacts, PINs, ICE card, and SOS recordings stay on the device
- License: Apache License 2.0 (`LICENSE`)
- Source: [https://github.com/ZeroCatch/zerocatch-safety](https://github.com/ZeroCatch/zerocatch-safety)
- Privacy policy: [https://zerocatch.github.io/zerocatch-safety/privacy-policy.html](https://zerocatch.github.io/zerocatch-safety/privacy-policy.html)

## Requirements

- JDK 17 or newer
- Android SDK 35
- Android Studio Ladybug or the Gradle wrapper in this repo

## Build

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Debug APK:

`app/build/outputs/apk/debug/app-debug.apk`

Compact sideload APK (R8 + resource shrinking, debug-signed when no upload keystore is present):

```bash
./gradlew assembleRelease
```

`app/build/outputs/apk/release/app-release.apk`

Release bundle for Google Play:

```bash
./gradlew bundleRelease
```

Play upload signing reads local `keystore.properties` or `SAFEREACH_KEYSTORE_*` environment variables when they exist. If they are absent, release builds stay debug-signed so local and CI builds keep working. See `docs/play-store-release-kit.md`.

## Tip jar flag

Voluntary Play Billing tips are off by default:

```kotlin
buildConfigField("boolean", "ENABLE_TIP_JAR", "false")
```

Set it to `true` only if you want the Support screen to show €1.99 / €4.99 / €9.99 consumable tips. Safety features never depend on payment. See `docs/play-store-guide.md` and `docs/play-store-release-kit.md` for EU DSA non-trader notes.

## Docs

- `docs/privacy-policy.html` — bilingual EN/EL privacy policy for GitHub Pages
- `docs/play-store-guide.md` — overview of signing, AAB, Data safety, SMS declaration, closed testing
- `docs/play-store-release-kit.md` — copy-paste Google Play Console listing, Data safety, permissions, DSA notes, and `.aab` signing steps

To publish the privacy policy with GitHub Pages, enable Pages for this repository and serve the `/docs` folder from `main`. The policy is then available at [https://zerocatch.github.io/zerocatch-safety/privacy-policy.html](https://zerocatch.github.io/zerocatch-safety/privacy-policy.html). The page is static HTML with no trackers, accounts, or personal contact details. Privacy questions go through the Google Play listing for SafeReach, published by the studio ZeroCatch.

## Architecture

- `ui/` Jetpack Compose screens (onboarding, home, settings, privacy, support)
- `data/` DataStore settings + EncryptedSharedPreferences PIN hashes
- `service/` SOS, Got Home Safe, siren, and trigger foreground services
- `location/` offline GPS via `LocationManager`
- `sms/` local SMS dispatch to saved contacts
- `widget/` home-screen SOS widget
