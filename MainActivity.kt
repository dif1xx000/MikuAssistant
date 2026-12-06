package com.mikuassistant.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.ArrayAdapter
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.mikuassistant.data.PrefsManager
import com.mikuassistant.databinding.ActivityMainBinding
import com.mikuassistant.service.MikuAccessibilityService
import com.mikuassistant.service.MikuOverlayService

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PrefsManager

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Toast.makeText(
                this,
                if (granted) "Микрофон разрешён" else "Без микрофона голосовой режим не будет работать",
                Toast.LENGTH_SHORT
            ).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = PrefsManager(this)

        setupDropdowns()
        loadPrefsIntoViews()
        wireButtons()
    }

    private fun setupDropdowns() {
        binding.spinnerProvider.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            listOf("Gemini (через OpenRouter)", "OpenAI-совместимый", "Anthropic Claude", "Свой endpoint")
        )
        binding.spinnerMode.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            listOf(getString(com.mikuassistant.R.string.mode_chat), getString(com.mikuassistant.R.string.mode_agent))
        )
        binding.spinnerPower.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            listOf("ЭКОНОМНЫЙ", "СБАЛАНСИРОВАННЫЙ", "МАКСИМАЛЬНАЯ ПРОИЗВОДИТЕЛЬНОСТЬ")
        )
    }

    private fun loadPrefsIntoViews() = with(binding) {
        val providerIdx = (spinnerProvider.adapter as ArrayAdapter<String>)
            .getPosition(prefs.provider).coerceAtLeast(0)
        spinnerProvider.setSelection(providerIdx)
        editEndpoint.setText(prefs.endpoint)
        editModel.setText(prefs.model)
        editApiKey.setText(prefs.apiKey)

        editPersona.setText(prefs.persona)
        editMemory.setText(prefs.memoryNote)

        spinnerMode.setSelection(if (prefs.mode == PrefsManager.Mode.AGENT_FULL_CONTROL) 1 else 0)
        checkSafeMode.isChecked = prefs.safeModeConfirmActions
        checkBlip.isChecked = prefs.blipSoundEnabled
        checkTts.isChecked = prefs.ttsEnabled
        seekBlipVolume.progress = prefs.blipVolumePercent
        seekTypeDelay.progress = prefs.typeDelayMs
    }

    private fun wireButtons() = with(binding) {
        btnSaveApi.setOnClickListener {
            prefs.provider = spinnerProvider.selectedItem.toString()
            prefs.endpoint = editEndpoint.text.toString().ifBlank { prefs.endpoint }
            prefs.model = editModel.text.toString().ifBlank { prefs.model }
            prefs.apiKey = editApiKey.text.toString()
            toast("API-настройки сохранены")
        }

        btnSaveCharacter.setOnClickListener {
            prefs.persona = editPersona.text.toString()
            prefs.memoryNote = editMemory.text.toString()
            toast("Характер и память сохранены")
        }

        btnClearHistory.setOnClickListener {
            prefs.clearHistory()
            toast("История диалога очищена")
        }

        spinnerMode.setOnItemSelectedListenerCompat { pos ->
            prefs.mode = if (pos == 1) PrefsManager.Mode.AGENT_FULL_CONTROL else PrefsManager.Mode.CHAT_ONLY
        }
        checkSafeMode.setOnCheckedChangeListener { _, v -> prefs.safeModeConfirmActions = v }
        checkBlip.setOnCheckedChangeListener { _, v -> prefs.blipSoundEnabled = v }
        checkTts.setOnCheckedChangeListener { _, v -> prefs.ttsEnabled = v }
        seekBlipVolume.setOnSeekBarChangeListener(onProgress { prefs.blipVolumePercent = it })
        seekTypeDelay.setOnSeekBarChangeListener(onProgress { prefs.typeDelayMs = it })

        btnOverlayPermission.setOnClickListener { requestOverlayPermission() }
        btnAccessibilityPermission.setOnClickListener { openAccessibilitySettings() }
        btnMicPermission.setOnClickListener {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }

        btnSummon.setOnClickListener {
            if (!Settings.canDrawOverlays(this@MainActivity)) {
                toast("Сначала разреши «поверх других окон»")
                requestOverlayPermission()
                return@setOnClickListener
            }
            startForegroundService(Intent(this@MainActivity, MikuOverlayService::class.java))
            toast("Мику появилась на экране ✨")
        }

        btnDismiss.setOnClickListener {
            stopService(Intent(this@MainActivity, MikuOverlayService::class.java))
            toast("Мику ушла отдыхать 🌙")
        }
    }

    private fun requestOverlayPermission() {
        if (Settings.canDrawOverlays(this)) {
            toast("Уже разрешено")
            return
        }
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun openAccessibilitySettings() {
        if (MikuAccessibilityService.isEnabled) {
            toast("Специальные возможности уже включены")
            return
        }
        // We can't grant this programmatically (by design, on every Android version) -
        // Android always requires the user to flip this on manually for safety.
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        toast("Найди «Miku Assistant» в списке и включи службу")
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun onProgress(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
            if (fromUser) onChange(progress)
        }
        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    }

    private fun android.widget.Spinner.setOnItemSelectedListenerCompat(onSelected: (Int) -> Unit) {
        onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long
            ) = onSelected(position)
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }
}
