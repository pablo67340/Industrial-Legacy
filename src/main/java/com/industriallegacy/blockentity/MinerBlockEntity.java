package com.industriallegacy.blockentity;

import com.industriallegacy.block.MiningPipeBlock;
import com.industriallegacy.config.ILConfig;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.item.DrillItem;
import com.industriallegacy.item.ElectricToolItem;
import com.industriallegacy.item.OreValue;
import com.industriallegacy.item.ScannerItem;
import com.industriallegacy.menu.MachineMenu;
import com.industriallegacy.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lays mining pipe straight down and mines what is in the way. With a scanner it first mines the
 * valuable ore around the pipe tip. Without a drill it pulls the pipe back up, filling the shaft
 * with any other block in the pipe slot. Liquids go to a touching pump.
 */
public class MinerBlockEntity extends ElectricBlockEntity {
    public static final int SLOT_DISCHARGE = 0;
    public static final int SLOT_SCANNER = 1;
    public static final int SLOT_PIPE = 2;
    public static final int SLOT_DRILL = 3;
    private static final int MINE_TIME = 200;
    private static final int WITHDRAW_TIME = 20;

    private BlockPos target;
    /** Mining or withdraw progress; below 0 while stuck. */
    private int miningTicker;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? (int) Math.max(0.0, MinerBlockEntity.this.energy) : 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public MinerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 4, 1000.0, 1);
    }

    @Override
    protected int sinkSides() {
        return EnergyNetwork.ALL_SIDES;
    }

    @Override
    public void serverTick() {
        boolean operating = this.isOperating();
        if (operating) {
            this.energy -= 1.0;
            if (this.items.get(SLOT_SCANNER).getItem() instanceof ScannerItem) {
                this.chargeSlot(SLOT_SCANNER, 2);
            }
            this.chargeSlot(SLOT_DRILL, 1);
        }
        this.dischargeSlot(SLOT_DISCHARGE, ILConfig.balance.minerLapotron.get() ? 3 : 1, this.capacity);
        if (operating) {
            this.mine();
        } else if (this.items.get(SLOT_DRILL).isEmpty()) {
            if (this.energy >= 2.0 && this.canWithdraw()) {
                this.target = null;
                this.miningTicker++;
                this.energy -= 2.0;
                if (this.miningTicker >= WITHDRAW_TIME) {
                    this.miningTicker = 0;
                    this.withdrawPipe();
                }
            } else if (this.isStuck()) {
                this.miningTicker = 0;
            }
        }
        if (operating || this.miningTicker != 0) {
            this.setChanged();
        }
        this.setActive(this.isOperating());
    }

    public boolean isOperating() {
        return this.energy > 100.0 && this.items.get(SLOT_PIPE).is(pipeItem())
                && this.items.get(SLOT_DRILL).getItem() instanceof DrillItem && !this.isStuck();
    }

    private boolean isStuck() {
        return this.miningTicker < 0;
    }

    // ------------------------------------------------------------------ mining

    private void mine() {
        if (this.target == null) {
            this.aquireTarget();
            return;
        }
        if (!this.canReachTarget()) {
            int dx = this.target.getX() - this.worldPosition.getX();
            int dz = this.target.getZ() - this.worldPosition.getZ();
            this.target = Math.abs(dx) > Math.abs(dz) ? this.target.offset(dx > 0 ? -1 : 1, 0, 0) : this.target.offset(0, 0, dz > 0 ? -1 : 1);
            return;
        }
        BlockState state = this.level.getBlockState(this.target);
        if (this.canMine(this.target, state)) {
            this.miningTicker++;
            this.energy -= 1.0;
            if (((DrillItem) this.items.get(SLOT_DRILL).getItem()).diamond()) {
                this.miningTicker += 3;
                this.energy -= 14.0;
            }
            if (this.miningTicker >= MINE_TIME) {
                this.miningTicker = 0;
                this.mineBlock();
            }
        } else if (!(liquid(state) && this.pump(false) != null)) {
            this.miningTicker = -1;
        }
    }

    private void mineBlock() {
        ItemStack drill = this.items.get(SLOT_DRILL);
        ElectricToolItem.use(drill, ((DrillItem) drill.getItem()).cost(), null);
        BlockState state = this.level.getBlockState(this.target);
        boolean liquid = liquid(state);
        if (!state.isAir() && (!liquid || state.getFluidState().isSource())) {
            if (liquid) {
                PumpBlockEntity pump = this.pump(true);
                if (pump != null) {
                    pump.pumpThis(state.getFluidState().is(FluidTags.LAVA));
                }
            } else {
                for (ItemStack drop : Block.getDrops(state, (ServerLevel) this.level, this.target, null, null, drill)) {
                    this.distribute(drop);
                }
                this.level.levelEvent(2001, this.target, Block.getId(state));
            }
            this.level.setBlock(this.target, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            this.energy -= 2.0 * (this.worldPosition.getY() - this.target.getY());
        }
        if (this.inColumn(this.target)) {
            this.level.setBlock(this.target, pipe(false), Block.UPDATE_ALL);
            this.items.get(SLOT_PIPE).shrink(1);
            this.energy -= 10.0;
        }
        this.updateMineTip(this.target.getY());
        this.target = null;
    }

    private void aquireTarget() {
        int y = this.pipeTip();
        if (y - 1 < minY(this)) {
            this.miningTicker = -1;
            return;
        }
        ItemStack scanner = this.items.get(SLOT_SCANNER);
        if (y < this.worldPosition.getY() && scanner.getItem() instanceof ScannerItem) {
            int range = ((ScannerItem) scanner.getItem()).startLayerScan(scanner);
            boolean pump = range > 0 && this.pump(false) != null;
            for (int x = -range; x <= range; x++) {
                for (int z = -range; z <= range; z++) {
                    BlockPos at = new BlockPos(this.worldPosition.getX() + x, y, this.worldPosition.getZ() + z);
                    BlockState state = this.level.getBlockState(at);
                    if (OreValue.of(state) > 0 && this.canMine(at, state)
                            || pump && liquid(state) && state.getFluidState().isSource() && state.getFluidState().is(FluidTags.LAVA)) {
                        this.target = at;
                        return;
                    }
                }
            }
        }
        this.target = this.column(y - 1);
    }

    /** Whether the straight path from the target back to the pipe column is open. */
    private boolean canReachTarget() {
        int x = this.target.getX();
        int z = this.target.getZ();
        boolean first = true;
        while (x != this.worldPosition.getX() || z != this.worldPosition.getZ()) {
            if (!first && !this.canPass(this.level.getBlockState(new BlockPos(x, this.target.getY(), z)))) {
                return false;
            }
            first = false;
            int dx = x - this.worldPosition.getX();
            int dz = z - this.worldPosition.getZ();
            if (Math.abs(dx) > Math.abs(dz)) {
                x += dx > 0 ? -1 : 1;
            } else {
                z += dz > 0 ? -1 : 1;
            }
        }
        return true;
    }

    private boolean canPass(BlockState state) {
        return state.isAir() || liquid(state) || state.getBlock() instanceof MiningPipeBlock || state.getBlock() == this.getBlockState().getBlock();
    }

    private boolean canMine(BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return true;
        }
        if (state.getBlock() instanceof MiningPipeBlock || state.hasBlockEntity()) {
            return false;
        }
        if (liquid(state)) {
            return this.pump(true) != null;
        }
        if (state.getDestroySpeed(this.level, pos) < 0.0F) {
            return false;
        }
        if (!state.requiresCorrectToolForDrops() || state.is(Blocks.COBWEB)) {
            return true;
        }
        ItemStack drill = this.items.get(SLOT_DRILL);
        return drill.getItem() instanceof DrillItem && ((DrillItem) drill.getItem()).harvests(state);
    }

    /** Water and lava, which IC2 hands to a pump. */
    private static boolean liquid(BlockState state) {
        return state.getBlock() instanceof LiquidBlock
                && (state.getFluidState().is(FluidTags.WATER) || state.getFluidState().is(FluidTags.LAVA));
    }

    /** A touching pump; with {@code ready}, only one that can take a liquid now. */
    private PumpBlockEntity pump(boolean ready) {
        for (Direction side : Direction.values()) {
            BlockEntity be = this.level.getBlockEntity(this.worldPosition.relative(side));
            if (be instanceof PumpBlockEntity && (!ready || ((PumpBlockEntity) be).canHarvest())) {
                return (PumpBlockEntity) be;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ pipe

    private boolean canWithdraw() {
        return this.level.getBlockState(this.worldPosition.below()).getBlock() instanceof MiningPipeBlock;
    }

    private void withdrawPipe() {
        int y = this.pipeTip();
        BlockPos at = this.column(y);
        BlockState state = this.level.getBlockState(at);
        if (!state.isAir()) {
            for (ItemStack drop : Block.getDrops(state, (ServerLevel) this.level, at, null)) {
                this.distribute(drop);
            }
            this.level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        ItemStack filler = this.items.get(SLOT_PIPE);
        if (!filler.isEmpty() && !filler.is(pipeItem()) && filler.getItem() instanceof BlockItem) {
            this.level.setBlock(at, ((BlockItem) filler.getItem()).getBlock().defaultBlockState(), Block.UPDATE_ALL);
            filler.shrink(1);
        }
        this.updateMineTip(y + 1);
    }

    /** Pipe from the miner down to {@code low}, ending in a tip there. */
    private void updateMineTip(int low) {
        if (low == this.worldPosition.getY()) {
            return;
        }
        for (int y = this.worldPosition.getY() - 1; y > low; y--) {
            BlockPos at = this.column(y);
            if (this.level.getBlockState(at) != pipe(false)) {
                this.level.setBlock(at, pipe(false), Block.UPDATE_ALL);
            }
        }
        this.level.setBlock(this.column(low), pipe(true), Block.UPDATE_ALL);
    }

    /** The lowest pipe in the column, or the miner's own height without one. */
    private int pipeTip() {
        int y = this.worldPosition.getY();
        while (this.level.getBlockState(this.column(y - 1)).getBlock() instanceof MiningPipeBlock) {
            y--;
        }
        return y;
    }

    private BlockPos column(int y) {
        return new BlockPos(this.worldPosition.getX(), y, this.worldPosition.getZ());
    }

    private boolean inColumn(BlockPos pos) {
        return pos.getX() == this.worldPosition.getX() && pos.getZ() == this.worldPosition.getZ();
    }

    private static BlockState pipe(boolean tip) {
        return ModBlocks.get("mining_pipe").defaultBlockState().setValue(MiningPipeBlock.TIP, tip);
    }

    private static net.minecraft.world.item.Item pipeItem() {
        return ModBlocks.get("mining_pipe").asItem();
    }

    private static int minY(BlockEntity be) {
        //? if >=1.21.2 {
        /*return be.getLevel().getMinY();
        *///?} else {
        return be.getLevel().getMinBuildHeight();
        //?}
    }

    // ------------------------------------------------------------------ inventory

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.MINER, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        switch (slot) {
            case SLOT_SCANNER:
                return stack.getItem() instanceof ScannerItem;
            case SLOT_PIPE:
                return stack.getItem() instanceof BlockItem;
            case SLOT_DRILL:
                return stack.getItem() instanceof DrillItem;
            default:
                return MachineMenu.dischargeable(stack);
        }
    }

    /** IC2's sides: top for pipe, bottom for batteries, front and left for the drill, the rest for the scanner. */
    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.UP) {
            return new int[]{SLOT_PIPE};
        }
        if (side == Direction.DOWN) {
            return new int[]{SLOT_DISCHARGE};
        }
        Direction facing = this.facing();
        return new int[]{side == facing || side == facing.getCounterClockWise() ? SLOT_DRILL : SLOT_SCANNER};
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("hasTarget", this.target != null ? 1 : 0);
        if (this.target != null) {
            out.putInt("targetX", this.target.getX());
            out.putInt("targetY", this.target.getY());
            out.putInt("targetZ", this.target.getZ());
        }
        out.putInt("miningTicker", this.miningTicker);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        this.target = in.getInt("hasTarget") == 1 ? new BlockPos(in.getInt("targetX"), in.getInt("targetY"), in.getInt("targetZ")) : null;
        this.miningTicker = in.getInt("miningTicker");
    }
}
