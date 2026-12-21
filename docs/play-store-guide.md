# SafeReach — Play Store release guide

Studio: **ZeroCatch**  
App name: **SafeReach** (SafeReach by ZeroCatch)  
Package: `eu.zerocatch.safety`  
Display name: `SafeReach` in `app/src/main/res/values/strings.xml` (`app_name`) and every translation.

This app is a native Android project. Do not publish it as a web app.

The complete copy-paste kit for Google Play Console is in `docs/play-store-release-kit.md`. This page is the shorter engineering overview.

## 1. Create a signing keystore

Keep the keystore and passwords offline. Do not commit them.

```bash
keytool -genkeypair -v \
  -keystore safereach-upload.jks \
  -alias safereach \
  -keyalg RSA -keysize 4096 -validity 10000
```

Create `keystore.properties` in the repository root (already gitignored):

```
storeFile=safereach-upload.jks
storePassword=...
keyAlias=safereach
keyPassword=...
```

You can also supply `SAFEREACH_KEYSTORE_FILE`, `SAFEREACH_KEYSTORE_PASSWORD`, `SAFEREACH_KEY_ALIAS`, and `SAFEREACH_KEY_PASSWORD`. If neither the file nor the environment variables are present, release builds stay debug-signed so local and CI builds keep working.

## 2. Build the Android App Bundle

```bash
./gradlew bundleRelease
```

Upload `app/build/outputs/bundle/release/app-release.aab` in Play Console.

Debug APK for sideload testing:

```bash
./gradlew assembleDebug
```

Path: `app/build/outputs/apk/debug/app-debug.apk`

Compact minified sideload APK:

```bash
./gradlew assembleRelease
```

Path: `app/build/outputs/apk/release/app-release.apk`

## 3. Play Console Data safety answers

Answer from the actual product, not from a generic template:

- **Data collected:** No, if you ship with `ENABLE_TIP_JAR=false` and no analytics. The app does not send contacts, PINs, ICE data, location, or recordings to ZeroCatch.
- **Data shared:** No with ZeroCatch. SMS is sent by the user’s carrier to numbers the user saved.
- **Location:** processed on device; shared only when the user triggers SOS / timer expiry / 5% battery SMS.
- **Personal info:** names and phone numbers stored locally.
- **Audio:** optional local SOS recording, off by default.
- **Encryption in transit:** safety features do not upload data. SMS uses the carrier network.
- **Users can request deletion:** uninstalling the app deletes local data. There is no ZeroCatch account.
- **Ads / analytics / crash SDKs:** none.

If you later enable the tip jar, Play Billing talks to Google Play. Still declare that safety data is not collected by ZeroCatch.

Exact Console clicks are listed in `docs/play-store-release-kit.md`.

## 4. SEND_SMS declaration (Physical safety)

`SEND_SMS` is a restricted permission. In Play Console, complete the SMS/Call Log declaration and choose a physical-safety / emergency use:

- The app sends SOS location texts to 1–5 contacts the user saved.
- Got Home Safe sends the same kind of text if the user does not check in.
- Call Me Now sends one discreet SMS to the Rescue Friend.
- The 5% battery option can send last-known location before shutdown.
- Test mode never sends SMS.
- The app does not read SMS, does not send marketing, and does not use SMS for login.

Also declare foreground services for location (SOS), special use (timer / optional triggers), and media playback (siren).

`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` is used so SOS and the check-in timer can keep running. Explain that in the permission declaration.

Location is used only for the same user-initiated or user-configured safety actions. Ready-to-paste justifications are in the release kit.

## 5. Store listing notes

- Category: tools or health-adjacent personal safety, depending on Console options.
- Store title: `SafeReach: Offline SOS Safety` (English) / `SafeReach: SOS Ασφάλεια` (Greek).
- Short description: offline SOS, local contacts, 112 shortcut, no ads.
- Privacy policy URL: [https://zerocatch.github.io/zerocatch-safety/privacy-policy.html](https://zerocatch.github.io/zerocatch-safety/privacy-policy.html)
- Source: [https://github.com/ZeroCatch/zerocatch-safety](https://github.com/ZeroCatch/zerocatch-safety)
- Content rating: complete the questionnaire honestly. The app is a safety helper, not a medical device, and does not replace 112.
- Target audience: adults / general audience, not designed for children.

## 6. Closed testing: 12 testers, 14 days

Google Play requires a closed test for new personal developer accounts:

1. Create a closed testing track.
2. Add at least 12 testers (email list or Google Group).
3. Testers must opt in and keep the app installed.
4. Run the test for at least 14 consecutive days.
5. Ask testers to try onboarding, test-mode SOS, Fake PIN, Got Home Safe, Call Me Now, Fake Call, siren, ICE card, widget, and language switching.
6. Fix crashes or policy issues before production.

## 7. EU DSA trader / non-trader

If ZeroCatch ships the app **100% free**, with **no tip jar, no ads, and no paid features**, the Play listing can usually be declared as a **non-trader** under the EU Digital Services Act, provided the studio is not offering the app as a commercial service.

If you enable `ENABLE_TIP_JAR=true`, voluntary paid tips can make the listing a **trader** activity. In that case you must provide trader contact details in Play Console.

Default in this repo:

```kotlin
buildConfigField("boolean", "ENABLE_TIP_JAR", "false")
```

Leave it `false` for maximum privacy and the simplest non-trader declaration. Safety features never depend on this flag.

Developer name in Play Console: **ZeroCatch**.

## 8. Pre-upload checklist

- [ ] applicationId is `eu.zerocatch.safety`
- [ ] `app_name` is `SafeReach` in every `strings.xml`
- [ ] privacy policy URL is live and matches the in-app Transparency screen
- [ ] Data safety form matches this guide
- [ ] SMS declaration submitted
- [ ] screenshots show onboarding, home, settings, and transparency
- [ ] closed test completed if required
- [ ] release AAB signed with the upload key
