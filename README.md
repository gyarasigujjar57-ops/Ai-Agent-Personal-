# BHARAT JARVIS — AI Agent Personal

एक ही Android APK में personal assistant बनाने का प्रोजेक्ट। UI, local AI और online agent connectors इसी app shell में जुड़ेंगे।

## इस repository में अब जोड़ा गया है

- Android app और शुरुआती chat screen
- SQLite में स्थानीय chat history
- User-started foreground service का आधार
- Llamatik Android SDK dependency: llama.cpp local LLM, Whisper speech recognition और Stable-Diffusion image/video primitives
- GGUF फ़ाइल चुनने और local LLM load/generate करने का UI path
- OpenJarvis OpenAI-compatible API client; app में HTTPS server URL और model देकर online chat connect कर सकते हैं
- sherpa-onnx 2.0.3 Android runtime (downloaded by CI and checksum-verified)\n- Optional offline Hindi push-to-talk transcription using the public IndicConformer ONNX model; model downloads once (~190 MB) and then runs on-device\n- Draggable floating shortcut with explicit Android overlay permission\n- Local image OCR and multi-page PDF OCR (up to 25 pages)\n- User-initiated accessibility screen text reading, with password fields skipped\n- GitHub Actions debug APK workflow

## अभी चलाने के लिए क्या चाहिए

- Offline LLM: compatible GGUF model file. App में मॉडल चुनने पर वह app storage में copy होकर load होगा। Model का आकार और फोन की RAM/CPU performance तय करेंगे।
- Online OpenJarvis: पहले से चल रहा OpenJarvis server, उसका HTTPS URL और उस server पर उपलब्ध model. यह repository अपने-आप कोई cloud server या free GPU provision नहीं करती।
- किसी भी external service का secret APK या public repository में hard-code नहीं किया जाएगा।

## Offline speech setup\n\nपहली बार Hindi offline mic इस्तेमाल करने से पहले ऐप में Hindi offline speech model डाउनलोड करें (लगभग 190 MB; पहली बार इंटरनेट चाहिए)। इसके बाद push-to-talk transcription फोन पर स्थानीय रूप से चलता है। यह लगातार सुनता नहीं है।\n\n## बाकी open-source projects का integration तरीका

- OpenJarvis: app का online agent endpoint connector जोड़ा गया है; server deployment अभी बाकी है।
- OpenClaw / Hermes Agent: backend runtimes हैं। इनके privileged gateway/API को app में सीधे जोड़ने से पहले permissions और safe tool scopes सीमित करने होंगे।
- Pipecat / LiveKit: realtime voice backend विकल्प; अभी connected नहीं।
- sherpa-onnx / openWakeWord: Android-compatible wake-word path का मूल्यांकन बाकी है। Llamatik में Whisper STT SDK मौजूद है, पर microphone-to-transcription flow अभी नहीं जुड़ा।
- ComfyUI / Wan 2.2: GPU/server-side media pipeline; फोन APK अकेले इनका पूरा runtime नहीं चला सकता।

ये सभी अलग Android apps नहीं बनेंगे। App एक ही रहेगा; server/GPU वाले modules उसी app के backend connectors होंगे।

## APK build

GitHub → Actions → Build BHARAT JARVIS APK. Successful run के बाद BHARAT-JARVIS-debug artifact मिलेगा।

## जरूरी सीमाएँ

Android microphone foreground service, notification और battery restrictions लागू करता है; हर फोन पर 24/7 wake-word की गारंटी नहीं है। Email, social accounts और phone actions के लिए official authorization और external actions से पहले user confirmation जरूरी होंगे।


## Share text from another app

Use Android Share on text or a URL in another app and select BHARAT JARVIS. The shared plain text is placed into the chat draft for you to review before sending. This is an explicit share action; the app does not read private messages or accounts in the background.


## Offline image OCR

Choose one image of a document. Bundled ML Kit Latin and Devanagari recognizers extract visible text on-device and place it into the chat draft for review. The feature currently handles a single image, not multipage PDFs, and OCR output must be checked against the original document.
