package com.physiology;

import com.physiology.block.PoopPileBlock;
import com.physiology.block.ToiletBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class ModContent {
    public static Block TOILET;
    public static Block POOP_PILE;
    public static Item TOILET_ITEM;
    public static Item POOP_PILE_ITEM;
    public static Item TOILET_PAPER;

    public static void register() {
        ResourceLocation toiletId = ResourceLocation.fromNamespaceAndPath(PhysiologyMod.MOD_ID, "toilet");
        TOILET = Registry.register(
                BuiltInRegistries.BLOCK,
                toiletId,
                new ToiletBlock(BlockBehaviour.Properties.of()
                        .setId(ResourceKey.create(Registries.BLOCK, toiletId))
                        .strength(1.5f)
                        .sound(SoundType.STONE)
                        .noOcclusion())
        );
        TOILET_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                toiletId,
                new BlockItem(TOILET, new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM, toiletId))
                        .useBlockDescriptionPrefix())
        );

        ResourceLocation poopId = ResourceLocation.fromNamespaceAndPath(PhysiologyMod.MOD_ID, "poop_pile");
        POOP_PILE = Registry.register(
                BuiltInRegistries.BLOCK,
                poopId,
                new PoopPileBlock(BlockBehaviour.Properties.of()
                        .setId(ResourceKey.create(Registries.BLOCK, poopId))
                        .strength(0.2f)
                        .sound(SoundType.SLIME_BLOCK)
                        .noOcclusion()
                        .randomTicks())
        );
        POOP_PILE_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                poopId,
                new BlockItem(POOP_PILE, new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM, poopId))
                        .useBlockDescriptionPrefix())
        );

        ResourceLocation paperId = ResourceLocation.fromNamespaceAndPath(PhysiologyMod.MOD_ID, "toilet_paper");
        TOILET_PAPER = Registry.register(
                BuiltInRegistries.ITEM,
                paperId,
                new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, paperId)).stacksTo(16))
        );
    }
}
