package com.smartkeyboard.groq.ui

import android.content.Context
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import com.smartkeyboard.groq.R
import com.smartkeyboard.groq.ai.AiViewModel
import com.smartkeyboard.groq.ai.GroqRepository
import com.smartkeyboard.groq.ai.Message
import com.smartkeyboard.groq.ai.errorResId
import com.smartkeyboard.groq.clipboard.ClipboardRepository
import com.smartkeyboard.groq.util.SecurePrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AiBottomSheet(
    private val root: View,
    private val context: Context,
    private val onInsert: (String) -> Unit
) {
    private val securePrefs = SecurePrefs(context.applicationContext)
    private val repository = GroqRepository(securePrefs)
    private val clipboard = ClipboardRepository(context.applicationContext)
    private val viewModel = AiViewModel()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val resultView: TextView = root.findViewById(R.id.tvResult)
    private val progress: ProgressBar = root.findViewById(R.id.progressAi)
    private val languageSpinner: Spinner = root.findViewById(R.id.spinnerLanguage)
    private val styleSpinner: Spinner = root.findViewById(R.id.spinnerStyle)
    private val promptEdit: EditText = root.findViewById(R.id.editPrompt)

    private var currentText = ""
    private var lastErrorCode: String? = null

    init {
        languageSpinner.adapter = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            context.resources.getStringArray(R.array.translate_languages)
        )
        styleSpinner.adapter = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            context.resources.getStringArray(R.array.rewrite_styles)
        )

        root.findViewById<ImageButton>(R.id.btnCloseAi).setOnClickListener { hide() }
        root.findViewById<Button>(R.id.btnCancelAi).setOnClickListener { hide() }
        root.findViewById<Button>(R.id.btnAiFix).setOnClickListener {
            runAction(Action.FIX)
        }
        root.findViewById<Button>(R.id.btnAiTranslate).setOnClickListener {
            runAction(Action.TRANSLATE)
        }
        root.findViewById<Button>(R.id.btnAiSummarize).setOnClickListener {
            runAction(Action.SUMMARIZE)
        }
        root.findViewById<Button>(R.id.btnAiRewrite).setOnClickListener {
            runAction(Action.REWRITE)
        }
        root.findViewById<Button>(R.id.btnAiAsk).setOnClickListener {
            runAction(Action.ASK)
        }
        root.findViewById<Button>(R.id.btnInsertAi).setOnClickListener {
            val text = viewModel.state.value.text.trim()
            if (text.isEmpty()) {
                toast(R.string.ai_no_result)
            } else {
                onInsert(text)
                hide()
            }
        }
        root.findViewById<Button>(R.id.btnCopyAi).setOnClickListener {
            val text = viewModel.state.value.text.trim()
            if (text.isEmpty()) {
                toast(R.string.ai_no_result)
            } else {
                clipboard.copyToSystem(text)
                toast(R.string.ai_copied)
            }
        }

        scope.launch {
            viewModel.state.collect { render(it) }
        }
    }

    fun show(contextText: String) {
        currentText = contextText
        lastErrorCode = null
        resultView.text = ""
        progress.isVisible = false
        root.visibility = View.VISIBLE
    }

    fun hide() {
        viewModel.cancel()
        root.visibility = View.GONE
    }

    fun isVisible(): Boolean = root.isVisible

    private fun runAction(action: Action) {
        if (securePrefs.apiKey.isBlank()) {
            toast(R.string.ai_no_key)
            return
        }
        val language = languageSpinner.selectedItem?.toString().orEmpty()
        val style = styleSpinner.selectedItem?.toString().orEmpty()
        val userText = if (action == Action.ASK) {
            promptEdit.text.toString().trim()
        } else {
            currentText.trim()
        }
        if (userText.isEmpty()) {
            toast(R.string.ai_empty_input)
            return
        }

        val systemPrompt = when (action) {
            Action.FIX -> context.getString(R.string.prompt_fix)
            Action.TRANSLATE -> context.getString(R.string.prompt_translate, language)
            Action.SUMMARIZE -> context.getString(R.string.prompt_summarize)
            Action.REWRITE -> context.getString(R.string.prompt_rewrite, style)
            Action.ASK -> context.getString(R.string.prompt_ask)
        }
        resultView.text = ""
        lastErrorCode = null
        viewModel.run(repository, listOf(Message("system", systemPrompt), Message("user", userText)))
    }

    private fun render(state: com.smartkeyboard.groq.ai.AiUiState) {
        resultView.text = state.text
        progress.isVisible = state.loading
        val code = state.errorCode
        if (code != null && code != lastErrorCode) {
            toast(errorResId(code))
        }
        lastErrorCode = code
    }

    private fun toast(messageRes: Int) {
        Toast.makeText(context, messageRes, Toast.LENGTH_SHORT).show()
    }

    private enum class Action { FIX, TRANSLATE, SUMMARIZE, REWRITE, ASK }
}
