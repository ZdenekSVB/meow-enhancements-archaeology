package dev.meow.archaeology;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.Item;

/** A brush "from another mod": only in c:tools/brush (test data), never in this mod's own lists. */
public final class TestContent implements ModInitializer {
    public static final Identifier FOREIGN_BRUSH_ID = Identifier.fromNamespaceAndPath("meow_archaeology_test", "foreign_brush");
    public static Item foreignBrush;

    @Override
    public void onInitialize() {
        foreignBrush = Registry.register(BuiltInRegistries.ITEM, FOREIGN_BRUSH_ID,
            new BrushItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, FOREIGN_BRUSH_ID)).durability(64)));
    }
}
