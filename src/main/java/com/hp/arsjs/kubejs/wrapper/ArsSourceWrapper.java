package com.hp.arsjs.kubejs.wrapper;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.api.source.ISourceTile;
import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import com.hollingsworth.arsnouveau.api.util.SourceUtil;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

/**
 * 源质网络工具绑定（ArsSource）：查询附近魔源罐、带粒子流抽取/注入源质及直接读写源质方块实体。
 */
public final class ArsSourceWrapper {
    private ArsSourceWrapper() {
    }

    /**
     * 统计坐标周围半径内所有可提供源质容器的可用源质总量。
     */
    public static int findAvailable(Level level, BlockPos pos, int radius) {
        if (level == null || pos == null) {
            return 0;
        }
        int total = 0;
        List<ISpecialSourceProvider> providers = SourceUtil.canTakeSource(pos, level, Math.max(1, radius));
        for (ISpecialSourceProvider provider : providers) {
            if (provider != null && provider.isValid() && provider.getSource() != null) {
                total += provider.getSource().getSource();
            }
        }
        return total;
    }

    public static boolean hasNearby(Level level, BlockPos pos, int radius, int amount) {
        if (level == null || pos == null) {
            return false;
        }
        return SourceUtil.hasSourceNearby(pos, level, Math.max(1, radius), Math.max(0, amount));
    }

    /**
     * 从附近单个或多个源质容器抽取源质（带源质粒子流），返回是否成功。
     */
    public static boolean take(Level level, BlockPos pos, int radius, int amount) {
        return take(level, pos, radius, amount, true);
    }

    public static boolean take(Level level, BlockPos pos, int radius, int amount, boolean particles) {
        if (level == null || pos == null || amount <= 0) {
            return amount <= 0;
        }
        int r = Math.max(1, radius);
        if (particles) {
            return SourceUtil.takeSourceMultipleWithParticles(pos, level, r, amount) != null;
        }
        return SourceUtil.takeSourceMultiple(pos, level, r, amount) != null;
    }

    /**
     * 向附近可接收源质的容器（魔源罐等）注入源质，返回实际注入的数量。
     */
    public static int send(Level level, BlockPos pos, int radius, int amount) {
        if (level == null || pos == null || amount <= 0) {
            return 0;
        }
        int remaining = amount;
        List<ISpecialSourceProvider> targets = SourceUtil.canGiveSource(pos, level, Math.max(1, radius));
        for (ISpecialSourceProvider provider : targets) {
            if (remaining <= 0) {
                break;
            }
            if (provider == null || !provider.isValid() || provider.getSource() == null) {
                continue;
            }
            ISourceTile tile = provider.getSource();
            int space = Math.max(0, tile.getMaxSource() - tile.getSource());
            if (space <= 0) {
                continue;
            }
            int toAdd = Math.min(remaining, space);
            tile.addSource(toAdd);
            remaining -= toAdd;
        }
        return amount - remaining;
    }

    /**
     * 读取指定坐标方块的当前源质（优先 ISourceTile，回退 SOURCE_CAPABILITY）。
     */
    public static int getTileSource(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return 0;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ISourceTile tile) {
            return tile.getSource();
        }
        ISourceCap cap = level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, null);
        return cap != null ? cap.getSource() : 0;
    }

    public static int getTileMaxSource(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return 0;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ISourceTile tile) {
            return tile.getMaxSource();
        }
        ISourceCap cap = level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, null);
        return cap != null ? cap.getMaxSource() : 0;
    }

    public static int setTileSource(Level level, BlockPos pos, int amount) {
        if (level == null || pos == null) {
            return 0;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ISourceTile tile) {
            return tile.setSource(Math.max(0, amount));
        }
        ISourceCap cap = level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, null);
        if (cap != null) {
            cap.setSource(Math.max(0, amount));
            return cap.getSource();
        }
        return 0;
    }

    public static int addTileSource(Level level, BlockPos pos, int amount) {
        if (level == null || pos == null || amount <= 0) {
            return 0;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ISourceTile tile) {
            return tile.addSource(amount);
        }
        ISourceCap cap = level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, null);
        return cap != null ? cap.receiveSource(amount, false) : 0;
    }

    public static int removeTileSource(Level level, BlockPos pos, int amount) {
        if (level == null || pos == null || amount <= 0) {
            return 0;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ISourceTile tile) {
            return tile.removeSource(amount);
        }
        ISourceCap cap = level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, null);
        return cap != null ? cap.extractSource(amount, false) : 0;
    }
}
