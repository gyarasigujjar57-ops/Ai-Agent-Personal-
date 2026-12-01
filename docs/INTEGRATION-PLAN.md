# BHARAT JARVIS — Open-source integration map

The product remains one Android APK with one chat, one memory store, one permission-aware task router and specialist adapters. Upstream repositories are integrated at the layer they were designed for; desktop/server code is not copied into the APK.

## Already added to the Android project

- Llamatik (MIT): https://github.com/llamatik/Llamatik
  - Android Maven SDK pinned to 2.2.2 for the current Android API toolchain.
  - Llama.cpp local GGUF inference adapter.
  - Chat UI can select a GGUF file and load it into the local engine.
  - Whisper STT and Stable-Diffusion image/video SDK primitives are present through the SDK, but their end-to-end screens and pipelines are not connected yet.
- OpenJarvis (Apache-2.0): https://github.com/open-jarvis/OpenJarvis
  - Android HTTP client for its documented OpenAI-compatible health, model-list and chat-completion endpoints.
  - Chat UI can use a configured HTTPS server URL and model name.
  - The OpenJarvis server itself is not hosted by this repository. A running server and an installed model are still required.

## Backend runtimes to integrate through the same app

- OpenClaw: https://github.com/openclaw/openclaw
  - Gateway exposes OpenAI-compatible chat endpoints, but chat-completion access is disabled by default and its shared gateway token can grant full operator privileges. Do not expose that token directly in the APK; add a restricted server-side proxy and explicit tool scopes first.
- Hermes Agent: https://github.com/NousResearch/hermes-agent
  - Candidate long-running agent runtime. Needs a pinned version, documented API/bridge and permission audit before connecting.
- Agent Zero / OpenHands / Open Interpreter
  - Server/desktop-oriented execution environments. Use only as isolated backend workers with restricted file/network access; not Android libraries.

## Voice stack

- Llamatik Whisper is already in the APK dependency graph; microphone capture, transcription and Hindi TTS still need end-to-end wiring.
- sherpa-onnx: https://github.com/k2-fsa/sherpa-onnx — evaluate Android-native offline recognition/wake-word support.
- openWakeWord: https://github.com/dscripka/openWakeWord — Python-oriented wake-word project; Android packaging/portability must be proven before selecting it.
- Pipecat: https://github.com/pipecat-ai/pipecat and LiveKit Agents: https://github.com/livekit/agents — optional server-side real-time voice transport, not two duplicate Android apps.

## Media pipeline

- ComfyUI: https://github.com/comfyanonymous/ComfyUI
- Wan 2.2: https://github.com/Wan-Video/Wan2.2
- Llamatik Stable-Diffusion primitives provide a local mobile option for smaller supported workloads. High-quality long-form video still needs substantial GPU compute; no normal phone can be promised to generate one-hour films locally.

## Security and integration rules

- Never put personal API keys, gateway admin tokens or signing secrets in the APK or public repository.
- Use HTTPS for remote endpoints. Keep private local endpoints private.
- Ask for confirmation before sending messages, public posts, calls, deletion, purchases, payments or final form submissions.
- Use official OAuth/API scopes for external accounts. No private WhatsApp-chat bypass.
- Keep third-party licenses and notices. A dependency being added is not proof its complete feature is ready; verify each end-to-end workflow and test it on a real Android device.
