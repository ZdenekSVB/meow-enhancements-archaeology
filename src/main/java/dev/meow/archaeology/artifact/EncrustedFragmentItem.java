package dev.meow.archaeology.artifact;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Dug up with a brush; cleaned at the archaeologist's table it turns into a piece of one of its site's artifacts. */
public class EncrustedFragmentItem extends Item {
    public final ArtifactSite site;

    public EncrustedFragmentItem(ArtifactSite site, Properties properties) {
        super(properties);
        this.site = site;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("item.meow_archaeology.encrusted_fragment.hint").withStyle(ChatFormatting.GRAY));
    }
}
