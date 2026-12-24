package com.industriallegacy.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
//?}

/**
 * Numbers kept on an item stack: in its tag before 1.20.5 and in custom data after, under the
 * same keys IC2 used so items carried over from it keep their values.
 */
public final class ItemData {
    private ItemData() {
    }

    public static double getDouble(ItemStack stack, String key) {
        //? if <1.20.5 {
        /*CompoundTag tag = stack.getTag();
        return tag == null ? 0.0 : tag.getDouble(key);
        *///?} else if <1.21.11 {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0.0 : data.copyTag().getDouble(key);
        //?} else {
        /*CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0.0 : data.copyTag().getDoubleOr(key, 0.0);
        *///?}
    }

    /** Stores {@code value}, removing the key when it is 0 so empty items stack with new ones. */
    public static void setDouble(ItemStack stack, String key, double value) {
        edit(stack, key, value == 0.0, tag -> tag.putDouble(key, value));
    }

    public static int getInt(ItemStack stack, String key) {
        //? if <1.20.5 {
        /*CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(key);
        *///?} else if <1.21.11 {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getInt(key);
        //?} else {
        /*CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getIntOr(key, 0);
        *///?}
    }

    public static void setInt(ItemStack stack, String key, int value) {
        edit(stack, key, value == 0, tag -> tag.putInt(key, value));
    }

    private static void edit(ItemStack stack, String key, boolean remove, java.util.function.Consumer<CompoundTag> put) {
        //? if <1.20.5 {
        /*if (remove) {
            stack.removeTagKey(key);
        } else {
            put.accept(stack.getOrCreateTag());
        }
        *///?} else {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (remove) {
            tag.remove(key);
        } else {
            put.accept(tag);
        }
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        //?}
    }
}
