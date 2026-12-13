package dev.meow.archaeology.client.compat;

import dev.meow.archaeology.compat.JadePlugin;
import dev.meow.archaeology.compat.SuspiciousTooltip;
import dev.meow.archaeology.compat.TableTooltip;
import dev.meow.archaeology.workshop.ArchaeologistTableBlock;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.BrushableBlock;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade (entry point "jade"), client half: the lines under the archaeologist's table and Nether and End suspicious blocks. */
public final class JadeClientPlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Table.INSTANCE, ArchaeologistTableBlock.class);
        registration.registerBlockComponent(Suspicious.INSTANCE, BrushableBlock.class);
    }

    enum Table implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            TableTooltip.lines(accessor.getServerData()).forEach(tooltip::add);
        }

        @Override
        public Identifier getUid() {
            return JadePlugin.TABLE;
        }
    }

    enum Suspicious implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            SuspiciousTooltip.lines(accessor.getBlockState(), accessor.getLevel()).forEach(tooltip::add);
        }

        @Override
        public Identifier getUid() {
            return JadePlugin.SUSPICIOUS_BLOCK;
        }
    }
}
