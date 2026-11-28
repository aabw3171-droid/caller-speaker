
package com.callerspeaker.app

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.content.pm.PackageManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity
import android.graphics.Typeface
import android.graphics.Color
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 40, 32, 40)
            setBackgroundColor(Color.WHITE)
        }

        val title = TextView(this).apply {
            text = "CallerSpeaker"
            textSize = 30f
            setTextColor(Color.rgb(20, 80, 150))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val description = TextView(this).apply {
            text = "مساعدك لنطق اسم المتصل باللغة العربية"
            textSize = 19f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 25, 0, 25)
        }

        status = TextView(this).apply {
            text = "جاري تجهيز الصوت..."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 15, 0, 25)
            setTextColor(Color.DKGRAY)
        }

        val permissionButton = Button(this).apply {
            text = "إعطاء الصلاحيات"
            setOnClickListener {
                requestAppPermissions()
            }
        }

        val testButton = Button(this).apply {
            text = "تجربة الصوت"
            setOnClickListener {
                speakTest()
            }
        }

        layout.addView(title)
        layout.addView(description)
        layout.addView(status)
        layout.addView(permissionButton)
        layout.addView(testButton)

        setContentView(layout)
    }

    private fun requestAppPermissions() {
        val permissions = arrayOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CONTACTS
        )

        val missing = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), 100)
        } else {
            status.text = "الصلاحيات ممنوحة"
            Toast.makeText(this, "تم منح الصلاحيات", Toast.LENGTH_SHORT).show()
        }
    }

    private fun speakTest() {
        if (!ttsReady) {
            Toast.makeText(this, "انتظر تجهيز الصوت العربي", Toast.LENGTH_SHORT).show()
            return
        }

        tts?.speak(
            "مرحباً بك في تطبيق كولر سبيكر، تجربة الصوت العربي ناجحة",
            TextToSpeech.QUEUE_FLUSH,
            null,
            "test"
        )
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            val languageResult = tts?.setLanguage(Locale("ar"))

            if (languageResult != TextToSpeech.LANG_MISSING_DATA &&
                languageResult != TextToSpeech.LANG_NOT_SUPPORTED) {
                ttsReady = true
                status.text = "الصوت العربي جاهز"
            } else {
                status.text = "يرجى تثبيت الصوت العربي من إعدادات Google"
            }
        } else {
            status.text = "تعذر تشغيل محرك الصوت"
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
