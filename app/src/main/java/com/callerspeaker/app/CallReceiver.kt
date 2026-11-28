
package com.callerspeaker.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.ContactsContract
import android.telephony.TelephonyManager
import android.speech.tts.TextToSpeech
import android.os.Handler
import android.os.Looper
import java.util.Locale

class CallReceiver : BroadcastReceiver() {

    companion object {
        private var lastNumber: String? = null
        private var lastTime: Long = 0
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)

        if (state != TelephonyManager.EXTRA_STATE_RINGING) return

        val number = intent.getStringExtra(
            TelephonyManager.EXTRA_INCOMING_NUMBER
        )

        if (number.isNullOrBlank()) return

        val now = System.currentTimeMillis()

        synchronized(Companion) {
            if (number == lastNumber && now - lastTime < 10000) return
            lastNumber = number
            lastTime = now
        }

        val name = getContactName(context, number)
        val message = if (name != null) {
            "مكالمة واردة من $name"
        } else {
            "مكالمة واردة من رقم $number"
        }

        val pendingResult = goAsync()

        val engine = TextToSpeech(context) { result ->
            if (result == TextToSpeech.SUCCESS) {
                val tts = engineHolder
                tts?.language = Locale("ar")
                tts?.speak(
                    message,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "incoming_call"
                )

                Handler(Looper.getMainLooper()).postDelayed({
                    tts?.shutdown()
                    engineHolder = null
                    pendingResult.finish()
                }, 5000)
            } else {
                engineHolder?.shutdown()
                engineHolder = null
                pendingResult.finish()
            }
        }

        engineHolder = engine
    }

    private fun getContactName(
        context: Context,
        number: String
    ): String? {
        return try {
            val uri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
                .buildUpon()
                .appendPath(number)
                .build()

            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private var engineHolder: TextToSpeech? = null
}
