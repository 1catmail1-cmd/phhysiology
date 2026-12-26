package com.physiology.block;

import com.physiology.PhysiologyMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PoopPileBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 3.75, 11.0);

    public PoopPileBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!PhysiologyMod.CONFIG.poopPileFertilizer) return;
        // Fertilize a random adjacent/nearby crop or bonemealable block in a 3x3 area
        BlockPos targetPos = pos.offset(random.nextInt(3) - 1, random.nextInt(2) - 1, random.nextInt(3) - 1);
        if (targetPos.equals(pos)) return;
        BlockState targetState = level.getBlockState(targetPos);
        if (targetState.getBlock() instanceof BonemealableBlock growable) {
            if (growable.isValidBonemealTarget(level, targetPos, targetState)
                    && growable.isBonemealSuccess(level, random, targetPos, targetState)) {
                growable.performBonemeal(level, random, targetPos, targetState);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        targetPos.getX() + 0.5, targetPos.getY() + 0.4, targetPos.getZ() + 0.5,
                        4, 0.25, 0.2, 0.25, 0.02);
            }
        }
    }
}
