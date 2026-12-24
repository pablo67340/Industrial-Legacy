package com.industriallegacy.compat;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
//? if <1.20 {
/*import net.minecraft.world.level.block.WoodButtonBlock;
*///?} else {
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
//?}
//? if >=1.21.11 {
/*import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
*///?}

/** Vanilla block types whose constructors changed after 1.19. Wooden ones sound like oak. */
public final class WoodParts {
    private WoodParts() {
    }

    public static Block leaves(Properties props) {
        //? if >=1.21.11 {
        /*return new UntintedParticleLeavesBlock(0.01F, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF4F7A2A), props);
        *///?} else {
        return new LeavesBlock(props);
        //?}
    }

    public static Block button(Properties props) {
        //? if <1.20 {
        /*return new WoodButtonBlock(props);
        *///?} else if <1.20.6 {
        /*return new ButtonBlock(props, BlockSetType.OAK, 30, true);
        *///?} else {
        return new ButtonBlock(BlockSetType.OAK, 30, props);
        //?}
    }

    public static Block pressurePlate(Properties props) {
        //? if <1.20 {
        /*return new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, props);
        *///?} else if <1.20.6 {
        /*return new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, props, BlockSetType.OAK);
        *///?} else {
        return new PressurePlateBlock(BlockSetType.OAK, props);
        //?}
    }

    public static Block door(Properties props) {
        //? if <1.20 {
        /*return new DoorBlock(props);
        *///?} else if <1.20.6 {
        /*return new DoorBlock(props, BlockSetType.OAK);
        *///?} else {
        return new DoorBlock(BlockSetType.OAK, props);
        //?}
    }

    /** A door that, like iron, only redstone opens. */
    public static Block metalDoor(Properties props) {
        //? if <1.20 {
        /*return new DoorBlock(props);
        *///?} else if <1.20.6 {
        /*return new DoorBlock(props, BlockSetType.IRON);
        *///?} else {
        return new DoorBlock(BlockSetType.IRON, props);
        //?}
    }

    public static Block glass(Properties props) {
        //? if <1.20.6 {
        /*return new net.minecraft.world.level.block.GlassBlock(props);
        *///?} else {
        return new net.minecraft.world.level.block.TransparentBlock(props) { };
        //?}
    }

    public static Block trapdoor(Properties props) {
        //? if <1.20 {
        /*return new TrapDoorBlock(props);
        *///?} else if <1.20.6 {
        /*return new TrapDoorBlock(props, BlockSetType.OAK);
        *///?} else {
        return new TrapDoorBlock(BlockSetType.OAK, props);
        //?}
    }

    public static Block fenceGate(Properties props) {
        //? if <1.20 {
        /*return new FenceGateBlock(props);
        *///?} else if <1.20.6 {
        /*return new FenceGateBlock(props, WoodType.OAK);
        *///?} else {
        return new FenceGateBlock(WoodType.OAK, props);
        //?}
    }
}
