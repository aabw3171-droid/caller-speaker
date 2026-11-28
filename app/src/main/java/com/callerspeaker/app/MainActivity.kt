package com.callerspeaker.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Bundle
import android.provider.ContactsContract
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.animation.ValueAnimator
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null
    private lateinit var status: TextView
    private lateinit var listenButton: Button
    private lateinit var orb: SiriOrbView
    private var listening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(7, 12, 30)
        window.navigationBarColor = Color.rgb(7, 12, 30)
        tts = TextToSpeech(this, this)
        buildScreen()
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            recognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { status.text = "سامعك... اتكلم" }
                override fun onBeginningOfSpeech() { status.text = "بسمعك دلوقتي" }
                override fun onRmsChanged(rmsdB: Float) { orb.level = rmsdB }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "لحظة، بفهم كلامك..." }
                override fun onError(error: Int) {
                    listening = false
                    listenButton.text = "ابدأ الاستماع"
                    status.text = "لم أسمع أمرًا واضحًا. جرّب مرة أخرى."
                    orb.active = false
                }
                override fun onResults(results: Bundle?) {
                    listening = false
                    listenButton.text = "ابدأ الاستماع"
                    orb.active = false
                    val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (words.isNullOrBlank()) {
                        status.text = "لم أفهم الكلام"
                    } else {
                        status.text = "أنت قلت: $words"
                        handleCommand(words)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        } else {
            status.text = "خدمة التعرف على الصوت غير متاحة على الهاتف"
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 24, 28, 28)
            setBackgroundColor(Color.rgb(7, 12, 30))
        }
        val title = TextView(this).apply {
            text = "CallerSpeaker"
            textSize = 27f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        val subtitle = TextView(this).apply {
            text = "مساعدك الصوتي بالعربي"
            textSize = 17f
            setTextColor(Color.rgb(180, 197, 230))
            gravity = Gravity.CENTER
        }
        orb = SiriOrbView(this)
        status = TextView(this).apply {
            text = "اضغط وابدأ كلامك"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8, 18, 8, 18)
        }
        listenButton = Button(this).apply {
            text = "ابدأ الاستماع"
            textSize = 17f
            setOnClickListener { toggleListening() }
        }
        val testButton = Button(this).apply {
            text = "اختبار الصوت العربي"
            setOnClickListener { speak("أهلاً بك، أنا مساعدك الصوتي. أقدر أسمع أوامرك وأساعدك.") }
        }
        val permissionsButton = Button(this).apply {
            text = "مراجعة ومنح الصلاحيات"
            setOnClickListener { requestNeededPermissions() }
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(orb, LinearLayout.LayoutParams(260, 260).apply { topMargin = 12; bottomMargin = 4 })
        root.addView(status)
        root.addView(listenButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 })
        root.addView(testButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 6 })
        root.addView(permissionsButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 6 })
        val hint = TextView(this).apply {
            text = "جرّب: الساعة كام؟ أو اتصل باسم شخص محفوظ"
            textSize = 13f
            setTextColor(Color.rgb(150, 166, 200))
            gravity = Gravity.CENTER
            setPadding(4, 16, 4, 0)
        }
        root.addView(hint)
        setContentView(root)
    }

    private fun requestNeededPermissions() {
        val needed = arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS)
            .filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (needed.isNotEmpty()) requestPermissions(needed.toTypedArray(), 210)
        else Toast.makeText(this, "صلاحيات الميكروفون وجهات الاتصال ممنوحة", Toast.LENGTH_SHORT).show()
    }

    private fun toggleListening() {
        if (listening) {
            recognizer?.cancel()
            listening = false
            listenButton.text = "ابدأ الاستماع"
            status.text = "تم إيقاف الاستماع"
            orb.active = false
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 211)
            return
        }
        if (recognizer == null) {
            status.text = "التعرف على الصوت غير متاح"
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-EG")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "اتكلم، أنا سامعك")
        }
        try {
            listening = true
            listenButton.text = "إيقاف الاستماع"
            status.text = "بجهز الميكروفون..."
            orb.active = true
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            listening = false
            listenButton.text = "ابدأ الاستماع"
            status.text = "تعذر بدء الاستماع"
            orb.active = false
        }
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale("ar")).trim()
        when {
            command.contains("الساعة") || command.contains("الوقت") -> {
                val time = SimpleDateFormat("h:mm a", Locale("ar")).format(Date())
                speak("الساعة الآن $time")
            }
            command.contains("اسمك") || command.contains("انت مين") || command.contains("أنت مين") -> {
                speak("أنا كولر سبيكر، مساعدك الصوتي")
            }
            command.contains("مرحبا") || command.contains("السلام عليكم") || command.contains("ازيك") -> {
                speak("أهلاً بيك، أنا سامعك. تحب أساعدك في إيه؟")
            }
            command.startsWith("اتصل") || command.startsWith("كلم") || command.startsWith("رن على") -> {
                val name = command.replaceFirst(Regex("^(اتصل|كلم|رن على)\\s*"), "").trim()
                if (name.isBlank()) speak("قول اسم الشخص اللي عايز تتصل به")
                else dialContact(name)
            }
            command.contains("اقفل") || command.contains("إيقاف") -> speak("حاضر، تقدر توقف الاستماع من الزر")
            else -> speak("فهمت إنك بتقول $raw. لسه بتعلم تنفيذ الأمر ده.")
        }
    }

    private fun dialContact(name: String) {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            speak("اسمح لي بالوصول لجهات الاتصال الأول")
            requestNeededPermissions()
            return
        }
        try {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            contentResolver.query(
                uri,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$name%"),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val number = cursor.getString(0)
                    val foundName = cursor.getString(1)
                    speak("هفتح الاتصال بـ $foundName")
                    val callIntent = Intent(Intent.ACTION_DIAL).apply { data = android.net.Uri.parse("tel:$number") }
                    startActivity(callIntent)
                } else speak("مش لاقي الاسم ده في جهات الاتصال")
            }
        } catch (e: Exception) {
            speak("حصلت مشكلة وأنا بدور على الاسم")
        }
    }

    private fun speak(message: String) {
        if (ttsReady) tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "assistant_reply")
        else status.text = message
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            val language = tts?.setLanguage(Locale("ar"))
            ttsReady = language != TextToSpeech.LANG_MISSING_DATA && language != TextToSpeech.LANG_NOT_SUPPORTED
            if (ttsReady && ::status.isInitialized) status.text = "جاهز. اضغط ابدأ الاستماع"
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            if (requestCode == 211) toggleListening()
            else Toast.makeText(this, "تم منح الصلاحيات المطلوبة", Toast.LENGTH_SHORT).show()
        } else {
            status.text = "لازم تسمح بالميكروفون لاستخدام الأوامر الصوتية"
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

private class SiriOrbView(context: android.content.Context) : View(context) {
    var active = false
        set(value) { field = value; invalidate() }
    var level = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var phase = 0f
    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1800
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
        start()
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val base = minOf(width, height) * 0.30f
        val pulse = if (active) 1f + 0.10f * (0.5f + 0.5f * kotlin.math.sin(phase * Math.PI * 2).toFloat()) else 1f
        for (i in 4 downTo 1) {
            val radius = base * (1f + i * 0.16f) * (if (active) pulse else 1f)
            paint.shader = RadialGradient(cx, cy, radius, intArrayOf(Color.argb(if (active) 35 else 18, 70, 150, 255), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, radius, paint)
        }
        paint.shader = LinearGradient(cx - base, cy - base, cx + base, cy + base,
            intArrayOf(Color.rgb(50, 205, 255), Color.rgb(130, 75, 255), Color.rgb(255, 80, 190)), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, base * pulse, paint)
        paint.shader = RadialGradient(cx - base * .28f, cy - base * .35f, base * 1.2f,
            intArrayOf(Color.argb(180, 255, 255, 255), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, base * pulse, paint)
        paint.shader = null
    }
}
