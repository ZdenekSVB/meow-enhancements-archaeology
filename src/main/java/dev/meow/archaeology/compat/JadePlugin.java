package dev.meow.archaeology.compat;

import dev.meow.archaeology.MeowArchaeology;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade (entry point "jade"), server half: what lies in the archaeologist's table, for the player looking at it.
 * The lines themselves come from {@code client.compat.JadeClientPlugin}.
 */
@WailaPlugin(MeowArchaeology.MOD_ID)
public final class JadePlugin implements IWailaPlugin {
    public static final Identifier TABLE = MeowArchaeology.id("table");
    public static final Identifier SUSPICIOUS_BLOCK = MeowArchaeology.id("suspicious_block");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(TableData.INSTANCE, ArchaeologistTableBlockEntity.class);
    }

    enum TableData implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof ArchaeologistTableBlockEntity table) TableTooltip.write(data, table);
        }

        @Override
        public Identifier getUid() {
            return TABLE;
        }
    }
}
