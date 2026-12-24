package com.industriallegacy.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//? if >=1.20.5 && <1.21.11 {
import net.minecraft.world.entity.LivingEntity;
//?}

/** Tool durability, whose damage call changed shape twice. */
public final class Tools {
    private Tools() {
    }

    public static void damage(ItemStack stack, int amount, Player player, InteractionHand hand) {
        if (player.getAbilities().instabuild) {
            return;
        }
        //? if <1.20.5 {
        /*stack.hurtAndBreak(amount, player, p -> p.broadcastBreakEvent(hand));
        *///?} else if <1.21.11 {
        stack.hurtAndBreak(amount, player, LivingEntity.getSlotForHand(hand));
        //?} else {
        /*stack.hurtAndBreak(amount, player, hand);
        *///?}
    }

    /** A chat line for {@code player} alone. */
    public static void tell(Player player, Component message) {
        //? if >=1.21.11 && <26.1 {
        /*player.displayClientMessage(message, false);
        *///?} else {
        player.sendSystemMessage(message);
        //?}
    }

    /** Damage dealt by {@code attacker}, as a player's or a mob's hit. */
    public static net.minecraft.world.damagesource.DamageSource attack(net.minecraft.world.entity.LivingEntity attacker) {
        //? if <1.20 {
        /*return attacker instanceof Player ? net.minecraft.world.damagesource.DamageSource.playerAttack((Player) attacker)
                : net.minecraft.world.damagesource.DamageSource.mobAttack(attacker);
        *///?} else {
        return attacker instanceof Player ? attacker.damageSources().playerAttack((Player) attacker) : attacker.damageSources().mobAttack(attacker);
        //?}
    }

    public static InteractionResult success(Level level) {
        //? if <1.21.2 {
        return InteractionResult.sidedSuccess(level.isClientSide());
        //?} else {
        /*return InteractionResult.SUCCESS;
        *///?}
    }
}
