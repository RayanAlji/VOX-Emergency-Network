
package com.vox.emergency

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private lateinit var previewView: PreviewView
    private lateinit var statusText: TextView
    private lateinit var historyText: TextView
    private lateinit var languageSpinner: Spinner
    private lateinit var scanButton: Button
    private lateinit var manualModeButton: Button
    private lateinit var autoModeButton: Button

    private val cameraExecutor = Executors.newSingleThreadExecutor()

    private val prefs by lazy {
        getSharedPreferences("VOX_SETTINGS", MODE_PRIVATE)
    }

    private var scanning = false
    private var autoMode = false
    private var speechReady = false
    private var selectedLanguage = "English"

    private var lastAlert = ""
    private var candidateAlert = ""
    private var candidateFrames = 0

    private val cameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted && autoMode) {
                startCamera()
            } else if (!granted) {
                statusText.text = "Camera permission denied"
                selectManualMode()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)
        selectedLanguage = prefs.getString("language", "English") ?: "English"

        buildDashboard()
        showHistory()
        updateModeButtons()
    }

    override fun onInit(status: Int) {
        speechReady = status == TextToSpeech.SUCCESS
        if (speechReady) setSpeechLanguage()
    }

    private fun buildDashboard() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 18)
            setBackgroundColor(Color.rgb(10, 17, 32))
        }

        val scroll = ScrollView(this)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun heading(text: String, size: Float = 22f): TextView {
            return TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(Color.WHITE)
                setPadding(0, 12, 0, 12)
            }
        }

        fun button(
            text: String,
            colour: Int,
            action: () -> Unit
        ): Button {
            return Button(this).apply {
                this.text = text
                setTextColor(Color.WHITE)
                setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(colour)
                )
                setOnClickListener { action() }
            }
        }

        content.addView(heading("VOX", 32f))
        content.addView(heading("EMERGENCY VOICE NETWORK", 14f))
        content.addView(heading("Emergency Dashboard", 23f))

        statusText = heading("● Manual mode selected", 16f)
        content.addView(statusText)

        // Manual / Auto mode selector
        content.addView(heading("ALERT MODE", 19f))

        manualModeButton = button(
            "MANUAL ALERT",
            Color.rgb(40, 95, 160)
        ) {
            selectManualMode()
        }
        content.addView(manualModeButton)

        autoModeButton = button(
            "AUTO ALERT",
            Color.rgb(25, 130, 95)
        ) {
            selectAutoMode()
        }
        content.addView(autoModeButton)

        // Camera preview
        previewView = PreviewView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                250
            )
            visibility = View.GONE
        }
        content.addView(previewView)

        scanButton = button(
            "START CAMERA SCAN",
            Color.rgb(25, 130, 95)
        ) {
            if (scanning) {
                stopCamera()
            } else if (autoMode) {
                requestCamera()
            }
        }
        scanButton.visibility = View.GONE
        content.addView(scanButton)

        content.addView(heading("MANUAL ALERTS", 19f))

        content.addView(
            button(
                "RED — EARTHQUAKE DEMO",
                Color.rgb(190, 45, 55)
            ) {
                if (!autoMode) {
                    announceAlert("earthquake")
                } else {
                    statusText.text =
                        "Switch to Manual mode to use manual alerts"
                }
            }
        )

        content.addView(
            button(
                "ORANGE / YELLOW — FLOOD DEMO",
                Color.rgb(210, 125, 20)
            ) {
                if (!autoMode) {
                    announceAlert("flood")
                } else {
                    statusText.text =
                        "Switch to Manual mode to use manual alerts"
                }
            }
        )

        content.addView(heading("ANNOUNCEMENT LANGUAGE", 18f))

        languageSpinner = Spinner(this)

        val languages = listOf("English", "Hindi")

        languageSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            languages
        )

        languageSpinner.setSelection(
            if (selectedLanguage == "Hindi") 1 else 0
        )

        languageSpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {}

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedLanguage = languages[position]
                    prefs.edit()
                        .putString("language", selectedLanguage)
                        .apply()

                    if (speechReady) setSpeechLanguage()
                }
            }

        content.addView(languageSpinner)

        content.addView(
            button(
                "STOP ANNOUNCEMENT",
                Color.rgb(80, 85, 105)
            ) {
                if (::tts.isInitialized) tts.stop()
            }
        )

        content.addView(heading("ALERT HISTORY", 20f))

        historyText = heading("No alerts yet", 14f)
        content.addView(historyText)

        content.addView(
            button(
                "CLEAR HISTORY",
                Color.rgb(75, 80, 95)
            ) {
                prefs.edit().remove("history").apply()
                showHistory()
            }
        )

        content.addView(
            heading(
                "DEMO ONLY: VOX colour detection is an exhibition " +
                    "demonstration, not an official emergency warning " +
                    "system or a real disaster detector.",
                13f
            )
        )

        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun updateModeButtons() {
        if (autoMode) {
            manualModeButton.alpha = 0.55f
            autoModeButton.alpha = 1f
        } else {
            manualModeButton.alpha = 1f
            autoModeButton.alpha = 0.55f
        }
    }

    private fun selectManualMode() {
        autoMode = false

        if (scanning) stopCamera()

        previewView.visibility = View.GONE
        scanButton.visibility = View.GONE

        statusText.text = "● Manual mode selected"
        updateModeButtons()
    }

    private fun selectAutoMode() {
        autoMode = true

        previewView.visibility = View.VISIBLE
        scanButton.visibility = View.VISIBLE

        statusText.text = "● Auto mode — preparing camera"
        updateModeButtons()

        requestCamera()
    }

    private fun requestCamera() {
        if (!autoMode) return

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        if (!autoMode || scanning) return

        val providerFuture =
            ProcessCameraProvider.getInstance(this)

        providerFuture.addListener({

            if (!autoMode) return@addListener

            try {
                val provider = providerFuture.get()

                val preview = Preview.Builder()
                    .build()
                    .also {
                        it.setSurfaceProvider(
                            previewView.surfaceProvider
                        )
                    }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(
                        ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                    )
                    .build()

                analysis.setAnalyzer(cameraExecutor) { image ->
                    val detected = try {
                        detectColour(image)
                    } catch (e: Exception) {
                        ""
                    } finally {
                        // Image is closed below in the safe block.
                    }

                    image.close()

                    runOnUiThread {
                        if (autoMode && scanning) {
                            processDetection(detected)
                        }
                    }
                }

                provider.unbindAll()

                provider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )

                scanning = true
                scanButton.text = "STOP CAMERA SCAN"
                statusText.text =
                    "● Auto scanning for red and orange/yellow"

            } catch (e: Exception) {
                scanning = false
                statusText.text =
                    "Could not start camera: ${e.localizedMessage}"
                scanButton.text = "START CAMERA SCAN"
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun stopCamera() {
        scanning = false

        val future = ProcessCameraProvider.getInstance(this)

        future.addListener({
            try {
                future.get().unbindAll()
            } catch (_: Exception) {
            }
        }, ContextCompat.getMainExecutor(this))

        lastAlert = ""
        candidateAlert = ""
        candidateFrames = 0

        scanButton.text = "START CAMERA SCAN"

        if (autoMode) {
            statusText.text = "● Auto mode — camera stopped"
        }
    }

    // Samples the centre area of the camera image.
    private fun detectColour(
        image: androidx.camera.core.ImageProxy
    ): String {
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val width = image.width
        val height = image.height

        val yBuffer = yPlane.buffer
        val uBuffer = uPlane.buffer
        val vBuffer = vPlane.buffer

        var redCount = 0
        var orangeCount = 0
        var samples = 0

        val left = width / 5
        val right = width * 4 / 5
        val top = height / 5
        val bottom = height * 4 / 5

        for (y in top until bottom step 12) {
            for (x in left until right step 12) {

                val yIndex =
                    y * yPlane.rowStride + x * yPlane.pixelStride

                val uvX = x / 2
                val uvY = y / 2

                val uIndex =
                    uvY * uPlane.rowStride +
                        uvX * uPlane.pixelStride

                val vIndex =
                    uvY * vPlane.rowStride +
                        uvX * vPlane.pixelStride

                if (
                    yIndex < 0 || yIndex >= yBuffer.limit() ||
                    uIndex < 0 || uIndex >= uBuffer.limit() ||
                    vIndex < 0 || vIndex >= vBuffer.limit()
                ) continue

                val yy =
                    yBuffer.get(yIndex).toInt() and 0xff

                val uu =
                    (uBuffer.get(uIndex).toInt() and 0xff) - 128

                val vv =
                    (vBuffer.get(vIndex).toInt() and 0xff) - 128

                val r = (
                    yy + 1.402 * vv
                ).toInt().coerceIn(0, 255)

                val g = (
                    yy - 0.344 * uu - 0.714 * vv
                ).toInt().coerceIn(0, 255)

                val b = (
                    yy + 1.772 * uu
                ).toInt().coerceIn(0, 255)

                if (yy < 65) continue

                val isRed =
                    r > 125 &&
                        r.toDouble() > g.toDouble() * 1.45 &&
                        r.toDouble() > b.toDouble() * 1.35

                val isOrangeYellow =
                    r > 145 &&
                        g > 85 &&
                        r.toDouble() > b.toDouble() * 1.35 &&
                        g.toDouble() > b.toDouble() * 1.15 &&
                        r >= g

                if (isRed) {
                    redCount++
                } else if (isOrangeYellow) {
                    orangeCount++
                }

                samples++
            }
        }

        if (samples == 0) return ""

        val redRatio = redCount.toFloat() / samples
        val orangeRatio = orangeCount.toFloat() / samples

        return when {
            redRatio > 0.12f &&
                redCount > orangeCount * 1.3f -> "earthquake"

            orangeRatio > 0.12f -> "flood"

            else -> ""
        }
    }

    private fun processDetection(detected: String) {
        if (!scanning || !autoMode) return

        if (detected.isEmpty()) {
            candidateAlert = ""
            candidateFrames = 0
            lastAlert = ""

            statusText.text =
                "● Auto scanning — no alert colour detected"

            return
        }

        if (detected == candidateAlert) {
            candidateFrames++
        } else {
            candidateAlert = detected
            candidateFrames = 1
        }

        statusText.text =
            if (detected == "earthquake") {
                "● Red colour detected — checking..."
            } else {
                "● Orange/yellow colour detected — checking..."
            }

        // Confirm the same colour across several camera frames.
        if (candidateFrames >= 5 && detected != lastAlert) {
            lastAlert = detected
            announceAlert(detected)
        }
    }

    private fun announceAlert(type: String) {
        val title: String
        val message: String

        if (type == "earthquake") {
            title = "Earthquake demonstration alert"

            message = if (selectedLanguage == "Hindi") {
                "ध्यान दें। भूकंप का प्रदर्शन अलर्ट मिला है। " +
                    "यह केवल एक मॉडल प्रदर्शन है।"
            } else {
                "Attention. Earthquake demonstration alert detected. " +
                    "This is only a model demonstration."
            }

        } else {
            title = "Flood demonstration alert"

            message = if (selectedLanguage == "Hindi") {
                "ध्यान दें। बाढ़ का प्रदर्शन अलर्ट मिला है। " +
                    "यह केवल एक मॉडल प्रदर्शन है।"
            } else {
                "Attention. Flood demonstration alert detected. " +
                    "This is only a model demonstration."
            }
        }

        statusText.text = "● $title"

        if (speechReady) {
            setSpeechLanguage()
            tts.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "VOX_ALERT"
            )
        }

        saveHistory(title)
    }

    private fun setSpeechLanguage() {
        val locale = if (selectedLanguage == "Hindi") {
            Locale("hi", "IN")
        } else {
            Locale.US
        }

        tts.language = locale
    }

    private fun saveHistory(title: String) {
        val history = try {
            JSONArray(
                prefs.getString("history", "[]") ?: "[]"
            )
        } catch (e: Exception) {
            JSONArray()
        }

        val timestamp = SimpleDateFormat(
            "dd MMM yyyy, hh:mm a",
            Locale.getDefault()
        ).format(Date())

        val updated = JSONArray()
        updated.put("$timestamp — $title")

        for (i in 0 until minOf(history.length(), 49)) {
            updated.put(history.getString(i))
        }

        prefs.edit()
            .putString("history", updated.toString())
            .apply()

        showHistory()
    }

    private fun showHistory() {
        if (!::historyText.isInitialized) return

        val history = try {
            JSONArray(
                prefs.getString("history", "[]") ?: "[]"
            )
        } catch (e: Exception) {
            JSONArray()
        }

        if (history.length() == 0) {
            historyText.text = "No alerts yet"
            return
        }

        val lines = mutableListOf<String>()

        for (i in 0 until history.length()) {
            lines.add("• ${history.getString(i)}")
        }

        historyText.text = lines.joinToString("\n")
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }

        cameraExecutor.shutdown()
        super.onDestroy()
    }
}
