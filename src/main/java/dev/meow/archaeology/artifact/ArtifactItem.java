package dev.meow.archaeology.artifact;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** An assembled artifact: right click fires its ability, then it recharges (twice as fast in its home site). */
public class ArtifactItem extends Item {
    private static final int CHANNEL_TICKS = 60;

    public final Artifact artifact;

    public ArtifactItem(Artifact artifact, Properties properties) {
        super(properties);
        this.artifact = artifact;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (artifact == Artifact.ANCESTOR_CHRONICLE) {
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            if (!ArtifactAbilities.activate(artifact, serverLevel, serverPlayer)) return InteractionResult.FAIL;
            startCooldown(player.getItemInHand(hand), player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return artifact == Artifact.ANCESTOR_CHRONICLE ? CHANNEL_TICKS : 0;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return artifact == Artifact.ANCESTOR_CHRONICLE ? ItemUseAnimation.BOW : ItemUseAnimation.NONE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (artifact == Artifact.ANCESTOR_CHRONICLE && level instanceof ServerLevel serverLevel && user instanceof ServerPlayer player) {
            startCooldown(stack, player);
            ArtifactAbilities.activate(artifact, serverLevel, player);
        }
        return stack;
    }

    private void startCooldown(ItemStack stack, Player player) {
        if (player.isCreative()) return;
        player.getCooldowns().addCooldown(stack, cooldownFor(player));
    }

    /** Cooldown in ticks for this player right now: half in the artifact's home site. */
    public int cooldownFor(Player player) {
        return artifact.site.isHome(player) ? artifact.cooldownTicks / 2 : artifact.cooldownTicks;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("artifact.meow_archaeology." + artifact.name + ".ability").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("artifact.meow_archaeology.cooldown", artifact.cooldownTicks / 20,
            Component.translatable("artifact.meow_archaeology.home." + artifact.site.name)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
