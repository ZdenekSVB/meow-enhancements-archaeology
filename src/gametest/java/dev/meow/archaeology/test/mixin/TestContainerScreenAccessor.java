package dev.meow.archaeology.test.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface TestContainerScreenAccessor {
    @Accessor("leftPos")
    int meow_archaeology_test$left();

    @Accessor("topPos")
    int meow_archaeology_test$top();
}
