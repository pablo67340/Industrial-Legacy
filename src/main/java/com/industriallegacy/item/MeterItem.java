package com.industriallegacy.item;

import com.industriallegacy.blockentity.ElectricBlockEntity;
import com.industriallegacy.block.CableBlock;
import com.industriallegacy.compat.ItemData;
import com.industriallegacy.compat.Tools;
import com.industriallegacy.energy.EnergyNetwork;
import java.text.DecimalFormat;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The EU-Reader. Clicking a cable or energy block starts a measurement; clicking it again shows
 * the average EU/t that went through since, and starts the next one.
 */
public class MeterItem extends Item {
    private static final String X = "lastMeasuredTileEntityX";
    private static final String Y = "lastMeasuredTileEntityY";
    private static final String Z = "lastMeasuredTileEntityZ";
    private static final String TOTAL = "lastTotalEnergyConducted";
    private static final String TIME = "lastMeasureTime";

    public MeterItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null || !(level.getBlockState(pos).getBlock() instanceof CableBlock
                || level.getBlockEntity(pos) instanceof ElectricBlockEntity)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack stack = context.getItemInHand();
            double total = EnergyNetwork.conducted(level, pos);
            double now = level.getGameTime();
            double last = ItemData.getDouble(stack, TIME);
            if (last > 0.0 && ItemData.getInt(stack, X) == pos.getX() && ItemData.getInt(stack, Y) == pos.getY()
                    && ItemData.getInt(stack, Z) == pos.getZ()) {
                double ticks = Math.max(1.0, now - last);
                double power = (total - ItemData.getDouble(stack, TOTAL)) / ticks;
                Tools.tell(player, Component.translatable("chat.industriallegacy.meter.power",
                        new DecimalFormat("0.##").format(power), (long) ticks));
            } else {
                ItemData.setInt(stack, X, pos.getX());
                ItemData.setInt(stack, Y, pos.getY());
                ItemData.setInt(stack, Z, pos.getZ());
                Tools.tell(player, Component.translatable("chat.industriallegacy.meter.start"));
            }
            ItemData.setDouble(stack, TOTAL, total);
            ItemData.setDouble(stack, TIME, now);
        }
        return Tools.success(level);
    }
}
