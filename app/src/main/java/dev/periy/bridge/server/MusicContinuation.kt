package dev.periy.bridge.server

import android.content.Context
import dev.periy.bridge.container
import dev.periy.bridge.service.BridgeService
import kotlinx.serialization.Serializable

@Serializable
data class MusicDestination(val id: String, val name: String, val kind: String = "computer")

@Serializable
data class MusicDestinations(val phoneName: String, val devices: List<MusicDestination>, val serverRunning: Boolean)

/** Reuses paired web players and helpers; this does not create a new pairing. */
object MusicContinuation {
    fun destinations(ctx: Context, except: String? = null): MusicDestinations {
        val registry = ctx.container.devices
        val all = registry.devices.value
        val sender = all.firstOrNull { it.id == except }
        val live = registry.live.value
        val helpers = Control.online()
        val devices = all.filter { d ->
            !d.name.startsWith(PHONE_PREFIX) && ((live[d.id] ?: 0) > 0 || d.id in helpers) &&
                (sender == null || !sameMachine(d, sender, all))
        }.sortedWith(compareBy<PairedDevice> { it.name.startsWith(HELPER_PREFIX) }.thenByDescending { it.lastSeenAt })
            .distinctBy { machineOf(it, all) ?: it.id }
            .map { MusicDestination(it.id, shownName(it, all), if (it.name.endsWith(" on Android")) "phone" else "computer") }
        return MusicDestinations(ctx.container.peers.deviceName(), devices, BridgeService.running.value)
    }

    fun aliases(ctx: Context, deviceId: String): Set<String> {
        val all = ctx.container.devices.devices.value
        val device = all.firstOrNull { it.id == deviceId } ?: return setOf(deviceId)
        return all.filter { sameMachine(it, device, all) }.map { it.id }.toSet() + deviceId
    }

    fun offer(ctx: Context, request: MusicHandoff, source: String? = null): Pair<MusicHandoff, MusicDestination> {
        require(BridgeService.running.value) { "Turn on Localhost 8787 from Home first" }
        require(request.ids.isNotEmpty() && request.ids.size <= 10000 && request.index in request.ids.indices) { "Choose an available music queue" }
        val destination = destinations(ctx, source).devices.firstOrNull { it.id == request.target }
            ?: throw IllegalArgumentException("That device is offline. Open its paired web player and refresh.")
        val tracks = ctx.container.music.tracks().associateBy { it.id }
        require(request.ids.all { it in tracks }) { "Some songs are no longer available on the phone" }
        val from = source?.let { id -> ctx.container.devices.get(id)?.let { shownName(it, ctx.container.devices.devices.value) } }
            ?: ctx.container.peers.deviceName()
        val duration = tracks.getValue(request.ids[request.index]).durationMs
        val offer = Handoff.offerMusic(request.ids, request.index, request.posMs.coerceIn(0, duration.coerceAtLeast(0)),
            from, destination.id, source, request.playing, aliases(ctx, destination.id))
        return offer to destination
    }
}
