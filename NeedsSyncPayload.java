package com.physiology.network;

import com.physiology.PhysiologyMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record NeedsSyncPayload(float bladder, float bowel, boolean peeing) implements CustomPacketPayload {
    public static final Type<NeedsSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PhysiologyMod.MOD_ID, "needs_sync"));
    public static final StreamCodec<FriendlyByteBuf, NeedsSyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, NeedsSyncPayload::bladder,
            ByteBufCodecs.FLOAT, NeedsSyncPayload::bowel,
            ByteBufCodecs.BOOL, NeedsSyncPayload::peeing,
            NeedsSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
