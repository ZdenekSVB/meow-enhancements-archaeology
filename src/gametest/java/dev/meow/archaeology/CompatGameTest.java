package dev.meow.archaeology;

import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactSite;
import dev.meow.archaeology.compat.SuspiciousTooltip;
import dev.meow.archaeology.compat.TableTooltip;
import dev.meow.archaeology.site.OtherworldSites;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;

/** Compatibility with other mods: c:tools/brush, the settings, and the Jade / WTHIT lines. */
public final class CompatGameTest {
    private static final BlockPos SPOT = new BlockPos(1, 2, 1);
    private static final TagKey<net.minecraft.world.item.Item> C_BRUSH =
        TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "tools/brush"));

    /** Changes the gameplay settings for one check and always puts the defaults back. */
    private static void withSettings(Consumer<ArchaeologyConfig.Gameplay> change, Runnable check) {
        var saved = ArchaeologyConfig.local().gameplay;
        var changed = new ArchaeologyConfig.Gameplay();
        change.accept(changed);
        ArchaeologyConfig.local().gameplay = changed;
        try {
            check.run();
        } finally {
            ArchaeologyConfig.local().gameplay = saved;
        }
    }

    @GameTest
    public void brushesShareTheConventionTag(GameTestHelper test) {
        for (var brush : MeowArchaeology.BRUSHES.values())
            test.assertTrue(new ItemStack(brush).is(C_BRUSH), brush + " must be in c:tools/brush");
        test.assertTrue(new ItemStack(Items.BRUSH).is(ArchaeologyTags.BRUSHES), "vanilla brush is a brush");
        test.assertTrue(new ItemStack(TestContent.foreignBrush).is(ArchaeologyTags.BRUSHES), "a brush from c:tools/brush counts as a brush");
        test.assertFalse(new ItemStack(TestContent.foreignBrush).is(ArchaeologyTags.OTHERWORLDLY_BRUSHES), "foreign brush is not otherworldly");
        test.succeed();
    }

    @GameTest(maxTicks = 100)
    public void tableCleansWithBrushOfAnotherMod(GameTestHelper test) {
        test.setBlock(SPOT, ArchaeologyContent.TABLE);
        var table = test.getBlockEntity(SPOT, ArchaeologistTableBlockEntity.class);
        ItemStack brush = new ItemStack(TestContent.foreignBrush);
        test.assertTrue(table.canPlaceItem(ArchaeologistTableBlockEntity.BRUSH, brush), "table must take a c:tools/brush brush");
        table.setItem(ArchaeologistTableBlockEntity.FRAGMENT, new ItemStack(ArchaeologyContent.FRAGMENTS.get(ArtifactSite.DESERT)));
        table.setItem(ArchaeologistTableBlockEntity.BRUSH, brush);
        test.succeedWhen(() -> {
            test.assertTrue(table.getItem(ArchaeologistTableBlockEntity.FRAGMENT).isEmpty(), "fragment cleaned with the foreign brush");
            test.assertTrue(!table.getItem(ArchaeologistTableBlockEntity.GRID).isEmpty(), "piece in the grid");
        });
    }

    @GameTest
    public void settingsChangeCleaningAndBrushSpeed(GameTestHelper test) {
        ItemStack plain = new ItemStack(Items.BRUSH);
        ItemStack golden = new ItemStack(MeowArchaeology.BRUSHES.get(BrushTier.GOLDEN));
        test.assertTrue(ArchaeologistTableBlockEntity.cleaningTime(plain) == 40, "default: 2 s with a plain brush");
        test.assertTrue(ArchaeologistTableBlockEntity.cleaningTime(golden) == 20, "default: golden brush twice as fast");
        withSettings(g -> g.cleaningSeconds = 5, () -> {
            test.assertTrue(ArchaeologistTableBlockEntity.cleaningTime(plain) == 100, "5 s with a plain brush");
            test.assertTrue(ArchaeologistTableBlockEntity.cleaningTime(golden) == 50, "golden brush still twice as fast");
        });
        withSettings(g -> g.fastBrushes = false, () -> {
            test.assertTrue(ArchaeologistTableBlockEntity.cleaningTime(golden) == 40, "slow golden brush cleans like a plain one");
            test.assertTrue(ArchaeologyBrushItem.strokeInterval(golden) == BrushTier.VANILLA_STROKE_INTERVAL, "slow golden brush strokes like vanilla");
        });
        test.succeed();
    }

    @GameTest
    public void findsChanceScalesRolls(GameTestHelper test) {
        RandomSource random = RandomSource.create(1L);
        test.assertTrue(ArchaeologyLoot.attempts(100, random) == 1, "100 % is one roll");
        test.assertTrue(ArchaeologyLoot.attempts(0, random) == 0, "0 % is no roll");
        test.assertTrue(ArchaeologyLoot.attempts(300, random) == 3, "300 % is three rolls");
        int rolls = 0;
        for (int i = 0; i < 1000; i++) rolls += ArchaeologyLoot.attempts(150, random);
        test.assertTrue(rolls > 1400 && rolls < 1600, "150 % averages one and a half rolls, got " + rolls);
        test.assertTrue(Math.abs(ArchaeologyLoot.chanceWithSettings(0.1, 100) - 0.1) < 1e-9, "100 % keeps the chance");
        test.assertTrue(Math.abs(ArchaeologyLoot.chanceWithSettings(0.1, 200) - 0.19) < 1e-9, "two rolls of 10 % give 19 %");
        test.assertTrue(ArchaeologyLoot.chanceWithSettings(0.1, 0) == 0, "0 % gives nothing");
        test.succeed();
    }

    @GameTest
    public void otherworldlyBrushCanBeTurnedOff(GameTestHelper test) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        withSettings(g -> g.otherworldlyBrush = false, () -> {
            test.setBlock(SPOT.below(), Blocks.STONE);
            test.setBlock(SPOT, OtherworldSites.SUSPICIOUS_SOUL_SAND);
            var entity = test.getBlockEntity(SPOT, BrushableBlockEntity.class);
            entity.setLootTable(OtherworldSites.SOUL_SAND_VALLEY, 11L);
            boolean done = false;
            long time = test.getLevel().getGameTime();
            for (int stroke = 0; stroke < 12 && !done; stroke++)
                done = entity.brush(time + stroke * 10L, test.getLevel(), player, Direction.UP, new ItemStack(Items.BRUSH));
            test.assertTrue(done, "with the setting off, a plain brush uncovers Nether finds");
            var data = new CompoundTag();
            SuspiciousTooltip.write(data, entity);
            test.assertTrue(SuspiciousTooltip.lines(data).isEmpty(), "no netherite line while the setting is off");
        });
        var line = suspiciousLines(test, OtherworldSites.SUSPICIOUS_END_STONE, null);
        test.assertTrue(line.size() == 1 && key(line.get(0)).equals("meow_archaeology.tooltip.needs_netherite_brush")
            && line.get(0).getStyle().getColor().equals(net.minecraft.network.chat.TextColor.fromLegacyFormat(ChatFormatting.GRAY)),
            "suspicious end stone says it needs a netherite brush: " + line);
        test.assertTrue(suspiciousLines(test, Blocks.SUSPICIOUS_GRAVEL, OtherworldSites.NETHER_GRAVEL).size() == 1,
            "suspicious gravel of a Nether site needs a netherite brush");
        test.assertTrue(suspiciousLines(test, Blocks.SUSPICIOUS_SAND, table("minecraft", "archaeology/desert_pyramid")).isEmpty(),
            "overworld suspicious sand needs no special brush");
        test.assertTrue(suspiciousLines(test, Blocks.SUSPICIOUS_SAND, table("mes", "archaeology/end_sand")).isEmpty(),
            "suspicious sand of another mod's End structure needs no special brush");
        test.succeed();
    }

    private static List<Component> suspiciousLines(GameTestHelper test, net.minecraft.world.level.block.Block block,
                                                   @org.jspecify.annotations.Nullable ResourceKey<LootTable> lootTable) {
        test.setBlock(SPOT.below(), Blocks.STONE);
        test.setBlock(SPOT, block);
        var entity = test.getBlockEntity(SPOT, BrushableBlockEntity.class);
        if (lootTable != null) entity.setLootTable(lootTable, 5L);
        var data = new CompoundTag();
        SuspiciousTooltip.write(data, entity);
        return SuspiciousTooltip.lines(data);
    }

    private static ResourceKey<LootTable> table(String namespace, String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(namespace, path));
    }

    /** Advanced Netherite: its netherite ingots upgrade and repair the netherite brush like the vanilla ingot. */
    @GameTest
    public void advancedNetheriteIngotsMakeNetheriteBrushes(GameTestHelper test) {
        ItemStack brush = new ItemStack(MeowArchaeology.BRUSHES.get(BrushTier.NETHERITE));
        test.assertTrue(new ItemStack(Items.NETHERITE_INGOT).is(ArchaeologyTags.NETHERITE_BRUSH_MATERIALS), "netherite ingot is a material");
        test.assertTrue(brush.isValidRepairItem(new ItemStack(Items.NETHERITE_INGOT)), "netherite ingot repairs the brush");
        test.assertFalse(brush.isValidRepairItem(new ItemStack(Items.DIAMOND)), "diamond does not repair the netherite brush");
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("advancednetherite")) {
            for (String name : new String[] {"netherite_iron_ingot", "netherite_gold_ingot", "netherite_emerald_ingot", "netherite_diamond_ingot"}) {
                var ingot = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("advancednetherite", name)));
                test.assertTrue(!ingot.isEmpty() && ingot.is(ArchaeologyTags.NETHERITE_BRUSH_MATERIALS) && brush.isValidRepairItem(ingot),
                    "Advanced Netherite " + name + " must work like netherite");
            }
        }
        test.succeed();
    }

    @GameTest(maxTicks = 100)
    public void tableTooltipShowsCleaningAndAssembly(GameTestHelper test) {
        test.setBlock(SPOT, ArchaeologyContent.TABLE);
        var table = test.getBlockEntity(SPOT, ArchaeologistTableBlockEntity.class);
        var empty = new CompoundTag();
        TableTooltip.write(empty, table);
        test.assertTrue(keys(TableTooltip.lines(empty)).equals(List.of("meow_archaeology.tooltip.table.idle")), "empty table: " + TableTooltip.lines(empty));
        test.assertTrue(TableTooltip.lines(new CompoundTag()).isEmpty(), "no server data, no lines");

        table.setItem(ArchaeologistTableBlockEntity.FRAGMENT, new ItemStack(ArchaeologyContent.FRAGMENTS.get(ArtifactSite.DESERT), 3));
        var piece = ArchaeologyContent.PIECES.get(Artifact.SCARAB_AMULET);
        for (int i = 0; i < Artifact.SCARAB_AMULET.piecesNeeded(); i++) table.setItem(ArchaeologistTableBlockEntity.GRID + i, new ItemStack(piece));
        var noBrush = new CompoundTag();
        TableTooltip.write(noBrush, table);
        var lines = TableTooltip.lines(noBrush);
        test.assertTrue(keys(lines).equals(List.of("meow_archaeology.tooltip.table.no_brush", "meow_archaeology.tooltip.table.ready")),
            "table without brush: " + lines);
        test.assertTrue(lines.get(1).getString().startsWith("✦ "), "ready artifact starts with ✦");
        assertStyle(test, lines, ChatFormatting.GRAY, ChatFormatting.DARK_AQUA);

        table.setItem(ArchaeologistTableBlockEntity.GRID + Artifact.SCARAB_AMULET.piecesNeeded() - 1, ItemStack.EMPTY);
        table.setItem(ArchaeologistTableBlockEntity.BRUSH, new ItemStack(Items.BRUSH));
        test.runAfterDelay(10, () -> {
            var cleaning = new CompoundTag();
            TableTooltip.write(cleaning, table);
            var now = TableTooltip.lines(cleaning);
            test.assertTrue(keys(now).equals(List.of("meow_archaeology.tooltip.table.cleaning", "meow_archaeology.tooltip.table.assembling")),
                "cleaning table: " + now);
            assertStyle(test, now, ChatFormatting.GRAY, ChatFormatting.DARK_GRAY);
            test.succeed();
        });
    }

    @GameTest
    public void settingsSurviveTheNetwork(GameTestHelper test) {
        var sent = new ArchaeologyConfig.Gameplay();
        sent.findsChance = 250;
        sent.otherworldSites = 0;
        sent.cleaningSeconds = 7;
        sent.fastBrushes = false;
        var buffer = Unpooled.buffer();
        ArchaeologyConfig.Sync.CODEC.encode(buffer, new ArchaeologyConfig.Sync(sent));
        var got = ArchaeologyConfig.Sync.CODEC.decode(buffer).values();
        test.assertTrue(got.findsChance == 250 && got.otherworldSites == 0 && got.cleaningSeconds == 7 && !got.fastBrushes
            && got.otherworldlyBrush, "settings after the network: " + got.findsChance + "/" + got.otherworldSites + "/" + got.cleaningSeconds);
        test.succeed();
    }

    private static String key(Component line) {
        return line.getContents() instanceof TranslatableContents t ? t.getKey() : line.getString();
    }

    private static List<String> keys(List<Component> lines) {
        return lines.stream().map(line -> line.getSiblings().isEmpty() ? key(line) : key(line.getSiblings().getLast())).toList();
    }

    private static void assertStyle(GameTestHelper test, List<Component> lines, ChatFormatting... colours) {
        for (int i = 0; i < colours.length; i++) {
            var colour = lines.get(i).getStyle().getColor();
            test.assertTrue(colour != null && colour.equals(net.minecraft.network.chat.TextColor.fromLegacyFormat(colours[i])),
                "line " + i + " should be " + colours[i] + ": " + lines);
        }
    }
}
