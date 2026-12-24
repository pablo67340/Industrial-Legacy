package com.industriallegacy.registry;

import com.industriallegacy.compat.Registration;
import com.industriallegacy.compat.Registration.Kind;
import com.industriallegacy.compat.Types;
import com.industriallegacy.menu.MachineMenu;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
    private static final Map<MachineMenu.Kind, Supplier<MenuType<MachineMenu>>> TYPES = new EnumMap<>(MachineMenu.Kind.class);

    private ModMenus() {
    }

    public static void init() {
        for (MachineMenu.Kind kind : MachineMenu.Kind.values()) {
            TYPES.put(kind, Registration.register(Kind.MENU, kind.name().toLowerCase(Locale.ROOT),
                    () -> Types.menu((id, inventory, pos) -> MachineMenu.client(kind, id, inventory, pos))));
        }
    }

    public static MenuType<MachineMenu> type(MachineMenu.Kind kind) {
        return TYPES.get(kind).get();
    }
}
