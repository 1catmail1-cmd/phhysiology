package com.physiology;

import com.physiology.compat.IntercomCompat;
import com.physiology.config.PhysiologyConfig;
import com.physiology.network.IntercomMoistureSyncPayload;
import com.physiology.network.NeedsSyncPayload;
import com.physiology.network.PeeStatePayload;
import com.physiology.network.PoopActionPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PhysiologyMod implements ModInitializer {
    public static final String MOD_ID = "physiology";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static PhysiologyConfig CONFIG;

    @Override
    public void onInitialize() {
        CONFIG = PhysiologyConfig.load();
        ModContent.register();

        // Register network payloads
        PayloadTypeRegistry.playC2S().register(PeeStatePayload.TYPE, PeeStatePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PoopActionPayload.TYPE, PoopActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(NeedsSyncPayload.TYPE, NeedsSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(IntercomMoistureSyncPayload.TYPE, IntercomMoistureSyncPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(PeeStatePayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayer player = context.player();
                PlayerNeeds needs = PlayerNeeds.get(player.getUUID());
                boolean next = payload.peeing() && needs.bladder > 0.0f;
                if (needs.isPeeing != next) {
                    needs.isPeeing = next;
                    needs.dirtySync = true;
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(PoopActionPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> handlePoopOutside(context.player()));
        });

        ServerLifecycleEvents.SERVER_STARTED.register(PhysiologyStorage::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(PhysiologyStorage::save);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            PlayerNeeds needs = PlayerNeeds.get(player.getUUID());
            needs.isPeeing = false;
            needs.dirtySync = true;
            ServerPlayNetworking.send(player, new NeedsSyncPayload(needs.bladder, needs.bowel, false));
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            PlayerNeeds needs = PlayerNeeds.get(handler.getPlayer().getUUID());
            needs.isPeeing = false;
            PhysiologyStorage.save(server);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() > 0 && server.getTickCount() % 1200 == 0) {
                PhysiologyStorage.save(server);
            }
            boolean secondTick = server.getTickCount() % 20 == 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (secondTick) {
                    tickNeedsPerSecond(player);
                }
                tickStream(player);
                PlayerNeeds needs = PlayerNeeds.get(player.getUUID());
                if (needs.dirtySync || secondTick) {
                    ServerPlayNetworking.send(player, new NeedsSyncPayload(needs.bladder, needs.bowel, needs.isPeeing));
                    needs.dirtySync = false;
                }
            }
        });

        // Right-click a wet Intercom panel with a sponge or toilet paper/paper to dry & repair it
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClientSide()) return InteractionResult.PASS;
            BlockPos pos = hitResult.getBlockPos();
            BlockState state = world.getBlockState(pos);
            if (!CONFIG.intercomShortCircuit || !IntercomCompat.isIntercomPanel(state)) {
                return InteractionResult.PASS;
            }
            ItemStack held = player.getItemInHand(hand);
            boolean isSponge = held.is(Items.SPONGE);
            boolean isPaper = held.is(ModContent.TOILET_PAPER) || held.is(Items.PAPER);
            if (!isSponge && !isPaper) {
                return InteractionResult.PASS;
            }
            float moisture = IntercomCompat.getMoisture(pos);
            if (moisture <= 0.0f) {
                player.displayClientMessage(Component.translatable("msg.physiology.intercom_already_dry"), true);
                return InteractionResult.SUCCESS;
            }
            ServerLevel serverLevel = (ServerLevel) world;
            if (isSponge) {
                IntercomCompat.dryPanel(serverLevel, pos);
                serverLevel.playSound(null, pos, SoundEvents.SPONGE_ABSORB, SoundSource.BLOCKS, 0.9f, 1.1f);
                player.displayClientMessage(Component.translatable("msg.physiology.intercom_dried"), true);
            } else {
                float remaining = IntercomCompat.reduceMoisture(serverLevel, pos, 35.0f);
                if (!player.isCreative()) {
                    held.shrink(1);
                }
                serverLevel.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7f, 1.2f);
                serverLevel.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.12, 0.12, 0.12, 0.01);
                if (remaining <= 0.0f) {
                    player.displayClientMessage(Component.translatable("msg.physiology.intercom_dried"), true);
                } else {
                    player.displayClientMessage(Component.translatable("msg.physiology.intercom_wiped", Math.round(remaining)), true);
                }
            }
            return InteractionResult.SUCCESS;
        });


        // Right-click a crop/plant with Poop Pile item to fertilize it like bone meal
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!CONFIG.poopPileFertilizer) return InteractionResult.PASS;
            ItemStack held = player.getItemInHand(hand);
            if (!held.is(ModContent.POOP_PILE_ITEM)) return InteractionResult.PASS;

            BlockPos pos = hitResult.getBlockPos();
            BlockState state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof BonemealableBlock growable)) {
                return InteractionResult.PASS;
            }
            if (world.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            ServerLevel serverLevel = (ServerLevel) world;
            if (!growable.isValidBonemealTarget(serverLevel, pos, state)) {
                return InteractionResult.PASS;
            }
            if (growable.isBonemealSuccess(serverLevel, serverLevel.random, pos, state)) {
                growable.performBonemeal(serverLevel, serverLevel.random, pos, state);
            }
            if (!player.isCreative()) {
                held.shrink(1);
            }
            serverLevel.playSound(null, pos, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 0.8f, 1.0f);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5,
                    8, 0.3, 0.25, 0.3, 0.02);
            player.displayClientMessage(Component.translatable("msg.physiology.fertilized"), true);
            return InteractionResult.SUCCESS;
        });

        LOGGER.info("Physiology 0.9.0 initialized");
    }

    private void tickNeedsPerSecond(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) return;
        PlayerNeeds needs = PlayerNeeds.get(player.getUUID());
        needs.addBladder(CONFIG.bladderGainPerSecond);
        needs.addBowel(CONFIG.bowelGainPerSecond);

        if (needs.bladder >= 95.0f || needs.bowel >= 90.0f) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, false));
        }
        if (needs.bowel >= 100.0f) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false));
        }
    }

    private void handlePoopOutside(ServerPlayer player) {
        PlayerNeeds needs = PlayerNeeds.get(player.getUUID());
        if (needs.bowel < 15.0f) {
            player.displayClientMessage(Component.translatable("msg.physiology.need_lower"), true);
            return;
        }
        needs.addBowel(-100.0f);
        consumeToiletPaperOrDebuff(player);
        ServerLevel level = player.serverLevel();
        BlockPos below = player.blockPosition();
        if (CONFIG.spawnPoopPileOutside && level.isEmptyBlock(below)) {
            level.setBlockAndUpdate(below, ModContent.POOP_PILE.defaultBlockState());
        }
        level.playSound(null, below, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.6f, 0.7f);
    }

    public static void consumeToiletPaperOrDebuff(Player player) {
        if (!CONFIG.requireToiletPaper) return;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModContent.TOILET_PAPER)) {
                stack.shrink(1);
                return;
            }
        }
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false));
        player.displayClientMessage(Component.translatable("msg.physiology.dirty"), true);
    }

    private void tickStream(ServerPlayer player) {
        PlayerNeeds needs = PlayerNeeds.get(player.getUUID());
        if (!needs.isPeeing || needs.bladder <= 0.0f) {
            if (needs.isPeeing) {
                needs.isPeeing = false;
                needs.dirtySync = true;
            }
            return;
        }
        needs.addBladder(-CONFIG.peeDrainPerTick);

        ServerLevel level = player.serverLevel();
        Vec3 start = player.getEyePosition().add(0, -0.7, 0);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = start.add(look.scale(3.5));

        BlockHitResult hit = level.clip(new ClipContext(
                start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 hitPos = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : end;

        for (int i = 1; i <= 6; i++) {
            double t = i / 6.0;
            Vec3 p = start.lerp(hitPos, t).add(0, -0.18 * t * (1.0 - t) * 2.0, 0);
            level.sendParticles(ParticleTypes.DRIPPING_HONEY, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }

        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);

            if (CONFIG.extinguishFire) {
                if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
                    level.removeBlock(pos, false);
                    level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.2f);
                    level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 5, 0.15, 0.1, 0.15, 0.02);
                } else if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) {
                    level.setBlockAndUpdate(pos, state.setValue(CampfireBlock.LIT, false));
                    level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 1.0f);
                }
            }

            if (CONFIG.intercomShortCircuit && IntercomCompat.isIntercomPanel(state)) {
                IntercomCompat.applyMoisture(level, pos, CONFIG.intercomMoisturePerTick);
            }
        }
    }
}
