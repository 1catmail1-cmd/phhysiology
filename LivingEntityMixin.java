package com.physiology.mixin;

import com.physiology.PhysiologyMod;
import com.physiology.PlayerNeeds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks item consumption completion on the server:
 *  - Drinking (potions, milk, honey, water bottles) increases bladder.
 *  - Eating food increases bowel proportional to the food's nutrition value.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Shadow
    protected ItemStack useItem;

    @Inject(method = "completeUsingItem", at = @At("HEAD"))
    private void physiology$onCompleteUsingItem(CallbackInfo ci) {
        if (!((Object) this instanceof ServerPlayer player)) return;
        if (player.isCreative() || player.isSpectator()) return;
        if (this.useItem == null || this.useItem.isEmpty()) return;

        PlayerNeeds needs = PlayerNeeds.get(player.getUUID());
        ItemStack stack = this.useItem;

        // Drinking check: DRINK animation or known liquid items
        if (stack.getUseAnimation() == ItemUseAnimation.DRINK
                || stack.is(Items.POTION)
                || stack.is(Items.MILK_BUCKET)
                || stack.is(Items.HONEY_BOTTLE)) {
            needs.addBladder(PhysiologyMod.CONFIG.bladderDrinkBonus);
            return;
        }

        // Eating check: FoodProperties component
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null) {
            float gain = food.nutrition() * PhysiologyMod.CONFIG.bowelGainPerFoodNutrition;
            if (gain > 0.0f) {
                needs.addBowel(gain);
            }
            // Soups and stews also count a bit toward bladder
            if (stack.is(Items.MUSHROOM_STEW)
                    || stack.is(Items.BEETROOT_SOUP)
                    || stack.is(Items.RABBIT_STEW)
                    || stack.is(Items.SUSPICIOUS_STEW)) {
                needs.addBladder(PhysiologyMod.CONFIG.bladderDrinkBonus * 0.6f);
            }
        }
    }
}
