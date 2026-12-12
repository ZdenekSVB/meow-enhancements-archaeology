package dev.meow.archaeology;

import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactItem;
import dev.meow.archaeology.artifact.ArtifactPieceItem;
import dev.meow.archaeology.artifact.ArtifactSite;
import dev.meow.archaeology.artifact.EncrustedFragmentItem;
import dev.meow.archaeology.workshop.ArchaeologistTableBlock;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import dev.meow.archaeology.workshop.ArchaeologistTableMenu;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Fragments, pieces, artifacts and the archaeologist's table. */
public final class ArchaeologyContent {
    public static final Map<ArtifactSite, EncrustedFragmentItem> FRAGMENTS = new EnumMap<>(ArtifactSite.class);
    public static final Map<Artifact, ArtifactPieceItem> PIECES = new EnumMap<>(Artifact.class);
    public static final Map<Artifact, ArtifactItem> ARTIFACTS = new EnumMap<>(Artifact.class);

    static {
        for (ArtifactSite site : ArtifactSite.values()) {
            String name = site.name + "_encrusted_fragment";
            FRAGMENTS.put(site, item(name, new EncrustedFragmentItem(site, properties(name))));
        }
        for (Artifact artifact : Artifact.values()) {
            boolean fireproof = artifact.site == ArtifactSite.NETHER;
            String piece = artifact.name + "_piece";
            Item.Properties pieceProperties = properties(piece);
            if (fireproof) pieceProperties.fireResistant();
            PIECES.put(artifact, item(piece, new ArtifactPieceItem(artifact, pieceProperties)));
            Item.Properties artifactProperties = properties(artifact.name).stacksTo(1)
                .rarity(artifact.strong ? Rarity.EPIC : Rarity.RARE);
            if (fireproof) artifactProperties.fireResistant();
            ARTIFACTS.put(artifact, item(artifact.name, new ArtifactItem(artifact, artifactProperties)));
        }
    }

    public static final Block TABLE = Registry.register(BuiltInRegistries.BLOCK, MeowArchaeology.id("archaeologist_table"),
        new ArchaeologistTableBlock(BlockBehaviour.Properties.of()
            .setId(ResourceKey.create(Registries.BLOCK, MeowArchaeology.id("archaeologist_table")))
            .mapColor(MapColor.WOOD).strength(2.5f).sound(BlockSoundSets.WOOD).ignitedByLava()));
    public static final BlockItem TABLE_ITEM = item("archaeologist_table",
        new BlockItem(TABLE, properties("archaeologist_table").useBlockDescriptionPrefix()));
    public static final BlockEntityType<ArchaeologistTableBlockEntity> TABLE_ENTITY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, MeowArchaeology.id("archaeologist_table"),
        new BlockEntityType<>(ArchaeologistTableBlockEntity::new, Set.of(TABLE)));
    public static final MenuType<ArchaeologistTableMenu> TABLE_MENU = Registry.register(BuiltInRegistries.MENU,
        MeowArchaeology.id("archaeologist_table"), new MenuType<>(ArchaeologistTableMenu::new, FeatureFlags.VANILLA_SET));
    public static final ResourceKey<CreativeModeTab> TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, MeowArchaeology.id("archaeology"));

    private ArchaeologyContent() {
    }

    private static Item.Properties properties(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, MeowArchaeology.id(name)));
    }

    private static <T extends Item> T item(String name, T item) {
        Identifier id = MeowArchaeology.id(name);
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    static void initialize() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB, FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.meow_archaeology.archaeology"))
            .icon(() -> new ItemStack(ARTIFACTS.get(Artifact.SUN_DISK)))
            .displayItems((parameters, entries) -> {
                entries.accept(TABLE_ITEM);
                entries.accept(dev.meow.archaeology.site.OtherworldSites.SUSPICIOUS_SOUL_SAND_ITEM);
                entries.accept(dev.meow.archaeology.site.OtherworldSites.SUSPICIOUS_END_STONE_ITEM);
                MeowArchaeology.BRUSHES.values().forEach(entries::accept);
                FRAGMENTS.values().forEach(entries::accept);
                for (Artifact artifact : Artifact.values()) {
                    entries.accept(PIECES.get(artifact));
                    entries.accept(ARTIFACTS.get(artifact));
                }
            }).build());
    }
}
