package com.bharat.jarvis.assistant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import java.util.Locale

/**
 * Deliberately limited, user-visible Android shortcuts.
 * It opens system screens or the dialer; it never performs calls or changes settings silently.
 */
class DeviceCommandHandler(private val context: Context) {
    fun execute(raw: String): String? {
        val command = raw.trim().lowercase(Locale.ROOT)
        val intent = when {
            command in listOf("सेटिंग खोलो", "फोन सेटिंग खोलो", "open settings") ->
                Intent(Settings.ACTION_SETTINGS)
            command.contains("वाईफाई सेटिंग") || command.contains("wifi settings") ->
                Intent(Settings.ACTION_WIFI_SETTINGS)
            command.contains("ब्लूटूथ सेटिंग") || command.contains("bluetooth settings") ->
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            command.contains("कैमरा खोलो") || command == "open camera" ->
                Intent("android.media.action.IMAGE_CAPTURE")
            command.startsWith("कॉल करो ") || command.startsWith("फोन लगाओ ") || command.startsWith("call ") -> {
                val number = raw.filter { it.isDigit() || it == '+' }
                if (number.isBlank()) return "किस नंबर पर कॉल करनी है? मैं डायलर खोल सकता हूँ; कॉल आप स्वयं शुरू करेंगे।"
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
            }
            else -> return null
        }
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            "अनुरोधित स्क्रीन खोल दी है। कॉल या अन्य अंतिम कार्रवाई आप स्वयं फोन पर पूरी करें।"
        } catch (_: Exception) {
            "यह स्क्रीन इस फोन पर नहीं खुल सकी।"
        }
    }
}
