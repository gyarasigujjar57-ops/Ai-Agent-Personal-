# Personal AI Agent — integrated source map

This repository keeps the Android app and its upstream open-source components in one Git repository using pinned Git submodules.

## Included upstream source trees

| Local path | Upstream | Pinned revision | Intended use |
|---|---|---|---|
| `third_party/aether` | https://github.com/aether-aiagent/aether | `1217dae32809` | Source reference; Android/runtime compatibility review required |
| `third_party/adk-kotlin` | https://github.com/google/adk-kotlin | `58a0c902d44a` | Source reference; Android/runtime compatibility review required |
| `third_party/paperclip` | https://github.com/paperclipai/paperclip | `29a45b42db8e` | Source reference; Android/runtime compatibility review required |
| `third_party/nyral` | https://github.com/aixtin/nyral | `6b7897e2a832` | Source reference; Android/runtime compatibility review required |
| `third_party/open-jarvis` | https://github.com/tokenarc/open-jarvis | `048739989338` | Source reference; Android/runtime compatibility review required |

## Important build boundaries

- Aether is a separate Android application codebase. Reuse compatible modules only after manifest, package, dependency and license review.
- ADK Kotlin is an agent framework candidate. Android/JDK compatibility must be validated before adding it to the APK dependency graph.
- Paperclip is a server/web management plane, not an Android library. It belongs in this unified repository but must run as a separate backend service; its source is not packaged into the APK.
- Nyral and Open-Jarvis are connector/agent source candidates. They are not automatically active merely because their source is present.
- The app must not claim multi-agent execution or always-on wake-word listening until those runtimes are actually connected and tested.
- Gemini API is excluded by project requirement. Do not add Gemini keys or enable Gemini routing.

## Getting the complete source locally

Clone with submodules enabled:

```bash
git clone --recurse-submodules https://github.com/gyarasigujjar57-ops/Ai-Agent-Personal-.git
```

Or after a normal clone:

```bash
git submodule update --init --recursive
```

The APK build continues to use the Android app module; submodule source trees are not blindly compiled into the APK.
