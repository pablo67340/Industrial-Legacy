package com.industriallegacy.energy;

import com.industriallegacy.block.CableBlock;
import com.industriallegacy.block.FlowCableBlock;
import com.industriallegacy.block.SplitterCableBlock;
import com.industriallegacy.config.ILConfig;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
//? if >=1.20 {
import com.industriallegacy.compat.Ids;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
//?}
//? if <1.20 {
/*import net.minecraft.world.level.Explosion;
*///?}

/**
 * Runs the shared {@link EnergyNet} against a Minecraft world. Each source caches its routes and
 * rebuilds them when anything in its world joins or leaves the net, or every 10 seconds so that
 * cables in chunks that loaded later get picked up.
 */
public final class EnergyNetwork {
    public static final int ALL_SIDES = EnergyNet.ALL_SIDES;
    private static final int REFRESH_TICKS = 200;
    private static final Map<Level, int[]> VERSIONS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<EnergyNet.Path, long[]> FLOW = Collections.synchronizedMap(new WeakHashMap<>());
    /** EU through each position an EU-Reader is measuring: total, then the tick it was last read. */
    private static final Map<Level, Map<Long, double[]>> METERED = Collections.synchronizedMap(new WeakHashMap<>());
    private static final long METER_EXPIRY = 12000L;
    //? if >=1.20 {
    private static final ResourceKey<DamageType> ELECTRICITY = Ids.key(Registries.DAMAGE_TYPE, "electricity");
    //?}

    private EnergyNetwork() {
    }

    /** A source's cached routes. */
    public static final class Routes {
        private int version = -1;
        private long builtAt;
        private List<EnergyNet.Path> paths = Collections.emptyList();
    }

    /** Call when a cable or energy block appears, disappears or changes which sides it uses. */
    public static void changed(Level level) {
        if (level != null && !level.isClientSide()) {
            VERSIONS.computeIfAbsent(level, l -> new int[1])[0]++;
        }
    }

    private static int version(Level level) {
        return VERSIONS.computeIfAbsent(level, l -> new int[1])[0];
    }

    public static long pack(BlockPos pos) {
        return EnergyNet.pos(pos.getX(), pos.getY(), pos.getZ());
    }

    public static BlockPos unpack(long pos) {
        return new BlockPos(EnergyNet.x(pos), EnergyNet.y(pos), EnergyNet.z(pos));
    }

    public static int sideMask(Direction... sides) {
        int mask = 0;
        for (Direction d : sides) {
            mask |= 1 << d.get3DDataValue();
        }
        return mask;
    }

    public static int allBut(Direction side) {
        return EnergyNet.ALL_SIDES & ~(1 << side.get3DDataValue());
    }

    /**
     * Sends up to {@code offer} EU from the source at {@code pos} out of {@code sides}, in up to
     * {@code packets} packets of its tier. Returns the EU it used, cable losses included.
     */
    public static double emit(Level level, BlockPos pos, Routes routes, int sides, double offer, int packets, int tier) {
        if (offer <= 0.0 || sides == 0) {
            return 0.0;
        }
        long now = level.getGameTime();
        int version = version(level);
        if (routes.version != version || now - routes.builtAt >= REFRESH_TICKS) {
            routes.paths = EnergyNet.route(new WorldView(level), pack(pos), sides, ILConfig.misc.roundEnetLoss.get());
            routes.version = version;
            routes.builtAt = now;
        }
        List<EnergyNet.Path> paths = routes.paths;
        if (paths.isEmpty()) {
            return 0.0;
        }
        int offset = paths.size() > 1 && (now & 3L) != 0L ? level.getRandom().nextInt(paths.size()) : 0;
        Map<EnergyNet.Path, EnergyNet.Event> events = new LinkedHashMap<>();
        Set<EnergyNet.Path> delivered = Collections.newSetFromMap(new IdentityHashMap<>());
        double used = EnergyNet.distribute(paths, offer, packets, EnergyTier.power(tier), offset, p -> sink(level, p), events, delivered);
        Map<Long, double[]> metered = METERED.get(level);
        if (metered != null && !metered.isEmpty()) {
            count(metered, pack(pos), used);
        }
        for (EnergyNet.Path path : delivered) {
            FlowCableBlock.carried(level, flowCables(path));
            if (metered != null && !metered.isEmpty()) {
                for (long cable : path.cables) {
                    count(metered, cable, path.carried);
                }
                count(metered, path.sink, path.carried);
            }
            path.carried = 0.0;
        }
        if (!events.isEmpty()) {
            applyEffects(level, events.values());
        }
        return used;
    }

