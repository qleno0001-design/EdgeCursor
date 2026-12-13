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
        val density = resources.displayMetrics.density
        fun dp(v: Float): Int = (v * density).toInt()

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
            setPadding(dp(24f), dp(20f), dp(24f), dp(20f))
        }

        // 1. Logo Q-Ship 116dp HD sắc nét
        val logoSize = dp(116f)
        val logoBadge = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher_fg)
            scaleType = ImageView.ScaleType.FIT_CENTER
            val pad = dp(6f)
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#0F172A"))
                setStroke(dp(1.5f).coerceAtLeast(2), Color.parseColor("#E2B857"))
            }
        }

        statusText = TextView(this).apply {
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10f))
        }

        btnSettings = Button(this).apply {
            isAllCaps = false
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }

        // 2. Văn bản tối giản, súc tích
        val swScroll = Switch(this).apply {
            text = "1-Page Flip (Lower edge)"
            isChecked = prefs.getBoolean("enable_scroll", true)
            setPadding(0, dp(16f), 0, dp(8f))
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("enable_scroll", checked).apply() }
        }

        val swBack = Switch(this).apply {
            text = "Quick Back (Tap edge)"
            isChecked = prefs.getBoolean("enable_back", false)
            setPadding(0, dp(8f), 0, dp(12f))
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("enable_back", checked).apply() }
        }

        // 3. Cụm nút chỉnh Hold Delay tối giản phong cách Dark Luxury
        var delayMs = prefs.getInt("long_press_ms", 1500).coerceIn(500, 3000)
        val delayLabel = TextView(this).apply {
            text = "Hold Delay: $delayMs ms"
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        fun createStepperButton(symbol: String, onTap: () -> Unit): TextView {
            return TextView(this).apply {
                text = symbol
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#F8FAFC"))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#1E293B"))
                    setStroke(dp(1.2f).coerceAtLeast(2), Color.parseColor("#E2B857"))
                }
                setOnClickListener { onTap() }
            }
        }

        val btnMinus = createStepperButton("−") {
            delayMs = (delayMs - 100).coerceAtLeast(500)
            prefs.edit().putInt("long_press_ms", delayMs).apply()
            delayLabel.text = "Hold Delay: $delayMs ms"
        }

        val btnPlus = createStepperButton("+") {
            delayMs = (delayMs + 100).coerceAtMost(3000)
            prefs.edit().putInt("long_press_ms", delayMs).apply()
            delayLabel.text = "Hold Delay: $delayMs ms"
        }

        val btnSize = dp(38f)
        val delayRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4f), 0, dp(16f))
            addView(delayLabel)
            addView(btnMinus, LinearLayout.LayoutParams(btnSize, btnSize).apply { marginEnd = dp(10f) })
            addView(btnPlus, LinearLayout.LayoutParams(btnSize, btnSize))
        }

        val hintText = TextView(this).apply {
            text = "• Upper: Swipe = Click · Hold = Long-Press\n" +
                    "• Lower: Flick = 1-Page Flip\n" +
                    "• Tap empty area to move panel"
            textSize = 12.5f
            setTextColor(Color.GRAY)
        }

        card.addView(logoBadge, LinearLayout.LayoutParams(logoSize, logoSize).apply { bottomMargin = dp(12f) })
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
            statusText.text = "ACTIVE"
            statusText.setTextColor(Color.parseColor("#2E7D32"))
            btnSettings.text = "Settings"
        } else {
            statusText.text = "INACTIVE"
            statusText.setTextColor(Color.parseColor("#C62828"))
            btnSettings.text = "Enable"
        }
    }
}