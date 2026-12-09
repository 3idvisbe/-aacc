package com.example.idmanager

import android.app.Activity
import android.os.Bundle
import android.provider.Settings
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.security.SecureRandom
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var currentValue: TextView
    private lateinit var input: EditText
    private lateinit var status: TextView

    private val prefs by lazy { getSharedPreferences("id_manager", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            setBackgroundColor(0xFFF4F7FC.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(18))
        }
        scroll.addView(content)

        content.addView(label("ID MANAGER", 26f, true, 0xFF172B4D.toInt()))
        content.addView(label("ROOT EDITION · ANDROID 10–13", 12f, true, 0xFF52709B.toInt()))
        content.addView(space(20))

        content.addView(label("Android ID hiện tại", 16f, true, 0xFF172B4D.toInt()))
        currentValue = label("Đang đọc…", 15f, false, 0xFF2457C5.toInt())
        currentValue.setPadding(dp(14), dp(14), dp(14), dp(14))
        currentValue.setBackgroundColor(0xFFE5EDFA.toInt())
        content.addView(currentValue, matchWrap())

        content.addView(space(18))
        content.addView(label("Nhập Android ID (16 ký tự hex)", 16f, true, 0xFF172B4D.toInt()))
        input = EditText(this).apply {
            hint = "Ví dụ: 0123456789abcdef"
            textSize = 16f
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            filters = arrayOf(InputFilter.LengthFilter(16), InputFilter { source, _, _, _, _, _ ->
                val filtered = source.toString().filter { it in "0123456789abcdefABCDEF" }
                if (filtered == source.toString()) null else filtered
            })
            setSingleLine(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(0xFFFFFFFF.toInt())
            setText(prefs.getString("draft_id", ""))
        }
        content.addView(input, matchWrap())

        content.addView(space(10))
        content.addView(actionButton("TẠO ID NGẪU NHIÊN") { input.setText(randomId()) })
        content.addView(actionButton("LƯU ID ĐÃ NHẬP") { saveId() })
        content.addView(actionButton("XÓA ID ĐÃ LƯU") {
            prefs.edit().remove("saved_id").remove("draft_id").apply()
            input.setText("")
            status.text = "Đã xóa ID lưu trong ứng dụng."
        })
        content.addView(space(14))
        status = label("Sẵn sàng. Ứng dụng chỉ lưu ID cục bộ.", 14f, false, 0xFF42526E.toInt())
        status.setPadding(dp(12), dp(12), dp(12), dp(12))
        status.setBackgroundColor(0xFFEAF0F8.toInt())
        content.addView(status, matchWrap())

        content.addView(space(18))
        content.addView(label("Thông tin kỹ thuật", 16f, true, 0xFF172B4D.toInt()))
        content.addView(label(
            "• Android ID được đọc từ Settings.Secure.ANDROID_ID.\n" +
            "• ID nhập vào được lưu riêng trong dữ liệu ứng dụng.\n" +
            "• Android không cung cấp API thông thường để ứng dụng tự đặt lại SSAID.\n" +
            "• Ứng dụng không sửa cơ sở dữ liệu hệ thống hoặc giả mạo ID của ứng dụng khác.",
            13f, false, 0xFF42526E.toInt()
        ))

        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        refreshCurrentId()
    }

    private fun refreshCurrentId() {
        val id = try {
            Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
        } catch (_: Exception) { null }
        currentValue.text = id ?: "Không đọc được Android ID"
    }

    private fun saveId() {
        val value = input.text.toString().trim().lowercase(Locale.US)
        if (!value.matches(Regex("[0-9a-f]{16}"))) {
            status.text = "ID không hợp lệ. Hãy nhập đúng 16 ký tự hex (0–9, a–f)."
            return
        }
        prefs.edit().putString("saved_id", value).putString("draft_id", value).apply()
        status.text = "Đã lưu ID $value trong ứng dụng. Android ID hệ thống không thay đổi."
        Toast.makeText(this, "Đã lưu ID", Toast.LENGTH_SHORT).show()
    }

    private fun randomId(): String {
        val bytes = ByteArray(8)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun actionButton(caption: String, action: () -> Unit): Button =
        Button(this).apply {
            text = caption
            isAllCaps = false
            textSize = 14f
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(-1, dp(50)).apply {
                topMargin = dp(8)
            }
        }

    private fun label(text: String, size: Float, bold: Boolean, color: Int) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            gravity = Gravity.START
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
