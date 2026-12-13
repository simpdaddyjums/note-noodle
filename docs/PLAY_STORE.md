# Releasing Note Noodle on Google Play

Version 1.2.0 (version code 9), app id and Kotlin package `com.notenoodle.app`, target SDK 36, min SDK 26.
The release build is shrunk with R8 (about 8 MB instead of 18 MB) and was clicked through on
the emulator on 2026-12-05 with no crashes.

## Before the first upload: decide these

- [x] About me has no links and no ads line for 1.0 (links can be added later in
      `AboutMeScreen.kt`). If ads are added later, the Ads answer, Data safety
      and the privacy policy all have to change first.
- [x] App id is `com.notenoodle.app`. It can never change after the first upload.
- [ ] **Website and privacy policy.** `site/` is the whole notenoodle.app website, plain HTML
      and CSS: the home/about page (`index.html`), the privacy policy (`privacy/index.html`) and a
      404 page. Put it on Cloudflare Pages (below) and give Play `https://notenoodle.app/privacy/`.
- [ ] **Contact email.** Use contact@notenoodle.app as the developer email in Play. Set up
      forwarding to your own inbox at the domain's registrar and send it a test first.

## 1. Make your upload key (once, ever)

Run this yourself; it asks you to choose a password. Keep the key outside the project:

```bash
mkdir -p ~/Keystores && ~/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home/bin/keytool -genkeypair -v -keystore ~/Keystores/note-noodle-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

Then copy `keystore.properties.example` to `keystore.properties` and fill in the two passwords.
**Back up the `.jks` file and the passwords** (a password manager plus one offline copy). With
Play App Signing, Google holds the real signing key; if the upload key is lost Google can reset
it, but that takes days.

## 2. Build the bundle

```bash
JAVA_HOME=~/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home ANDROID_HOME=~/Library/Android/sdk ./gradlew :composeApp:bundleRelease
```

Upload `composeApp/build/outputs/bundle/release/composeApp-release.aab`. Also upload
`composeApp/build/outputs/mapping/release/mapping.txt` as the deobfuscation file (App bundle
explorer → the version → Downloads), so crash reports show real names.

For each later release, raise `versionCode` (2, 3, …) and `versionName` in
`composeApp/build.gradle.kts`.

To test a release build on a device without the upload key:
`./gradlew :composeApp:assembleRelease -PsignWithDebugKey=true`, then
`adb install -r composeApp/build/outputs/apk/release/composeApp-release.apk`.

## 3. Play Console

1. Create a developer account at play.google.com/console (one-time US$25 fee, ID check).
2. **Create app**: name "Note Noodle: Ear Training", app (not game), free, accept the declarations.
3. **Testing first (new personal accounts):** Google requires a *closed test* with at least 12
   testers who stay opted in for 14 days before you can apply for production. Create a closed
   testing track, upload the bundle there, add your testers' Google accounts (or a Google
   Group), and share the opt-in link. Organization accounts skip this.
4. **App content** (left menu → Policy → App content):
   - Privacy policy: your hosted URL.
   - Ads: **No** (unless you add ads first).
   - App access: all functionality is available without special access.
   - Content rating: fill in the IARC questionnaire, category "Reference, News, or Educational";
     answer No to violence, sex, language, drugs, gambling, user interaction, sharing location,
     and purchases. Expect "Everyone" / PEGI 3.
   - Target audience: your call. Choosing ages under 13 puts the app under the Families policy
     (fine for this app since it has no ads or data collection, but it gets a stricter review and
     limits which ad networks you can add later). "13 and over" is simplest if kids aren't the
     main audience.
   - Data safety: "Does your app collect or share any of the required user data types?" → **No**.
     Encryption in transit: not applicable (no data sent). Account deletion: no accounts.
   - Government apps: No. Financial features: None. Health: None. News: No.
5. **Store listing**: text and graphics from `store/listing.md` and `store/`.
6. Send the closed-test release for review; after the 14 days, apply for production access and
   promote the release.

## Credits that must stay in the app

Settings → About lists the sound credits. The Salamander piano samples are CC BY 3.0 and need
that credit; the Auto mode voice is the phone's own text-to-speech; the rest (VSCO flute, FreePats
guitar, the tunes) are public domain or CC0, and Poppins, Baloo 2 and the Bravura music symbols are under the SIL Open Font License (`docs/POPPINS-OFL.txt`,
`docs/BALOO2-OFL.txt`, `docs/BRAVURA-OFL.txt`).
See `docs/SAMPLES.md`.

## Putting the website on Cloudflare Pages

1. Cloudflare dashboard → **Workers & Pages** → **Create** → **Pages** → **Upload assets**.
2. Name the project `notenoodle`, then drag in the `site` folder (its contents, so `index.html`
   is at the top level) and **Deploy**. It is live at `notenoodle.pages.dev` straight away.
3. In the project → **Custom domains** → **Set up a custom domain** → `notenoodle.app`. If the
   domain's DNS is on Cloudflare this is one click; Cloudflare also handles the HTTPS `.app` needs.
   Add `www.notenoodle.app` too if you like.
4. To update the site later: the project → **Create deployment** → upload the folder again.

Email forwarding for contact@notenoodle.app lives in the same dashboard (Email → Email Routing)
if the domain is on Cloudflare.
