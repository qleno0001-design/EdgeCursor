package com.custom.edgecursor

import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var btnSettings: Button
    private lateinit var card: LinearLayout

    @SuppressLint("ClickableViewAccessibility", "UseSwitchCompatOrMaterialCode")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("edge_prefs", Context.MODE_PRIVATE)

        val root = FrameLayout(this).apply {
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    card.y = (event.y - card.height / 2f).coerceIn(0f, (height - card.height).toFloat().coerceAtLeast(0f))
                }
                false
            }
        }

        card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(56, 48, 56, 48)
        }

        val logoBadge = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher_fg)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#0F172A"))
                setStroke(4, Color.parseColor("#E2B857"))
            }
        }
        val logoParams = LinearLayout.LayoutParams(180, 180).apply { bottomMargin = 24 }

        statusText = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 20)
        }

        btnSettings = Button(this).apply {
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }

        val swScroll = Switch(this).apply {
            text = "Exact Page Flip (Lower half of edge trigger)"
            isChecked = prefs.getBoolean("enable_scroll", true)
            setPadding(0, 32, 0, 16)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("enable_scroll", checked).apply() }
        }

        val swBack = Switch(this).apply {
            text = "Quick Back (Tap trigger without swiping)"
            isChecked = prefs.getBoolean("enable_back", false)
            setPadding(0, 16, 0, 24)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("enable_back", checked).apply() }
        }

        var delayMs = prefs.getInt("long_press_ms", 1500).coerceIn(500, 3000)
        val delayLabel = TextView(this).apply {
            text = "Long-Press Delay: ${delayMs} ms"
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnMinus = Button(this).apply {
            text = "-"
            setOnClickListener {
                delayMs = (delayMs - 100).coerceAtLeast(500)
                prefs.edit().putInt("long_press_ms", delayMs).apply()
                delayLabel.text = "Long-Press Delay: ${delayMs} ms"
            }
        }
        val btnPlus = Button(this).apply {
            text = "+"
            setOnClickListener {
                delayMs = (delayMs + 100).coerceAtMost(3000)
                prefs.edit().putInt("long_press_ms", delayMs).apply()
                delayLabel.text = "Long-Press Delay: ${delayMs} ms"
            }
        }
        val delayRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 8, 0, 24)
            addView(delayLabel)
            addView(btnMinus, LinearLayout.LayoutParams(120, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = 12 })
            addView(btnPlus, LinearLayout.LayoutParams(120, LinearLayout.LayoutParams.WRAP_CONTENT))
        }

        val hintText = TextView(this).apply {
            text = "- Upper half (Gold Reticle): Swipe & release to Click.\n" +
                    "- Hold still (Amethyst): Long-Press menu / copy.\n" +
                    "- Lower half (Page Flip): Flick up/down for 1-page scroll.\n" +
                    "- Tip: Tap any working area to move these controls."
            textSize = 13f
            setTextColor(Color.GRAY)
        }

        card.addView(logoBadge, logoParams)
        card.addView(statusText)
        card.addView(btnSettings)
        card.addView(swScroll)
        card.addView(swBack)
        card.addView(delayRow)
        card.addView(hintText)

        root.addView(card, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val isEnabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any {
            it.resolveInfo.serviceInfo.packageName == packageName &&
            it.resolveInfo.serviceInfo.name == EdgeCursorService::class.java.name
        }
        if (isEnabled) {
            statusText.text = "[ACTIVE] EdgeCursor Running"
            statusText.setTextColor(Color.parseColor("#2E7D32"))
            btnSettings.text = "Accessibility Settings"
        } else {
            statusText.text = "[INACTIVE] Permission Required"
            statusText.setTextColor(Color.parseColor("#C62828"))
            btnSettings.text = "Enable EdgeCursor"
        }
    }
}