package com.stonic.airemote

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.stonic.airemote.data.StonicRepository
import com.stonic.airemote.remote.PcRemoteClient
import com.stonic.airemote.service.VoiceAssistantService
import com.stonic.airemote.ui.screens.DashboardScreen
import com.stonic.airemote.ui.theme.StonicTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var repository: StonicRepository
    private val pcClient = PcRemoteClient()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            hasPermission(Manifest.permission.RECORD_AUDIO)
        if (micGranted && repository.settings.value.backgroundServiceEnabled) {
            VoiceAssistantService.ensureRunning(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = StonicRepository.getInstance(this)

        requestMissingPermissions()
        if (repository.settings.value.backgroundServiceEnabled) {
            VoiceAssistantService.ensureRunning(this)
        }

        setContent {
            StonicTheme {
                DashboardScreen(
                    repository = repository,
                    onCallButtonClick = {
                        if (!hasPermission(Manifest.permission.RECORD_AUDIO)) {
                            requestMissingPermissions()
                        } else {
                            VoiceAssistantService.toggleVoiceCall(this)
                        }
                    },
                    onToggleBackgroundService = { enable ->
                        val updated = repository.settings.value.copy(backgroundServiceEnabled = enable)
                        repository.updateSettings(updated)
                        if (enable) {
                            VoiceAssistantService.ensureRunning(this)
                        } else {
                            VoiceAssistantService.stopService(this)
                        }
                    },
                    onSubmitTextCommand = { query ->
                        VoiceAssistantService.submitTextCommand(this, query)
                    },
                    onPingPc = { url ->
                        lifecycleScope.launch {
                            val status = pcClient.checkStatus(
                                url,
                                repository.settings.value.pcDisplayName
                            )
                            repository.updatePcStatus(status)
                        }
                    },
                    onRequestPermissions = { requestMissingPermissions() }
                )
            }
        }
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestMissingPermissions() {
        val needed = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.SEND_SMS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.filterNot { hasPermission(it) }

        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }
}
