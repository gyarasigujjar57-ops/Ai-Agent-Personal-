# Feature status

Status labels: **Coded** = source exists; **CI passed** = current workflow built/tested it; **Device tested** = exercised on a real Android phone; **Verified** = full user flow confirmed. These are not interchangeable.

| Feature | Current evidence and honest status |
|---|---|
| Android app shell | **Coded / CI built.** Kotlin + Jetpack Compose app, package `com.bharat.jarvis`; current UI is still chat/settings-oriented, not the finished voice-first experience. |
| Zero-cost policy | **Coded.** No paid API or server is preconfigured. Local GGUF and optional user-configured OpenAI-compatible endpoint; external services may have their own limits/costs. |
| Offline-first routing | **Coded.** Local model preferred; online fallback is opt-in and requires a configured endpoint. |
| Local LLM | **Coded, device unverified.** Llamatik/llama.cpp adapter and GGUF file picker exist. No model is bundled; compatible model, RAM, storage and speed depend on the phone/model. |
| Chat history | **Coded, device unverified.** SQLite-backed local history, task records, export and clear flows exist. |
| Memory retrieval | **Partial.** Recent messages + keyword search; not semantic/vector memory or an approved long-term profile. |
| Hindi voice input | **Partial.** Android speech recognizer and optional downloadable sherpa-onnx IndicConformer Hindi transcription path exist. Model/runtime behaviour not verified on target phone. |
| Spoken replies | **Coded, device unverified.** Android TextToSpeech with Hindi locale; voice quality/offline availability depends on installed Android TTS voice. |
| Wake-word detection | **Coded, device unverified.** User-started visible microphone foreground service, sherpa-onnx keyword spotter and downloadable wake model for “Hey Jarvis”. Requires microphone permission and an explicit user start. Battery/background reliability not tested. |
| Wake-to-command handoff | **Partial.** Wake event opens Android speech recognition with Hindi/offline preference. Recognized text is placed into the editable draft; user still reviews and taps Send. This is not a fully hands-free command loop. |
| Background operation | **Partial.** Foreground microphone service and persistent stop-listening notification are coded. Android/OEM lifecycle, reboot recovery and battery behaviour are not device-tested. |
| Barge-in / interruption | **Partial source capability.** VoiceInput contains echo/barge-in support, but it is not proven as a complete end-user speech playback loop in this app. |
| Device shortcuts | **Coded, device unverified.** Opens supported Android settings and installed apps through intents; this is not unrestricted phone control. |
| Share to JARVIS | **Coded, device unverified.** Receives user-selected plain text/URLs through Android share intent. |
| Screen reading | **Coded, device unverified.** User-enabled AccessibilityService reads visible screen text on request and skips password fields; it does not secretly monitor private chats or bypass security. |
| Image/PDF OCR | **Partial.** ML Kit Latin + Devanagari OCR and Android PdfRenderer (up to 25 pages) feed editable text into chat. Not tested across real document samples/devices. |
| BOSS + ARYA/VEER/TARA/LEKH | **Coded, limited.** Four general-purpose worker prompts can run concurrently online; local mode runs sequentially. All workers share one configured model, not four independent models. |
| Agent task history | **Partial.** SQLite task records and interrupted-task marking exist; robust resume/recovery, conflict control and long-running queue are not complete. |
| Email/calendar | **Not integrated end-to-end.** Current device intents can open apps/compose supported native flows; no authorized Gmail/Calendar account connector is implemented. |
| YouTube/Instagram publishing | **Not integrated end-to-end.** Client/connector source exists but OAuth lifecycle, media upload, confirmation flow and real test are incomplete. |
| Video generation | **Partial connector only.** ComfyUI client requires a separately hosted server, workflow, models and compute; no on-device generation. |
| Government forms | **Not implemented end-to-end.** OCR exists, but official portal adapters, eligibility engine, master profile, confidence matching and safe form workflow are missing. |
| Open-source runtime integrations | **Partial.** Llamatik and sherpa-onnx are in the Android dependency/build path; selected upstream voice/accessibility code is adapted. Five other projects are pinned as submodule source references only, not active APK runtimes. |
| Real-device validation | **Pending.** No confirmed physical-phone test for wake word, local model, OCR, accessibility, agent concurrency, battery or interruption. |
| CI | **CI build/test workflow exists.** Re-check the latest run for each commit; a successful build is not a phone test or release certification. |

## Important implementation boundaries

- A dependency, submodule, placeholder, prompt, or API client does not count as an end-to-end feature.
- Never label source-only, CI-built, device-tested and verified features as the same status.
- Consequential actions (send, publish, delete, pay, submit) require a visible user confirmation.
- Phone control remains limited by Android permissions, system UI and app security boundaries.
- Keep the 190-point master blueprint as the product requirement list; this file records current evidence, not an inflated completion percentage.


## Re-audit — 2026-12-02 (commit 096d26429c9339ae0d52b261755eb8ab0a74aba7)

- Latest CI workflow completed successfully for commit `096d26429c9339ae0d52b261755eb8ab0a74aba7`: unit tests, Android debug APK build, and artifact upload passed.
- Wake-word service and Hindi offline command-capture path are now present in source. Hindi capture uses a basic RMS-energy pause detector: it waits up to 8 seconds for speech, ends after approximately 1.3 seconds of detected silence, and has a 60-second safety cap. This is not neural VAD and is not yet validated on the target phone.
- The wake-to-command flow now auto-submits recognized Hindi command text and speaks the response in the implemented path. Runtime correctness, TTS echo handling, battery use, service recovery, and Android OEM restrictions remain unverified on a physical phone.
- The latest successful CI build is still a debug APK, not a release-signed package.
- Do not increase the number of fully verified blueprint points based on CI alone. Device-tested and end-to-end verified counts remain unconfirmed until the user runs the test matrix on a physical phone.
