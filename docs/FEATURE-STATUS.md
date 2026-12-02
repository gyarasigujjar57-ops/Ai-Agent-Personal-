# Feature status

| Feature | Status |
|---|---|
| Android app shell | Starter Android app with a single chat screen |
| Zero-cost policy | No paid API key, paid server, or subscription is required by the app. No third-party free cloud inference endpoint is preconfigured; online inference requires a server URL supplied by the user and may have its own costs/limits. |
| Offline-first routing | Online fallback disabled by default; local GGUF model preferred |
| Local LLM | User can select a GGUF file, copy it into app storage, load it, and restore the last selected path. A compatible model file is not bundled; download size, license, RAM use, and speed depend on the chosen model/device. |
| Chat history | SQLite stores conversations locally on the device; user can export a text copy or clear all history after confirmation |
| Device clock | Exact Hindi/English time and date commands use the local device clock; no network needed |
| Memory retrieval | Recent messages plus simple keyword search are added to the local model prompt; not semantic/vector memory |
| Hindi voice input | In addition to Android system speech recognition, an optional sherpa-onnx IndicConformer Hindi model can be downloaded once and used for local push-to-talk transcription. Requires model download first and microphone permission. Not yet runtime-tested. |
| Hindi spoken replies | Android TextToSpeech output toggle is implemented; offline voice depends on the installed Hindi TTS voice |
| Background status notification | User-started foreground service currently keeps only a persistent status notification; it does not listen continuously or run an autonomous assistant loop |
| Device shortcuts | Opens Android Settings, Wi-Fi/Bluetooth settings, camera intent, dialer, YouTube, Instagram, WhatsApp, Gmail, and Calendar when installed |
| Share to BHARAT JARVIS | Android share target accepts user-selected plain text/URLs from another app and places it in the chat draft; it does not read private app data |
| Image/PDF OCR | Bundled ML Kit Latin + Devanagari OCR reads selected images locally; Android PdfRenderer processes up to 25 selected PDF pages sequentially and places extracted text into the editable draft. Not yet tested on physical devices or on scanned/large PDFs. |
| Consequential actions | Calls are handed to the dialer; no silent calls, message sending, posting, payments, or form submissions |
| Optional agent server client | OpenAI-compatible model-listing and chat client; requires a separately hosted compatible server. This is not a free API or a bundled server. |
| OpenClaw / Hermes | Not bundled; requires separate hosting and secure configuration |
| LiveKit | Removed from Android dependencies because no end-to-end LiveKit voice feature is implemented |
| Offline Hindi speech recognition | sherpa-onnx 2.0.3 AAR is downloaded and SHA-256 verified by CI; user can download the public IndicConformer Hindi model once (~190 MB) and then use an 8-second push-to-talk transcription locally. No wake-word or background recording. Not yet runtime-tested. |
| Wake word | Not implemented |
| JARVIS / MAYA dual persona | Two response-style labels in UI; not independent agents |
| Accessibility screen text | User-initiated read command is implemented through an Android AccessibilityService adapted from the MIT-licensed Open Jarvis project; the user must enable it in Android Settings. It skips password fields and does not click, type, monitor, or send actions. Not yet runtime-tested. |
| Email / calendar account access | Not connected to account APIs |
| WhatsApp message access | Not connected; no private-chat bypass |
| Form/document assistant | OCR, document parsing, eligibility checks, website adapters, and form filling not implemented |
| Image/video generation | Not connected; high-quality generation needs a separate capable runtime/GPU backend |
| Network policy | Offline-first; online fallback is opt-in |
| Open-source source map | Aether, ADK Kotlin, Paperclip, Nyral and Open-Jarvis pinned as Git submodules; CI now checks them out recursively. Their runtimes are not yet integrated into the APK. |\n| Gemini API | Removed from app UI, routing and source; no Gemini key is required or used. |\n| APK build | CI build runs on every push; success must be verified per commit. |
| Real-device validation | Pending; CI success does not prove runtime behavior on the phone |

A dependency, placeholder, or API client does not count as a completed end-to-end feature. Mark a feature complete only after its user-facing flow and a real test succeed.
