# Feature status

| Feature | Status |
|---|---|
| Android app shell | Starter implementation |
| User-started foreground service | Starter implementation; device testing required |
| Local chat storage | Implemented with SQLite helper |
| Basic offline command router | Implemented; fixed rules only, not a general LLM |
| Llamatik Android SDK dependency | Added to the APK build |
| Llamatik llama.cpp local LLM adapter | Added; model import/load and device test still required |
| Llamatik Whisper speech recognition | SDK included; audio capture/transcription flow not connected yet |
| Llamatik Stable Diffusion image/video primitives | SDK included; model manager and generation UI not connected; device resource limits apply |
| Wake word / “Jarvis” activation | Not implemented |
| Spoken replies / Hindi TTS | Not implemented |
| Online AI / backend agent routing | Not connected |
| OpenJarvis / OpenClaw / Hermes backend adapters | Not connected |
| JARVIS / MAYA dual persona and debate | Not implemented |
| Long-term searchable memory | Not implemented; local message storage only |
| Phone UI automation | Not implemented |
| Email / calendar / YouTube / Instagram | Not connected |
| WhatsApp private chat reading | Not supported; no bypass |
| Video generation pipeline | Native SDK primitives included; full film pipeline not implemented |
| APK build and device tests | CI workflow updated; result must be checked |

A dependency being present does not mean its feature is already wired into the UI. A feature is marked connected only after its end-to-end path is implemented and tested.
