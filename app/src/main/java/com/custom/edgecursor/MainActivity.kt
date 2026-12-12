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
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var btnSettings: Button
    private lateinit var card: LinearLayout

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }

        statusText = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }

        btnSettings = Button(this).apply {
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val hintText = TextView(this).apply {
            text = "Mẹo: Chạm vào vùng màn hình còn tốt nếu nút bị vùng liệt che.\n\n" +
                    "• Vuốt từ thanh bo góc ở cạnh dưới (Trái/Phải) -> nhấc tay: Chạm\n" +
                    "• Vuốt -> giữ yên 0.5s -> vuốt tiếp: Cuộn trang\n" +
                    "• Chạm nhẹ vào cạnh: Quay lại (Back)"
            textSize = 14f
            setPadding(0, 24, 0, 0)
        }

        card.addView(statusText)
        card.addView(btnSettings)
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
            statusText.text = "✅ ĐANG HOẠT ĐỘNG"
            statusText.setTextColor(Color.parseColor("#4CAF50"))
            btnSettings.text = "Cài đặt Trợ năng"
        } else {
            statusText.text = "⚠️ CHƯA BẬT TRỢ NĂNG"
            statusText.setTextColor(Color.parseColor("#FF5252"))
            btnSettings.text = "Bật EdgeCursor ngay"
        }
    }
}