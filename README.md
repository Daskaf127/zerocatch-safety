# ZeroCatch Safety

Native Android personal safety app from the studio **ZeroCatch**.

**ZeroCatch** is the studio / developer brand. **ZeroCatch Safety** is the temporary working title for this app.

- Package / applicationId: `eu.zerocatch.safety` (rename in `app/build.gradle.kts` before Play upload if needed)
- Display name: `ZeroCatch Safety` in `app/src/main/res/values/strings.xml` (`app_name`)
- 100% free safety features, no ads, no accounts, no analytics, no crash-reporting SDKs
- Contacts, PINs, ICE card, and SOS recordings stay on the device
- License: Apache License 2.0 (`LICENSE`)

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

Compact sideload APK (R8 + resource shrinking, debug-signed):

```bash
./gradlew assembleRelease
```

`app/build/outputs/apk/release/app-release.apk`

Release bundle:

```bash
./gradlew bundleRelease
```

## Tip jar flag

Voluntary Play Billing tips are off by default:

```kotlin
buildConfigField("boolean", "ENABLE_TIP_JAR", "false")
```

Set it to `true` only if you want the Support screen to show €1.99 / €4.99 / €9.99 consumable tips. Safety features never depend on payment. See `docs/play-store-guide.md` for EU DSA non-trader notes.

## Docs

- `docs/privacy-policy.html` — bilingual EN/EL privacy policy for GitHub Pages
- `docs/play-store-guide.md` — signing, AAB, Data safety, SMS declaration, closed testing

To publish the privacy policy with GitHub Pages, enable Pages for this repository and serve the `/docs` folder from `main`. The policy is then available at `/privacy-policy.html` on the Pages site. The page is static HTML with no trackers, accounts, or personal contact details. Privacy questions go through the Google Play listing for the studio ZeroCatch.

## Architecture

- `ui/` Jetpack Compose screens (onboarding, home, settings, privacy, support)
- `data/` DataStore settings + EncryptedSharedPreferences PIN hashes
- `service/` SOS, Got Home Safe, siren, and trigger foreground services
- `location/` offline GPS via `LocationManager`
- `sms/` local SMS dispatch to saved contacts
- `widget/` home-screen SOS widget
