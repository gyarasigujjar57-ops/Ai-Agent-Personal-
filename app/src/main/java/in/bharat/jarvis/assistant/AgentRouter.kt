package com.bharat.jarvis.assistant

data class AgentReply(val persona: String, val text: String, val capability: String)

class AgentRouter {
    fun respond(input: String, persona: String = "JARVIS"): AgentReply {
        val command = input.trim().lowercase()
        val answer = when {
            command.isBlank() -> "अपनी बात बताइए।"
            command.contains("समय") || command.contains("time") ->
                "मैं इस समय स्थानीय कमांड समझ सकता हूँ। सही समय दिखाने के लिए डिवाइस घड़ी से जोड़ना अगला काम है।"
            command.contains("याद") || command.contains("remember") ->
                "आपकी बातचीत इस डिवाइस के स्थानीय चैट डेटाबेस में सेव हो सकती है। अभी स्वतः महत्वपूर्ण बातें निकालने की सुविधा नहीं जुड़ी है।"
            command.contains("माया") || command.contains("maya") ->
                "MAYA व्यक्तित्व अभी UI/आवाज़ के रूप में जोड़ा जाना बाकी है।"
            command.contains("यूट्यूब") || command.contains("youtube") ||
                command.contains("इंस्टाग्राम") || command.contains("instagram") ->
                "इस ऐप का सोशल मीडिया कनेक्टर अभी जुड़ा नहीं है। बिना आधिकारिक अनुमति मैं किसी खाते को नियंत्रित नहीं कर सकता।"
            command.contains("ईमेल") || command.contains("email") ||
                command.contains("व्हाट्सऐप") || command.contains("whatsapp") ->
                "ईमेल और मैसेजिंग कनेक्टर अभी उपलब्ध नहीं हैं। इन्हें स्पष्ट अनुमति और सुरक्षित इंटीग्रेशन के साथ जोड़ना होगा।"
            else -> "यह शुरुआती ऑफलाइन मोड है। इस build में अभी असली ऑनलाइन AI मॉडल कनेक्ट नहीं है, इसलिए मैं सामान्य सवाल का भरोसेमंद AI उत्तर देने का दावा नहीं करूँगा।"
        }
        return AgentReply(persona, answer, "offline-basic")
    }
}
