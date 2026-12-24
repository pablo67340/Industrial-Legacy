package com.industriallegacy.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.industriallegacy.IndustrialLegacy;
import com.industriallegacy.compat.Ids;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=1.20 {
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
//?} else {
/*import net.minecraft.core.Registry;
*///?}

/**
 * Recipes for the item processing machines, read from the table the resource script writes.
 * Entries naming items that are not registered are skipped, so the table can list the full set.
 * Tags written as {@code #c:kind/material} also match the forge: and old Fabric names.
 */
public final class MachineRecipes {
    private static final String TABLE = "/industriallegacy/machine_recipes.json";
    private static Map<String, List<Recipe>> recipes;

    private MachineRecipes() {
    }

    public static final class Recipe {
        private final Item item;
        private final List<TagKey<Item>> tags;
        public final int count;
        private final Item output;
        private final int outputCount;

        Recipe(Item item, List<TagKey<Item>> tags, int count, Item output, int outputCount) {
            this.item = item;
            this.tags = tags;
            this.count = count;
            this.output = output;
            this.outputCount = outputCount;
        }

        public ItemStack output() {
            return new ItemStack(this.output, this.outputCount);
        }

        public boolean accepts(ItemStack stack) {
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

    /** The recipe that takes {@code stack} in {@code machine}, ignoring how many there are. */
    public static Recipe find(String machine, ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (Recipe recipe : table().getOrDefault(machine, Collections.emptyList())) {
            if (recipe.accepts(stack)) {
                return recipe;
            }
        }
        return null;
    }

    private static synchronized Map<String, List<Recipe>> table() {
        if (recipes == null) {
            recipes = load();
        }
        return recipes;
    }

    private static Map<String, List<Recipe>> load() {
        Map<String, List<Recipe>> map = new HashMap<>();
        try (InputStream stream = MachineRecipes.class.getResourceAsStream(TABLE)) {
            if (stream == null) {
                IndustrialLegacy.LOGGER.error("Missing machine recipe table {}", TABLE);
                return map;
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                for (Map.Entry<String, JsonElement> machine : root.entrySet()) {
                    List<Recipe> list = new ArrayList<>();
                    for (JsonElement element : machine.getValue().getAsJsonArray()) {
                        Recipe recipe = parse(element.getAsJsonObject());
                        if (recipe != null) {
                            list.add(recipe);
                        }
                    }
                    map.put(machine.getKey(), list);
                }
            }
        } catch (Exception e) {
            IndustrialLegacy.LOGGER.error("Could not read machine recipe table", e);
        }
        return map;
    }

    private static Recipe parse(JsonObject json) {
        String in = json.get("in").getAsString();
        int count = json.has("count") ? json.get("count").getAsInt() : 1;
        JsonArray out = json.getAsJsonArray("out");
        Optional<Item> output = item(out.get(0).getAsString());
        if (!output.isPresent()) {
            return null;
        }
        int outputCount = out.get(1).getAsInt();
        if (in.startsWith("#")) {
            return new Recipe(null, tags(in.substring(1)), count, output.get(), outputCount);
        }
        Optional<Item> item = item(in);
        return item.map(value -> new Recipe(value, Collections.emptyList(), count, output.get(), outputCount)).orElse(null);
    }

    private static ResourceLocation id(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? Ids.of("minecraft", id) : Ids.of(id.substring(0, colon), id.substring(colon + 1));
    }

    static Optional<Item> item(String id) {
        //? if >=1.20 {
        return BuiltInRegistries.ITEM.getOptional(id(id));
        //?} else {
        /*return Registry.ITEM.getOptional(id(id));
        *///?}
    }

    static List<TagKey<Item>> tags(String id) {
        ResourceLocation rl = id(id);
        List<TagKey<Item>> tags = new ArrayList<>();
        tags.add(tag(rl));
        if ("c".equals(rl.getNamespace())) {
            String path = rl.getPath();
            tags.add(tag(Ids.of("forge", path)));
            int slash = path.indexOf('/');
            if (slash > 0) {
                tags.add(tag(Ids.of("c", path.substring(slash + 1) + "_" + path.substring(0, slash))));
            }
        }
        return tags;
    }

    private static TagKey<Item> tag(ResourceLocation id) {
        //? if >=1.20 {
        return TagKey.create(Registries.ITEM, id);
        //?} else {
        /*return TagKey.create(Registry.ITEM_REGISTRY, id);
        *///?}
    }
}
