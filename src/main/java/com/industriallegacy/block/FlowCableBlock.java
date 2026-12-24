package com.industriallegacy.block;

import com.industriallegacy.energy.CableKind;
import com.industriallegacy.energy.EnergyNetwork;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A cable that turns active while energy goes through it, and back a second after it stops. */
public abstract class FlowCableBlock extends CableBlock {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final int HOLD_TICKS = 20;
    private static final int PURGE_TICKS = 1200;
    /** Per level: cable position to the game time energy last went through it. */
    private static final Map<Level, Map<Long, Long>> LAST_FLOW = Collections.synchronizedMap(new WeakHashMap<>());

    protected FlowCableBlock(Properties properties, CableKind kind, int insulation) {
        super(properties, kind, insulation);
        this.registerDefaultState(this.defaultBlockState().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ACTIVE);
    }

    /** Block update flags used when ACTIVE changes. */
    protected int activeFlags() {
        return Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    }

    /** Called by the energy net for the flow cables on a path that just delivered energy. */
    public static void carried(Level level, long[] cables) {
        if (cables.length == 0) {
            return;
        }
        long now = level.getGameTime();
        Map<Long, Long> flow = LAST_FLOW.computeIfAbsent(level, l -> new HashMap<>());
        if (now % PURGE_TICKS == 0) {
            flow.values().removeIf(t -> now - t > PURGE_TICKS);
        }
        for (long cable : cables) {
            Long before = flow.put(cable, now);
            // Steady flow refreshes the time every tick; only a fresh or resumed flow needs the block.
            if (before != null && now - before <= 1) {
                continue;
            }
            BlockPos pos = EnergyNetwork.unpack(cable);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof FlowCableBlock && !state.getValue(ACTIVE)) {
                FlowCableBlock block = (FlowCableBlock) state.getBlock();
                level.setBlock(pos, state.setValue(ACTIVE, true), block.activeFlags());
                level.scheduleTick(pos, block, HOLD_TICKS);
            }
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Map<Long, Long> flow = LAST_FLOW.get(level);
        long key = EnergyNetwork.pack(pos);
        Long last = flow == null ? null : flow.get(key);
        long idle = last == null ? Long.MAX_VALUE : level.getGameTime() - last;
        if (idle < HOLD_TICKS) {
            level.scheduleTick(pos, this, (int) (HOLD_TICKS - idle));
            return;
        }
        if (flow != null) {
            flow.remove(key);
        }
        if (state.getValue(ACTIVE)) {
            level.setBlock(pos, state.setValue(ACTIVE, false), this.activeFlags());
        }
    }
}
