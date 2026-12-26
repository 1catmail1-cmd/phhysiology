package com.physiology.network;

import com.physiology.PhysiologyMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PoopActionPayload() implements CustomPacketPayload {
    public static final PoopActionPayload INSTANCE = new PoopActionPayload();
    public static final Type<PoopActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PhysiologyMod.MOD_ID, "poop_action"));
    public static final StreamCodec<FriendlyByteBuf, PoopActionPayload> CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
