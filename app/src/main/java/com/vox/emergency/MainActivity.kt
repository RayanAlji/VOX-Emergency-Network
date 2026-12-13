
package com.vox.emergency

import android.app.Activity
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView
import android.graphics.Typeface
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private lateinit var languageSpinner: Spinner
    private lateinit var historyText: TextView

    private var ttsReady = false
    private val history = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFFF4F6FA.toInt())
        }

        val scrollView = ScrollView(this)
        scrollView.addView(root)

        val title = TextView(this).apply {
            text = "VOX Emergency Network"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(0xFF17365D.toInt())
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "Emergency Voice Announcement Demo"
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 24)
        }
        root.addView(subtitle)

        val languageLabel = TextView(this).apply {
            text = "Select announcement language"
            textSize = 16f
        }
        root.addView(languageLabel)

        languageSpinner = Spinner(this)
        val languages = listOf("English", "Hindi")
        languageSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            languages
        )
        root.addView(languageSpinner)

        addAnnouncementButton(root, "FLOOD ALERT") {
            announce(
                "Flood warning. Please move to a safe area. " +
                    "Follow instructions from local authorities.",
                "बाढ़ की चेतावनी। कृपया सुरक्षित स्थान पर जाएँ। " +
                    "स्थानीय अधिकारियों के निर्देशों का पालन करें।"
            )
        }

        addAnnouncementButton(root, "EARTHQUAKE ALERT") {
            announce(
                "Earthquake warning. Stay calm and follow official safety instructions.",
                "भूकंप की चेतावनी। शांत रहें और आधिकारिक सुरक्षा निर्देशों का पालन करें।"
            )
        }

        addAnnouncementButton(root, "FIRE ALERT") {
            announce(
                "Fire warning. Move away from danger and contact emergency services.",
                "आग की चेतावनी। खतरे से दूर जाएँ और आपातकालीन सेवाओं से संपर्क करें।"
            )
        }

        addAnnouncementButton(root, "TEST ANNOUNCEMENT") {
            announce(
                "This is a VOX emergency voice network test announcement.",
                "यह VOX आपातकालीन वॉइस नेटवर्क का परीक्षण संदेश है।"
            )
        }

        val stopButton = Button(this).apply {
            text = "STOP ANNOUNCEMENT"
            setOnClickListener {
                if (ttsReady) tts.stop()
            }
        }
        root.addView(stopButton)

        val historyTitle = TextView(this).apply {
            text = "Recent Announcements"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 24, 0, 8)
        }
        root.addView(historyTitle)

        historyText = TextView(this).apply {
            text = "No announcements yet."
            textSize = 14f
        }
        root.addView(historyText)

        val disclaimer = TextView(this).apply {
            text = "\nDEMO ONLY: This app does not send alerts to other phones " +
                "and is not an official emergency warning service."
            textSize = 12f
            setTextColor(0xFF9B1C1C.toInt())
            setPadding(0, 20, 0, 12)
        }
        root.addView(disclaimer)

        setContentView(scrollView)
    }

    private fun addAnnouncementButton(
        parent: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = label
            isAllCaps = true
            setOnClickListener { action() }
        }

        parent.addView(
            button,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun announce(english: String, hindi: String) {
        val isHindi = languageSpinner.selectedItemPosition == 1
        val message = if (isHindi) hindi else english

        history.add(0, message)
        if (history.size > 5) history.removeAt(history.lastIndex)

        historyText.text = history.joinToString("\n\n")

        if (ttsReady) {
            tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "VOX_ANNOUNCEMENT")
        } else {
            historyText.text = "Speech engine is not ready yet.\n\n" +
                history.joinToString("\n\n")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            val language = if (::languageSpinner.isInitialized &&
                languageSpinner.selectedItemPosition == 1
            ) {
                Locale.forLanguageTag("hi-IN")
            } else {
                Locale.ENGLISH
            }
            tts.language = language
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
