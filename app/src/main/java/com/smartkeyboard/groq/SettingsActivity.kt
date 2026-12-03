package com.smartkeyboard.groq

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import com.smartkeyboard.groq.ai.GroqRepository
import com.smartkeyboard.groq.ai.errorResId
import com.smartkeyboard.groq.util.AppPrefs
import com.smartkeyboard.groq.util.SecurePrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity(), CoroutineScope by MainScope() {

    private lateinit var securePrefs: SecurePrefs
    private lateinit var appPrefs: AppPrefs
    private lateinit var repository: GroqRepository

    private lateinit var apiKeyEdit: EditText
    private lateinit var modelSpinner: Spinner
    private lateinit var aiSwitch: SwitchCompat
    private lateinit var clipboardSwitch: SwitchCompat
    private lateinit var testButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        securePrefs = SecurePrefs(this)
        appPrefs = AppPrefs(this)
        repository = GroqRepository(securePrefs)

        apiKeyEdit = findViewById(R.id.editApiKey)
        modelSpinner = findViewById(R.id.spinnerModel)
        aiSwitch = findViewById(R.id.switchAi)
        clipboardSwitch = findViewById(R.id.switchClipboard)
        testButton = findViewById(R.id.btnTestConnection)

        apiKeyEdit.setText(securePrefs.apiKey)
        val models = resources.getStringArray(R.array.groq_models)
        modelSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, models)
        val index = models.indexOf(securePrefs.model)
        modelSpinner.setSelection(if (index >= 0) index else 0)

        aiSwitch.isChecked = appPrefs.aiEnabled
        clipboardSwitch.isChecked = appPrefs.clipboardHistoryEnabled

        findViewById<ImageButton>(R.id.btnToggleKey).setOnClickListener { toggleKeyVisibility() }

        findViewById<Button>(R.id.btnSaveSettings).setOnClickListener {
            if (apiKeyEdit.text.toString().trim().isNotBlank()) {
                securePrefs.apiKey = apiKeyEdit.text.toString().trim()
            }
            securePrefs.model = modelSpinner.selectedItem.toString()
            appPrefs.aiEnabled = aiSwitch.isChecked
            appPrefs.clipboardHistoryEnabled = clipboardSwitch.isChecked
            Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show()
        }

        testButton.setOnClickListener { testConnection() }

        findViewById<Button>(R.id.btnImeSettings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }
        findViewById<TextView>(R.id.tvVersion).text = getString(R.string.version_format, version)
    }

    private fun toggleKeyVisibility() {
        val variation = apiKeyEdit.inputType and InputType.TYPE_MASK_VARIATION
        val isPassword = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
        apiKeyEdit.inputType = if (isPassword) {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        } else {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        apiKeyEdit.setSelection(apiKeyEdit.text?.length ?: 0)
    }

    private fun testConnection() {
        val typed = apiKeyEdit.text.toString().trim()
        if (typed.isNotBlank()) securePrefs.apiKey = typed
        if (securePrefs.apiKey.isBlank()) {
            toast(R.string.error_no_key)
            return
        }
        testButton.isEnabled = false
        launch {
            val result = repository.testConnection()
            testButton.isEnabled = true
            result.onSuccess { toast(R.string.test_ok) }
            result.onFailure { error ->
                val code = (error as? GroqRepository.ApiException)?.code
                    ?: GroqRepository.ERR_UNKNOWN
                toast(errorResId(code))
            }
        }
    }

    private fun toast(resId: Int) {
        Toast.makeText(this, resId, Toast.LENGTH_SHORT).show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    override fun onDestroy() {
        cancel()
        super.onDestroy()
    }
}
