package ru.sandevistan;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SelectCharacterPayload(String lifepath, String traitsJoined) implements CustomPayload {
    public static final Id<SelectCharacterPayload> ID = new Id<>(Identifier.of("sandevistan", "select_character"));
    public static final PacketCodec<RegistryByteBuf, SelectCharacterPayload> CODEC = PacketCodec.of(
        (value, buf) -> {
            buf.writeString(value.lifepath);
            buf.writeString(value.traitsJoined);
        },
        buf -> new SelectCharacterPayload(buf.readString(), buf.readString())
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
