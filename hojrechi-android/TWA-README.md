# Hojrechi Trusted Web Activity (TWA) v1.5.7
This branch is a TWA migration of the Android release using the same Android package: com.hojrechi.app.
**Existing release SHA256**: 5E:03:4F:EA:96:CC:B0:8B:8E:F3:2B:25:5C:75:AE:CE:49:F4:AB:D3:89:53:46:5E:EA:2F:F1:5E:EE:BC:20:B8
Unsigned release must be signed offline with the existing private Bazaar production keystore; NEVER commit the key or password.

## Site requirements
Install `Hojrechi-TWA-WordPress-Plugin-v1.0.5.zip` from the matching build on hojrechi.com so https://hojrechi.com/.well-known/assetlinks.json returns 200 JSON with the exact package and release certificate fingerprint.
The WordPress plugin additionally serves a PWA manifest and icons.
Without Digital Asset Links, Chrome falls back to a Custom Tab with URL bar; this is a SECURITY feature.

## Splash-to-page handoff in 1.5.7
- `HojrechiLauncherActivity` paints the branded bitmap on its **first** frame, then immediately begins Chrome/TWA warm-up. There is no 1.5s delay. Android Browser Helper later replaces the bitmap with the identical bitmap for transfer to Chrome, preventing black startup frames on slow phones.
- `HojrechiLauncherActivity` checks whether the chosen TWA browser supports the V1 splash transfer. Samsung Internet can open TWAs but does not support the transfer, creating an empty/black Chrome window while a slow page loads. If the default browser lacks transfer and Google Chrome is available with V1 support, the app launches the TWA through Chrome instead, keeping the orange splash visible until first paint. If Chrome is missing, the library's default provider is preserved so the app still opens.
- The browser can start before the launcher enter animation has finished (`START_CHROME_BEFORE_ANIMATION_COMPLETE=true`); native splash delivery still finishes before TWA hand-off.
- The activity uses an opaque orange starting window even before its first content view is drawn. This prevents a cold-start translucent window from exposing black behind the splash.
- Browser Helper transfers the branded splash to Chrome, which removes it on the site's **first paint**. `FIT_CENTER` prevents distorted full-screen splash frames across device ratios.
- On Android 12+, the system start splash has the brand orange background and a transparent icon, so the old app icon does not flash between stages.
- The companion WordPress plugin 1.0.5 paints the *same* inline SVG on orange over the webpage only in `standalone`/`fullscreen` display mode, beginning in `wp_head`, and removes it after `window.load`, fonts (bounded wait) and two frames, with at least 1.5s presentation. It has a 25s failure escape to avoid trapping customers behind a splash when a third-party asset stalls. No checkout, payment or credit traffic is touched.
- If the WordPress companion is not installed, Chrome's splash still covers until first paint; this is **not** equivalent to waiting for full website load.
- Install the companion plugin and purge HTML/page cache before testing. Test both cold and warm starts on Android 12/13/14 and verify that Chrome supports TWA splash transfer.

## Compatibility
- Existing production app: com.hojrechi.app, versionCode 140
- This TWA update: com.hojrechi.app, versionCode 157
- Same signing certificate is required for in-place updates.
- Back navigation comes from Chrome Custom Tabs. Pull-to-refresh depends on the installed browser's implementation. The former WebView native loading badge cannot be injected into Chrome's TWA UI; page UX is governed by the website.

## Build
GitHub Actions: Hojrechi TWA 1.5.7 builds unsigned release, tests APK installation and launcher selection, and uploads a debug APK and companion WordPress plugin for verification. The Android 13 emulator is not a substitute for real Samsung/Chrome launch tests. Actual domain verification is required on a device with Chrome and deployed assetlinks.
