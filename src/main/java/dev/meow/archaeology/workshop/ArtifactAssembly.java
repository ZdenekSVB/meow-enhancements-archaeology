package dev.meow.archaeology.workshop;

import dev.meow.archaeology.ArchaeologyContent;
import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactPieceItem;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.IntFunction;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Which artifact the 3×3 grid is building: the one with the most pieces in it. Shared by the menu and the screen. */
public final class ArtifactAssembly {
    private ArtifactAssembly() {
    }

    public static Map<Artifact, Integer> count(IntFunction<ItemStack> grid) {
        Map<Artifact, Integer> counts = new EnumMap<>(Artifact.class);
        for (int i = 0; i < ArchaeologistTableBlockEntity.GRID_SIZE; i++) {
            if (grid.apply(i).getItem() instanceof ArtifactPieceItem piece) counts.merge(piece.artifact, 1, Integer::sum);
        }
        return counts;
    }

    public static @Nullable Artifact target(IntFunction<ItemStack> grid) {
        Artifact best = null;
        int most = 0;
        for (var entry : count(grid).entrySet()) {
            boolean complete = entry.getValue() >= entry.getKey().piecesNeeded();
            boolean bestComplete = best != null && most >= best.piecesNeeded();
            if (best == null || (complete && !bestComplete) || (complete == bestComplete && entry.getValue() > most)) {
                best = entry.getKey();
                most = entry.getValue();
            }
        }
        return best;
    }

    public static ItemStack result(IntFunction<ItemStack> grid) {
        Artifact target = target(grid);
        if (target == null || count(grid).getOrDefault(target, 0) < target.piecesNeeded()) return ItemStack.EMPTY;
        return new ItemStack(ArchaeologyContent.ARTIFACTS.get(target));
    }
}
