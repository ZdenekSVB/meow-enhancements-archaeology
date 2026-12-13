package dev.meow.archaeology.compat;

import dev.meow.archaeology.workshop.ArchaeologistTableBlock;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import mcp.mobius.waila.api.IBlockAccessor;
import mcp.mobius.waila.api.IBlockComponentProvider;
import mcp.mobius.waila.api.IClientRegistrar;
import mcp.mobius.waila.api.ICommonRegistrar;
import mcp.mobius.waila.api.IDataProvider;
import mcp.mobius.waila.api.IDataWriter;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.IServerAccessor;
import mcp.mobius.waila.api.ITooltip;
import mcp.mobius.waila.api.IWailaClientPlugin;
import mcp.mobius.waila.api.IWailaCommonPlugin;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;

/** WTHIT (listed in waila_plugins.json): the same lines as in Jade. */
public final class WthitPlugin implements IWailaCommonPlugin, IWailaClientPlugin {
    @Override
    public void register(ICommonRegistrar registrar) {
        registrar.blockData(TableData.INSTANCE, ArchaeologistTableBlockEntity.class, 1000);
        registrar.blockData(SuspiciousData.INSTANCE, BrushableBlockEntity.class, 1000);
    }

    @Override
    public void register(IClientRegistrar registrar) {
        registrar.body(Table.INSTANCE, ArchaeologistTableBlock.class);
        registrar.body(Suspicious.INSTANCE, BrushableBlock.class);
    }

    enum TableData implements IDataProvider<ArchaeologistTableBlockEntity> {
        INSTANCE;

        @Override
        public void appendData(IDataWriter data, IServerAccessor<ArchaeologistTableBlockEntity> accessor, IPluginConfig config) {
            TableTooltip.write(data.raw(), accessor.getTarget());
        }
    }

    enum SuspiciousData implements IDataProvider<BrushableBlockEntity> {
        INSTANCE;

        @Override
        public void appendData(IDataWriter data, IServerAccessor<BrushableBlockEntity> accessor, IPluginConfig config) {
            SuspiciousTooltip.write(data.raw(), accessor.getTarget());
        }
    }

    enum Table implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
            TableTooltip.lines(accessor.getData().raw()).forEach(tooltip::addLine);
        }
    }

    enum Suspicious implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
            SuspiciousTooltip.lines(accessor.getData().raw()).forEach(tooltip::addLine);
        }
    }
}
