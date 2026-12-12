package dev.meow.archaeology.workshop;

import static dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity.BRUSH;
import static dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity.FRAGMENT;
import static dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity.GRID;
import static dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity.GRID_SIZE;
import static dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity.SIZE;

import dev.meow.archaeology.ArchaeologyContent;
import dev.meow.archaeology.ArchaeologyTags;
import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactPieceItem;
import dev.meow.archaeology.artifact.EncrustedFragmentItem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public class ArchaeologistTableMenu extends AbstractContainerMenu {
    // Layout, shared with the screen and the generated background texture.
    public static final int FRAGMENT_X = 8, FRAGMENT_Y = 17, BRUSH_X = 8, BRUSH_Y = 53;
    public static final int CLEAN_ARROW_X = 28, CLEAN_ARROW_Y = 34;
    public static final int GRID_X = 56, GRID_Y = 17;
    public static final int RESULT_ARROW_X = 114, RESULT_ARROW_Y = 34;
    public static final int RESULT_X = 146, RESULT_Y = 35;
    public static final int RESULT_SLOT = SIZE;
    private static final int INVENTORY_START = SIZE + 1;

    private final Container table;
    private final ContainerData data;
    private final SimpleContainer result = new SimpleContainer(1);

    public ArchaeologistTableMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(SIZE), new SimpleContainerData(2));
    }

    public ArchaeologistTableMenu(int containerId, Inventory inventory, Container table, ContainerData data) {
        super(ArchaeologyContent.TABLE_MENU, containerId);
        checkContainerSize(table, SIZE);
        this.table = table;
        this.data = data;
        table.startOpen(inventory.player);
        addSlot(new Slot(table, FRAGMENT, FRAGMENT_X, FRAGMENT_Y, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof EncrustedFragmentItem;
            }
        });
        addSlot(new Slot(table, BRUSH, BRUSH_X, BRUSH_Y, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ArchaeologyTags.BRUSHES);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int i = 0; i < GRID_SIZE; i++) {
            addSlot(new Slot(table, GRID + i, GRID_X + (i % 3) * 18, GRID_Y + (i / 3) * 18, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof ArtifactPieceItem;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addSlot(new Slot(result, 0, RESULT_X, RESULT_Y, Slot.Section.RESULT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack taken) {
                consumePieces(player);
                super.onTake(player, taken);
            }
        });
        addStandardInventorySlots(inventory, 8, 84);
        addDataSlots(data);
    }

    public ItemStack gridItem(int index) {
        return table.getItem(GRID + index);
    }

    public @Nullable Artifact target() {
        return ArtifactAssembly.target(this::gridItem);
    }

    public float cleaningProgress() {
        int total = data.get(1);
        return total <= 0 ? 0 : Math.min(1, data.get(0) / (float) total);
    }

    private void updateResult() {
        ItemStack next = ArtifactAssembly.result(this::gridItem);
        if (!ItemStack.matches(next, result.getItem(0))) result.setItem(0, next);
    }

    private void consumePieces(Player player) {
        Artifact target = target();
        if (target == null) return;
        int left = target.piecesNeeded();
        for (int i = 0; i < GRID_SIZE && left > 0; i++) {
            if (gridItem(i).getItem() instanceof ArtifactPieceItem piece && piece.artifact == target) {
                table.setItem(GRID + i, ItemStack.EMPTY);
                left--;
            }
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, 1.2f);
        updateResult();
    }

    @Override
    public void broadcastChanges() {
        updateResult();
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == RESULT_SLOT) {
            if (!moveItemStackTo(stack, INVENTORY_START, INVENTORY_START + 36, true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (index < SIZE) {
            if (!moveItemStackTo(stack, INVENTORY_START, INVENTORY_START + 36, true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof EncrustedFragmentItem) {
            if (!moveItemStackTo(stack, FRAGMENT, FRAGMENT + 1, false)) return ItemStack.EMPTY;
        } else if (stack.is(ArchaeologyTags.BRUSHES)) {
            if (!moveItemStackTo(stack, BRUSH, BRUSH + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ArtifactPieceItem) {
            if (!moveItemStackTo(stack, GRID, GRID + GRID_SIZE, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return table.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        table.stopOpen(player);
    }
}