    private static void count(Map<Long, double[]> metered, long pos, double amount) {
        double[] total = metered.get(pos);
        if (total != null) {
            total[0] += amount;
        }
    }

    /**
     * The EU that has gone in or out of {@code pos} since an EU-Reader started measuring it,
     * starting now if none was. Positions nobody reads for 10 minutes stop being counted.
     */
    public static double conducted(Level level, BlockPos pos) {
        long now = level.getGameTime();
        Map<Long, double[]> metered = METERED.computeIfAbsent(level, l -> new java.util.HashMap<>());
        metered.values().removeIf(total -> now - (long) total[1] > METER_EXPIRY);
        double[] total = metered.computeIfAbsent(pack(pos), p -> new double[2]);
        total[1] = now;
        return total[0];
    }

    /** The glass fibre and detector cables along {@code path}, which turn active while it carries energy. */
    private static long[] flowCables(EnergyNet.Path path) {
        long[] flow = FLOW.get(path);
        if (flow == null) {
            int n = 0;
            for (EnergyNet.Cable spec : path.specs) {
                n += tracksFlow(spec.kind) ? 1 : 0;
            }
            flow = new long[n];
            for (int i = 0, j = 0; i < path.cables.length; i++) {
                if (tracksFlow(path.specs[i].kind)) {
                    flow[j++] = path.cables[i];
                }
            }
            FLOW.put(path, flow);
        }
        return flow;
    }

    private static boolean tracksFlow(CableKind kind) {
        return kind == CableKind.GLASS || kind == CableKind.DETECTOR;
    }

    private static EnergyNet.Sink sink(Level level, long pos) {
        BlockPos at = unpack(pos);
        if (!level.isLoaded(at)) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(at);
        if (!(be instanceof EnergySink)) {
            return null;
        }
        EnergySink sink = (EnergySink) be;
        return new EnergyNet.Sink() {
            @Override
            public double demand() {
                return sink.demandedEnergy();
            }

            @Override
            public int tier() {
                return sink.sinkTier();
            }

            @Override
            public double inject(int side, double amount) {
                return sink.injectEnergy(Direction.from3DDataValue(side), amount);
            }
        };
    }

    private static final class WorldView implements EnergyNet.World {
        private final Level level;

        WorldView(Level level) {
            this.level = level;
        }

        @Override
        public EnergyNet.Cable cable(long pos) {
            BlockPos at = unpack(pos);
            if (!this.level.isLoaded(at)) {
                return null;
            }
            BlockState state = this.level.getBlockState(at);
            if (state.getBlock() instanceof SplitterCableBlock && !state.getValue(SplitterCableBlock.ACTIVE)) {
                return null;
            }
            if (state.getBlock() instanceof CableBlock) {
                CableBlock cable = (CableBlock) state.getBlock();
                return EnergyNet.Cable.of(cable.kind, cable.insulation);
            }
            return null;
        }

        @Override
        public boolean accepts(long pos, int side) {
            BlockPos at = unpack(pos);
            if (!this.level.isLoaded(at)) {
                return false;
            }
            BlockEntity be = this.level.getBlockEntity(at);
            return be instanceof EnergySink && ((EnergySink) be).acceptsEnergyFrom(Direction.from3DDataValue(side));
        }
    }

    // ------------------------------------------------------------------ overload effects

