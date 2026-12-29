package ru.sandevistan;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record MaxTacLandingPayload(int durationMs) implements CustomPayload {
    public static final Id<MaxTacLandingPayload> ID = new Id<>(Identifier.of("sandevistan", "maxtac_landing"));
    public static final PacketCodec<RegistryByteBuf, MaxTacLandingPayload> CODEC = PacketCodec.of(
        (value, buf) -> buf.writeVarInt(value.durationMs),
        buf -> new MaxTacLandingPayload(buf.readVarInt())
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
