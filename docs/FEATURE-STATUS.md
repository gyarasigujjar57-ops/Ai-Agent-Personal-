# Feature status

| Feature | Status |
|---|---|
| Android app shell | Starter implementation |
| User-started foreground service | Starter implementation; device testing required |
| Local chat storage and memory | SQLite chat history, recent-context prompts, and on-device keyword search are implemented; semantic/vector retrieval is not implemented |
| Basic offline command router | Fixed rules only; not a general LLM |
| Llamatik Android SDK | Dependency added |
| Llamatik llama.cpp local LLM | GGUF picker, app-private model copy, last-model auto-restore and offline-first routing added; build and real-device model test pending |
| Hindi voice input | Android speech-recognition UI requests Hindi and prefers offline recognition; actual offline availability depends on the phone's installed speech service/language pack |
| OpenAI-compatible agent gateway client | Added for OpenClaw/Hermes-compatible models and chat endpoints; token is session-only; online use is opt-in fallback only |
| OpenClaw runtime | Not bundled; must run as a private backend. Its chat endpoint is disabled by default and its bearer token is a full operator credential |
| Hermes Agent runtime | Not bundled; its API server must be separately enabled and protected with a key |
| LiveKit Android SDK | Dependency added; room connection and voice UI not wired |
| Pipecat voice-agent runtime | Not bundled; server-side Python framework, client transport still needs implementation |
| sherpa-onnx offline STT/TTS | Not added to APK; official Android build uses native libraries/AAR and model files; integration pending |
| Spoken replies | Android TextToSpeech Hindi output toggle added; offline voice availability depends on installed TTS voice |\n| Wake word / “Jarvis” activation | Not implemented |
| Hindi spoken replies | Not implemented |
| JARVIS / MAYA dual persona and debate | Not implemented |
| Long-term searchable memory | Not implemented; local chat storage only |
| Safe phone shortcuts | Opens Android Settings, Wi-Fi/Bluetooth settings, camera intent, and dialer; does not silently call, change settings, or control other apps |\n| Full phone UI automation | Not implemented; requires explicit Android accessibility/user-granted capabilities and confirmation gates |
| Email / calendar / YouTube / Instagram | Not connected |
| ComfyUI / Wan 2.2 media pipeline | Not connected; needs a separate GPU-capable runtime and workflow API |
| Network policy | Offline-first; online fallback is disabled by default and requires the user to switch it on |\n| APK build | Successful debug APK build recorded for commit ab6adb2; later feature commits require a fresh successful build |\n| Real-device tests | Pending; no claim of runtime/device validation yet |

A dependency or API client being present does not mean the complete feature is connected. Mark a feature complete only after the user-facing flow and a real end-to-end test succeed.
