# BHARAT JARVIS — all-in-one completion checklist

This is the acceptance checklist for calling the Android APK complete. A feature is not complete merely because a class, dependency, button, API client, or placeholder exists. It must work end-to-end and be tested on a real supported Android phone.

## Cost rule: ₹0 by default
- No paid API key, paid model endpoint, paid GPU, subscription, or automatic paid fallback may be required.
- Offline GGUF inference is the default AI path. The user must obtain a compatible model; no model is bundled.
- Online inference stays opt-in and is not represented as free. A user-provided server may charge independently.
- Cloudflare Workers AI is not connected to this Android app today. The existing Cloudflare Worker must not be assumed free or safe from billing until account billing controls and a hard server-side cap are verified.
- GitHub Actions builds and internet/model downloads are external services and may have their own limits. Mobile data/Wi-Fi usage is not an app subscription.
- Before enabling any cloud backend, verify account plan, disable paid overages/automatic upgrades where available, and test a server-side hard stop. If a hard ₹0 ceiling cannot be guaranteed, keep cloud inference disabled.

## Implemented in source; real-device test still required
| Area | Current state |
|---|---|
| Android app shell and chat | Basic Compose chat screen exists; not a finished polished product UI. |
| Local chat history | SQLite persistence, export, clear-history confirmation, and task history exist. |
| Local AI | GGUF import/load via Llamatik/llama.cpp exists. No GGUF model is bundled; quality/speed depend on model and phone RAM. |
| BOSS team | BOSS + ARYA/VEER/TARA/LEKH prompt orchestration exists. All workers call the same model; not four independent autonomous models. |
| Task routing | Simple prompts use one inference; heuristic routes selected complex prompts to the four-worker flow. It is not semantic task planning. |
| Android shortcuts | Opens selected apps/settings and drafts share/email/SMS/dial actions. It does not silently send, call, purchase, or submit. |
| Hindi voice | Android speech recognizer path and optional sherpa-onnx Hindi push-to-talk path exist. Offline model download is required; no wake word or continuous listening. |
| Spoken reply | Android TextToSpeech toggle exists; Hindi voice availability depends on the phone's installed TTS voice. |
| Image/PDF OCR | ML Kit image OCR and up to 25-page PDF text extraction exist. OCR accuracy and scanned/large PDFs need device testing. |
| Screen reading | User-enabled AccessibilityService can read visible non-password text on request. It does not provide unrestricted control of other apps. |
| Floating shortcut | User-started draggable/expandable shortcut exists; it is not the full task-control overlay. |
| Video connector | ComfyUI API connector exists. It requires a separately running ComfyUI server, compatible workflow, models, and compute. No free generation capacity is provided by the APK. |
| Social connectors | YouTube/Instagram client code exists, but OAuth lifecycle, review UI, media hosting, account eligibility and end-to-end publishing tests remain. |

## Work genuinely remaining before an all-in-one claim

### 1. ₹0 infrastructure and online AI
- Decide and document the exact free-only inference route; no Gemini/Groq key fallback.
- If Cloudflare Workers AI is selected, verify account billing/plan and disable paid overage; implement server-side hard daily/monthly stop before any request.
- Connect a dedicated, least-privilege Worker endpoint to the app; do not overwrite unrelated existing Workers.
- Add health checks, rate limits, abuse protection, request timeouts, error reporting and explicit online-use status.
- If a strict ₹0 ceiling cannot be enforced, leave cloud AI off and use local GGUF only.

### 2. Proper agent system
- Replace marker-only routing with a task planner that identifies subtasks, dependencies and required tools.
- Give workers bounded tool permissions, independent execution records and verifiable outputs.
- BOSS must inspect evidence, retry failed steps safely, and report what actually changed.
- Add cancellation, pause/resume, retry limits, timeouts and recovery after app/process death.
- Keep all consequential actions behind a clear user confirmation.

### 3. Android device assistant
- Test launch shortcuts on real Android versions and installed-app combinations.
- Improve the overlay into a useful, permission-aware task panel with pause/stop and clear status.
- Add explicit user-triggered screen reading and supported accessibility actions only; Android security restrictions remain.
- Add battery/network controls and reliable foreground-service lifecycle. No hidden recording or covert monitoring.
- Test microphone, notification, overlay and accessibility permissions on the target phone.

### 4. Voice and offline capability
- Test Hindi speech model download, integrity, recording and transcription on the target phone.
- Add robust model download resume/checksum/storage checks and language selection.
- Evaluate offline TTS voices and optional VAD; wake word is not implemented and must be separately tested for battery use.
- Verify the selected GGUF model fits device RAM and provide model compatibility guidance.

### 5. Personal information and productivity
- Add user-controlled contacts/calendar/email connectors using official authorization; currently these accounts are not connected.
- Add explicit scopes, account disconnect, local encryption, data export/delete and permission status.
- WhatsApp private-chat access is not implemented; use only explicit Android share/user-authorized supported APIs.
- Add reminders, schedules and notifications with visible user controls.

### 6. Documents, forms and web tasks
- Add document vault/profile with field-level source and user correction.
- Improve multi-page OCR, duplicate/expiry/quality checks and Hindi/regional language support.
- Build eligibility checks with official-source citations and deadline validation.
- Build maintained website adapters and a visible browser/page reader for supported portals.
- Add field matching, upload validation, pause/resume and audit trail.
- OTP, CAPTCHA, biometric checks, declarations, payments and final submission stay user-controlled. Do not claim automatic government-form filling until real portal tests pass.

### 7. Media and social publishing
- Provide a real media pipeline only when a local device or separately verified free compute can run it; high-quality video generation is not guaranteed free.
- Add media preview/edit/export and storage limits.
- Complete OAuth and platform policy checks for YouTube/Instagram; verify age/account eligibility and obtain approval before posting.
- Add upload progress, retries, duplicate prevention and post-publication verification.

### 8. Security, quality and release
- Threat-model local database, imported workflows, external URLs, tokens and uploaded documents.
- Never hard-code secrets in the APK or public repository.
- Add unit/integration tests, crash handling, accessibility checks and offline/network-loss tests.
- Test on the actual target phone: install, first launch, model load, offline chat, mic, OCR, PDF, overlay, accessibility, app shortcuts, history, and recovery.
- Produce a signed release APK/AAB only after release-key handling is safely configured; current CI artifact is a debug APK.
- Publish a versioned release, changelog, permissions explanation and privacy/data-use notice.

## Completion gate
The APK may be called complete only when: (1) the ₹0 policy is technically enforced or cloud use is disabled, (2) every advertised feature is end-to-end implemented, (3) no placeholder is presented as working, (4) automated tests pass, (5) the app passes the real-phone test matrix, and (6) a release build is signed and install-verified.

Until then, describe it as a working development APK with specific implemented features and explicit remaining work—not as a finished all-in-one agent.