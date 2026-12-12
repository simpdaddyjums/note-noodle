package com.notenoodle.app.platform

import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

/**
 * Auto mode on the lock screen and in Control Center, the way a music app shows there: the title,
 * and a play/pause button. iOS has no "end" button there; the session is ended in the app.
 */
actual object SessionControls {
    private var toggle: (() -> Unit)? = null
    private var paused = false
    private var targets = emptyList<Any>()

    actual fun show(title: String, detail: String, paused: Boolean, onPauseToggle: () -> Unit, onEnd: () -> Unit) {
        this.paused = paused
        toggle = onPauseToggle
        if (targets.isEmpty()) {
            val cc = MPRemoteCommandCenter.sharedCommandCenter()
            targets = listOf(
                cc.playCommand.addTargetWithHandler { if (this.paused) toggle?.invoke(); MPRemoteCommandHandlerStatusSuccess },
                cc.pauseCommand.addTargetWithHandler { if (!this.paused) toggle?.invoke(); MPRemoteCommandHandlerStatusSuccess },
                cc.togglePlayPauseCommand.addTargetWithHandler { toggle?.invoke(); MPRemoteCommandHandlerStatusSuccess },
            )
        }
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = mapOf<Any?, Any?>(
            MPMediaItemPropertyTitle to title,
            MPMediaItemPropertyArtist to detail,
            MPNowPlayingInfoPropertyPlaybackRate to if (paused) 0.0 else 1.0,
        )
    }

    actual fun hide() {
        toggle = null
        val cc = MPRemoteCommandCenter.sharedCommandCenter()
        cc.playCommand.removeTarget(null)
        cc.pauseCommand.removeTarget(null)
        cc.togglePlayPauseCommand.removeTarget(null)
        targets = emptyList()
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
    }
}
