package com.hp.arsjs.kubejs.event;

import com.hollingsworth.arsnouveau.api.ritual.AbstractRitual;
import com.hollingsworth.arsnouveau.common.block.tile.RitualBrazierTile;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.kubejs.level.BlockContainerJS;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * 仪式启动/完成与源质网络抽取事件封装（1.20.1 Forge，由轻量 Mixin 驱动）。
 */
public final class RitualSourceEventJS {
    private RitualSourceEventJS() {
    }

    public static class RitualStart extends EventJS {
        private final RitualBrazierTile tile;
        private final AbstractRitual ritual;
        @Nullable
        private final Player player;

        public RitualStart(RitualBrazierTile tile, AbstractRitual ritual, @Nullable Player player) {
            this.tile = tile;
            this.ritual = ritual;
            this.player = player;
        }

        public RitualBrazierTile getTile() {
            return tile;
        }

        public AbstractRitual getRitual() {
            return ritual;
        }

        public String getRitualId() {
            return ritual != null && ritual.getRegistryName() != null ? ritual.getRegistryName().toString() : "";
        }

        @Nullable
        public Player getPlayer() {
            return player;
        }

        @Nullable
        public Level getLevel() {
            return tile.getLevel();
        }

        public BlockPos getPos() {
            return tile.getBlockPos();
        }

        @Nullable
        public BlockContainerJS getBlock() {
            return tile.getLevel() != null ? new BlockContainerJS(tile.getLevel(), tile.getBlockPos()) : null;
        }

        public List<ItemStack> getConsumedItems() {
            return ritual != null ? Collections.unmodifiableList(ritual.getConsumedItems()) : List.of();
        }
    }

    public static class RitualComplete extends EventJS {
        private final RitualBrazierTile tile;
        private final AbstractRitual ritual;

        public RitualComplete(RitualBrazierTile tile, AbstractRitual ritual) {
            this.tile = tile;
            this.ritual = ritual;
        }

        public RitualBrazierTile getTile() {
            return tile;
        }

        public AbstractRitual getRitual() {
            return ritual;
        }

        public String getRitualId() {
            return ritual != null && ritual.getRegistryName() != null ? ritual.getRegistryName().toString() : "";
        }

        @Nullable
        public Level getLevel() {
            return tile.getLevel();
        }

        public BlockPos getPos() {
            return tile.getBlockPos();
        }

        @Nullable
        public BlockContainerJS getBlock() {
            return tile.getLevel() != null ? new BlockContainerJS(tile.getLevel(), tile.getBlockPos()) : null;
        }

        public List<ItemStack> getConsumedItems() {
            return ritual != null ? Collections.unmodifiableList(ritual.getConsumedItems()) : List.of();
        }
    }

    public static class SourceChange extends EventJS {
        private final Level level;
        private final BlockPos pos;
        private final int range;
        private int amount;

        public SourceChange(Level level, BlockPos pos, int range, int amount) {
            this.level = level;
            this.pos = pos;
            this.range = range;
            this.amount = amount;
        }

        public Level getLevel() {
            return level;
        }

        public BlockPos getPos() {
            return pos;
        }

        @Nullable
        public BlockContainerJS getBlock() {
            return level != null && pos != null ? new BlockContainerJS(level, pos) : null;
        }

        public int getRange() {
            return range;
        }

        public int getAmount() {
            return amount;
        }

        public void setAmount(int amount) {
            this.amount = Math.max(0, amount);
        }
    }
}