    private static void applyEffects(Level level, java.util.Collection<EnergyNet.Event> events) {
        if (!ILConfig.misc.enableEnetCableMeltdown.get()) {
            return;
        }
        Set<Long> burn = new LinkedHashSet<>();
        Set<Long> strip = new LinkedHashSet<>();
        EnergyNet.damagedCables(events, burn, strip);
        Map<LivingEntity, double[]> shocks = new IdentityHashMap<>();
        Map<Long, Double> overloads = new LinkedHashMap<>();
        for (EnergyNet.Event e : events) {
            if (e.packet > e.path.minAbsorption) {
                shock(level, e, shocks);
            }
            if (e.packet > EnergyTier.power(e.sinkTier)) {
                overloads.merge(e.path.sink, e.packet, Math::max);
            }
        }
        for (long pos : burn) {
            burnCable(level, unpack(pos));
        }
        for (long pos : strip) {
            BlockPos at = unpack(pos);
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof CableBlock) {
                ((CableBlock) state.getBlock()).removeInsulation(level, at, state);
            }
        }
        if (ILConfig.misc.enableEnetExplosions.get()) {
            for (Map.Entry<Long, Double> entry : overloads.entrySet()) {
                explode(level, unpack(entry.getKey()));
            }
        }
        for (Map.Entry<LivingEntity, double[]> entry : shocks.entrySet()) {
            int damage = (int) Math.ceil(entry.getValue()[0] / 64.0);
            if (entry.getKey().isAlive() && damage > 0) {
                entry.getKey().hurt(electricity(level), damage);
            }
        }
    }

    /** Entities touching a cable that the packet exceeds take the excess, the worst cable per path. */
    private static void shock(Level level, EnergyNet.Event e, Map<LivingEntity, double[]> total) {
        long[] cables = e.path.cables;
        if (cables.length == 0) {
            return;
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (long c : cables) {
            minX = Math.min(minX, EnergyNet.x(c));
            minY = Math.min(minY, EnergyNet.y(c));
            minZ = Math.min(minZ, EnergyNet.z(c));
            maxX = Math.max(maxX, EnergyNet.x(c));
            maxY = Math.max(maxY, EnergyNet.y(c));
            maxZ = Math.max(maxZ, EnergyNet.z(c));
        }
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(minX - 1, minY - 1, minZ - 1, maxX + 2, maxY + 2, maxZ + 2), LivingEntity::isAlive);
        if (nearby.isEmpty()) {
            return;
        }
        Map<LivingEntity, double[]> local = new IdentityHashMap<>();
        for (int i = 0; i < cables.length; i++) {
            double absorption = e.path.specs[i].absorption;
            if (e.packet <= absorption) {
                continue;
            }
            int energy = (int) (e.packet - absorption);
            int x = EnergyNet.x(cables[i]), y = EnergyNet.y(cables[i]), z = EnergyNet.z(cables[i]);
            AABB box = new AABB(x - 1, y - 1, z - 1, x + 2, y + 2, z + 2);
            for (LivingEntity entity : nearby) {
                double[] prev = local.get(entity);
                if ((prev == null || prev[0] < energy) && entity.getBoundingBox().intersects(box)) {
                    local.put(entity, new double[]{energy});
                }
            }
        }
        for (Map.Entry<LivingEntity, double[]> entry : local.entrySet()) {
            total.computeIfAbsent(entry.getKey(), k -> new double[1])[0] += entry.getValue()[0];
        }
    }

    private static void burnCable(Level level, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof CableBlock)) {
            return;
        }
        level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 4.0F, 1.0F);
        if (level instanceof ServerLevel) {
            ((ServerLevel) level).sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5,
                    8, 0.25, 0.1, 0.25, 0.0);
        }
        level.removeBlock(pos, false);
    }

    private static void explode(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof EnergySink)) {
            return;
        }
        level.removeBlock(pos, false);
        //? if <1.20 {
        /*level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.5F, Explosion.BlockInteraction.BREAK);
        *///?} else {
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.5F, Level.ExplosionInteraction.BLOCK);
        //?}
    }

    private static DamageSource electricity(Level level) {
        //? if <1.20 {
        /*return new DamageSource("industriallegacy.electricity");
        *///?} else if <1.21.2 {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ELECTRICITY));
        //?} else {
        /*return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(ELECTRICITY));
        *///?}
    }
}
