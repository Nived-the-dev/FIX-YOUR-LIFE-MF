# FIX YOUR LIFE MF

Experimental Android 13-compatible self-control application. Native Java, black single-button UI, no analytics, accounts or backend.

## Setup
Install the debug APK from GitHub Actions, open it, tap the power button and follow the three setup steps. A trusted adult may choose the local app recovery PIN. Use Android's own family/guardian controls for additional supervision, if appropriate.

* Encrypted family DNS: uses Android's built-in strict Private DNS setting and CleanBrowsing Family Filter, which supports SafeSearch. The app verifies the active network's reported DNS status, not individual website filtering. The DNS provider processes DNS queries under its own privacy policy.
* Short video filtering: opt-in accessibility service recognizes a limited set of candidate viewer resource IDs for Instagram and YouTube and sends Back. Detection is experimental, not validated against current installed app versions, and cannot guarantee every video is blocked. It also backs out of selected dedicated short-video apps.
* The app recovery PIN is salted and hashed with PBKDF2. It does not prevent Android settings changes, permission revocation, emergency access or uninstall.
* Android strict DNS can interrupt network resolution when the provider is unavailable; this is not a custom VPN, system-wide fail-closed firewall, forced DNS, or device-owner enforcement. Browsers or other software may use their own DNS mechanisms.
* No screenshots, screen text logs, browsing history or personal data are transmitted by the app. The accessibility service is restricted to selected social app packages and examines view IDs in memory.

## Build
JDK 17, Android SDK 35, Gradle 8.9. Run gradle :app:assembleDebug. GitHub Actions publishes a debug APK artifact on successful build.

## Test before relying on protection
- Android 13 physical phone: setup consent, DNS status, offline behavior, reboot.
- Confirm ordinary Instagram and YouTube screens remain usable.
- Verify each actual Reels and Shorts viewer is recognized; update candidate IDs only after observing the installed apps.
- Check permission revocation, PIN recovery, accessibility compatibility and normal uninstall.
- Verify phone and emergency functions remain accessible.
- This is a prototype, not a guaranteed content filter or parental-control replacement.
