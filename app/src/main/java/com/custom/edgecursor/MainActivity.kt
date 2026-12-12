package com.custom.edgecursor

import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.accessibility.AccessibilityManager
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import android.widget.ImageView
import android.widget.ImageView
import android.widget.FrameLayout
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

        statusText = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 20)
        }

        btnSettings = Button(this).apply {
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }

        val swScroll = Switch(this).apply {
            text = "Live Continuous Scroll (Lower half)"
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

        val hintText = TextView(this).apply {
            text = "• Sky Blue (Upper half): Swipe & release to Click.\n" +
                    "• Lavender (Hold 0.5s): Long-Press menu / copy.\n" +
                    "• Mint Teal (Lower half): Drag to Scroll live.\n" +
                    "• Tip: Add 'EdgeCursor' tile in Quick Settings to toggle."
            textSize = 13f
            setTextColor(Color.GRAY)
        }

        val logoBadge = ImageView(this).apply {
            setImageResource(R.drawable.ic_q_cursor)
            setPadding(36, 36, 36, 36)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#29B6F6"))
            }
        }
        val logoParams = LinearLayout.LayoutParams(160, 160).apply {
            bottomMargin = 24
        }
        card.addView(logoBadge, logoParams)
        val logoBadge = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher_fg)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#0F172A"))
                setStroke(3, Color.parseColor("#E2B857"))
            }
        }
        val logoParams = LinearLayout.LayoutParams(180, 180).apply { bottomMargin = 24 }
        card.addView(logoBadge, logoParams)
        card.addView(statusText)
        card.addView(btnSettings)
        card.addView(swScroll)
        card.addView(swBack)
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
            statusText.text = "✅ SERVICE ACTIVE"
            statusText.setTextColor(Color.parseColor("#4CAF50"))
            btnSettings.text = "Accessibility Settings"
        } else {
            statusText.text = "⚠️ SERVICE INACTIVE"
            statusText.setTextColor(Color.parseColor("#FF5252"))
            btnSettings.text = "Enable EdgeCursor"
        }
    }
}