package com.bharat.jarvis.assistant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import java.util.Locale
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Deliberately limited, user-visible Android shortcuts.
 * External actions open a review screen; this handler never sends or purchases silently.
 */
class DeviceCommandHandler(private val context: Context) {
    fun execute(raw: String): String? {
        val command = raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("^(hey\\s+jarvis|jarvis|हे\\s*जार्विस|जार्विस)[, ]*"), "").trim()
        if (command in listOf("समय बताओ", "अभी कितना बजा है", "what time is it", "current time")) {
            val now = ZonedDateTime.now()
            return "अभी समय है " + now.format(DateTimeFormatter.ofPattern("hh:mm a", Locale("hi", "IN"))) + "।"
        }
        if (command in listOf("आज की तारीख बताओ", "आज कौन सी तारीख है", "what is today's date", "today's date")) {
            val now = ZonedDateTime.now()
            return "आज की तारीख है " + now.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale("hi", "IN"))) + "।"
        }
        if (command in listOf("स्क्रीन का टेक्स्ट पढ़ो", "स्क्रीन पढ़ो", "read screen text", "read visible screen")) {
            return UserInitiatedAccessibilityService.instance?.readVisibleText()
                ?: "स्क्रीन पढ़ने के लिए पहले Android Settings > Accessibility > Downloaded apps में BHARAT JARVIS सेवा स्वयं चालू करें।"
        }
        val intent = when {
            command in listOf("सेटिंग खोलो", "फोन सेटिंग खोलो", "open settings") ->
                Intent(Settings.ACTION_SETTINGS)
            command in listOf("एक्सेसिबिलिटी सेटिंग खोलो", "accessibility settings") ->
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            command.contains("वाईफाई सेटिंग") || command.contains("wifi settings") ->
                Intent(Settings.ACTION_WIFI_SETTINGS)
            command.contains("ब्लूटूथ सेटिंग") || command.contains("bluetooth settings") ->
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            command.contains("कैमरा खोलो") || command == "open camera" ->
                Intent("android.media.action.IMAGE_CAPTURE")
            command.contains("यूट्यूब खोलो") || command in listOf("open youtube", "youtube kholo", "youtube khol", "yt kholo", "yt khol") ->
                return launchPackage("com.google.android.youtube", "YouTube")
            command.contains("इंस्टाग्राम खोलो") || command in listOf("open instagram", "instagram kholo", "instagram khol", "insta kholo", "insta khol") ->
                return launchPackage("com.instagram.android", "Instagram")
            command.contains("व्हाट्सऐप खोलो") || command in listOf("open whatsapp", "whatsapp kholo", "whatsapp khol") ->
                return launchPackage("com.whatsapp", "WhatsApp")
            command.contains("जीमेल खोलो") || command in listOf("open gmail", "gmail kholo", "gmail khol") ->
                return launchPackage("com.google.android.gm", "Gmail")
            command.contains("कैलेंडर खोलो") || command in listOf("open calendar", "calendar kholo", "calendar khol") ->
                return launchPackage("com.google.android.calendar", "Calendar")
            command.startsWith("शेयर करो ") || command.startsWith("share ") -> {
                val text = if (command.startsWith("शेयर करो ")) raw.substringAfter("शेयर करो").trim() else raw.substringAfter("share ").trim()
                if (text.isBlank()) return "शेयर करने के लिए टेक्स्ट भी लिखें।"
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
            }
            command.startsWith("ईमेल लिखो ") || command.startsWith("email ") -> {
                val body = if (command.startsWith("ईमेल लिखो ")) raw.substringAfter("ईमेल लिखो").trim() else raw.substringAfter("email ").trim()
                if (body.isBlank()) return "ईमेल का संदेश भी लिखें।"
                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                    putExtra(Intent.EXTRA_SUBJECT, "BHARAT JARVIS")
                    putExtra(Intent.EXTRA_TEXT, body)
                }
            }
            command.startsWith("एसएमएस लिखो ") || command.startsWith("sms ") -> {
                val body = if (command.startsWith("एसएमएस लिखो ")) raw.substringAfter("एसएमएस लिखो").trim() else raw.substringAfter("sms ").trim()
                if (body.isBlank()) return "SMS का संदेश भी लिखें।"
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                    putExtra("sms_body", body)
                }
            }
            command.startsWith("कॉल करो ") || command.startsWith("फोन लगाओ ") || command.startsWith("call ") -> {
                val number = raw.filter { it.isDigit() || it == '+' }
                if (number.isBlank()) return "किस नंबर पर कॉल करनी है? मैं डायलर खोल सकता हूँ; कॉल आप स्वयं शुरू करेंगे।"
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
            }
            else -> return null
        }
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.action == Intent.ACTION_SEND) {
                context.startActivity(Intent.createChooser(intent, "शेयर करने के लिए ऐप चुनें"))
            } else {
                context.startActivity(intent)
            }
            "ड्राफ्ट/स्क्रीन खोल दी है। संदेश या ईमेल भेजने से पहले जाँचें और स्वयं Send दबाएँ।"
        } catch (_: Exception) {
            "यह स्क्रीन इस फोन पर नहीं खुल सकी।"
        }
    }

    private fun launchPackage(packageName: String, label: String): String {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return "$label इस फोन में इंस्टॉल नहीं है।"
        return try {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            "$label खोल दिया है। निजी संदेश या खाते ऐप अपने आप नहीं पढ़े जाएँगे।"
        } catch (_: Exception) {
            "$label नहीं खुल सका।"
        }
    }
}
