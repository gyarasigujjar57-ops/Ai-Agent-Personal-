# BHARAT JARVIS — Open-source integration map

The product target remains one Android APK, one chat surface, one permission-aware task router and shared history. Projects are integrated at the layer they were designed for: Android libraries in the APK; Python/Node/Docker runtimes behind a private backend. A backend service is not a second user-facing app.

## Android libraries and SDKs already added

- Llamatik: https://github.com/llamatik/Llamatik
  - Android Maven SDK dependency is present.
  - A GGUF file picker and llama.cpp adapter are present; test on target hardware before treating local inference as working.
  - Whisper and Stable Diffusion SDK primitives are not yet connected to end-user flows.
- LiveKit Android SDK: https://github.com/livekit/client-sdk-android
  - Android transport dependency is present for realtime audio/video rooms.
  - Room connection, token provisioning and voice UI are not implemented yet.

## Agent backends

- OpenClaw: https://github.com/openclaw/openclaw
  - The app has a shared OpenAI-compatible HTTP client for its documented models and chat-completions endpoints.
  - OpenClaw chat completions are disabled by default. Its bearer token is a full operator credential, not a narrow chat-only key. Keep the gateway private and put a scoped proxy in front before exposing any phone-facing endpoint.
- Hermes Agent: https://github.com/NousResearch/hermes-agent
  - The same OpenAI-compatible client can target its API server after that server is enabled and secured.
  - Its API server can expose tool execution, so use a separate restricted profile and require approval for consequential actions.
- OpenJarvis: https://github.com/open-jarvis/OpenJarvis
  - Candidate local-first agent/research framework; it is not currently deployed as a hosted server in this repository. Do not label the generic HTTP client as a completed OpenJarvis integration.
- Agent Zero / OpenHands / Open Interpreter
  - Desktop/server execution environments. Evaluate as isolated backend workers only; do not copy their host-execution privileges into the Android app.

## Voice

- Pipecat: https://github.com/pipecat-ai/pipecat
  - Python server-side framework for realtime voice/multimodal agents; LiveKit Android is a possible transport client. Neither pipeline is end-to-end connected yet.
- sherpa-onnx: https://github.com/k2-fsa/sherpa-onnx
  - Supports offline STT, TTS and VAD on Android, but official Android packaging uses native libraries and model files. It is not a simple dependency-only integration; AAR/native packaging and model selection remain.
- openWakeWord: https://github.com/dscripka/openWakeWord
  - Python-oriented detector; Android packaging and battery behaviour need proof before inclusion.

## Media generation

- ComfyUI: https://github.com/comfyanonymous/ComfyUI
- Wan 2.2: https://github.com/Wan-Video/Wan2.2
  - These belong on a GPU-capable backend. The app needs a secure job API, progress reporting and result downloads. They are not embedded into the APK.
  - A long-form video workflow needs significant GPU time and storage; it cannot be promised as unlimited/free on an ordinary phone.

## Security and integration rules

- Never put API keys, gateway admin tokens, signing secrets or provider credentials in source code or a public APK.
- The app's agent gateway token field is session-only and is not persisted.
- Use HTTPS for remote endpoints and keep gateways private. Do not expose OpenClaw's operator token publicly.
- Ask before sending messages, public posts, calls, deletion, purchases, payments or final form submissions.
- Use official OAuth/API scopes for external accounts. No private WhatsApp-chat bypass.
- A feature is complete only after its user flow works end to end and is tested on a real Android device.
