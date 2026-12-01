# Feature status

| Feature | Status |
|---|---|
| Android app shell | Starter implementation |
| User-started foreground service | Starter implementation; device testing required |
| Local chat storage | Implemented with SQLite helper |
| Basic offline command router | Implemented; fixed rules only, not a general LLM |
| Llamatik Android SDK | Added to APK build |
| Llamatik llama.cpp local LLM | Adapter and GGUF file-picker/load flow added; real-device test pending |
| Llamatik Whisper speech recognition | SDK included; microphone-to-transcription flow not connected |
| Llamatik Stable Diffusion image/video | SDK included; model selection and generation UI not connected; device limits apply |
| OpenJarvis API client | Added; chat UI can use a configured HTTPS server and selected model |
| OpenJarvis hosted runtime | Not provisioned; requires a running server and model engine |
| OpenClaw / Hermes adapters | Not connected; security and runtime compatibility review required |
| Wake word / “Jarvis” activation | Not implemented |
| Spoken replies / Hindi TTS | Not implemented |
| JARVIS / MAYA dual persona and debate | Not implemented |
| Long-term searchable memory | Not implemented; local chat storage only |
| Phone UI automation | Not implemented |
| Email / calendar / YouTube / Instagram | Not connected |
| WhatsApp private chat reading | Not supported; no bypass |
| Full video-generation pipeline | Not implemented; native SDK primitives alone are not a full film pipeline |
| APK build and device tests | CI is running; final result must be checked |

A dependency being present does not mean its feature is fully wired. A feature is marked connected only after its end-to-end path is implemented and tested.
