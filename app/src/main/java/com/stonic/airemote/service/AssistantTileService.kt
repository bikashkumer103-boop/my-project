package com.stonic.airemote.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.stonic.airemote.data.StonicRepository

class AssistantTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val active = StonicRepository.getInstance(this).isCallActive.value
        qsTile?.apply {
            state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = if (active) "Stonic Listening" else "Stonic AI"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        VoiceAssistantService.toggleVoiceCall(this)
        val active = StonicRepository.getInstance(this).isCallActive.value
        qsTile?.apply {
            state = if (!active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }
}
