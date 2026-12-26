package com.physiology.network;

import com.physiology.PhysiologyMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PeeStatePayload(boolean peeing) implements CustomPacketPayload {
    public static final Type<PeeStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PhysiologyMod.MOD_ID, "pee_state"));
    public static final StreamCodec<FriendlyByteBuf, PeeStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, PeeStatePayload::peeing,
            PeeStatePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
