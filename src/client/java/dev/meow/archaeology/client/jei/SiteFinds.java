package dev.meow.archaeology.client.jei;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.meow.archaeology.ArchaeologyConfig;
import dev.meow.archaeology.ArchaeologyLoot;
import dev.meow.archaeology.ArchaeologyTags;
import dev.meow.archaeology.BrushTier;
import dev.meow.archaeology.MeowArchaeology;
import dev.meow.archaeology.compat.FletchingCompat;
import dev.meow.archaeology.site.OtherworldSites;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * What one dig site can give on top of (or, for Nether and End sites, instead of) vanilla finds, for JEI.
 *
 * <p>Read from the loot tables bundled in the mod jar, so JEI shows the defaults even on a server; a datapack that
 * overrides a table changes the drops but not this page. Chances are per brushed block and ignore luck.
 *
 * @param key          translation key suffix and loot table path under {@code meow_archaeology:archaeology/}
 * @param block        the suspicious block the find sits in
 * @param otherworldly the block only gives way to a netherite brush
 * @param replacesVanilla the find replaces the vanilla find of the block (vanilla sites); otherwise it is the whole table
 */
public record SiteFinds(String key, ItemStack block, boolean otherworldly, boolean replacesVanilla, List<Find> finds) {
    /** @param chance in percent, per brushed block */
    public record Find(ItemStack stack, int min, int max, double chance) {
    }

    public static List<SiteFinds> load() {
        List<SiteFinds> sites = new ArrayList<>();
        add(sites, "desert_pyramid", Items.SUSPICIOUS_SAND, false);
        add(sites, "desert_well", Items.SUSPICIOUS_SAND, false);
        add(sites, "ocean_ruin_warm", Items.SUSPICIOUS_SAND, false);
        add(sites, "ocean_ruin_cold", Items.SUSPICIOUS_GRAVEL, false);
        add(sites, "trail_ruins_common", Items.SUSPICIOUS_GRAVEL, false);
        add(sites, "trail_ruins_rare", Items.SUSPICIOUS_GRAVEL, false);
        add(sites, "nether/gravel", Items.SUSPICIOUS_GRAVEL, true);
        add(sites, "nether/soul_sand_valley", OtherworldSites.SUSPICIOUS_SOUL_SAND_ITEM, true);
        add(sites, "end/outer_islands", OtherworldSites.SUSPICIOUS_END_STONE_ITEM, true);
        return sites;
    }

    /** Brushes that uncover this site: every brush, or for Nether and End sites the otherworldly ones (unless turned off). */
    public List<ItemStack> brushes() {
        return brushes(otherworldly && ArchaeologyConfig.gameplay().otherworldlyBrush ? ArchaeologyTags.OTHERWORLDLY_BRUSHES : ArchaeologyTags.BRUSHES);
    }

    /** The brushes in a tag (brushes of other mods through {@code c:tools/brush} too), this mod's own if the tag is not loaded. */
    static List<ItemStack> brushes(TagKey<Item> tag) {
        List<ItemStack> brushes = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(tag).forEach(holder -> brushes.add(new ItemStack(holder)));
        if (!brushes.isEmpty()) return brushes;
        if (tag == ArchaeologyTags.BRUSHES) brushes.add(new ItemStack(Items.BRUSH));
        for (BrushTier tier : BrushTier.values()) {
            if (tag == ArchaeologyTags.BRUSHES || tier.otherworldly) brushes.add(new ItemStack(MeowArchaeology.BRUSHES.get(tier)));
        }
        return brushes;
    }

    public String translationKey() {
        return "jei.meow_archaeology.site." + key.replace('/', '.');
    }

