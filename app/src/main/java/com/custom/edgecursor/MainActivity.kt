package com.custom.edgecursor

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(60, 60, 60, 60)
        }

        val info = TextView(this).apply {
            text = "1. Báº¥m nÃºt bÃªn dÆ°á»›i Ä‘á»ƒ má»Ÿ CÃ i Ä‘áº·t Trá»£ nÄƒng.\n2. TÃ¬m 'EdgeCursor' vÃ  báº­t lÃªn.\n3. Vuá»‘t tá»« thanh xanh má» á»Ÿ cáº¡nh mÃ n hÃ¬nh Ä‘á»ƒ Ä‘iá»u khiá»ƒn con trá», nháº¥c tay Ä‘á»ƒ cháº¡m."
            textSize = 16f
            setPadding(0, 0, 0, 48)
        }

        val btnOpenSettings = Button(this).apply {
            text = "Má»Ÿ CÃ i Ä‘áº·t Trá»£ nÄƒng (Accessibility)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        layout.addView(info)
        layout.addView(btnOpenSettings)
        setContentView(layout)
    }
}