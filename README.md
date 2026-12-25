# Lalmu AI Video Editor

Android AI-assisted video editor. Kotlin, Jetpack Compose, MVVM.

## Goal
Import video, preview, create an edit plan, approve and export. Basic Media3 export and metadata-only AI planning are implemented; device testing is pending.

## Setup
Open in Android Studio with JDK 17 and Android SDK. Run Gradle assembleDebug after adding the Android project files. Never commit credentials.

## Free AI planning
- Free offline: deterministic editing checklist, no network.
- ChatGPT Free (manual): copy metadata-only prompt, paste into https://chatgpt.com/, paste JSON response back into Lalmu and review.
- Gemini API: existing network provider. Never commit credentials.
- None of these modes automatically analyzes video or speech. ChatGPT Free manual mode uses the user's own account and limits; it is not an API integration.
