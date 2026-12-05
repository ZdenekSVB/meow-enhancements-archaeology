package dev.meow.archaeology.artifact;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** A cleaned piece of one artifact. 4 (weak) or 9 (strong) of them assemble it at the archaeologist's table. */
public class ArtifactPieceItem extends Item {
    public final Artifact artifact;

    public ArtifactPieceItem(Artifact artifact, Properties properties) {
        super(properties);
        this.artifact = artifact;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("item.meow_archaeology.piece.needed", artifact.piecesNeeded()).withStyle(ChatFormatting.GRAY));
    }
}
