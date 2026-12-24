package com.industriallegacy.recipe;

import com.industriallegacy.config.ILConfig;
import com.industriallegacy.migration.Ic2Migration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Which items the recycler turns into scrap. Anything can go in and is used up; one in eight
 * gives scrap unless the config lists it. A non-empty whitelist replaces the blacklist.
 */
public final class Recycler {
    public static final int CHANCE = 8;
    private static List<Entry> blacklist;
    private static List<Entry> whitelist;

    private Recycler() {
    }

    private static final class Entry {
        final Item item;
        final List<TagKey<Item>> tags;

        Entry(Item item, List<TagKey<Item>> tags) {
            this.item = item;
            this.tags = tags;
        }

        boolean matches(ItemStack stack) {
            if (this.item != null) {
                return stack.is(this.item);
            }
            for (TagKey<Item> tag : this.tags) {
                if (stack.is(tag)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static boolean givesScrap(ItemStack stack) {
        if (blacklist == null) {
            blacklist = parse(ILConfig.balance.recyclerBlacklist.get());
            whitelist = parse(ILConfig.balance.recyclerWhitelist.get());
        }
        return whitelist.isEmpty() ? !anyMatch(blacklist, stack) : anyMatch(whitelist, stack);
    }

    private static boolean anyMatch(List<Entry> entries, ItemStack stack) {
        for (Entry entry : entries) {
            if (entry.matches(stack)) {
                return true;
            }
        }
        return false;
    }

    private static List<Entry> parse(String value) {
        if (value == null || value.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<Entry> entries = new ArrayList<>();
        for (String raw : value.split(",")) {
            String id = raw.trim();
            if (id.isEmpty()) {
                continue;
            }
            boolean tag = id.startsWith("#");
            if (tag) {
                id = id.substring(1);
            }
            if (id.startsWith(Ic2Migration.IC2_NAMESPACE + ":")) {
                id = "industriallegacy" + id.substring(Ic2Migration.IC2_NAMESPACE.length());
            }
            if (tag) {
                entries.add(new Entry(null, MachineRecipes.tags(id)));
            } else {
                Optional<Item> item = MachineRecipes.item(id);
                item.ifPresent(value1 -> entries.add(new Entry(value1, Collections.emptyList())));
            }
        }
        return entries;
    }
}
