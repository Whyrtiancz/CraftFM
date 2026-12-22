package fr.gueffier.craftfm.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Sent server → nearby clients to share "now playing" info (optional social feature).
 * Uses RegistryFriendlyByteBuf (required for play-phase payloads in NeoForge 21.1.x).
 */
public record NowPlayingPayload(UUID playerUuid, String trackTitle, String artist) implements CustomPacketPayload {

    public static final Type<NowPlayingPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("craftfm", "now_playing"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NowPlayingPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeUUID(pkt.playerUuid());
                        buf.writeUtf(pkt.trackTitle());
                        buf.writeUtf(pkt.artist());
                    },
                    buf -> new NowPlayingPayload(buf.readUUID(), buf.readUtf(), buf.readUtf())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
