
package com.vox.emergency

import android.app.Activity
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private lateinit var languageSpinner: Spinner
    private lateinit var historyText: TextView
    private lateinit var statusText: TextView
    private lateinit var modeText: TextView

    private var ttsReady = false
    private var autoMode = false
    private val history = mutableListOf<String>()

    private val navy = Color.rgb(16, 27, 53)
    private val blue = Color.rgb(38, 105, 210)
    private val red = Color.rgb(190, 65, 65)
    private val teal = Color.rgb(20, 130, 145)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Color.rgb(242, 246, 252))

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 24, 20, 24)
        }

        scroll.addView(root)

        // HEADER
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(18, 20, 18, 20)
            setBackgroundColor(navy)
        }

        val logo = TextView(this).apply {
            text = "V"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(white)
            setBackgroundColor(blue)
            setPadding(15, 8, 15, 8)
        }

        header.addView(logo)

        val heading = TextView(this).apply {
            text = "  VOX\n  EMERGENCY NETWORK"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
        }

        header.addView(heading)
        root.addView(header)

        addSpace(root, 16)

        addSectionTitle(root, "Emergency Dashboard")
        addText(root, "Choose how you want to activate an alert.")

        addSpace(root, 14)

        // MODE CARDS
        val modes = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val manualButton = Button(this).apply {
            text = "MANUAL ALERT"
            setTextColor(white)
            setBackgroundColor(blue)
            setOnClickListener {
                autoMode = false
                updateMode()
            }
        }

        val autoButton = Button(this).apply {
            text = "AUTO ALERT"
            setTextColor(white)
            setBackgroundColor(red)
            setOnClickListener {
                autoMode = true
                updateMode()
            }
        }

        modes.addView(manualButton, LinearLayout.LayoutParams(0, 58, 1f))
        modes.addView(autoButton, LinearLayout.LayoutParams(0, 58, 1f))
        root.addView(modes)

        addSpace(root, 12)

        modeText = addStatusCard(
            root,
            "CURRENT MODE",
            "MANUAL ALERT SELECTED",
            blue
        )

        statusText = addStatusCard(
            root,
            "AUTO ALERT STATUS",
            "Waiting for sensor connection",
            red
        )

        addSpace(root, 18)

        addSectionTitle(root, "Manual Alert Controls")
        addText(root, "Select an alert to start its voice announcement.")

        addSpace(root, 8)

        addFeatureButton(root, "EARTHQUAKE ALERT", red) {
            if (!autoMode) {
                announce(
                    "Earthquake warning. Stay calm and follow official safety instructions.",
                    "भूकंप की चेतावनी। शांत रहें और आधिकारिक सुरक्षा निर्देशों का पालन करें।",
                    "Earthquake"
                )
            } else {
                toast("Switch to Manual Alert to use this button.")
            }
        }

        addFeatureButton(root, "FLOOD ALERT", teal) {
            if (!autoMode) {
                announce(
                    "Flood warning. Move to a safe area and follow local authority instructions.",
                    "बाढ़ की चेतावनी। सुरक्षित स्थान पर जाएँ और स्थानीय अधिकारियों के निर्देशों का पालन करें।",
                    "Flood"
                )
            } else {
                toast("Switch to Manual Alert to use this button.")
            }
        }

        addFeatureButton(root, "TEST ANNOUNCEMENT", blue) {
            if (!autoMode) {
                announce(
                    "This is a VOX emergency network test announcement.",
                    "यह VOX आपातकालीन वॉइस नेटवर्क का परीक्षण संदेश है।",
                    "Test"
                )
            } else {
                toast("Switch to Manual Alert to use this button.")
            }
        }

        addSpace(root, 18)

        addSectionTitle(root, "Announcement Language")

        languageSpinner = Spinner(this)
        languageSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("English", "Hindi")
        )
        root.addView(languageSpinner)

        addSpace(root, 14)

        val stopButton = Button(this).apply {
            text = "STOP ANNOUNCEMENT"
            textSize = 15f
            setTextColor(white)
            setBackgroundColor(navy)
            setOnClickListener {
                if (ttsReady) tts.stop()
                toast("Announcement stopped")
            }
        }
        root.addView(stopButton)

        addSpace(root, 20)

        addSectionTitle(root, "System Connection Status")

        addStatusCard(root, "EARTHQUAKE SENSOR", "Not connected", red)
        addStatusCard(root, "FLOOD SENSOR", "Not connected", red)
        addStatusCard(root, "PHYSICAL BUZZER", "Not connected", red)

        addSpace(root, 18)

        addSectionTitle(root, "Recent Announcements")

        historyText = TextView(this).apply {
            text = "No announcements yet."
            textSize = 14f
            setTextColor(navy)
            setPadding(14, 14, 14, 14)
            setBackgroundColor(white)
        }
        root.addView(historyText)

        addSpace(root, 18)

        val disclaimer = TextView(this).apply {
            text = "VOX EXHIBITION DEMO ONLY\n\n" +
                "Automatic sensor alerts and physical buzzer operation " +
                "are not active until compatible hardware is connected. " +
                "This app is not an official emergency warning service."
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(150, 45, 45))
            setPadding(12, 16, 12, 16)
        }
        root.addView(disclaimer)

        setContentView(scroll)
        updateMode()
    }

    private fun updateMode() {
        if (autoMode) {
            modeText.text = "AUTO ALERT SELECTED"
            statusText.text = "Not connected - waiting for compatible sensors"
        } else {
            modeText.text = "MANUAL ALERT SELECTED"
            statusText.text = "Manual demonstration mode"
        }
    }

    private fun announce(
        english: String,
        hindi: String,
        type: String
    ) {
        val isHindi = languageSpinner.selectedItemPosition == 1
        val message = if (isHindi) hindi else english

        val time = SimpleDateFormat(
            "dd MMM yyyy, hh:mm a",
            Locale.getDefault()
        ).format(Date())

        history.add(0, "$type ALERT  •  $time\n$message")

        if (history.size > 10) {
            history.removeAt(history.lastIndex)
        }

        historyText.text = history.joinToString("\n\n────────────\n\n")

        if (ttsReady) {
            val selectedLocale = if (isHindi) {
                Locale.forLanguageTag("hi-IN")
            } else {
                Locale.ENGLISH
            }

            val result = tts.setLanguage(selectedLocale)

            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                toast("Selected voice language is not installed.")
                return
            }

            tts.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "VOX_ANNOUNCEMENT"
            )
        } else {
            toast("Speech engine is not ready.")
        }
    }

    private fun addSectionTitle(parent: LinearLayout, text: String) {
        val title = TextView(this).apply {
            this.text = text
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(navy)
            setPadding(0, 8, 0, 6)
        }
        parent.addView(title)
    }

    private fun addText(parent: LinearLayout, text: String) {
        val view = TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(Color.DKGRAY)
        }
        parent.addView(view)
    }

    private fun addStatusCard(
        parent: LinearLayout,
        title: String,
        message: String,
        color: Int
    ): TextView {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(15, 12, 15, 12)
            setBackgroundColor(white)
        }

        val titleView = TextView(this).apply {
            text = title
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.DKGRAY)
        }

        val messageView = TextView(this).apply {
            text = message
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color)
            setPadding(0, 5, 0, 0)
        }

        card.addView(titleView)
        card.addView(messageView)

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.bottomMargin = 9
        parent.addView(card, params)

        return messageView
    }

    private fun addFeatureButton(
        parent: LinearLayout,
        label: String,
        color: Int,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = label
            textSize = 14f
            setTextColor(white)
            setBackgroundColor(color)
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            58
        )
        params.bottomMargin = 9
        parent.addView(button, params)
    }

    private fun addSpace(parent: LinearLayout, height: Int) {
        val space = View(this)
        parent.addView(
            space,
            LinearLayout.LayoutParams(
                1,
                height
            )
        )
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts.language = Locale.ENGLISH
        } else {
            toast("Speech engine initialization failed.")
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }
}
