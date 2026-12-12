package com.stonic.airemote.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.stonic.airemote.data.StonicRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val settings = StonicRepository.getInstance(context).settings.value
            if (settings.autoStartOnBoot && settings.backgroundServiceEnabled) {
                VoiceAssistantService.ensureRunning(context)
            }
        }
    }
}
