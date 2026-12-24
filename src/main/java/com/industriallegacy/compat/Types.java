package com.industriallegacy.compat;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
//? if forge {
/*import net.minecraftforge.common.extensions.IForgeMenuType;
*///?} else if neoforge {
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
//?} else if <1.20.6 {
/*import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
*///?} else if <26.1 {
/*import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
*///?} else {
/*import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
*///?}
//? if forge && <1.20.6 {
/*import net.minecraftforge.network.NetworkHooks;
*///?}

/** Block entity types and block-bound menus, whose constructors and opening calls differ per loader. */
public final class Types {
    private Types() {
    }

    public interface BlockEntityFactory<T extends BlockEntity> {
        T create(BlockPos pos, BlockState state);
    }

    public interface MenuFactory<M extends AbstractContainerMenu> {
        M create(int id, Inventory inventory, BlockPos pos);
    }

    @SafeVarargs
    public static <T extends BlockEntity> BlockEntityType<T> blockEntity(BlockEntityFactory<T> factory, Supplier<? extends Block>... blocks) {
        Block[] valid = new Block[blocks.length];
        for (int i = 0; i < blocks.length; i++) {
            valid[i] = blocks[i].get();
        }
        //? if fabric && >=1.21.2 {
        /*return net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.<T>create(factory::create, valid).build();
        *///?} else if >=1.21.2 {
        /*return new BlockEntityType<>(factory::create, java.util.Set.of(valid));
        *///?} else {
        return BlockEntityType.Builder.of(factory::create, valid).build(null);
        //?}
    }

    /** A menu type whose client copy is built from the block position sent when it opens. */
    public static <M extends AbstractContainerMenu> MenuType<M> menu(MenuFactory<M> factory) {
        //? if forge {
        /*return IForgeMenuType.create((id, inv, buf) -> factory.create(id, inv, buf.readBlockPos()));
        *///?} else if neoforge {
        return IMenuTypeExtension.create((id, inv, buf) -> factory.create(id, inv, buf.readBlockPos()));
        //?} else if <1.20.6 {
        /*return new ExtendedScreenHandlerType<>((id, inv, buf) -> factory.create(id, inv, buf.readBlockPos()));
        *///?} else if <26.1 {
        /*return new ExtendedScreenHandlerType<>(factory::create, BlockPos.STREAM_CODEC);
        *///?} else {
        /*return new ExtendedMenuType<>(factory::create, BlockPos.STREAM_CODEC);
        *///?}
    }

    public static void open(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        //? if forge && <1.20.6 {
        /*NetworkHooks.openScreen(player, provider, pos);
        *///?} else if forgelike {
        player.openMenu(provider, pos);
        //?} else if <1.20.6 {
        /*player.openMenu(new ExtendedScreenHandlerFactory() {
            @Override
            public void writeScreenOpeningData(ServerPlayer p, FriendlyByteBuf buf) {
                buf.writeBlockPos(pos);
            }

            @Override
            public Component getDisplayName() {
                return provider.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                return provider.createMenu(id, inventory, p);
            }
        });
        *///?} else if <26.1 {
        /*player.openMenu(new ExtendedScreenHandlerFactory<BlockPos>() {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer p) {
                return pos;
            }

            @Override
            public Component getDisplayName() {
                return provider.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                return provider.createMenu(id, inventory, p);
            }
        });
        *///?} else {
        /*player.openMenu(new ExtendedMenuProvider<BlockPos>() {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer p) {
                return pos;
            }

            @Override
            public Component getDisplayName() {
                return provider.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                return provider.createMenu(id, inventory, p);
            }
        });
        *///?}
    }
}
