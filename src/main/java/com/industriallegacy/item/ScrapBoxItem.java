package com.industriallegacy.item;

import com.industriallegacy.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
//? if <1.21.2 {
import net.minecraft.world.InteractionResultHolder;
//?} else {
/*import net.minecraft.world.InteractionResult;
*///?}
//? if <1.20.5 {
/*import net.minecraft.core.BlockSource;
*///?} else {
import net.minecraft.core.dispenser.BlockSource;
//?}

/** Opens into one random item from IC2 1.97's weighted scrap box table. */
public class ScrapBoxItem extends FuelItem {
    private static final List<Drop> DROPS = new ArrayList<>();
    private static float total;

    private static final class Drop {
        final Supplier<ItemStack> stack;
        final float upper;

        Drop(Supplier<ItemStack> stack, float upper) {
            this.stack = stack;
            this.upper = upper;
        }
    }

    static {
        add(() -> new ItemStack(Items.WOODEN_HOE), 5.01F);
        add(() -> new ItemStack(Blocks.DIRT), 5.0F);
        add(() -> new ItemStack(Items.STICK), 4.0F);
        add(() -> new ItemStack(Blocks.GRASS_BLOCK), 3.0F);
        add(() -> new ItemStack(Blocks.GRAVEL), 3.0F);
        add(() -> new ItemStack(Blocks.NETHERRACK), 2.0F);
        add(() -> new ItemStack(Items.ROTTEN_FLESH), 2.0F);
        add(() -> new ItemStack(Items.APPLE), 1.5F);
        add(() -> new ItemStack(Items.BREAD), 1.5F);
        add(mod("filled_tin_can"), 1.5F);
        add(() -> new ItemStack(Items.WOODEN_SWORD), 1.0F);
        add(() -> new ItemStack(Items.WOODEN_SHOVEL), 1.0F);
        add(() -> new ItemStack(Items.WOODEN_PICKAXE), 1.0F);
        add(() -> new ItemStack(Blocks.SOUL_SAND), 1.0F);
        add(() -> new ItemStack(Items.OAK_SIGN), 1.0F);
        add(() -> new ItemStack(Items.LEATHER), 1.0F);
        add(() -> new ItemStack(Items.FEATHER), 1.0F);
        add(() -> new ItemStack(Items.BONE), 1.0F);
        add(() -> new ItemStack(Items.COOKED_PORKCHOP), 0.9F);
        add(() -> new ItemStack(Items.COOKED_BEEF), 0.9F);
        add(() -> new ItemStack(Blocks.PUMPKIN), 0.9F);
        add(() -> new ItemStack(Items.COOKED_CHICKEN), 0.9F);
        add(() -> new ItemStack(Items.MINECART), 0.9F);
        add(() -> new ItemStack(Items.REDSTONE), 0.9F);
        add(mod("rubber"), 0.8F);
        add(() -> new ItemStack(Items.GLOWSTONE_DUST), 0.8F);
        add(mod("coal_dust"), 0.8F);
        add(mod("copper_dust"), 0.8F);
        add(mod("tin_dust"), 0.8F);
        add(mod("plant_ball"), 0.7F);
        add(mod("single_use_battery"), 0.7F);
        add(mod("iron_dust"), 0.7F);
        add(mod("gold_dust"), 0.7F);
        add(() -> new ItemStack(Items.SLIME_BALL), 0.6F);
        add(() -> new ItemStack(Blocks.IRON_ORE), 0.5F);
        add(() -> new ItemStack(Items.GOLDEN_HELMET), 0.5F);
        add(() -> new ItemStack(Blocks.GOLD_ORE), 0.5F);
        add(() -> new ItemStack(Items.CAKE), 0.5F);
        add(() -> new ItemStack(Items.DIAMOND), 0.1F);
        add(() -> new ItemStack(Blocks.COPPER_ORE), 0.7F);
        add(mod("tin_ore"), 0.7F);
    }

    public ScrapBoxItem(Properties properties, int burnTime) {
        super(properties, burnTime);
    }

    private static void add(Supplier<ItemStack> stack, float weight) {
        total += weight;
        DROPS.add(new Drop(stack, total));
    }

    /** Items this mod does not have yet roll as nothing and the box is kept. */
    private static Supplier<ItemStack> mod(String name) {
        return () -> ModItems.ALL.containsKey(name) ? new ItemStack(ModItems.get(name)) : ItemStack.EMPTY;
    }

    public static ItemStack roll(RandomSource random) {
        float chance = random.nextFloat() * total;
        int low = 0;
        int high = DROPS.size() - 1;
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (chance < DROPS.get(mid).upper) {
                high = mid;
            } else {
                low = mid + 1;
            }
        }
        return DROPS.get(low).stack.get();
    }

    private ItemStack open(Level level, Player player, ItemStack stack) {
        ItemStack drop = roll(level.getRandom());
        if (!drop.isEmpty() && player.drop(drop, false) != null && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    //? if <1.21.2 {
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResultHolder.pass(stack);
        }
        return InteractionResultHolder.success(this.open(level, player, stack));
    }
    //?} else {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            return InteractionResult.PASS;
        }
        this.open(level, player, player.getItemInHand(hand));
        return InteractionResult.SUCCESS;
    }
    *///?}

    /** Dispensers open scrap boxes and throw out the drop. */
    public static final class Dispense extends DefaultDispenseItemBehavior {
        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            //? if <1.20.5 {
            /*ItemStack drop = roll(source.getLevel().getRandom());
            *///?} else {
            ItemStack drop = roll(source.level().getRandom());
            //?}
            if (!drop.isEmpty()) {
                stack.shrink(1);
                super.execute(source, drop);
            }
            return stack;
        }
    }
}
