package com.smartkeyboard.groq.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.smartkeyboard.groq.util.AppPrefs

class ClipboardRepository(context: Context) {

    private val app = context.applicationContext
    private val manager = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    private val prefs = AppPrefs(app)
    private val gson = Gson()
    private val listType = object : TypeToken<MutableList<String>>() {}.type

    private var changeListener: ClipboardManager.OnPrimaryClipChangedListener? = null

    fun getHistory(): MutableList<String> = try {
        gson.fromJson<MutableList<String>>(prefs.clipboardJson, listType) ?: mutableListOf()
    } catch (t: Throwable) {
        mutableListOf()
    }

    fun currentClip(): String? = try {
        val clip = manager.primaryClip
        if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).text?.toString()?.takeIf { it.isNotBlank() }
        } else {
            null
        }
    } catch (t: Throwable) {
        null
    }

    fun save(text: String?) {
        if (!prefs.clipboardHistoryEnabled || text.isNullOrBlank()) return
        val list = getHistory()
        list.remove(text)
        list.add(0, text)
        while (list.size > MAX_ITEMS) list.removeAt(list.lastIndex)
        prefs.clipboardJson = gson.toJson(list)
    }

    fun copyToSystem(text: String) {
        runCatching {
            manager.setPrimaryClip(ClipData.newPlainText(CLIP_LABEL, text))
        }
        save(text)
    }

    fun remove(text: String) {
        val list = getHistory()
        list.remove(text)
        prefs.clipboardJson = gson.toJson(list)
    }

    fun clear() {
        prefs.clipboardJson = "[]"
    }

    fun clearSystem() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                manager.clearPrimaryClip()
            } else {
                manager.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        } catch (t: Throwable) {
            // ignore
        }
    }

    fun startListening(onChange: (String?) -> Unit) {
        if (changeListener != null) return
        val listener = ClipboardManager.OnPrimaryClipChangedListener {
            onChange(currentClip())
        }
        changeListener = listener
        runCatching { manager.addPrimaryClipChangedListener(listener) }
    }

    companion object {
        private const val MAX_ITEMS = 20
        private const val CLIP_LABEL = "Smart Keyboard Groq"
    }
}
