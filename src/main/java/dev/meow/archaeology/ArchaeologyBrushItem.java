package dev.meow.archaeology;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A brush that keeps the vanilla behaviour and adds extra strokes for fast tiers.
 * Vanilla strokes on use tick 5, 15, 25…; a tier with interval 5 also strokes on 10, 20, 30…
 * {@code BrushableBlockEntityMixin} shortens the block's own cooldown to match.
 */
public class ArchaeologyBrushItem extends BrushItem {
    public final BrushTier tier;

    public ArchaeologyBrushItem(BrushTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public static int strokeInterval(ItemStack brush) {
        return brush.getItem() instanceof ArchaeologyBrushItem item ? strokeInterval(item.tier) : BrushTier.VANILLA_STROKE_INTERVAL;
    }

    /** The tier's interval, or the vanilla one while fast brushes are turned off in the settings. */
    public static int strokeInterval(BrushTier tier) {
        return ArchaeologyConfig.gameplay().fastBrushes ? tier.strokeInterval : BrushTier.VANILLA_STROKE_INTERVAL;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int ticksRemaining) {
        super.onUseTick(level, user, stack, ticksRemaining);
        int interval = strokeInterval(tier);
        if (interval >= BrushTier.VANILLA_STROKE_INTERVAL || ticksRemaining < 0 || !(user instanceof Player player)) return;
        if (!player.isUsingItem()) return;
        int elapsed = getUseDuration(stack, user) - ticksRemaining + 1;
        int phase = Math.floorMod(elapsed - 5, BrushTier.VANILLA_STROKE_INTERVAL);
        if (phase == 0 || phase % interval != 0) return;
        extraStroke(level, player, stack);
    }

    private void extraStroke(Level level, Player player, ItemStack stack) {
        HitResult hit = ProjectileUtil.getHitResultOnViewVector(player, EntitySelector.CAN_BE_PICKED, player.blockInteractionRange());
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (level.isClientSide() && state.shouldSpawnTerrainParticles() && state.getRenderShape() != RenderShape.INVISIBLE) {
            var particle = new BlockParticleOption(ParticleTypes.BLOCK, state);
            Vec3 at = blockHit.getLocation();
            for (int i = 0; i < 6; i++) {
                level.addParticle(particle, at.x, at.y, at.z,
                    (level.getRandom().nextDouble() - 0.5) * 2.0, 0.0, (level.getRandom().nextDouble() - 0.5) * 2.0);
            }
        }
        SoundEvent sound = state.getBlock() instanceof BrushableBlock brushable ? brushable.getBrushSound() : SoundEvents.BRUSH_GENERIC;
        level.playSound(player, pos, sound, SoundSource.BLOCKS);
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof BrushableBlockEntity entity) {
            if (entity.brush(level.getGameTime(), serverLevel, player, blockHit.getDirection(), stack)) {
                EquipmentSlot hand = stack.equals(player.getItemBySlot(EquipmentSlot.OFFHAND)) ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
                stack.hurtAndBreak(1, player, hand);
            }
        }
    }
}
