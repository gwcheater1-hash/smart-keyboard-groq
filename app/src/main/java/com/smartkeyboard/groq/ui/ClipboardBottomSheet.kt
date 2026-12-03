package com.smartkeyboard.groq.ui

import android.content.Context
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.smartkeyboard.groq.R
import com.smartkeyboard.groq.clipboard.ClipboardHistoryAdapter
import com.smartkeyboard.groq.clipboard.ClipboardRepository

class ClipboardBottomSheet(
    private val root: View,
    private val context: Context,
    private val clipboard: ClipboardRepository,
    private val onPaste: (String) -> Unit
) {
    private val recycler: RecyclerView = root.findViewById(R.id.clipRecycler)
    private val currentView: TextView = root.findViewById(R.id.tvCurrentClip)
    private val pasteCurrent: Button = root.findViewById(R.id.btnPasteCurrent)
    private val adapter = ClipboardHistoryAdapter(
        mutableListOf(),
        onPaste = { text -> paste(text) },
        onCopy = { text -> copy(text) },
        onDelete = { text -> delete(text) }
    )

    init {
        recycler.layoutManager = LinearLayoutManager(context)
        recycler.adapter = adapter

        root.findViewById<ImageButton>(R.id.btnCloseClipboard).setOnClickListener { hide() }
        pasteCurrent.setOnClickListener {
            clipboard.currentClip()?.let { paste(it) }
        }
        root.findViewById<Button>(R.id.btnCopyCurrent).setOnClickListener {
            val text = clipboard.currentClip()
            if (text.isNullOrBlank()) {
                Toast.makeText(context, R.string.clipboard_nonempty_hint, Toast.LENGTH_SHORT).show()
            } else {
                copy(text)
            }
        }
        root.findViewById<Button>(R.id.btnDeleteCurrent).setOnClickListener {
            clipboard.clearSystem()
            refreshCurrent()
            Toast.makeText(context, R.string.clipboard_current_cleared, Toast.LENGTH_SHORT).show()
        }
        root.findViewById<Button>(R.id.btnClearClipboard).setOnClickListener {
            clipboard.clear()
            adapter.submit(clipboard.getHistory())
            refreshCurrent()
            Toast.makeText(context, R.string.clipboard_cleared, Toast.LENGTH_SHORT).show()
        }
    }

    fun show() {
        refreshCurrent()
        adapter.submit(clipboard.getHistory())
        root.visibility = View.VISIBLE
    }

    private fun refreshCurrent() {
        val current = clipboard.currentClip()
        currentView.text = current ?: context.getString(R.string.clipboard_empty_current)
        pasteCurrent.isEnabled = current != null
        root.findViewById<Button>(R.id.btnCopyCurrent).isEnabled = current != null
        root.findViewById<Button>(R.id.btnDeleteCurrent).isEnabled = current != null
    }

    fun hide() {
        root.visibility = View.GONE
    }

    fun isVisible(): Boolean = root.visibility == View.VISIBLE

    private fun paste(text: String) {
        onPaste(text)
        hide()
    }

    private fun copy(text: String) {
        clipboard.copyToSystem(text)
        Toast.makeText(context, R.string.clipboard_copied, Toast.LENGTH_SHORT).show()
    }

    private fun delete(text: String) {
        clipboard.remove(text)
        adapter.submit(clipboard.getHistory())
    }
}
