
package com.vox.emergency

import android.app.Activity
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
    private lateinit var modeStatus: TextView
    private lateinit var autoStatus: TextView

    private var ttsReady = false
    private var autoMode = false
    private val history = mutableListOf<String>()

    private val bgColor = Color.rgb(12, 20, 40)
    private val surface = Color.rgb(25, 38, 65)
    private val surfaceLight = Color.rgb(34, 49, 78)
    private val blue = Color.rgb(43, 112, 230)
    private val red = Color.rgb(205, 67, 75)
    private val cyan = Color.rgb(20, 155, 180)
    private val white = Color.WHITE
    private val muted = Color.rgb(177, 193, 218)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bgColor)
        scroll.isFillViewport = true

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(28))
        }

        scroll.addView(root)

        // HEADER
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(17), dp(16), dp(17))
            background = rounded(surface, 18)
        }

        val logo = TextView(this).apply {
            text = "V"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(white)
            background = rounded(blue, 12)
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(58))
        }
        header.addView(logo)

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }
        brand.addView(makeText("VOX", 24f, white, true))
        brand.addView(makeText("EMERGENCY NETWORK", 12f, muted, true))
        header.addView(brand)

        root.addView(header)
        addSpace(root, 25)

        addHeading(root, "Emergency Dashboard")
        addLabel(root, "Choose how you want to activate an alert.")
        addSpace(root, 17)

        // TWO ALERT MODES
        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val manualButton = makeButton("MANUAL ALERT", blue) {
            autoMode = false
            updateMode()
        }

        val autoButton = makeButton("AUTO ALERT", red) {
            autoMode = true
            updateMode()
        }

        modeRow.addView(manualButton,
            LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                marginEnd = dp(6)
            })

        modeRow.addView(autoButton,
            LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                marginStart = dp(6)
            })

        root.addView(modeRow)
        addSpace(root, 13)

        modeStatus = addInfoCard(
            root, "CURRENT MODE", "MANUAL ALERT SELECTED", blue
        )

        autoStatus = addInfoCard(
            root, "AUTO ALERT STATUS",
            "WAITING FOR SENSOR CONNECTION", red
        )

        addSpace(root, 25)

        addHeading(root, "Manual Alert Controls")
        addLabel(root, "Select an alert to start its voice announcement.")
        addSpace(root, 12)

        addFeatureCard(root, "EARTHQUAKE ALERT",
            "Vibration demonstration warning", red) {
            manualAnnounce(
                "Earthquake warning. Stay calm and follow official safety instructions.",
                "भूकंप की चेतावनी। शांत रहें और आधिकारिक सुरक्षा निर्देशों का पालन करें।",
                "EARTHQUAKE"
            )
        }

        addFeatureCard(root, "FLOOD ALERT",
            "Water-level demonstration warning", cyan) {
            manualAnnounce(
                "Flood warning. Move to a safe area and follow local authority instructions.",
                "बाढ़ की चेतावनी। सुरक्षित स्थान पर जाएँ और स्थानीय अधिकारियों के निर्देशों का पालन करें।",
                "FLOOD"
            )
        }

        addFeatureCard(root, "TEST ANNOUNCEMENT",
            "Check the VOX voice system", blue) {
            manualAnnounce(
                "This is a VOX emergency network test announcement.",
                "यह VOX आपातकालीन वॉइस नेटवर्क का परीक्षण संदेश है।",
                "TEST"
            )
        }

        addSpace(root, 24)

        addHeading(root, "Announcement Language")
        addLabel(root, "Choose the voice language.")
        addSpace(root, 9)

        languageSpinner = Spinner(this).apply {
            background = rounded(surfaceLight, 12)
            setPadding(dp(12), dp(5), dp(12), dp(5))

            adapter = object : ArrayAdapter<String>(
                this@MainActivity,
                android.R.layout.simple_spinner_item,
                listOf("English", "Hindi")
            ) {
                override fun getView(
                    position: Int,
                    convertView: View?,
                    parent: ViewGroup
                ): View = spinnerItem(position, convertView)

                override fun getDropDownView(
                    position: Int,
                    convertView: View?,
                    parent: ViewGroup
                ): View = spinnerItem(position, convertView)

                private fun spinnerItem(
                    position: Int,
                    recycled: View?
                ): View {
                    val item = recycled as? TextView ?: TextView(
                        this@MainActivity
                    )
                    item.text = getItem(position)
                    item.textSize = 16f
                    item.typeface = Typeface.DEFAULT_BOLD
                    item.setTextColor(white)
                    item.gravity = Gravity.CENTER_VERTICAL
                    item.setPadding(dp(14), dp(12), dp(14), dp(12))
                    item.setBackgroundColor(surfaceLight)
                    return item
                }
            }
        }

        root.addView(languageSpinner,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54)
            ))

        addSpace(root, 15)

        root.addView(makeButton("STOP ANNOUNCEMENT", surfaceLight) {
            if (ttsReady) tts.stop()
            showToast("Announcement stopped")
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(58)
        ))

        addSpace(root, 25)

        addHeading(root, "System Connection Status")
        addLabel(root, "Hardware connection information.")
        addSpace(root, 12)

        addConnectionCard(root, "EARTHQUAKE SENSOR")
        addConnectionCard(root, "FLOOD SENSOR")
        addConnectionCard(root, "PHYSICAL BUZZER")

        addSpace(root, 24)

        addHeading(root, "Recent Announcements")

        historyText = makeText(
            "No announcements yet.", 14f, muted, false
        ).apply {
            setPadding(dp(15), dp(16), dp(15), dp(16))
            background = rounded(surface, 14)
        }

        root.addView(historyText,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))

        addSpace(root, 22)

        val disclaimer = makeText(
            "VOX EXHIBITION DEMO ONLY\n\n" +
            "Automatic sensor alerts and physical buzzer operation " +
            "require compatible hardware and are not active yet.\n\n" +
            "This app is not an official emergency warning service.",
            12f,
            Color.rgb(255, 180, 180),
            false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(15), dp(16), dp(15), dp(16))
            background = rounded(Color.rgb(65, 34, 48), 14)
        }

        root.addView(disclaimer)
        setContentView(scroll)
        updateMode()
    }

    private fun updateMode() {
        if (autoMode) {
            modeStatus.text = "AUTO ALERT SELECTED"
            modeStatus.setTextColor(red)
            autoStatus.text = "NOT CONNECTED - WAITING FOR SENSORS"
        } else {
            modeStatus.text = "MANUAL ALERT SELECTED"
            modeStatus.setTextColor(blue)
            autoStatus.text = "MANUAL DEMONSTRATION MODE"
        }
    }

    private fun manualAnnounce(
        english: String,
        hindi: String,
        type: String
    ) {
        if (autoMode) {
            showToast("Auto Alert is waiting for sensor hardware.")
            return
        }

        val isHindi = languageSpinner.selectedItemPosition == 1
        val message = if (isHindi) hindi else english

        val time = SimpleDateFormat(
            "dd MMM yyyy, hh:mm a",
            Locale.getDefault()
        ).format(Date())

        history.add(0, "$type ALERT\n$time\n$message")

        if (history.size > 10) {
            history.removeAt(history.lastIndex)
        }

        historyText.text = history.joinToString(
            "\n\n────────────────\n\n"
        )

        if (!ttsReady) {
            showToast("Speech engine is not ready.")
            return
        }

        val selectedLocale = if (isHindi) {
            Locale.forLanguageTag("hi-IN")
        } else {
            Locale.ENGLISH
        }

        val result = tts.setLanguage(selectedLocale)

        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            showToast("Install the selected voice language on your phone.")
            return
        }

        tts.speak(
            message,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "VOX_ANNOUNCEMENT"
        )
    }

    private fun addHeading(parent: LinearLayout, value: String) {
        val view = makeText(value, 21f, white, true)
        view.setPadding(0, dp(3), 0, dp(6))
        parent.addView(view)
    }

    private fun addLabel(parent: LinearLayout, value: String) {
        parent.addView(makeText(value, 14f, muted, false))
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = Typeface.create(
                "sans-serif",
                if (bold) Typeface.BOLD else Typeface.NORMAL
            )
            includeFontPadding = true
            gravity = Gravity.CENTER_VERTICAL
        }
    }

    private fun makeButton(
        label: String,
        color: Int,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            textSize = 13f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
            includeFontPadding = true
            minHeight = dp(54)
            minimumHeight = dp(54)
            minWidth = 0
            minimumWidth = 0
            background = rounded(color, 13)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            stateListAnimator = null
            setOnClickListener { action() }
        }
    }

    private fun addFeatureCard(
        parent: LinearLayout,
        title: String,
        subtitle: String,
        color: Int,
        action: () -> Unit
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(surface, 14)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }

        card.addView(makeText(title, 15f, color, true))
        card.addView(makeText(subtitle, 12f, muted, false))

        parent.addView(card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            })
    }

    private fun addInfoCard(
        parent: LinearLayout,
        title: String,
        message: String,
        color: Int
    ): TextView {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(12), dp(15), dp(12))
            background = rounded(surface, 13)
        }

        card.addView(makeText(title, 11f, muted, true))

        val value = makeText(message, 14f, color, true)
        value.setPadding(0, dp(6), 0, 0)
        card.addView(value)

        parent.addView(card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(9)
            })

        return value
    }

    private fun addConnectionCard(
        parent: LinearLayout,
        name: String
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
            background = rounded(surface, 12)
        }

        card.addView(makeText(name, 12f, white, true),
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            ))

        val status = makeText(
            "NOT CONNECTED", 10f,
            Color.rgb(255, 190, 120), true
        ).apply {
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(75, 57, 48), 20)
            setPadding(dp(9), dp(7), dp(9), dp(7))
        }

        card.addView(status)

        parent.addView(card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            })
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun addSpace(parent: LinearLayout, height: Int) {
        parent.addView(
            View(this),
            LinearLayout.LayoutParams(1, dp(height))
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts.language = Locale.ENGLISH
        } else {
            ttsReady = false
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
