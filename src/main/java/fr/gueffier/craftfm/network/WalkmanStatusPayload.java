package fr.gueffier.craftfm.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Sent client → server when local playback starts or stops.
 * Uses RegistryFriendlyByteBuf (required for play-phase payloads in NeoForge 21.1.x).
 */
public record WalkmanStatusPayload(UUID playerUuid, boolean isPlaying) implements CustomPacketPayload {

    public static final Type<WalkmanStatusPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("craftfm", "walkman_status"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WalkmanStatusPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeUUID(pkt.playerUuid());
                        buf.writeBoolean(pkt.isPlaying());
                    },
                    buf -> new WalkmanStatusPayload(buf.readUUID(), buf.readBoolean())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
