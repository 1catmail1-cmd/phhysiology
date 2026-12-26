package com.physiology.network;

import com.physiology.PhysiologyMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record IntercomMoistureSyncPayload(BlockPos pos, float moisture) implements CustomPacketPayload {
    public static final Type<IntercomMoistureSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PhysiologyMod.MOD_ID, "intercom_moisture_sync"));
    public static final StreamCodec<FriendlyByteBuf, IntercomMoistureSyncPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, IntercomMoistureSyncPayload::pos,
            ByteBufCodecs.FLOAT, IntercomMoistureSyncPayload::moisture,
            IntercomMoistureSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
