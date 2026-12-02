# BHARAT JARVIS — Open-source integration map

The target remains one integrated Android APK, one permission-aware task router and shared local history. Reuse upstream components where they fit the existing Kotlin app; do not add a second user-facing assistant or treat a submodule pointer as a working integration.

## Active or adapted components

- **Llamatik** — https://github.com/llamatik/Llamatik
  - Android Maven SDK dependencies are in `app/build.gradle.kts`.
  - `LlamatikLocalEngine.kt` connects the GGUF model path to the app.
  - No model weights are bundled; target-phone inference remains unverified.

- **sherpa-onnx** — https://github.com/k2-fsa/sherpa-onnx
  - Android AAR is downloaded by CI and SHA-256 checked.
  - Used by `assistant/voice/VoiceInput.kt` for on-device keyword spotting and voice pipeline support; the Hindi ASR model is a separate download.
  - Wake-word and speech behaviour still require real-device testing.

- **JARVIS Android voice pipeline adaptation** — https://github.com/judejulius/jarvis
  - `assistant/voice/VoiceInput.kt` identifies this MIT-licensed project as its adaptation source.
  - The app retains its own package, UI, orchestration and permission flow. Do not copy the upstream app as a second APK.

- **Open Jarvis accessibility adaptation** — https://github.com/tokenarc/open-jarvis
  - User-initiated visible-screen text reading is adapted into `UserInitiatedAccessibilityService.kt`.
  - It is deliberately read-only; no hidden monitoring, password/OTP access, or arbitrary tapping/typing.

- **ML Kit Text Recognition**
  - Latin and Devanagari OCR dependencies are present for selected images.
  - This is a Google SDK, not an open-source project; it is listed for transparency and must not be counted as an open-source integration.

## Source-only submodules — not active APK runtimes

| Local path | Upstream | Current status |
|---|---|---|
| `third_party/adk-kotlin` | https://github.com/google/adk-kotlin | Pinned source reference; not wired into app runtime |
| `third_party/aether` | https://github.com/aether-aiagent/aether | Pinned source reference; not wired into app runtime |
| `third_party/nyral` | https://github.com/aixtin/nyral | Pinned source reference; not wired into app runtime |
| `third_party/open-jarvis` | https://github.com/tokenarc/open-jarvis | Pinned source reference; accessibility adaptation is in app; full agent runtime not integrated |
| `third_party/paperclip` | https://github.com/paperclipai/paperclip | Pinned backend source reference; not deployed or connected |

## Backend candidates and boundaries

- **OpenClaw / Hermes Agent** — the app has a generic OpenAI-compatible HTTP client, but no verified end-to-end agent runtime deployment in this repository. Their tool-capable endpoints must be private, scoped and approval-gated.
- **Pipecat / LiveKit** — no complete realtime audio pipeline is connected. Do not list LiveKit as an active Android dependency unless it is restored and actually used.
- **ComfyUI / Wan** — server-side media generation only; needs a GPU-capable backend, workflow, model files, job API and result retrieval. Not bundled in the phone APK.
- **A second complete Android assistant** — avoid importing a separate APK/app (for example another standalone voice assistant). Reuse narrowly scoped libraries/modules only after checking license, API compatibility, permission model and duplicate functionality.

## Integration acceptance checklist

1. Pin an upstream release/commit and record its license and notices.
2. Integrate the smallest useful module into the existing app/backend.
3. Wire it to a real user flow; do not stop at a submodule, dependency or README.
4. Add tests for the adapter and error/permission paths.
5. Verify CI build and record the run.
6. Test on a physical Android phone before marking the feature device-tested.
7. Require user confirmation for sending, publishing, deleting, purchasing, paying or submitting.
8. Keep API keys, tokens and signing secrets out of source and APK assets.
