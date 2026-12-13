package dev.meow.archaeology.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.meow.archaeology.ArchaeologyBrushItem;
import dev.meow.archaeology.ArchaeologyConfig;
import dev.meow.archaeology.ArchaeologyLoot;
import dev.meow.archaeology.ArchaeologyTags;
import dev.meow.archaeology.site.OtherworldSites;
import dev.meow.archaeology.site.OtherworldlyBrushable;
import dev.meow.archaeology.site.SiteMarkers;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Shadow;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BrushableBlockEntity.class)
abstract class BrushableBlockEntityMixin implements OtherworldlyBrushable {
    @Shadow
    private @Nullable ResourceKey<LootTable> lootTable;

    /** Nether and End finds (by block tag or by this mod's nether/end loot table) only give way to a brush from {@code meow_archaeology:otherworldly_brushes}. */
    @Inject(method = "brush", at = @At("HEAD"), cancellable = true)
    private void meow_archaeology$requireOtherworldlyBrush(long gameTime, ServerLevel level, LivingEntity user, Direction direction,
                                                          ItemStack brush, CallbackInfoReturnable<Boolean> cir) {
        if (!ArchaeologyConfig.gameplay().otherworldlyBrush || !meow_archaeology$needsOtherworldlyBrush()) return;
        if (brush.is(ArchaeologyTags.OTHERWORLDLY_BRUSHES)) return;
        if (user instanceof Player player) {
            player.sendOverlayMessage(Component.translatable("message.meow_archaeology.needs_otherworldly_brush"));
        }
        cir.setReturnValue(false);
    }

    @Override
    public boolean meow_archaeology$needsOtherworldlyBrush() {
        return ((BlockEntity) (Object) this).getBlockState().is(ArchaeologyTags.NEEDS_OTHERWORLDLY_BRUSH)
            || OtherworldSites.isOtherworldly(lootTable);
    }

    /** Rolls this mod's extra finds right after the block's own loot table; see {@link ArchaeologyLoot}. */
    @WrapOperation(method = "unpackLootTable", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;J)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> meow_archaeology$extraFinds(LootTable table, LootParams params, long seed,
                                                                   Operation<ObjectArrayList<ItemStack>> original,
                                                                   @Local(argsOnly = true) ServerLevel level,
                                                                   @Local(argsOnly = true) LivingEntity user) {
        SiteMarkers.found(user, level, ((BlockEntity) (Object) this).getBlockPos(), lootTable);
        ObjectArrayList<ItemStack> loot = original.call(table, params, seed);
        ObjectArrayList<ItemStack> extra = ArchaeologyLoot.extraFinds(level, lootTable, params, seed);
        return extra.isEmpty() ? loot : extra;
    }

    /** Fast brushes stroke more often, so the block's own cooldown between strokes shrinks with them. */
    @ModifyExpressionValue(method = "brush", at = @At(value = "CONSTANT", args = "longValue=10"))
    private long meow_archaeology$strokeCooldown(long original, @Local(argsOnly = true) ItemStack brush) {
        return Math.min(original, ArchaeologyBrushItem.strokeInterval(brush));
    }
}
