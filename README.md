# BHARAT JARVIS — AI Agent Personal

एक ही Android APK में personal assistant बनाने का प्रोजेक्ट। UI, local AI और आगे के online agent connectors एक ही app shell में रहेंगे।

## जो वास्तविक रूप से जोड़ा गया है

- Android app module और शुरुआती chat screen
- स्थानीय SQLite chat history
- User-started foreground service का आधार
- Llamatik Android SDK dependency: llama.cpp local LLM, Whisper speech recognition और Stable-Diffusion आधारित image/video primitives
- LlamatikLocalEngine adapter: GGUF model path से local model load/generate करने का Kotlin bridge
- GitHub Actions debug APK workflow

Llamatik SDK को APK build में जोड़ा गया है। अभी model import/download UI, model selection, microphone-to-Whisper flow और image/video generation screen पूरी तरह wire नहीं हैं। इसलिए अभी इसे तैयार offline AI assistant कहना सही नहीं होगा।

## आगे के open-source integrations का सही स्थान

- OpenJarvis: backend agent orchestration, tools, traces और searchable memory.
- OpenClaw / Hermes Agent: optional backend agent runtimes; इन्हें Android APK में desktop/server dependencies की तरह copy नहीं किया जाएगा।
- Pipecat / LiveKit: realtime voice transport/backend विकल्प.
- sherpa-onnx / openWakeWord: Android-compatible wake-word and speech pipeline का मूल्यांकन.
- ComfyUI / Wan 2.2: GPU/server-side media generation; फोन APK से एकीकृत backend workflow, यदि उपलब्ध compute इसे चला सके.

इनमें से जो server/GPU पर चलते हैं, वे एक ही app के backend connectors होंगे—अलग Android apps नहीं। कोई external account, API key या hosted server अपने-आप उपलब्ध नहीं हो जाता। Secrets APK या public GitHub repo में नहीं रखे जाएंगे।

## APK build

GitHub → Actions → Build BHARAT JARVIS APK. Push के बाद workflow build शुरू करता है। सफल build के बाद BHARAT-JARVIS-debug artifact मिलेगा।

## जरूरी सीमाएँ

- GGUF model file अलग से चाहिए; उसे APK में pack नहीं किया गया है क्योंकि इससे APK बहुत बड़ा हो सकता है।
- स्थानीय model की speed और चलने की क्षमता फोन की RAM, CPU और free storage पर निर्भर करेगी।
- Android microphone foreground service, notification और battery restrictions लागू करता है; हर फोन पर 24/7 wake-word की गारंटी नहीं है।
- Email, social accounts और phone actions के लिए official authorization और user confirmation जरूरी होंगे।
