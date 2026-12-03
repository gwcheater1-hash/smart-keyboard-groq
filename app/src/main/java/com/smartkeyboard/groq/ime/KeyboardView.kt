package com.smartkeyboard.groq.ime

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.smartkeyboard.groq.R

class KeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    interface Listener {
        fun onText(text: String)
        fun onDelete()
        fun onEnter()
        fun onOpenAi()
        fun onOpenClipboard()
        fun onOpenSettings()
    }

    enum class Layer { LETTERS, NUMBERS, SYMBOLS }

    var listener: Listener? = null

    private val preview: TextView
    private val keyContainer: LinearLayout
    private var layer = Layer.LETTERS
    private var shift = false

    lateinit var aiSheetView: View
        private set
    lateinit var clipboardSheetView: View
        private set

    init {
        LayoutInflater.from(context).inflate(R.layout.keyboard_view, this, true)
        preview = findViewById(R.id.keyPreview)
        keyContainer = findViewById(R.id.keyContainer)

        findViewById<ImageButton>(R.id.toolbarAi).setOnClickListener { listener?.onOpenAi() }
        findViewById<ImageButton>(R.id.toolbarClipboard).setOnClickListener { listener?.onOpenClipboard() }
        findViewById<ImageButton>(R.id.toolbarSettings).setOnClickListener { listener?.onOpenSettings() }

        buildKeys()
        addSheets()
    }

    private fun addSheets() {
        aiSheetView = LayoutInflater.from(context)
            .inflate(R.layout.bottom_sheet_ai, this, false)
        aiSheetView.visibility = View.GONE
        addView(aiSheetView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        clipboardSheetView = LayoutInflater.from(context)
            .inflate(R.layout.bottom_sheet_clipboard, this, false)
        clipboardSheetView.visibility = View.GONE
        addView(clipboardSheetView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    private fun rowsFor(current: Layer): List<List<String>> = when (current) {
        Layer.LETTERS -> listOf(
            resources.getStringArray(R.array.qwerty_row1).toList(),
            resources.getStringArray(R.array.qwerty_row2).toList(),
            resources.getStringArray(R.array.qwerty_row3).toList()
        )
        Layer.NUMBERS -> listOf(
            resources.getStringArray(R.array.number_row1).toList(),
            resources.getStringArray(R.array.number_row2).toList(),
            resources.getStringArray(R.array.number_row3).toList()
        )
        Layer.SYMBOLS -> listOf(
            resources.getStringArray(R.array.symbol_row1).toList(),
            resources.getStringArray(R.array.symbol_row2).toList(),
            resources.getStringArray(R.array.symbol_row3).toList()
        )
    }

    private fun buildKeys() {
        keyContainer.removeAllViews()
        val rows = rowsFor(layer)

        addRow(rows[0], false)
        addRow(rows[1], true)

        val third = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        third.addView(makeKey(context.getString(R.string.key_shift), 1.2f, TOK_SHIFT))
        rows[2].forEach { third.addView(makeKey(displayLabel(it), 1f, it)) }
        third.addView(
            makeKey(
                context.getString(if (layer == Layer.LETTERS) R.string.key_numbers else R.string.key_letters),
                1.3f,
                TOK_MODE
            )
        )
        keyContainer.addView(third.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(KEY_HEIGHT)
            )
        })

        val last = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        last.addView(makeKey(context.getString(R.string.key_symbols), 1.2f, TOK_SYMBOLS))
        last.addView(makeKey(context.getString(R.string.key_comma), 1f, TOK_COMMA))
        last.addView(makeKey(context.getString(R.string.key_space), 4f, TOK_SPACE))
        last.addView(makeKey(context.getString(R.string.key_period), 1f, TOK_PERIOD))
        last.addView(makeKey(context.getString(R.string.key_enter), 1.4f, TOK_ENTER))
        keyContainer.addView(last.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(KEY_HEIGHT)
            )
        })

        preview.text = when (layer) {
            Layer.LETTERS -> context.getString(
                if (shift) R.string.preview_shift_on else R.string.preview_letters
            )
            Layer.NUMBERS -> context.getString(R.string.preview_numbers)
            Layer.SYMBOLS -> context.getString(R.string.preview_symbols)
        }
    }

    private fun addRow(chars: List<String>, withDelete: Boolean) {
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        chars.forEach { row.addView(makeKey(displayLabel(it), 1f, it)) }
        if (withDelete) {
            row.addView(makeKey(context.getString(R.string.key_delete), 1.4f, TOK_DELETE))
        }
        keyContainer.addView(row.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(KEY_HEIGHT)
            )
        })
    }

    private fun displayLabel(raw: String): String =
        if (shift && layer == Layer.LETTERS) raw.uppercase() else raw

    private fun makeKey(label: String, weight: Float, token: String): Button {
        val button = Button(context)
        button.text = label
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        button.setBackgroundResource(R.drawable.key_background)
        button.setTextColor(ContextCompat.getColor(context, R.color.key_text))
        button.isAllCaps = false
        button.stateListAnimator = null
        button.minHeight = 0
        button.minimumHeight = 0
        button.layoutParams = LinearLayout.LayoutParams(0, dp(KEY_HEIGHT), weight).apply {
            setMargins(dp(2), dp(3), dp(2), dp(3))
        }
        button.setOnClickListener { view ->
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            handleToken(token)
        }
        return button
    }

    private fun handleToken(token: String) {
        when (token) {
            TOK_SHIFT -> {
                shift = !shift
                buildKeys()
            }
            TOK_MODE -> {
                layer = if (layer == Layer.LETTERS) Layer.NUMBERS else Layer.LETTERS
                shift = false
                buildKeys()
            }
            TOK_SYMBOLS -> {
                layer = if (layer == Layer.SYMBOLS) Layer.LETTERS else Layer.SYMBOLS
                shift = false
                buildKeys()
            }
            TOK_DELETE -> listener?.onDelete()
            TOK_ENTER -> listener?.onEnter()
            TOK_SPACE -> listener?.onText(" ")
            TOK_COMMA -> listener?.onText(",")
            TOK_PERIOD -> listener?.onText(".")
            else -> {
                listener?.onText(displayLabel(token))
                if (shift) {
                    shift = false
                    buildKeys()
                }
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val KEY_HEIGHT = 46
        private const val TOK_SHIFT = "__shift__"
        private const val TOK_MODE = "__mode__"
        private const val TOK_SYMBOLS = "__symbols__"
        private const val TOK_DELETE = "__delete__"
        private const val TOK_ENTER = "__enter__"
        private const val TOK_SPACE = "__space__"
        private const val TOK_COMMA = "__comma__"
        private const val TOK_PERIOD = "__period__"
    }
}
