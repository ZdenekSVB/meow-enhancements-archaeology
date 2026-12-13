package dev.meow.archaeology.workshop;

import dev.meow.archaeology.ArchaeologyBrushItem;
import dev.meow.archaeology.ArchaeologyConfig;
import dev.meow.archaeology.BrushTier;
import dev.meow.archaeology.ArchaeologyContent;
import dev.meow.archaeology.ArchaeologyTags;
import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactPieceItem;
import dev.meow.archaeology.artifact.EncrustedFragmentItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Slot 0: encrusted fragment, slot 1: brush, slots 2–10: the 3×3 assembly grid.
 * While a fragment, a brush and a free grid slot are there, the table cleans: after {@link #cleaningTime} ticks
 * one fragment becomes a random piece of its site's artifacts in the first free grid slot, and the brush wears by 1.
 */
public class ArchaeologistTableBlockEntity extends BaseContainerBlockEntity {
    public static final int FRAGMENT = 0;
    public static final int BRUSH = 1;
    public static final int GRID = 2;
    public static final int GRID_SIZE = 9;
    public static final int SIZE = GRID + GRID_SIZE;

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int progress;
    private int total = cleaningTime(ItemStack.EMPTY);
    final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? progress : total;
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) progress = value;
            else total = value;
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public ArchaeologistTableBlockEntity(BlockPos pos, BlockState state) {
        super(ArchaeologyContent.TABLE_ENTITY, pos, state);
    }

    /** Plain brush: two seconds per fragment by default (see the settings); faster brushes clean faster. */
    public static int cleaningTime(ItemStack brush) {
        return ArchaeologyConfig.gameplay().cleaningSeconds * 20 * ArchaeologyBrushItem.strokeInterval(brush) / BrushTier.VANILLA_STROKE_INTERVAL;
    }

    void serverTick(ServerLevel level) {
        ItemStack fragment = items.get(FRAGMENT);
        ItemStack brush = items.get(BRUSH);
        int free = firstFreeGridSlot();
        if (!(fragment.getItem() instanceof EncrustedFragmentItem encrusted) || !brush.is(ArchaeologyTags.BRUSHES) || free < 0) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return;
        }
        total = cleaningTime(brush);
        if (progress % 10 == 0) {
            level.playSound(null, worldPosition, SoundEvents.BRUSH_SAND, SoundSource.BLOCKS, 0.6f, 1);
        }
        if (++progress < total) return;
        progress = 0;
        List<Artifact> candidates = Artifact.from(encrusted.site);
        Artifact artifact = candidates.get(level.getRandom().nextInt(candidates.size()));
        items.set(free, new ItemStack(ArchaeologyContent.PIECES.get(artifact)));
        fragment.shrink(1);
        brush.hurtAndBreak(1, level, null, broken -> {});
        level.playSound(null, worldPosition, SoundEvents.BRUSH_SAND_COMPLETED, SoundSource.BLOCKS, 1, 1);
        setChanged();
    }

    /** Ticks cleaned on the current fragment, for the Jade and WTHIT tooltip. */
    public int progress() {
        return progress;
    }

    /** Ticks the current fragment needs. */
    public int total() {
        return total;
    }

    public int firstFreeGridSlot() {
        for (int i = GRID; i < SIZE; i++) {
            if (items.get(i).isEmpty()) return i;
        }
        return -1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == FRAGMENT) return stack.getItem() instanceof EncrustedFragmentItem;
        if (slot == BRUSH) return stack.is(ArchaeologyTags.BRUSHES);
        return stack.getItem() instanceof ArtifactPieceItem && items.get(slot).isEmpty();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.meow_archaeology.archaeologist_table");
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new ArchaeologistTableMenu(containerId, inventory, this, data);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        progress = input.getIntOr("progress", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("progress", progress);
    }
}
