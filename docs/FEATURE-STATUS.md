# Feature status

| Feature | Status |
|---|---|
| Android app shell | Starter implementation |
| User-started foreground service | Starter implementation; device testing required |
| Local chat storage | SQLite helper implemented; latest 100 messages shown; long-term semantic search pending |
| Basic offline command router | Fixed rules only; not a general LLM |
| Llamatik Android SDK | Dependency added |
| Llamatik llama.cpp local LLM | GGUF picker, app-private model copy, last-model auto-restore and offline-first routing added; build and real-device model test pending |
| Llamatik Whisper / image generation primitives | SDK dependency only; end-to-end flows not wired |
| OpenAI-compatible agent gateway client | Added for OpenClaw/Hermes-compatible models and chat endpoints; token is session-only; online use is opt-in fallback only |
| OpenClaw runtime | Not bundled; must run as a private backend. Its chat endpoint is disabled by default and its bearer token is a full operator credential |
| Hermes Agent runtime | Not bundled; its API server must be separately enabled and protected with a key |
| LiveKit Android SDK | Dependency added; room connection and voice UI not wired |
| Pipecat voice-agent runtime | Not bundled; server-side Python framework, client transport still needs implementation |
| sherpa-onnx offline STT/TTS | Not added to APK; official Android build uses native libraries/AAR and model files; integration pending |
| Wake word / “Jarvis” activation | Not implemented |
| Hindi spoken replies | Not implemented |
| JARVIS / MAYA dual persona and debate | Not implemented |
| Long-term searchable memory | Not implemented; local chat storage only |
| Phone UI automation | Not implemented |
| Email / calendar / YouTube / Instagram | Not connected |
| ComfyUI / Wan 2.2 media pipeline | Not connected; needs a separate GPU-capable runtime and workflow API |
| Network policy | Offline-first; online fallback is disabled by default and requires the user to switch it on |\n| APK build and device tests | Not verified; inspect GitHub Actions before claiming a working APK |

A dependency or API client being present does not mean the complete feature is connected. Mark a feature complete only after the user-facing flow and a real end-to-end test succeed.
