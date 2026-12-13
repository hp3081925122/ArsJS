package com.hp.arsjs.kubejs.custom;

import com.hollingsworth.arsnouveau.api.ritual.AbstractRitual;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hollingsworth.arsnouveau.common.block.tile.RitualBrazierTile;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.kubejs.wrapper.ArsColorWrapper;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.kubejs.level.BlockContainerJS;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 启动期自定义仪式注册事件（ArsStartupEvents.ritual，1.20.1 Forge）。
 */
public final class CustomRitualEventJS extends EventJS {
    private final List<RitualBuilder> builders = new ArrayList<>();

    public RitualBuilder create(String id) {
        ResourceLocation rl = CustomGlyphEventJS.parseCustomId(id);
        RitualBuilder builder = new RitualBuilder(rl);
        builders.add(builder);
        return builder;
    }

    List<RitualBuilder> getBuilders() {
        return builders;
    }

    public static final class RitualBuilder {
        final ResourceLocation id;
        String displayName;
        String description = "";
        int sourceCost = 0;
        ParticleColor centerColor = ParticleColor.defaultParticleColor();
        ParticleColor outerColor = ParticleColor.defaultParticleColor();
        String texture = "ars_nouveau:item/ritual_binding";
        Predicate<Player> canStartPredicate;
        Predicate<ItemStack> canConsumeItemPredicate;
        Consumer<RitualContextJS> onStart;
        Consumer<RitualContextJS> onTick;
        Consumer<RitualContextJS> onEnd;

        RitualBuilder(ResourceLocation id) {
            this.id = id;
            this.displayName = id.getPath();
        }

        public RitualBuilder displayName(String name) {
            this.displayName = name;
            return this;
        }

        public RitualBuilder description(String desc) {
            this.description = desc != null ? desc : "";
            return this;
        }

        public RitualBuilder sourceCost(int cost) {
            this.sourceCost = Math.max(0, cost);
            return this;
        }

        public RitualBuilder color(Object center) {
            this.centerColor = ArsColorWrapper.wrapRaw(center);
            this.outerColor = this.centerColor;
            return this;
        }

        public RitualBuilder color(Object center, Object outer) {
            this.centerColor = ArsColorWrapper.wrapRaw(center);
            this.outerColor = ArsColorWrapper.wrapRaw(outer);
            return this;
        }

        public RitualBuilder texture(String texture) {
            if (texture != null && !texture.isBlank()) {
                this.texture = texture.trim();
            }
            return this;
        }

        public RitualBuilder canStart(Predicate<Player> predicate) {
            this.canStartPredicate = predicate;
            return this;
        }

        public RitualBuilder canConsumeItem(Predicate<ItemStack> predicate) {
            this.canConsumeItemPredicate = predicate;
            return this;
        }

        public RitualBuilder onStart(Consumer<RitualContextJS> callback) {
            this.onStart = callback;
            return this;
        }

        public RitualBuilder onTick(Consumer<RitualContextJS> callback) {
            this.onTick = callback;
            return this;
        }

        public RitualBuilder onEnd(Consumer<RitualContextJS> callback) {
            this.onEnd = callback;
            return this;
        }

        CustomRitualJS buildTemplate() {
            return new CustomRitualJS(this);
        }
    }

    public static final class RitualContextJS {
        private final CustomRitualJS ritual;
        @Nullable
        private final Player player;

        RitualContextJS(CustomRitualJS ritual, @Nullable Player player) {
            this.ritual = ritual;
            this.player = player;
        }

        public AbstractRitual getRitual() {
            return ritual;
        }

        public RitualBrazierTile getTile() {
            return ritual.tile;
        }

        @Nullable
        public Level getLevel() {
            return ritual.getWorld();
        }

        @Nullable
        public BlockPos getPos() {
            return ritual.getPos();
        }

        @Nullable
        public BlockContainerJS getBlock() {
            Level level = ritual.getWorld();
            BlockPos pos = ritual.getPos();
            return level != null && pos != null ? new BlockContainerJS(level, pos) : null;
        }

        @Nullable
        public Player getPlayer() {
            if (player != null) {
                return player;
            }
            Level level = ritual.getWorld();
            return level != null && ritual.starterUuid != null ? level.getPlayerByUUID(ritual.starterUuid) : null;
        }

        public int getProgress() {
            return ritual.getProgress();
        }

        public void incrementProgress() {
            ritual.incrementProgress();
        }

        public void finish() {
            ritual.setFinished();
        }

        public boolean isDone() {
            return ritual.isDone();
        }

        public void setNeedsSource(boolean needs) {
            ritual.setNeedsSource(needs);
        }

        public boolean needsSourceNow() {
            return ritual.needsSourceNow();
        }

        public boolean takeSourceNow() {
            return ritual.takeSourceNow();
        }

        public List<ItemStack> getConsumedItems() {
            return Collections.unmodifiableList(ritual.getConsumedItems());
        }
    }

    public static final class CustomRitualJS extends AbstractRitual {
        private final RitualBuilder spec;
        @Nullable
        UUID starterUuid;

        public CustomRitualJS(RitualBuilder spec) {
            this.spec = spec;
        }

        public CustomRitualJS createInstance() {
            return new CustomRitualJS(this.spec);
        }

        @Override
        public ResourceLocation getRegistryName() {
            return spec.id;
        }

        @Override
        public String getLangName() {
            return spec.displayName;
        }

        @Override
        public String getLangDescription() {
            return spec.description;
        }

        @Override
        public int getSourceCost() {
            return spec.sourceCost;
        }

        @Override
        public boolean consumesSource() {
            return spec.sourceCost > 0;
        }

        @Override
        public ParticleColor getCenterColor() {
            return spec.centerColor;
        }

        @Override
        public ParticleColor getOuterColor() {
            return spec.outerColor;
        }

        @Override
        public boolean canStart(@Nullable Player player) {
            if (spec.canStartPredicate != null) {
                try {
                    return spec.canStartPredicate.test(player);
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom ritual canStart for {}", spec.id, ex);
                    return false;
                }
            }
            return super.canStart(player);
        }

        @Override
        public boolean canConsumeItem(ItemStack stack) {
            if (spec.canConsumeItemPredicate != null) {
                try {
                    return spec.canConsumeItemPredicate.test(stack);
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom ritual canConsumeItem for {}", spec.id, ex);
                    return false;
                }
            }
            return super.canConsumeItem(stack);
        }

        @Override
        public void onStart(@Nullable Player player) {
            if (player != null) {
                this.starterUuid = player.getUUID();
            }
            super.onStart(player);
            if (getWorld() != null && !getWorld().isClientSide && spec.onStart != null) {
                try {
                    spec.onStart.accept(new RitualContextJS(this, player));
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom ritual onStart for {}", spec.id, ex);
                }
            }
        }

        @Override
        protected void tick() {
            if (getWorld() == null || getWorld().isClientSide) {
                return;
            }
            if (spec.onTick != null) {
                try {
                    spec.onTick.accept(new RitualContextJS(this, null));
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom ritual onTick for {}", spec.id, ex);
                    setFinished();
                }
            } else {
                setFinished();
            }
        }

        @Override
        public void onEnd() {
            if (getWorld() != null && !getWorld().isClientSide && spec.onEnd != null) {
                try {
                    spec.onEnd.accept(new RitualContextJS(this, null));
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom ritual onEnd for {}", spec.id, ex);
                }
            }
            super.onEnd();
        }

        RitualBuilder getSpec() {
            return spec;
        }
    }
}
