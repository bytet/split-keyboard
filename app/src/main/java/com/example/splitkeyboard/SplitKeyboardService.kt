package com.example.splitkeyboard // Replace with your actual package name

import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

class SplitKeyboardService : InputMethodService() {

    private lateinit var tvTextMirror: TextView
    private lateinit var mirrorScroll: HorizontalScrollView
    private lateinit var suggestionsBar: LinearLayout
    private var isShifted = false

    // Lightweight starter dictionary for autocomplete
    private val dictionary = listOf(
        "the", "that", "this", "there", "their", "they", "them", "then", "time",
        "android", "app", "about", "after", "again", "always", "and", "are",
        "because", "before", "being", "better", "build", "but", "by",
        "can", "could", "create", "current", "custom",
        "document", "doing", "done", "down",
        "edit", "editing", "example", "from", "good", "great",
        "have", "hello", "help", "here", "how",
        "just", "keyboard", "know", "like", "line", "make", "mirror", "more",
        "need", "new", "next", "not", "now", "only", "other", "our", "out",
        "people", "please", "project", "really", "right",
        "said", "same", "should", "split", "start", "suggestion", "system",
        "text", "thank", "thanks", "thing", "think", "today", "type", "typing",
        "update", "use", "using", "very", "want", "well", "what", "when",
        "where", "which", "will", "with", "word", "work", "would", "you", "your"
    )

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)

        tvTextMirror = view.findViewById(R.id.tvTextMirror)
        mirrorScroll = view.findViewById(R.id.mirrorScroll)
        suggestionsBar = view.findViewById(R.id.suggestionsBar)

        populateRow(view.findViewById(R.id.row1), listOf("q","w","e","r","t","y","u","i","o","p"))
        populateRow(view.findViewById(R.id.row2), listOf("a","s","d","f","g","h","j","k","l"))
        populateRow(view.findViewById(R.id.row3), listOf("⇧","z","x","c","v","b","n","m","⌫"))
        populateBottomRow(view.findViewById(R.id.row4))

        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        updateMirrorAndSuggestions()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        updateMirrorAndSuggestions()
    }

    private fun populateRow(container: LinearLayout, keys: List<String>) {
        container.removeAllViews()
        for (key in keys) {
            val btn = createKeyButton(key, 1f)
            btn.setOnClickListener { handleKeyPress(key) }
            container.addView(btn)
        }
    }

    private fun populateBottomRow(container: LinearLayout) {
        container.removeAllViews()
        val commaBtn = createKeyButton(",", 1f).apply {
            setOnClickListener { handleKeyPress(",") }
        }
        val spaceBtn = createKeyButton("SPACE", 4.5f).apply {
            setOnClickListener { handleKeyPress(" ") }
        }
        val periodBtn = createKeyButton(".", 1f).apply {
            setOnClickListener { handleKeyPress(".") }
        }
        val enterBtn = createKeyButton("↵", 1.5f).apply {
            setOnClickListener { handleKeyPress("\n") }
        }

        container.addView(commaBtn)
        container.addView(spaceBtn)
        container.addView(periodBtn)
        container.addView(enterBtn)
    }

    private fun createKeyButton(label: String, weight: Float): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF333333.toInt())
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                weight
            ).apply {
                setMargins(3, 3, 3, 3)
            }
            setPadding(0, 0, 0, 0)
        }
    }

    private fun handleKeyPress(key: String) {
        val ic = currentInputConnection ?: return
        when (key) {
            "⌫" -> ic.deleteSurroundingText(1, 0)
            "⇧" -> isShifted = !isShifted
            "\n" -> ic.commitText("\n", 1)
            else -> {
                val output = if (isShifted && key.length == 1 && key[0].isLetter()) {
                    isShifted = false
                    key.uppercase()
                } else {
                    key
                }
                ic.commitText(output, 1)
            }
        }
        updateMirrorAndSuggestions()
    }

    private fun updateMirrorAndSuggestions() {
        val ic = currentInputConnection ?: return
        // Grab up to 80 characters before the cursor and 20 after to mirror the active line
        val before = ic.getTextBeforeCursor(80, 0)?.toString() ?: ""
        val after = ic.getTextAfterCursor(20, 0)?.toString() ?: ""

        val displayText = if (before.isEmpty() && after.isEmpty()) {
            "Start typing..."
        } else {
            "$before|$after"
        }

        tvTextMirror.text = displayText
        mirrorScroll.post { mirrorScroll.fullScroll(View.FOCUS_RIGHT) }

        // Extract current partial word for suggestions
        val currentWord = before.takeLastWhile { it.isLetter() }.lowercase()
        updateSuggestions(currentWord)
    }

    private fun updateSuggestions(prefix: String) {
        suggestionsBar.removeAllViews()
        val matches = if (prefix.isEmpty()) {
            listOf("the", "and", "I")
        } else {
            dictionary.filter { it.startsWith(prefix) && it != prefix }.take(3)
        }

        for (word in matches) {
            val tv = TextView(this).apply {
                text = word
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(0xFFFFFFFF.toInt())
                setBackgroundColor(0xFF2B2B2B.toInt())
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                ).apply {
                    setMargins(4, 0, 4, 0)
                }
                setOnClickListener {
                    replaceCurrentWord(prefix, word)
                }
            }
            suggestionsBar.addView(tv)
        }
    }

    private fun replaceCurrentWord(prefix: String, replacement: String) {
        val ic = currentInputConnection ?: return
        if (prefix.isNotEmpty()) {
            ic.deleteSurroundingText(prefix.length, 0)
        }
        ic.commitText("$replacement ", 1)
        updateMirrorAndSuggestions()
    }
}
