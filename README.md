# BHARAT JARVIS — AI Agent Personal

एक Android APK में personal assistant का आधार प्रोजेक्ट।

## अभी repository में क्या है
- Android app module और शुरुआती स्क्रीन
- माइक्रोफोन permission request
- Foreground service का आधार, जिसे यूज़र ऐप खोलकर शुरू/बंद कर सकता है
- GitHub Actions workflow से debug APK build करने की व्यवस्था

## अभी क्या नहीं जुड़ा है
Wake-word engine, offline speech recognition, Hindi TTS, online/offline LLM routing, long-term encrypted memory, JARVIS/MAYA personas, accessibility-based phone actions, email/WhatsApp/YouTube/Instagram integrations, media generation और task scheduler अभी इस शुरुआती commit में मौजूद नहीं हैं। इन्हें अलग-अलग tested modules के रूप में जोड़ना होगा; इन्हें तैयार होने का दावा नहीं किया गया है।

## APK build
GitHub → Actions → Build BHARAT JARVIS APK. Push के बाद भी workflow अपने-आप build शुरू करता है। सफल build के बाद workflow artifact में debug APK मिलेगा।

## Android background limits
Android microphone foreground services के लिए user-visible permission और notification जरूरी हैं। Android की background-start और battery restrictions के कारण हर device पर 24/7 wake-word availability की गारंटी नहीं दी जा सकती। इस आधार संस्करण में लगातार microphone listening अभी implement नहीं है।
