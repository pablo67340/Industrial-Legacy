package com.industriallegacy.item;

import com.industriallegacy.compat.ItemData;
import com.industriallegacy.compat.Tools;
import com.industriallegacy.network.Keys;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
//? if <1.21.2 {
import net.minecraft.world.InteractionResultHolder;
//?}

/**
 * Seven laser modes, picked with Mode Switch and right-click. Horizontal fires level from the
 * clicked block; the others fire where the player looks.
 */
public class MiningLaserItem extends ElectricToolItem {
    private static final String MODE = "laserSetting";
    private static final String[] MODES = {"mining", "low_focus", "long_range", "horizontal", "super_heat", "scatter", "explosive"};
    private static final int[] COST = {1250, 100, 5000, 0, 2500, 10000, 5000};
    private static final int HORIZONTAL = 3;
    private static final int HORIZONTAL_COST = 3000;

    public MiningLaserItem(Properties properties) {
        super(properties, 200000.0, 120.0, 2, 0.0);
    }

    private static int mode(ItemStack stack) {
        return Math.floorMod(ItemData.getInt(stack, MODE), MODES.length);
    }

    private static Component modeName(int mode) {
        return Component.translatable("item.industriallegacy.mining_laser.mode." + MODES[mode]);
    }

    @Override
    //? if <1.21.2 {
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return this.shoot(level, player, stack) ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide()) : InteractionResultHolder.pass(stack);
    }
    //?} else {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return this.shoot(level, player, player.getItemInHand(hand)) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
    *///?}

    private boolean shoot(Level level, Player player, ItemStack stack) {
        int mode = mode(stack);
        if (Keys.isModeSwitchKeyDown(player)) {
            if (!level.isClientSide()) {
                mode = (mode + 1) % MODES.length;
                ItemData.setInt(stack, MODE, mode);
                Tools.tell(player, Component.translatable("chat.industriallegacy.laser.mode", modeName(mode)));
            }
            return true;
        }
        if (mode == HORIZONTAL) {
            return false;
        }
        if (level.isClientSide()) {
            return canUse(stack, COST[mode], player);
        }
        if (!use(stack, COST[mode], player)) {
            return false;
        }
        ServerLevel server = (ServerLevel) level;
        float inf = Float.POSITIVE_INFINITY;
        switch (mode) {
            case 1:
                LaserBeam.fire(server, player, 4.0F, 5.0F, 1, false, false);
                break;
            case 2:
                LaserBeam.fire(server, player, inf, 20.0F, Integer.MAX_VALUE, false, false);
                break;
            case 4:
                LaserBeam.fire(server, player, inf, 8.0F, Integer.MAX_VALUE, false, true);
                break;
            case 5:
                for (int x = -2; x <= 2; x++) {
                    for (int y = -2; y <= 2; y++) {
                        LaserBeam.fire(server, player, inf, 12.0F, Integer.MAX_VALUE, false, false,
                                player.getYRot() + 20.0F * x, player.getXRot() + 20.0F * y, player.getEyeY() - 0.1);
                    }
                }
                break;
            case 6:
                LaserBeam.fire(server, player, inf, 12.0F, Integer.MAX_VALUE, true, false);
                break;
            default:
                LaserBeam.fire(server, player, inf, 5.0F, Integer.MAX_VALUE, false, false);
                break;
        }
        sound(level, player, mode == 1 ? 1.9F : mode == 2 ? 1.3F : mode == 5 ? 1.1F : mode == 6 ? 0.8F : 1.6F);
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player == null || Keys.isModeSwitchKeyDown(player) || mode(stack) != HORIZONTAL) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        double y = context.getClickedPos().getY() + 0.5;
        if (Math.abs(player.getEyeY() - 0.1 - y) >= 1.5) {
            if (!level.isClientSide()) {
                Tools.tell(player, Component.translatable("chat.industriallegacy.laser.steep"));
            }
            return Tools.success(level);
        }
        if (level.isClientSide()) {
            return canUse(stack, HORIZONTAL_COST, player) ? Tools.success(level) : InteractionResult.PASS;
        }
        if (use(stack, HORIZONTAL_COST, player)) {
            LaserBeam.fire((ServerLevel) level, player, Float.POSITIVE_INFINITY, 5.0F, Integer.MAX_VALUE, false, false,
                    player.getYRot(), 0.0, y);
            sound(level, player, 1.6F);
        }
        return Tools.success(level);
    }

    private static void sound(Level level, Player player, float pitch) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6F, pitch);
    }

    @Override
    protected void addLines(ItemStack stack, java.util.function.Consumer<Component> lines) {
        lines.accept(Component.translatable("item.industriallegacy.mining_laser.mode", modeName(mode(stack))).withStyle(ChatFormatting.GRAY));
    }
}
