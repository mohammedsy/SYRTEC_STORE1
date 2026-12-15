package com.ajyad.admin

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.firebase.messaging.FirebaseMessaging

/**
 * Which store the app opens, and whether it asks for the phone's lock.
 * Shown on first launch, from the app icon's long-press menu, and from the
 * "can't reach the store" page.
 */
class SettingsActivity : Activity() {

    private lateinit var urlField: EditText
    private lateinit var lockBox: CheckBox
    private lateinit var error: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = getString(R.string.settings_title)

        val pad = dp(24)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(pad, dp(40), pad, pad)
        }

        column.addView(text(getString(R.string.settings_title), 22f, bold = true))
        column.addView(text(getString(R.string.settings_hint), 14f).apply { setPadding(0, dp(8), 0, dp(20)) })

        column.addView(text(getString(R.string.store_url_label), 14f, bold = true))
        urlField = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_DONE
            textDirection = View.TEXT_DIRECTION_LTR
            hint = "https://ajiad.alabbasco.com"
            setSingleLine()
            setText(StoreConfig.url(this@SettingsActivity) ?: BuildConfig.SERVER_URL)
            setOnEditorActionListener { _, action, _ -> if (action == EditorInfo.IME_ACTION_DONE) { save(); true } else false }
        }
        column.addView(urlField)

        error = text("", 13f).apply {
            setTextColor(Color.parseColor("#B3261E"))
            visibility = View.GONE
        }
        column.addView(error)

        val secure = getSystemService(KeyguardManager::class.java).isDeviceSecure
        lockBox = CheckBox(this).apply {
            text = getString(if (secure) R.string.lock_label else R.string.lock_unavailable)
            isChecked = secure && StoreConfig.lockEnabled(this@SettingsActivity)
            isEnabled = secure
            setPadding(0, dp(16), 0, dp(16))
        }
        column.addView(lockBox)

        column.addView(Button(this).apply {
            text = getString(R.string.save)
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = GradientDrawable().apply {
                cornerRadius = dp(28).toFloat()
                setColor(getColor(R.color.brand))
            }
            setOnClickListener { save() }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(8) })

        column.addView(text(getString(R.string.settings_note), 12f).apply {
            setTextColor(Color.parseColor("#7A6A60"))
            setPadding(0, dp(20), 0, 0)
        })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(getColor(R.color.cream))
            addView(column)
        })
    }

    private fun save() {
        val url = StoreConfig.normalize(urlField.text.toString())
        if (url == null) {
            error.text = getString(R.string.store_url_invalid)
            error.visibility = View.VISIBLE
            return
        }

        val previous = StoreConfig.url(this)
        StoreConfig.save(this, url, lockBox.isChecked)

        if (previous != null && previous != url) {
            // Another store: forget the old sign-in, and get a new push token so
            // the old store's alerts stop reaching this phone.
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).edit().remove(MainActivity.KEY_REGISTERED_AT).apply()
            FirebaseMessaging.getInstance().deleteToken()
        }

        // Whoever just saved these settings is past the lock (or set it now).
        AppLock.markUnlocked()
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        finish()
    }

    private var unlocking = false

    override fun onResume() {
        super.onResume()
        // The settings open from the app icon too: same lock as the panel.
        if (unlocking) return
        if (AppLock.needed(this)) {
            window.decorView.visibility = View.INVISIBLE
            unlocking = AppLock.ask(this)
            if (unlocking) return
            AppLock.markUnlocked()
        }
        window.decorView.visibility = View.VISIBLE
    }

    override fun onPause() {
        super.onPause()
        if (!unlocking) AppLock.wentAway()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == AppLock.REQUEST_UNLOCK) {
            unlocking = false
            if (resultCode == RESULT_OK) AppLock.markUnlocked() else finish()
            return
        }
        super.onActivityResult(requestCode, resultCode, data)
    }

    private fun text(value: String, size: Float, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        gravity = Gravity.START
        setTextColor(Color.parseColor("#3A2418"))
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
