# Feature status

| Feature | Status |
|---|---|
| Android app shell | Starter Android app with a single chat screen |
| Offline-first routing | Online fallback disabled by default; local GGUF model preferred |
| Local LLM | User can select a GGUF file (filename extension validated), copy it into app storage, load it, and restore the last selected path; compatibility and performance require device testing |
| Chat history | SQLite stores conversations locally on the device; user can export a text copy or clear all history after confirmation |\n| Device clock | Exact Hindi/English time and date commands use the local device clock; no network needed |
| Memory retrieval | Recent messages plus simple keyword search are added to the local model prompt; not semantic/vector memory |
| Hindi voice input | Android speech recognition requests Hindi and prefers offline mode; offline support depends on the installed recognizer and Hindi language pack |
| Hindi spoken replies | Android TextToSpeech output toggle is implemented; offline voice depends on the installed Hindi TTS voice |
| Background status notification | User-started foreground service currently keeps only a persistent status notification; it does not listen continuously or run an autonomous assistant loop |
| Device shortcuts | Opens Android Settings, Wi-Fi/Bluetooth settings, camera intent, dialer, YouTube, Instagram, WhatsApp, Gmail, and Calendar when installed; exact time/date commands use the device clock |
| Consequential actions | Calls are handed to the dialer; no silent calls, message sending, posting, payments, or form submissions |
| Agent server client | OpenAI-compatible model-listing and chat client; requires a separately hosted compatible server |
| OpenClaw / Hermes | Not bundled; requires separate hosting and secure configuration |
| LiveKit | Android dependency present; room connection and live voice-agent UI not implemented |
| sherpa-onnx | Not integrated; offline STT/TTS engine and model assets remain future work |
| Wake word | Not implemented |
| JARVIS / MAYA dual persona | Not implemented |
| Accessibility automation | Not implemented; future automation must be user-enabled and confirm consequential actions |
| Email / calendar account access | Not connected to account APIs |
| WhatsApp message access | Not connected; no private-chat bypass |
| Form/document assistant | OCR, document parsing, eligibility checks, website adapters, and form filling not implemented |
| Image/video generation | Not connected; high-quality generation needs a separate capable runtime/GPU backend |
| Network policy | Offline-first; online fallback is opt-in |
| APK build | Debug APK succeeded for commit 17f447b (run 46703916020); v0.7.1 changes are awaiting a fresh CI build |
| Real-device validation | Pending; CI success does not prove runtime behavior on the phone |

A dependency, placeholder, or API client does not count as a completed end-to-end feature. Mark a feature complete only after its user-facing flow and a real test succeed.
