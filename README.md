# FIX YOUR LIFE MF — Lite v0.4

Minimal Android Private DNS status dashboard. This reduced-permission edition intentionally removes the accessibility service, device administrator, managed DNS policy and app PIN from the previous version. No screen reading, automated navigation, uninstall restrictions, or background services. No analytics or accounts. The previous implementation remains in Git history; do not use it to circumvent device security.

## Setup
Tap the power button, copy the family DNS hostname and select it in Android Private DNS settings. Android manages filtering independently of the dashboard. The green indicator reflects Android's reported active resolver, not guaranteed blocking of every website. CleanBrowsing processes DNS requests and supports SafeSearch on supported services. There is no system-wide firewall or selective Reels/Shorts blocking. A trusted adult can help with supported family supervision controls.

## Build
JDK 17, Android SDK 35, Gradle 8.9. Run gradle :app:assembleDebug. GitHub Actions produces a debug APK and lint report. Installation and Play Protect acceptance must still be verified on a physical device. Keep Play Protect enabled. If a warning persists, use Google's official developer guidance: https://developers.google.com/android/play-protect/warning-dev-guidance