    private static void add(List<SiteFinds> sites, String key, ItemLike block, boolean otherworldly) {
        // Finds other mods add at load time (see FletchingCompat), which the bundled JSON does not list.
        Map<Item, Integer> extra = new LinkedHashMap<>();
        Integer claspWeight = FletchingCompat.weights().get(ResourceKey.create(Registries.LOOT_TABLE, MeowArchaeology.id("archaeology/" + key)));
        if (claspWeight != null && FabricLoader.getInstance().isModLoaded(FletchingCompat.MOD_ID)) {
            BuiltInRegistries.ITEM.getOptional(FletchingCompat.CLASP).ifPresent(clasp -> extra.put(clasp, claspWeight));
        }
        List<Find> finds = read("data/" + MeowArchaeology.MOD_ID + "/loot_table/archaeology/" + key + ".json", extra);
        if (finds.isEmpty()) return;
        // At vanilla sites the settings change how often this mod's table rolls; the share of each find stays the same.
        int percent = ArchaeologyConfig.gameplay().findsChance;
        double single = finds.stream().mapToDouble(Find::chance).sum() / 100;
        if (!otherworldly && percent != 100 && single > 0) {
            double factor = ArchaeologyLoot.chanceWithSettings(single, percent) / single;
            finds = finds.stream().map(f -> new Find(f.stack(), f.min(), f.max(), f.chance() * factor)).toList();
        }
        sites.add(new SiteFinds(key, new ItemStack(block), otherworldly, !otherworldly, finds));
    }

    private static List<Find> read(String path, Map<Item, Integer> extra) {
        Path file = FabricLoader.getInstance().getModContainer(MeowArchaeology.MOD_ID).flatMap(mod -> mod.findPath(path)).orElse(null);
        if (file == null) return List.of();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return parse(JsonParser.parseReader(reader).getAsJsonObject(), extra);
        } catch (IOException | RuntimeException e) {
            MeowArchaeology.LOGGER.warn("JEI: could not read {}", path, e);
            return List.of();
        }
    }

    /** Single-roll pools of item and empty entries, which is all this mod's archaeology tables use. */
    static List<Find> parse(JsonObject table, Map<Item, Integer> extra) {
        List<Find> finds = new ArrayList<>();
        for (JsonElement poolElement : table.getAsJsonArray("pools")) {
            JsonArray entries = poolElement.getAsJsonObject().getAsJsonArray("entries");
            int total = 0;
            for (JsonElement entry : entries) total += weight(entry.getAsJsonObject());
            for (int weight : extra.values()) total += weight;
            if (total <= 0) continue;
            for (JsonElement element : entries) {
                JsonObject entry = element.getAsJsonObject();
                if (!"minecraft:item".equals(entry.get("type").getAsString())) continue;
                Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(entry.get("name").getAsString())).orElse(null);
                if (item == null || item == Items.AIR) continue;
                int[] count = count(entry);
                finds.add(new Find(new ItemStack(item, count[0]), count[0], count[1], 100.0 * weight(entry) / total));
            }
            for (var find : extra.entrySet()) finds.add(new Find(new ItemStack(find.getKey()), 1, 1, 100.0 * find.getValue() / total));
            extra = Map.of(); // one pool only
        }
        return finds;
    }

    private static int weight(JsonObject entry) {
        return entry.has("weight") ? entry.get("weight").getAsInt() : 1;
    }

    private static int[] count(JsonObject entry) {
        List<JsonElement> modifiers = new ArrayList<>();
        for (String field : new String[] {"modifier", "functions"}) {
            JsonElement value = entry.get(field);
            if (value == null) continue;
            if (value.isJsonArray()) value.getAsJsonArray().forEach(modifiers::add);
            else modifiers.add(value);
        }
        for (JsonElement element : modifiers) {
            JsonObject modifier = element.getAsJsonObject();
            String type = modifier.has("type") ? modifier.get("type").getAsString() : modifier.has("function") ? modifier.get("function").getAsString() : "";
            if (!type.equals("minecraft:set_count")) continue;
            JsonElement count = modifier.get("count");
            if (count.isJsonPrimitive()) return new int[] {count.getAsInt(), count.getAsInt()};
            JsonObject range = count.getAsJsonObject();
            if (range.has("min") && range.has("max")) {
                return new int[] {(int) Math.floor(range.get("min").getAsDouble()), (int) Math.floor(range.get("max").getAsDouble())};
            }
        }
        return new int[] {1, 1};
    }
}
