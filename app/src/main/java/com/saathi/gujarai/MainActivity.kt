package com.saathi.gujarai

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.FrameLayout
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.ImageView
import android.widget.VideoView
import android.net.Uri
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.Toast
import java.util.Locale
import java.net.HttpURLConnection
import java.net.URL
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.Executors
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import org.json.JSONArray

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var transcript: TextView
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var avatarPhoto: ImageView
    private val requestPhoto = 503
    private val requestVideo = 504
    private var tts: TextToSpeech? = null
    private var lastReply: String = ""
    private val requestAudio = 501
    private val requestSpeech = 502
    private var speechInProgress = false
    private val networkExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("saathi_settings", MODE_PRIVATE) }
    private var waitingForAi = false
    private val conversationHistory = mutableListOf<Pair<String, String>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildScreen()
        loadSavedAvatar()
        append("સાથી", "નમસ્તે! હું સાથી છું. તમે લખીને અથવા માઇક્રોફોનથી ગુજરાતી વાત કરી શકો છો.")
        status.text = "તૈયાર છું. વાત શરૂ કરો."
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 20)
            contentDescription = "સાથી ગુજરાતી વાતચીત એપ્લિકેશન"
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        val heading = TextView(this).apply {
            text = "સાથી – મારો ગુજરાતી AI મિત્ર"
            textSize = 23f
            contentDescription = "સાથી – મારો ગુજરાતી AI મિત્ર"
            setPadding(0, 0, 0, 12)
        }
        root.addView(heading, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        status = TextView(this).apply {
            textSize = 15f
            contentDescription = "એપ્લિકેશનની સ્થિતિ"
            setPadding(0, 4, 0, 12)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        root.addView(status, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val avatarPanel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(14, 14, 14, 14)
            background = GradientDrawable().apply {
                setColor(Color.rgb(235, 243, 255))
                cornerRadius = 22f
            }
            contentDescription = "સાથીનો અવતાર અને મીડિયા સુવિધાઓ"
        }
        avatarPhoto = ImageView(this).apply {
            setImageResource(android.R.drawable.sym_def_app_icon)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "સાથીનો હાલનો પ્રોફાઇલ ફોટો. ફોટો પસંદ કરવા માટે નીચેનું બટન વાપરો."
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 100f
                setStroke(3, Color.rgb(75, 130, 230))
            }
            clipToOutline = true
        }
        avatarPanel.addView(avatarPhoto, LinearLayout.LayoutParams(104, 104))
        val avatarText = TextView(this).apply {
            text = "સાથી અહીં છે!\nગુજરાતીમાં વાત કરો.\nઅવતારનો ફોટો પસંદ કરી શકો છો."
            textSize = 16f
            setTextColor(Color.rgb(30, 55, 95))
            setTypeface(null, Typeface.BOLD)
            setPadding(16, 0, 0, 0)
            contentDescription = "સાથી અહીં છે. ગુજરાતી વાતચીત અને અવતાર ફોટો પસંદ કરવાની સુવિધા."
        }
        avatarPanel.addView(avatarText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(avatarPanel, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addButton(root, "અવતાર માટે ફોટો પસંદ કરો", "ફોનમાંથી સાથીના અવતાર માટે ફોટો પસંદ કરો") { choosePhoto() }
        addButton(root, "વીડિયો પસંદ કરીને જુઓ", "ફોનમાંથી વીડિયો પસંદ કરીને ચલાવો") { chooseVideo() }
        val scroll = ScrollView(this).apply {
            isFocusable = true
            contentDescription = "વાતચીત વાંચવાનો વિસ્તાર"
        }
        transcript = TextView(this).apply {
            textSize = 18f
            setTextIsSelectable(true)
            contentDescription = "વાતચીતના બધા સંદેશા"
            setPadding(0, 16, 0, 20)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        scroll.addView(transcript)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        input = EditText(this).apply {
            hint = "તમારો સંદેશ અહીં લખો"
            textSize = 18f
            contentDescription = "તમારો ગુજરાતી સંદેશ લખો"
            setSingleLine(false)
            maxLines = 4
        }
        root.addView(input, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addButton(root, "સંદેશ મોકલો", "લખેલો સંદેશ સાથીને મોકલો") { sendMessage() }
        addButton(root, "માઇક્રોફોનથી બોલો", "ગુજરાતીમાં બોલવા માટે માઇક્રોફોન શરૂ કરો") { startListening() }
        addButton(root, "છેલ્લો જવાબ ફરી સાંભળો", "સાથીનો છેલ્લો જવાબ ફરી સાંભળો") {
            if (lastReply.isNotBlank()) speak(lastReply) else announce("હજુ કોઈ જવાબ નથી.")
        }
        addButton(root, "ઓનલાઇન AI સેવા સેટ કરો", "સુરક્ષિત AI સર્વરનું સરનામું સેટ કરો") { showServerSettings() }
        addButton(root, "AI સર્વરનું જોડાણ તપાસો", "ઓનલાઇન AI સર્વર ઉપલબ્ધ છે કે નહીં તે તપાસો") { checkServer() }
        addButton(root, "વાતચીત સાફ કરો", "સ્ક્રીન પરની વાતચીત સાફ કરો") {
            transcript.text = ""
            lastReply = ""
            conversationHistory.clear()
            append("સાથી", "વાતચીત સાફ થઈ ગઈ છે. ફરીથી વાત શરૂ કરીએ.")
            announce("વાતચીત સાફ થઈ ગઈ.")
        }
        setContentView(root)
    }

    private fun addButton(root: LinearLayout, label: String, description: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = label
            contentDescription = description
            isAllCaps = false
            textSize = 16f
            setOnClickListener { action() }
        }
        root.addView(button, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    private fun lp(w: Int, h: Int) = LinearLayout.LayoutParams(w, h)


    private fun loadSavedAvatar() {
        val saved = prefs.getString("avatar_photo_uri", null) ?: return
        try {
            avatarPhoto.setImageURI(Uri.parse(saved))
            avatarPhoto.contentDescription = "પહેલાં પસંદ કરેલો સાથીનો અવતાર ફોટો"
        } catch (_: Exception) {
            prefs.edit().remove("avatar_photo_uri").apply()
            announce("જૂનો અવતાર ફોટો ઉપલબ્ધ નથી. નવો ફોટો પસંદ કરો.")
        }
    }

    private fun choosePhoto() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        try {
            startActivityForResult(Intent.createChooser(intent, "અવતાર માટે ફોટો પસંદ કરો"), requestPhoto)
        } catch (_: Exception) {
            announce("ફોટો પસંદ કરવાની એપ ઉપલબ્ધ નથી.")
        }
    }

    private fun chooseVideo() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "video/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        try {
            startActivityForResult(Intent.createChooser(intent, "વીડિયો પસંદ કરો"), requestVideo)
        } catch (_: Exception) {
            announce("વીડિયો પસંદ કરવાની એપ ઉપલબ્ધ નથી.")
        }
    }

    private fun playSelectedVideo(uri: Uri) {
        val video = VideoView(this)
        video.setVideoURI(uri)
        val holder = FrameLayout(this).apply {
            setPadding(12, 12, 12, 12)
            addView(video, FrameLayout.LayoutParams(-1, -1))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("તમારો પસંદ કરેલો વીડિયો")
            .setView(holder)
            .setNegativeButton("બંધ કરો") { _, _ -> video.stopPlayback() }
            .create()
        dialog.setOnDismissListener { video.stopPlayback() }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92).toInt(), (resources.displayMetrics.heightPixels * 0.65).toInt())
        video.start()
        announce("વીડિયો શરૂ થયો.")
    }

    private fun sendMessage() {
        if (waitingForAi) {
            announce("પહેલાનો AI જવાબ આવી રહ્યો છે. થોડી ક્ષણ રાહ જુઓ.")
            return
        }
        val message = input.text.toString().trim()
        if (message.isEmpty()) {
            input.error = "કૃપા કરીને સંદેશ લખો અથવા માઇક્રોફોન વાપરો"
            announce("સંદેશ ખાલી છે.")
            return
        }
        append("તમે", message)
        conversationHistory.add("user" to message)
        input.setText("")
        val server = prefs.getString("server_url", "")?.trim().orEmpty()
        if (server.isNotBlank()) requestAiReply(server, message) else {
            val reply = offlineReply(message)
            lastReply = reply
            conversationHistory.add("assistant" to reply)
            trimHistory()
            append("સાથી", reply)
            speak(reply)
            status.text = "ઓફલાઇન મર્યાદિત જવાબ આપ્યો. વધુ સારા જવાબ માટે ઓનલાઇન AI સેવા સેટ કરો."
        }
    }

    private fun showServerSettings() {
        val field = EditText(this).apply {
            hint = "https://તમારું-સર્વર/chat"
            setSingleLine(true)
            textSize = 16f
            setText(prefs.getString("server_url", ""))
            contentDescription = "ઓનલાઇન AI સર્વરનું HTTPS સરનામું"
        }
        val pad = (20 * resources.displayMetrics.density).toInt()
        val holder = FrameLayout(this).apply {
            setPadding(pad, pad / 2, pad, 0)
            addView(field, FrameLayout.LayoutParams(-1, -2))
        }
        AlertDialog.Builder(this)
            .setTitle("ઓનલાઇન AI સેવા")
            .setMessage("તમારા સુરક્ષિત સર્વરનું HTTPS સરનામું દાખલ કરો. API કી આ એપમાં સંગ્રહાતી નથી.")
            .setView(holder)
            .setPositiveButton("સાચવો") { _, _ ->
                val value = field.text.toString().trim().trimEnd('/')
                if (value.isBlank()) {
                    prefs.edit().remove("server_url").apply()
                    announce("ઓનલાઇન AI સરનામું દૂર કર્યું. હવે મર્યાદિત ઓફલાઇન જવાબ મળશે.")
                } else if (!value.startsWith("https://")) {
                    announce("સુરક્ષા માટે HTTPS સરનામું જ વાપરો.")
                } else {
                    prefs.edit().putString("server_url", value).apply()
                    announce("ઓનલાઇન AI સર્વરનું સરનામું સાચવ્યું.")
                }
            }
            .setNegativeButton("રદ કરો", null)
            .show()
    }

    private fun requestAiReply(serverUrl: String, message: String) {
        if (waitingForAi) return
        waitingForAi = true
        val requestHistory = conversationHistory.takeLast(12).toList()
        status.text = "ઓનલાઇન AI પાસેથી જવાબ મેળવી રહ્યો છું."
        announce("તમારો સંદેશ ઓનલાઇન AI ને મોકલી રહ્યો છું.")
        networkExecutor.execute {
            var reply: String? = null
            var failure: String? = null
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(serverUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12000
                    readTimeout = 25000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                }
                val historyJson = JSONArray()
                requestHistory.forEach { (role, content) ->
                    historyJson.put(JSONObject().put("role", role).put("content", content))
                }
                val body = JSONObject().put("message", message).put("language", "gu-IN").put("messages", historyJson)
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                if (code in 200..299) {
                    reply = JSONObject(response).optString("reply").trim().takeIf { it.isNotBlank() }
                    if (reply == null) failure = "સર્વરનો જવાબ ખાલી હતો."
                } else failure = "AI સર્વરે વિનંતી સ્વીકારી નથી (કોડ $code)."
            } catch (_: Exception) {
                failure = "ઓનલાઇન AI સાથે જોડાણ થઈ શક્યું નથી. ઇન્ટરનેટ અને સર્વર તપાસો."
            } finally {
                connection?.disconnect()
            }
            mainHandler.post {
                waitingForAi = false
                if (!reply.isNullOrBlank()) {
                    lastReply = reply!!
                    conversationHistory.add("assistant" to reply!!)
                    trimHistory()
                    append("સાથી", reply!!)
                    speak(reply!!)
                    status.text = "ઓનલાઇન AI નો જવાબ મળ્યો."
                } else {
                    val fallback = offlineReply(message)
                    append("સાથી", "${failure ?: "AI જવાબ મળ્યો નથી."} $fallback")
                    lastReply = fallback
                    conversationHistory.add("assistant" to fallback)
                    trimHistory()
                    speak(fallback)
                    status.text = "ઓનલાઇન સેવા ઉપલબ્ધ નથી; મર્યાદિત ઓફલાઇન જવાબ આપ્યો."
                    announce("ઓનલાઇન AI ઉપલબ્ધ નથી. ઓફલાઇન જવાબ આપ્યો.")
                }
            }
        }
    }

    private fun trimHistory() {
        while (conversationHistory.size > 20) conversationHistory.removeAt(0)
    }

    private fun checkServer() {
        val base = prefs.getString("server_url", "")?.trim().orEmpty().trimEnd('/')
        if (base.isBlank()) {
            announce("પહેલાં ઓનલાઇન AI સેવા સેટ કરો.")
            return
        }
        status.text = "AI સર્વર તપાસી રહ્યો છું."
        networkExecutor.execute {
            var message = "AI સર્વર સાથે જોડાણ થઈ શક્યું નથી."
            var connection: HttpURLConnection? = null
            try {
                val healthUrl = base.removeSuffix("/chat") + "/health"
                connection = (URL(healthUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/json")
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                message = if (code in 200..299 && JSONObject(response).optBoolean("ok")) {
                    if (JSONObject(response).optBoolean("ai_configured")) "AI સર્વર ચાલુ છે અને API કી સેટ છે." else "સર્વર ચાલુ છે, પરંતુ AI API કી હજી સેટ નથી."
                } else "AI સર્વરની સ્થિતિ જાણી શકાઈ નથી (કોડ $code)."
            } catch (_: Exception) {
                message = "AI સર્વર સુધી પહોંચી શકાયું નથી. સરનામું અને ઇન્ટરનેટ તપાસો."
            } finally {
                connection?.disconnect()
            }
            mainHandler.post { status.text = message; announce(message) }
        }
    }

    private fun offlineReply(message: String): String {
        val m = message.lowercase(Locale.ROOT)
        return when {
            listOf("નમસ્તે", "નમસ્કાર", "હેલો", "હાય").any { m.contains(it) } -> "નમસ્તે! આજે તમારો દિવસ કેવો જઈ રહ્યો છે?"
            listOf("કેમ છો", "મજામાં", "સારા છો").any { m.contains(it) } -> "હું તમારી સાથે વાત કરવા તૈયાર છું. તમે કેમ છો?"
            listOf("તમારું નામ", "તારું નામ", "નામ શું").any { m.contains(it) } -> "મારું નામ સાથી છે. હું ગુજરાતી વાતચીત માટે બનાવાયેલો સહાયક છું."
            listOf("સમય", "કેટલા વાગ્યા").any { m.contains(it) } -> "મને અત્યારે ચોક્કસ સમય જાણવા ઇન્ટરનેટ આધારિત સેવા જોડવાની જરૂર છે."
            listOf("શું કરી શકો", "શું કરી શકે", "મદદ કરો").any { m.contains(it) } -> "હાલમાં હું ગુજરાતી લખાણ લઈ શકું છું, માઇક્રોફોનથી બોલેલું ઓળખવાનો પ્રયાસ કરું છું અને ફોનમાં ગુજરાતી અવાજ ઉપલબ્ધ હોય તો જવાબ બોલી શકું છું. વધુ બુદ્ધિશાળી જવાબ માટે ઓનલાઇન AI જોડવાનું બાકી છે."
            listOf("આભાર", "ધન્યવાદ").any { m.contains(it) } -> "આપનું સ્વાગત છે. બીજી કોઈ વાત હોય તો કહો."
            listOf("એકલા", "ઉદાસ", "ચિંતા").any { m.contains(it) } -> "તમારી વાત હું ધ્યાનથી સાંભળવા તૈયાર છું. શું થયું છે તે ધીમે ધીમે કહો."
            else -> "તમારો સંદેશ મને મળ્યો છે. આ હાલની ઓફલાઇન આવૃત્તિ છે, તેથી હું હજી દરેક પ્રશ્નનો બુદ્ધિશાળી જવાબ આપી શકતો નથી. ઓનલાઇન AI જોડાયા પછી વધુ સારી વાતચીત શક્ય બનશે."
        }
    }

    private fun append(who: String, message: String) {
        transcript.append("$who: $message\n\n")
        transcript.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED)
    }

    private fun announce(message: String) {
        status.text = message
        status.announceForAccessibility(message)
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            announce("આ ફોનમાં ભાષણ ઓળખવાની સેવા ઉપલબ્ધ નથી. Google Speech Services તપાસો.")
            Toast.makeText(this, "ભાષણ ઓળખવાની સેવા ઉપલબ્ધ નથી.", Toast.LENGTH_LONG).show()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestAudio)
            return
        }
        launchRecognizer()
    }

    private fun launchRecognizer() {
        if (speechInProgress) {
            announce("અવાજ ઓળખવાની પ્રક્રિયા પહેલેથી ચાલુ છે.")
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "gu-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "gu-IN")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "ગુજરાતીમાં સ્પષ્ટ રીતે બોલો")
        }
        try {
            speechInProgress = true
            announce("માઇક્રોફોન ચાલુ છે. હવે ગુજરાતીમાં બોલો.")
            startActivityForResult(intent, requestSpeech)
        } catch (_: Exception) {
            speechInProgress = false
            announce("માઇક્રોફોન સેવા શરૂ થઈ શકી નથી. ફોનમાં Google Speech Services સક્રિય છે કે નહીં તે તપાસો.")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestAudio && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            launchRecognizer()
        } else if (requestCode == requestAudio) announce("માઇક્રોફોન વાપરવા માટે પરવાનગી જરૂરી છે.")
    }

    @Deprecated("Android compatibility callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestSpeech) {
            speechInProgress = false
            if (resultCode == RESULT_OK) {
                val words = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                if (!words.isNullOrBlank()) {
                    input.setText(words)
                    sendMessage()
                } else announce("તમારો અવાજ ઓળખી શકાયો નથી. ફરી પ્રયાસ કરો.")
            } else announce("અવાજ ઓળખવાની પ્રક્રિયા પૂર્ણ થઈ નથી. ફરી માઇક્રોફોન દબાવી પ્રયાસ કરો.")
        } else if (requestCode == requestPhoto && resultCode == RESULT_OK) {
            val uri = data?.data
            if (uri != null) {
                try {
                    try {
                        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (_: Exception) {
                        // Some document providers do not offer persistable permissions.
                    }
                    prefs.edit().putString("avatar_photo_uri", uri.toString()).apply()
                    contentResolver.openInputStream(uri).use { stream ->
                        val bitmap = BitmapFactory.decodeStream(stream)
                        if (bitmap != null) {
                            avatarPhoto.setImageBitmap(bitmap)
                            avatarPhoto.contentDescription = "પસંદ કરેલો અવતાર ફોટો"
                            announce("અવતારનો ફોટો પસંદ થયો.")
                        } else announce("આ ફોટો ખોલી શકાયો નથી.")
                    }
                } catch (_: Exception) {
                    announce("ફોટો ખોલવામાં સમસ્યા આવી.")
                }
            }
        } else if (requestCode == requestVideo && resultCode == RESULT_OK) {
            val uri = data?.data
            if (uri != null) playSelectedVideo(uri)
        }
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            val languageResult = tts?.setLanguage(Locale("gu", "IN"))
            if (languageResult == TextToSpeech.LANG_MISSING_DATA || languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                announce("આ ફોનમાં ગુજરાતી બોલવાનો અવાજ ઉપલબ્ધ નથી. Text-to-Speech સેટિંગમાં ગુજરાતી અવાજ ઉમેરો.")
            } else tts?.setSpeechRate(0.92f)
        } else announce("ફોનની Text-to-Speech સેવા શરૂ થઈ શકી નથી.")
    }

    private fun speak(message: String) {
        val engine = tts
        if (engine == null) {
            announce("અવાજ સેવા હજી તૈયાર નથી. જવાબ સ્ક્રીન પર વાંચી શકો છો.")
            return
        }
        val result = engine.speak(message, TextToSpeech.QUEUE_FLUSH, null, "saathi_reply")
        if (result == TextToSpeech.ERROR) announce("ફોન ગુજરાતી અવાજમાં જવાબ આપી શક્યો નથી. Text-to-Speech સેટિંગ તપાસો.")
    }

    override fun onDestroy() {
        networkExecutor.shutdownNow()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}