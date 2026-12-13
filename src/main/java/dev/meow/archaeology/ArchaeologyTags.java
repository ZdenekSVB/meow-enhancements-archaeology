package dev.meow.archaeology;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ArchaeologyTags {
    /** Every brush, vanilla included. */
    public static final TagKey<Item> BRUSHES = TagKey.create(Registries.ITEM, MeowArchaeology.id("brushes"));
    /** Brushes that can uncover Nether and End finds. */
    /** Upgrades a diamond brush to netherite and repairs it: netherite ingots, also those of Advanced Netherite. */
    public static final TagKey<Item> NETHERITE_BRUSH_MATERIALS = TagKey.create(Registries.ITEM, MeowArchaeology.id("netherite_brush_materials"));
    public static final TagKey<Item> OTHERWORLDLY_BRUSHES = TagKey.create(Registries.ITEM, MeowArchaeology.id("otherworldly_brushes"));
    /** Suspicious blocks that only an otherworldly brush can uncover. */
    public static final TagKey<Block> NEEDS_OTHERWORLDLY_BRUSH = TagKey.create(Registries.BLOCK, MeowArchaeology.id("needs_otherworldly_brush"));

    private ArchaeologyTags() {
    }
}
