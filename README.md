<p align="center"><img src="logo.svg" width="140" alt="JARVIS logo"></p>

# JARVIS for Android

A free, bilingual (Arabic / English) voice assistant for Android with an arc-reactor HUD.
Phone commands and everyday chat work **offline**; AI answers work **online** through free providers.
It can be set as your phone's default digital assistant. Inspired by Mark LVII by FatihMakes.

## What's new in 0.3
- **Overlay assistant**: swipe from the corner (or use the quick-settings tile) and a bottom sheet with the arc reactor appears over any app.
- **Looks at your screen**: ask "what's on my screen" or "solve this question". Works with the assistant screenshot, or through the optional Accessibility permission on phones like Huawei.
- **Looks through the camera or a photo**: "look at this", or pick an image.
- **Phone controls**: back, home, recent apps, notifications, lock screen, screenshot (Accessibility permission).
- **Smarter chat**: JARVIS persona, remembers your name, 250 offline everyday topics with 3 replies each.
- **Phone setup + health check** in Settings (Huawei background settings, default assistant, accessibility) to see what is missing.

## What came in 0.2
- Model lists per provider with auto fallback, male assistant voice (Gemini "Charon") online, Groq Whisper speech for phones without Google services, stable signing key.

## What works
- Default-assistant integration (corner swipe / assistant gesture where the phone allows it)
- Animated arc-reactor UI showing listening, thinking and speaking
- Offline commands: open apps, flashlight, volume, battery, time, date, timers, alarms, calculator, media controls, play music, YouTube and web search, navigation, dial, email draft
- AI through Gemini, Groq, OpenRouter, Mistral, Cerebras or your own server, with automatic fallback
- API keys stay on the phone

See [FEATURES.md](FEATURES.md) for the roadmap.

## Build the APK (no installs needed)
Push to `main`. GitHub Actions builds the app and publishes `JARVIS.apk` under **Releases**
(also under the run's **Artifacts**). You can also run it by hand from the **Actions** tab.

## Licence
CC BY-NC 4.0, non-commercial, credit FatihMakes. See [NOTICE.md](NOTICE.md).
