package com.siyu.musique.player

import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player

/**
 * The player the media session sees: the shared ExoPlayer with
 * skip-to-next and skip-to-previous advertised on top of its
 * real commands, routed to the ViewModel through
 * [PlaybackControlsRegistry].
 *
 * The player holds one item at a time and the queue lives in
 * the ViewModel, so the player's own available commands never
 * include skipping. Media3 derives the system session's
 * advertised actions from those commands, so without this
 * wrapper the system never forwards headset and Bluetooth
 * next/previous gestures (earbud double and triple taps) to
 * the app, while play/pause works because it is always
 * advertised. Granting the commands in the session callback's
 * onConnect does not cover this: that grant only reaches
 * controllers that bind through MediaController, and headset
 * gestures arrive through the system session instead.
 *
 * Everything else delegates untouched. With no live ViewModel
 * the skip calls fall through to the player, so the loaded
 * item still answers the notification.
 *
 * Android layer glue around Media3 types: statically reviewed
 * and full-compiled, like the service that owns it.
 */
class QueueForwardingPlayer(player: Player) : ForwardingPlayer(player) {

    override fun getAvailableCommands(): Player.Commands =
        Player.Commands.Builder()
            .addAll(super.getAvailableCommands())
            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            .build()

    override fun seekToNextMediaItem() {
        val handler = PlaybackControlsRegistry.handler
        if (handler != null) handler.onNextRequested() else super.seekToNextMediaItem()
    }

    override fun seekToPreviousMediaItem() {
        val handler = PlaybackControlsRegistry.handler
        if (handler != null) handler.onPreviousRequested() else super.seekToPreviousMediaItem()
    }
}
