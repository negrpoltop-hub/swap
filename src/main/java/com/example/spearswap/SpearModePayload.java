package com.example.spearswap;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SpearModePayload(boolean active) implements CustomPacketPayload {
    public static final Type<SpearModePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("spearswap", "mode"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpearModePayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, SpearModePayload::active, SpearModePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
