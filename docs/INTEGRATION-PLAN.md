# BHARAT JARVIS integration plan

All capabilities are intended to live behind one Android app shell and one permission-aware task system. A repository dependency is not automatically an Android-ready library; each upstream project must be reviewed for license, build system, Android support, model size, and runtime requirements before vendoring or linking it.

## Core architecture
- Android app shell: Kotlin + Jetpack Compose.
- Local memory: SQLite on-device. Future work: encryption, retention controls, export/delete, semantic retrieval.
- Agent router: one task planner dispatching to specialist adapters.
- Voice: wake-word detector, VAD, streaming speech-to-text and TTS. Candidate upstreams: openWakeWord, sherpa-onnx, Pipecat. Android-native compatibility and model licenses must be checked before integration.
- Online model: provider adapter; no API key is bundled in the APK. A user-controlled backend or an authorized provider connection is required.
- Offline model: optional on-device model adapter selected according to phone RAM, storage and supported ABI.
- Phone actions: Android intents and user-granted AccessibilityService only where permitted. Confirm before sending, posting, calling, deleting, purchases, or account changes.
- Personas: JARVIS and MAYA are two configured assistant styles sharing the same user-approved memory; debate mode compares arguments, not conscious independent beings.
- Connectors: email, calendar, YouTube and Instagram only through supported OAuth/API scopes. WhatsApp access is limited to supported user-authorized notification or sharing flows; no private-chat bypass.
- Media: image/video generation is an optional remote or local worker. High-quality video generation generally needs substantial GPU resources and is not guaranteed on a normal phone.
- Background runtime: user-started foreground service with a persistent notification. Android may restrict microphone service starts and background execution; 24/7 wake-word operation cannot be promised on every device.

## Candidate open-source projects (not yet embedded)
- OpenJarvis: https://github.com/open-jarvis/OpenJarvis
- OpenClaw: https://github.com/openclaw/openclaw
- Hermes Agent: https://github.com/NousResearch/hermes-agent
- Pipecat: https://github.com/pipecat-ai/pipecat
- sherpa-onnx: https://github.com/k2-fsa/sherpa-onnx
- openWakeWord: https://github.com/dscripka/openWakeWord
- LiveKit Agents: https://github.com/livekit/agents
- ComfyUI: https://github.com/comfyanonymous/ComfyUI
- Wan 2.2: https://github.com/Wan-Video/Wan2.2

## Integration rule
Do not copy entire server/Desktop repositories into the APK. Prefer maintained Android libraries or a separately deployed service with a documented API. Keep licenses and notices for every dependency. Never ship secrets or personal API keys in source code or APK.
