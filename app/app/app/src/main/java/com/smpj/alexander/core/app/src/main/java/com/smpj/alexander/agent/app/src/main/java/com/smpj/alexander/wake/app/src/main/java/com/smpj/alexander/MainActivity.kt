package com.smpj.alexander

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.smpj.alexander.agent.DeviceAgent
import com.smpj.alexander.core.AlexanderCore
import com.smpj.alexander.wake.WakeWordService
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private lateinit var chatText: TextView
    private lateinit var scrollView: ScrollView
    private lateinit var inputBox: EditText
    private lateinit var core: AlexanderCore
    private lateinit var agent: DeviceAgent

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.RECORD_AUDIO] == true) {
            startWakeService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        agent = DeviceAgent(this)

        // کلید واقعی خود را اینجا قرار بده
        core = AlexanderCore(
            apiKey = "YOUR_GEMINI_API_KEY",
            modelName = "gemini-3.5-flash-lite",
            isOnline = { agent.isOnline() },
            batteryLevel = { agent.batteryPercent() },
            openApp = { agent.openApp(it) },
            createEvent = { agent.createEvent(it) }
        )

        buildScreen()
        requestNeededPermissions()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("WAKE_TRIGGERED", false) == true) {
            val heard = intent.getStringExtra("HEARD_TEXT").orEmpty()
            appendLine("بیدارباش فعال شد ($heard)")
            runCommand("بله فتاحی، شنیدم صدام زدی. چه دستوری داری؟")
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060916"))
            setPadding(36, 48, 36, 36)
        }

        val title = TextView(this).apply {
            text = "ALEXANDER OMEGA • SMPJ"
            setTextColor(Color.parseColor("#22D3EE"))
            textSize = 20f
        }

        val wakeBtn = Button(this).apply {
            text = "فعال‌سازی بیدارباش پس‌زمینه"
            setOnClickListener { requestNeededPermissions() }
        }

        chatText = TextView(this).apply {
            text = "الکساندر: آماده هستم، فتاحی. می‌تونی بنویسی یا صدام بزنی.\n"
            setTextColor(Color.parseColor("#F8FAFC"))
            textSize = 15f
        }

        scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
            addView(chatText)
        }

        inputBox = EditText(this).apply {
            hint = "پیام یا دستور (مثلاً: باز کن تنظیمات / رویداد تمرین)..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        val sendBtn = Button(this).apply {
            text = "ارسال"
            setOnClickListener {
                val cmd = inputBox.text.toString().trim()
                if (cmd.isNotEmpty()) {
                    inputBox.setText("")
                    appendLine("شما: $cmd")
                    runCommand(cmd)
                }
            }
        }

        root.addView(title)
        root.addView(wakeBtn)
        root.addView(scrollView)
        root.addView(inputBox)
        root.addView(sendBtn)
        setContentView(root)
    }

    private fun runCommand(command: String) {
        lifecycleScope.launch {
            val reply = core.process(command)
            appendLine("الکساندر: $reply")
            speak(reply)
        }
    }

    private fun appendLine(line: String) {
        chatText.append("\n$line\n")
        scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun speak(text: String) {
        if (ttsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "alex_utter")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("fa", "IR")
            ttsReady = true
        }
    }

    private fun requestNeededPermissions() {
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            startWakeService()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun startWakeService() {
        val serviceIntent = Intent(this, WakeWordService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }

    override fun onDestroy() {
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }
}
