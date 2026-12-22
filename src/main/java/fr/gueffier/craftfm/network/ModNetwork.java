package fr.gueffier.craftfm.network;

import fr.gueffier.craftfm.CraftFM;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = CraftFM.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ModNetwork {

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(CraftFM.MODID).optional();

        // Client → Server: notify server that playback started/stopped
        registrar.playToServer(
                WalkmanStatusPayload.TYPE,
                WalkmanStatusPayload.STREAM_CODEC,
                (payload, context) -> CraftFM.LOGGER.debug(
                        "[CraftFM] Player {} playback active: {}", payload.playerUuid(), payload.isPlaying())
        );

        // Server → Client: broadcast "now playing" to nearby players
        registrar.playToClient(
                NowPlayingPayload.TYPE,
                NowPlayingPayload.STREAM_CODEC,
                (payload, context) -> CraftFM.LOGGER.debug(
                        "[CraftFM] NowPlaying from {}: {} - {}", payload.playerUuid(), payload.artist(), payload.trackTitle())
        );
    }
}
