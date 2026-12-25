# Lalmu: remaining delivery plan

This is a roadmap, not a completion claim. Existing Android build and device behavior must be verified first.

## Phase 8: silence removal
- Decode selected audio locally to PCM with MediaExtractor/MediaCodec.
- Detect sustained low RMS, merge windows, retain speech padding.
- Show cut ranges; user can accept, adjust or reject. Never remove all clips.
- Test speech, music, silence and clips without audio.

## Phase 9: automatic cut
- Convert approved source time ranges to Clip list.
- Keep original timeline, validate non-overlap and minimum duration.
- Preview and export only after confirmation.

## Phase 10: aspect ratio
- Add 9:16, 1:1, 16:9 presets and crop/fit preview.
- Apply identical transformation in export; test portrait and landscape inputs.

## Phase 11: captions
- Integrate an on-device speech model after checking license, device RAM and Nepali accuracy.
- Generate editable timed text, review before burn-in. Keep manual captions as fallback.

## Phase 12: voice
- Add Android TextToSpeech with language availability check and user consent.
- Export synthesized audio to a track; provide volume and preview.

## Phase 13: visual effects
- Add color adjustment, fades and transitions incrementally.
- Preview and export must match; test on multiple codecs.

## Phase 14: projects
- Store versioned project JSON in app-private storage.
- Use persistent URI permissions, undo/redo snapshots and missing-media recovery.

## Phase 15: integration
- Wire each feature into editor state, validate inputs and cancellation.
- No cloud key in source or APK. Free ChatGPT remains manual unless authorized integration is available.

## Phase 16: release
- Run Gradle assembleDebug and unit tests, inspect workflow logs.
- Test import, edit, audio, captions, approval and export on physical devices.
- Produce debug APK; signed release requires user-managed signing configuration.
- Record actual results and remaining defects.
