package com.industriallegacy.blockentity;

import com.industriallegacy.block.MachineBlock;
import com.industriallegacy.config.ILConfig;
import com.industriallegacy.energy.Wind;
import com.industriallegacy.menu.MachineMenu;
import com.industriallegacy.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wind strength times height above y 64, less every block within 4 of it, over 750. Rain adds
 * a fifth and thunder a half. Past 5 EU/t it can shake itself back into a Generator.
 * The buffer is the 10 EU/t cap rather than IC2's 4, which made output of 4 or more vanish.
 */
public class WindMillBlockEntity extends BaseGeneratorBlockEntity {
    private static final int TICK_RATE = 128;

    private int ticker = (int) (Math.random() * TICK_RATE);
    private boolean counted;
    private int obscured;
    private double subproduction;
    private double substorage;

    public WindMillBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 1, 0, 10);
    }

    @Override
    protected boolean needsFuel() {
        return false;
    }

    @Override
    protected void gainFuel() {
    }

    @Override
    protected boolean gainEnergy() {
        if (!this.counted) {
            this.counted = true;
            this.countObscured();
        }
        if (++this.ticker % TICK_RATE == 0) {
            if (this.ticker % (8 * TICK_RATE) == 0) {
                this.countObscured();
            }
            this.subproduction = Wind.strength(this.level) * (this.worldPosition.getY() - 64 - this.obscured) / 750.0;
            if (this.subproduction <= 0.0) {
                this.subproduction = 0.0;
                return false;
            }
            if (this.level.isThundering()) {
                this.subproduction *= 1.5;
            } else if (this.level.isRaining()) {
                this.subproduction *= 1.2;
            }
            if (this.subproduction > 5.0 && this.level.getRandom().nextInt(5000) <= this.subproduction - 5.0) {
                this.breakDown();
                return false;
            }
            this.subproduction *= ILConfig.balance.energy.wind.get();
        }
        this.substorage += this.subproduction;
        this.production = (int) this.substorage;
        if (this.energy + this.production > this.capacity) {
            this.substorage = 0.0;
            return false;
        }
        this.energy += this.production;
        this.substorage -= this.production;
        return this.production > 0;
    }

    private void countObscured() {
        int count = -1;
        for (BlockPos p : BlockPos.betweenClosed(this.worldPosition.offset(-4, -2, -4), this.worldPosition.offset(4, 4, 4))) {
            if (!this.level.getBlockState(p).isAir()) {
                count++;
            }
        }
        this.obscured = count;
    }

    private void breakDown() {
        BlockState generator = ModBlocks.get("generator").defaultBlockState()
                .setValue(MachineBlock.FACING, this.getBlockState().getValue(MachineBlock.FACING));
        BlockPos pos = this.worldPosition;
        this.level.setBlock(pos, generator, Block.UPDATE_ALL);
        for (int i = this.level.getRandom().nextInt(5); i > 0; i--) {
            Block.popResource(this.level, pos, new ItemStack(Items.IRON_INGOT));
        }
    }

    @Override
    protected boolean delayActiveUpdate() {
        return true;
    }

    @Override
    protected int gauge(int scale) {
        return Math.max(0, Math.min(scale, (int) (this.subproduction / 3.0 * scale)));
    }

    @Override
    protected int secondGauge() {
        if (this.subproduction <= 5.0) {
            return 0;
        }
        return this.subproduction >= 10.0 ? 14 : (int) ((this.subproduction - 5.0) / 5.0 * 14);
    }

    @Override
    protected int readout() {
        return (int) Math.round(this.subproduction * 100.0);
    }

    @Override
    protected MachineMenu.Kind kind() {
        return MachineMenu.Kind.WIND_MILL;
    }
}
