package com.industriallegacy.item;

import com.industriallegacy.compat.Smelting;
import com.industriallegacy.compat.Tags;
import com.industriallegacy.compat.Tools;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One mining laser shot, IC2's EntityMiningLaser traced in a single tick: it moves a block per
 * step, loses 0.5 power per step through air and a tenth of each block's blast resistance, and
 * ends on a mob, an unmineable block, water or when power, range or block breaks run out.
 */
final class LaserBeam {
    private static final int MAX_STEPS = 256;
    private static final TagKey<Block>[] WOOD = woodTags();

    private final ServerLevel level;
    private final Player owner;
    private Vec3 pos;
    private final Vec3 step;
    private float range;
    private float power;
    private int breaks;
    private final boolean explosive;
    private final boolean smelt;

    private LaserBeam(ServerLevel level, Player owner, float range, float power, int breaks, boolean explosive, boolean smelt,
                      double yawDeg, double pitchDeg, double y) {
        this.level = level;
        this.owner = owner;
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        this.pos = new Vec3(owner.getX() - Math.cos(yaw) * 0.16, y, owner.getZ() - Math.sin(yaw) * 0.16);
        this.step = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch)).normalize();
        this.range = range;
        this.power = power;
        this.breaks = breaks;
        this.explosive = explosive;
        this.smelt = smelt;
    }

    static void fire(ServerLevel level, Player owner, float range, float power, int breaks, boolean explosive, boolean smelt) {
        fire(level, owner, range, power, breaks, explosive, smelt, owner.getYRot(), owner.getXRot(), owner.getEyeY() - 0.1);
    }

    static void fire(ServerLevel level, Player owner, float range, float power, int breaks, boolean explosive, boolean smelt,
                     double yaw, double pitch, double y) {
        new LaserBeam(level, owner, range, power, breaks, explosive, smelt, yaw, pitch, y).run();
    }

    private void run() {
        for (int ticks = 1; ticks <= MAX_STEPS; ticks++) {
            if (this.range < 1.0F || this.power <= 0.0F || this.breaks <= 0) {
                if (this.explosive) {
                    this.explode();
                }
                return;
            }
            Vec3 next = this.pos.add(this.step);
            BlockPos nextBlock = new BlockPos(Mth.floor(next.x), Mth.floor(next.y), Mth.floor(next.z));
            if (this.level.isOutsideBuildHeight(nextBlock) || !this.level.isLoaded(nextBlock)) {
                return;
            }
            BlockHitResult hit = this.level.clip(new ClipContext(this.pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.owner));
            Vec3 end = hit.getType() == HitResult.Type.MISS ? next : hit.getLocation();
            Entity target = this.target(end, ticks);
            if (target != null || hit.getType() == HitResult.Type.BLOCK) {
                if (this.explosive) {
                    this.explode();
                    return;
                }
                if (target != null) {
                    this.burn(target);
                    this.trail(end);
                    return;
                }
                if (!this.hitBlock(hit.getBlockPos())) {
                    this.trail(end);
                    return;
                }
            } else {
                this.power -= 0.5F;
            }
            this.trail(next);
            this.pos = next;
            this.range -= 1.0F;
            if (this.level.getFluidState(nextBlock).is(FluidTags.WATER)) {
                return;
            }
        }
    }

    /** The nearest mob the step passes through. The shooter is safe for the first few steps. */
    private Entity target(Vec3 end, int ticks) {
        AABB area = new AABB(this.pos, end).inflate(1.0);
        List<Entity> list = this.level.getEntities((Entity) null, area, e -> e.isPickable() && (e != this.owner || ticks >= 5));
        Entity nearest = null;
        double best = Double.MAX_VALUE;
        for (Entity e : list) {
            java.util.Optional<Vec3> at = e.getBoundingBox().inflate(0.3).clip(this.pos, end);
            if (at.isPresent()) {
                double d = this.pos.distanceToSqr(at.get());
                if (d < best) {
                    best = d;
                    nearest = e;
                }
            }
        }
        return nearest;
    }

    private void burn(Entity target) {
        int damage = (int) this.power;
        if (damage > 0) {
            target.setRemainingFireTicks(damage * 20);
            if (target instanceof LivingEntity) {
                ((LivingEntity) target).hurt(Tools.attack(this.owner), damage);
            }
        }
    }

    /** Whether the beam goes on after reaching {@code pos}. */
    private boolean hitBlock(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        if (!canMine(state) || state.getDestroySpeed(this.level, pos) < 0.0F
                || !this.owner.mayBuild() || !this.level.mayInteract(this.owner, pos)) {
            return false;
        }
        this.power -= (state.getBlock().getExplosionResistance() + 0.3F) / 10.0F;
        if (this.power < 0.0F) {
            return true;
        }
        boolean remove = true;
        boolean drop = true;
        if (state.is(Blocks.TNT)) {
            PrimedTnt tnt = new PrimedTnt(this.level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, this.owner);
            this.level.addFreshEntity(tnt);
            drop = false;
        } else if (this.smelt) {
            if (wood(state)) {
                drop = false;
            } else {
                boolean placed = false;
                for (ItemStack d : this.drops(state, pos)) {
                    Smelting.Result result = Smelting.find(this.level, d);
                    if (result == null) {
                        continue;
                    }
                    ItemStack out = result.output().copy();
                    out.setCount(out.getCount() * d.getCount());
                    if (!placed && out.getItem() instanceof BlockItem && ((BlockItem) out.getItem()).getBlock() != state.getBlock()) {
                        placed = true;
                        remove = false;
                        this.level.setBlock(pos, ((BlockItem) out.getItem()).getBlock().defaultBlockState(), Block.UPDATE_ALL);
                    } else {
                        Block.popResource(this.level, pos, out);
                    }
                    drop = false;
                    this.power = 0.0F;
                }
            }
        }
        if (remove) {
            if (drop) {
                for (ItemStack d : this.drops(state, pos)) {
                    if (this.level.getRandom().nextFloat() < 0.9F) {
                        Block.popResource(this.level, pos, d);
                    }
                }
            }
            this.level.levelEvent(2001, pos, Block.getId(state));
            this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (this.level.getRandom().nextInt(10) == 0 && flammable(state)) {
                this.level.setBlock(pos, BaseFireBlock.getState(this.level, pos), Block.UPDATE_ALL);
            }
        }
        this.breaks--;
        return true;
    }

    /** Drops as if dug by hand with the right tool, which IC2's laser always got. */
    private List<ItemStack> drops(BlockState state, BlockPos pos) {
        return Block.getDrops(state, this.level, pos, this.level.getBlockEntity(pos), this.owner, new ItemStack(Items.NETHERITE_PICKAXE));
    }

    private static boolean canMine(BlockState state) {
        return !(state.is(Blocks.BRICKS) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK) || state.is(Blocks.GLASS)
                || !state.getFluidState().isEmpty() && state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock);
    }

    private static boolean wood(BlockState state) {
        for (TagKey<Block> tag : WOOD) {
            if (state.is(tag)) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static TagKey<Block>[] woodTags() {
        String[] ids = {"logs", "planks", "wooden_slabs", "wooden_stairs", "wooden_fences", "wooden_doors", "wooden_trapdoors"};
        TagKey<Block>[] tags = new TagKey[ids.length];
        for (int i = 0; i < ids.length; i++) {
            tags[i] = Tags.block("minecraft", ids[i]);
        }
        return tags;
    }

    private static boolean flammable(BlockState state) {
        //? if <1.20 {
        /*return state.getMaterial().isFlammable();
        *///?} else {
        return state.ignitedByLava();
        //?}
    }

    private void explode() {
        //? if <1.20 {
        /*this.level.explode(null, this.pos.x, this.pos.y, this.pos.z, 5.0F, net.minecraft.world.level.Explosion.BlockInteraction.BREAK);
        *///?} else {
        this.level.explode(null, this.pos.x, this.pos.y, this.pos.z, 5.0F, Level.ExplosionInteraction.BLOCK);
        //?}
    }

    /** Red dust along this step. */
    private void trail(Vec3 to) {
        Vec3 d = to.subtract(this.pos);
        for (int i = 0; i < 3; i++) {
            Vec3 at = this.pos.add(d.scale(i / 3.0));
            this.level.sendParticles(DustParticleOptions.REDSTONE, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }
}
