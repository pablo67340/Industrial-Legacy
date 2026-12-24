package com.industriallegacy.registry;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
//? if >=1.20 {
import com.industriallegacy.compat.Registration;
import com.industriallegacy.compat.Registration.Kind;
import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.ItemEnergy;
import net.minecraft.network.chat.Component;
//?}
//? if fabric && >=26.1 {
/*import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
*///?} else if fabric {
/*import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
*///?}

public final class ModTabs {
    //? if <1.20 {
    /*/^* Before 1.20 a tab is an object that items name in their properties. ^/
    public static final CreativeModeTab TAB = new CreativeModeTab("industriallegacy") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.get("tin_ingot"));
        }
    };
    *///?}

    private ModTabs() {
    }

    public static void init() {
        //? if >=1.20 {
        Registration.register(Kind.CREATIVE_TAB, "main", () -> builder()
                .title(Component.translatable("itemGroup.industriallegacy"))
                .icon(() -> new ItemStack(ModItems.get("tin_ingot")))
                .displayItems((params, output) -> ModItems.ALL.values().forEach(item -> {
                    output.accept(item.get());
                    if (item.get() instanceof ElectricItem) {
                        output.accept(ItemEnergy.full(new ItemStack(item.get())));
                    }
                }))
                .build());
        //?}
    }

    //? if >=1.20 {
    private static CreativeModeTab.Builder builder() {
        //? if fabric && >=26.1 {
        /*return FabricCreativeModeTab.builder();
        *///?} else if fabric {
        /*return FabricItemGroup.builder();
        *///?} else {
        return CreativeModeTab.builder();
        //?}
    }
    //?}
}
