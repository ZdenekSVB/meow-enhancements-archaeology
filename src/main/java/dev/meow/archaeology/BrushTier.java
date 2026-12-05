package dev.meow.archaeology;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Brush tiers. The vanilla copper brush is the baseline: 64 durability, one stroke every 10 ticks.
 *
 * @param strokeInterval ticks between strokes; vanilla is 10, so 5 brushes twice as fast
 * @param luck           luck added while held in the main hand (raises rare finds that have quality)
 * @param otherworldly   can uncover Nether and End finds
 */
public enum BrushTier {
    GOLDEN("golden_brush", 24, 5, 0, false, Items.GOLD_INGOT),
    DIAMOND("diamond_brush", 512, 10, 0, false, Items.DIAMOND),
    EMERALD("emerald_brush", 128, 10, 3, false, Items.EMERALD),
    NETHERITE("netherite_brush", 1024, 10, 0, true, Items.NETHERITE_INGOT);

    public static final int VANILLA_STROKE_INTERVAL = 10;

    public final String name;
    public final int durability;
    public final int strokeInterval;
    public final int luck;
    public final boolean otherworldly;
    public final Item repairItem;

    BrushTier(String name, int durability, int strokeInterval, int luck, boolean otherworldly, Item repairItem) {
        this.name = name;
        this.durability = durability;
        this.strokeInterval = strokeInterval;
        this.luck = luck;
        this.otherworldly = otherworldly;
        this.repairItem = repairItem;
    }
}
