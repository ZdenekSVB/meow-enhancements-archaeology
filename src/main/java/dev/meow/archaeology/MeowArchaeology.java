package dev.meow.archaeology;

import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.DispenserBlock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MeowArchaeology implements ModInitializer {
    public static final String MOD_ID = "meow_archaeology";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final Map<BrushTier, ArchaeologyBrushItem> BRUSHES = registerBrushes();

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static Map<BrushTier, ArchaeologyBrushItem> registerBrushes() {
        Map<BrushTier, ArchaeologyBrushItem> brushes = new EnumMap<>(BrushTier.class);
        for (BrushTier tier : BrushTier.values()) {
            Identifier id = id(tier.name);
            Item.Properties properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))
                .durability(tier.durability).repairable(tier.repairItem);
            if (tier.otherworldly) properties.fireResistant();
            if (tier.luck != 0) {
                properties.attributes(ItemAttributeModifiers.builder()
                    .add(Attributes.LUCK, new AttributeModifier(id(tier.name + "_luck"), tier.luck, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                    .build());
            }
            brushes.put(tier, Registry.register(BuiltInRegistries.ITEM, id, new ArchaeologyBrushItem(tier, properties)));
        }
        return brushes;
    }

    @Override
    public void onInitialize() {
        ArchaeologyContent.initialize();
        dev.meow.archaeology.site.OtherworldSites.initialize();
        dev.meow.archaeology.compat.FletchingCompat.initialize();
        dev.meow.archaeology.artifact.ArtifactAbilities.initialize();
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries ->
            entries.insertAfter(Items.BRUSH, BRUSHES.values().toArray(Item[]::new)));

        // Same tricks as the vanilla brush: brushing scutes off armadillos, also from a dispenser.
        var dispense = DispenserBlock.DISPENSER_REGISTRY.get(Items.BRUSH);
        if (dispense != null) BRUSHES.values().forEach(brush -> DispenserBlock.registerBehavior(brush, dispense));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof ArchaeologyBrushItem) || !(entity instanceof Armadillo armadillo)) return InteractionResult.PASS;
            if (player.isSpectator() || !armadillo.brushOffScute(player, stack)) return InteractionResult.PASS;
            stack.hurtAndBreak(16, player, hand.asEquipmentSlot());
            return InteractionResult.SUCCESS;
        });

        LOGGER.info("Meow Archaeology loaded");
    }
}
