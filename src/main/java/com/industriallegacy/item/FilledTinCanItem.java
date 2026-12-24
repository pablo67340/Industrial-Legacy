package com.industriallegacy.item;

import com.industriallegacy.registry.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Canned food from the canning machine. Eating it hands back the empty tin can. */
public class FilledTinCanItem extends Item {
    public FilledTinCanItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide() && entity instanceof Player player && !player.getAbilities().instabuild) {
            ItemStack can = new ItemStack(ModItems.get("tin_can"));
            if (!player.getInventory().add(can)) {
                player.drop(can, false);
            }
        }
        return result;
    }
}
