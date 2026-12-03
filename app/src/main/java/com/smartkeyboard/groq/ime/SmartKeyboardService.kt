package com.smartkeyboard.groq.ime

import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.ExtractedTextRequest
import android.widget.TextView
import android.widget.Toast
import com.smartkeyboard.groq.CrashLogger
import com.smartkeyboard.groq.R
import com.smartkeyboard.groq.SettingsActivity
import com.smartkeyboard.groq.clipboard.ClipboardRepository
import com.smartkeyboard.groq.ui.AiBottomSheet
import com.smartkeyboard.groq.ui.ClipboardBottomSheet
import com.smartkeyboard.groq.util.AppPrefs
import com.smartkeyboard.groq.util.SecurePrefs

class SmartKeyboardService : InputMethodService(), KeyboardView.Listener {

    private val appPrefs by lazy { AppPrefs(applicationContext) }
    private val securePrefs by lazy { SecurePrefs(applicationContext) }
    private val clipboard by lazy { ClipboardRepository(applicationContext) }
    private var keyboardView: KeyboardView? = null
    private var aiSheet: AiBottomSheet? = null
    private var clipboardSheet: ClipboardBottomSheet? = null

    override fun onCreate() {
        super.onCreate()
        runCatching {
            clipboard.startListening { text -> clipboard.save(text) }
        }
    }

    override fun onCreateInputView(): View {
        return try {
            val view = KeyboardView(this)
            val height = (resources.displayMetrics.heightPixels * 0.45).toInt()
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                height
            )
            view.listener = this

            aiSheet = AiBottomSheet(view.aiSheetView, this) { text -> commit(text) }
            clipboardSheet = ClipboardBottomSheet(view.clipboardSheetView, this, clipboard) { text ->
                commit(text)
            }
            keyboardView = view
            view
        } catch (t: Throwable) {
            CrashLogger.write(this, Thread.currentThread(), t)
            TextView(this).apply {
                setPadding(24, 24, 24, 24)
                text = getString(R.string.keyboard_error, t.message ?: t.javaClass.simpleName)
            }
        }
    }

    override fun onText(text: String) {
        commit(text)
    }

    private fun commit(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    override fun onDelete() {
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    override fun onEnter() {
        val connection = currentInputConnection ?: return
        connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }

    override fun onOpenAi() {
        if (!appPrefs.aiEnabled) {
            toast(R.string.ai_disabled)
            return
        }
        if (securePrefs.apiKey.isBlank()) {
            toast(R.string.ai_no_key)
            onOpenSettings()
            return
        }
        val sheet = aiSheet ?: return
        if (sheet.isVisible()) {
            sheet.hide()
            return
        }
        clipboardSheet?.hide()
        sheet.show(currentText())
    }

    override fun onOpenClipboard() {
        if (!appPrefs.clipboardHistoryEnabled) {
            toast(R.string.clipboard_disabled)
            return
        }
        val sheet = clipboardSheet ?: return
        if (sheet.isVisible()) {
            sheet.hide()
            return
        }
        aiSheet?.hide()
        sheet.show()
    }

    override fun onOpenSettings() {
        val intent = Intent(this, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    private fun currentText(): String {
        val connection = currentInputConnection ?: return ""
        val request = ExtractedTextRequest().apply { hintMaxChars = 2000 }
        val extracted = connection.getExtractedText(request, 0)
        if (extracted != null && !extracted.text.isNullOrEmpty()) {
            return extracted.text.toString()
        }
        return connection.getTextBeforeCursor(1000, 0)?.toString().orEmpty()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        aiSheet?.hide()
        clipboardSheet?.hide()
        super.onFinishInputView(finishingInput)
    }

    private fun toast(messageRes: Int) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
    }
}
