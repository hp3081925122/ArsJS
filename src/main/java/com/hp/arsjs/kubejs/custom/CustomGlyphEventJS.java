package com.hp.arsjs.kubejs.custom;

import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellSchool;
import com.hollingsworth.arsnouveau.api.spell.SpellSchools;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.kubejs.wrapper.ArsRegistryWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsSpellWrapper;
import dev.latvian.mods.kubejs.event.EventJS;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 启动期自定义魔符注册事件（ArsStartupEvents.glyph，1.20.1 Forge）：
 * 完整包含 1.21.1 实测修复（构造期判空防 NPE、批量注册后 refreshCompatibleAugments 延迟刷新、默认真实贴图 glyph_template）。
 */
public final class CustomGlyphEventJS extends EventJS {
    private final List<EffectBuilder> effectBuilders = new ArrayList<>();
    private final List<AugmentBuilder> augmentBuilders = new ArrayList<>();

    public EffectBuilder createEffect(String id) {
        ResourceLocation rl = parseCustomId(id);
        EffectBuilder builder = new EffectBuilder(rl);
        effectBuilders.add(builder);
        return builder;
    }

    public AugmentBuilder createAugment(String id) {
        ResourceLocation rl = parseCustomId(id);
        AugmentBuilder builder = new AugmentBuilder(rl);
        augmentBuilders.add(builder);
        return builder;
    }

    List<EffectBuilder> getEffectBuilders() {
        return effectBuilders;
    }

    List<AugmentBuilder> getAugmentBuilders() {
        return augmentBuilders;
    }

    static ResourceLocation parseCustomId(String raw) {
        String trimmed = raw.trim();
        return trimmed.contains(":")
                ? new ResourceLocation(trimmed)
                : new ResourceLocation("kubejs", trimmed);
    }

    static SpellTier toSpellTier(int tier) {
        return switch (tier) {
            case 2 -> SpellTier.TWO;
            case 3 -> SpellTier.THREE;
            default -> SpellTier.ONE;
        };
    }

    public static final class EffectBuilder {
        final ResourceLocation id;
        String displayName;
        String description = "";
        int tier = 1;
        int defaultManaCost = 25;
        String texture = "ars_nouveau:item/glyph_template";
        final List<String> schools = new ArrayList<>();
        final List<String> compatibleAugments = new ArrayList<>();
        Consumer<GlyphResolveContextJS> onResolve;
        Consumer<GlyphResolveContextJS> onResolveEntity;
        Consumer<GlyphResolveContextJS> onResolveBlock;

        EffectBuilder(ResourceLocation id) {
            this.id = id;
            this.displayName = id.getPath();
        }

        public EffectBuilder displayName(String name) {
            this.displayName = name;
            return this;
        }

        public EffectBuilder description(String desc) {
            this.description = desc != null ? desc : "";
            return this;
        }

        public EffectBuilder tier(int tier) {
            this.tier = Math.max(1, Math.min(3, tier));
            return this;
        }

        public EffectBuilder defaultManaCost(int cost) {
            this.defaultManaCost = Math.max(0, cost);
            return this;
        }

        public EffectBuilder texture(String texture) {
            if (texture != null && !texture.isBlank()) {
                this.texture = texture.trim();
            }
            return this;
        }

        public EffectBuilder school(String school) {
            if (school != null && !school.isBlank()) {
                this.schools.add(school.trim());
            }
            return this;
        }

        public EffectBuilder schools(List<String> schools) {
            if (schools != null) {
                this.schools.addAll(schools);
            }
            return this;
        }

        public EffectBuilder compatibleAugments(List<String> augments) {
            if (augments != null) {
                this.compatibleAugments.addAll(augments);
            }
            return this;
        }

        public EffectBuilder compatibleAugment(String augment) {
            if (augment != null && !augment.isBlank()) {
                this.compatibleAugments.add(augment.trim());
            }
            return this;
        }

        public EffectBuilder onResolve(Consumer<GlyphResolveContextJS> callback) {
            this.onResolve = callback;
            return this;
        }

        public EffectBuilder onResolveEntity(Consumer<GlyphResolveContextJS> callback) {
            this.onResolveEntity = callback;
            return this;
        }

        public EffectBuilder onResolveBlock(Consumer<GlyphResolveContextJS> callback) {
            this.onResolveBlock = callback;
            return this;
        }

        CustomEffectJS build() {
            return new CustomEffectJS(this);
        }
    }

    public static final class AugmentBuilder {
        final ResourceLocation id;
        String displayName;
        String description = "";
        int tier = 1;
        int defaultManaCost = 20;
        String texture = "ars_nouveau:item/glyph_template";
        BiConsumer<SpellStats.Builder, AbstractSpellPart> modifierCallback;

        AugmentBuilder(ResourceLocation id) {
            this.id = id;
            this.displayName = id.getPath();
        }

        public AugmentBuilder displayName(String name) {
            this.displayName = name;
            return this;
        }

        public AugmentBuilder description(String desc) {
            this.description = desc != null ? desc : "";
            return this;
        }

        public AugmentBuilder tier(int tier) {
            this.tier = Math.max(1, Math.min(3, tier));
            return this;
        }

        public AugmentBuilder defaultManaCost(int cost) {
            this.defaultManaCost = Math.max(0, cost);
            return this;
        }

        public AugmentBuilder texture(String texture) {
            if (texture != null && !texture.isBlank()) {
                this.texture = texture.trim();
            }
            return this;
        }

        public AugmentBuilder applyModifiers(BiConsumer<SpellStats.Builder, AbstractSpellPart> callback) {
            this.modifierCallback = callback;
            return this;
        }

        CustomAugmentJS build() {
            return new CustomAugmentJS(this);
        }
    }

    public static final class CustomEffectJS extends AbstractEffect {
        private final EffectBuilder spec;
        private Set<AbstractAugment> cachedAugments;

        CustomEffectJS(EffectBuilder spec) {
            super(spec.id, spec.displayName);
            this.spec = spec;
            // 补齐父类构造期尚未赋值 this.spec 时错过的学派注册
            this.spellSchools.clear();
            for (SpellSchool school : getSchools()) {
                school.addSpellPart(this);
            }
            refreshCompatibleAugments();
        }

        public void refreshCompatibleAugments() {
            this.cachedAugments = null;
            this.compatibleAugments = getCompatibleAugments();
        }

        @Override
        protected int getDefaultManaCost() {
            return spec != null ? spec.defaultManaCost : 25;
        }

        @Override
        public SpellTier defaultTier() {
            return spec != null ? toSpellTier(spec.tier) : SpellTier.ONE;
        }

        @Override
        protected Set<SpellSchool> getSchools() {
            if (spec == null || spec.schools.isEmpty()) {
                return Set.of(SpellSchools.MANIPULATION);
            }
            Set<SpellSchool> resolved = new LinkedHashSet<>();
            for (String s : spec.schools) {
                resolved.add(ArsRegistryWrapper.getSchool(s));
            }
            return resolved;
        }

        @Override
        protected Set<AbstractAugment> getCompatibleAugments() {
            if (spec == null) {
                return Set.of();
            }
            if (cachedAugments != null) {
                return cachedAugments;
            }
            Set<AbstractAugment> resolved = new LinkedHashSet<>();
            for (String augId : spec.compatibleAugments) {
                AbstractSpellPart part = ArsSpellWrapper.resolvePart(augId);
                if (part instanceof AbstractAugment aug) {
                    resolved.add(aug);
                }
            }
            if (!resolved.isEmpty() || spec.compatibleAugments.isEmpty()) {
                cachedAugments = resolved;
            }
            return resolved;
        }

        @Override
        public String getBookDescription() {
            return spec != null ? spec.description : "";
        }

        @Override
        public void onResolveEntity(EntityHitResult rayTraceResult, Level world, LivingEntity shooter, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
            if (world.isClientSide) {
                return;
            }
            Consumer<GlyphResolveContextJS> cb = spec.onResolveEntity != null ? spec.onResolveEntity : spec.onResolve;
            if (cb != null) {
                try {
                    cb.accept(new GlyphResolveContextJS(rayTraceResult, world, shooter, spellStats, spellContext, resolver));
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error executing custom glyph onResolveEntity for {}", spec.id, ex);
                }
            }
        }

        @Override
        public void onResolveBlock(BlockHitResult rayTraceResult, Level world, LivingEntity shooter, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
            if (world.isClientSide) {
                return;
            }
            Consumer<GlyphResolveContextJS> cb = spec.onResolveBlock != null ? spec.onResolveBlock : spec.onResolve;
            if (cb != null) {
                try {
                    cb.accept(new GlyphResolveContextJS(rayTraceResult, world, shooter, spellStats, spellContext, resolver));
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error executing custom glyph onResolveBlock for {}", spec.id, ex);
                }
            }
        }

        EffectBuilder getSpec() {
            return spec;
        }
    }

    public static final class CustomAugmentJS extends AbstractAugment {
        private final AugmentBuilder spec;

        CustomAugmentJS(AugmentBuilder spec) {
            super(spec.id, spec.displayName);
            this.spec = spec;
        }

        @Override
        protected int getDefaultManaCost() {
            return spec != null ? spec.defaultManaCost : 20;
        }

        @Override
        public SpellTier defaultTier() {
            return spec != null ? toSpellTier(spec.tier) : SpellTier.ONE;
        }

        @Override
        public String getBookDescription() {
            return spec != null ? spec.description : "";
        }

        @Override
        public SpellStats.Builder applyModifiers(SpellStats.Builder builder, AbstractSpellPart spellPart) {
            if (spec != null && spec.modifierCallback != null) {
                try {
                    spec.modifierCallback.accept(builder, spellPart);
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error executing custom augment applyModifiers for {}", spec.id, ex);
                }
            }
            return builder;
        }

        @Override
        public SpellStats.Builder applyModifiers(SpellStats.Builder builder, AbstractSpellPart spellPart, HitResult rayTraceResult, Level world, LivingEntity shooter, SpellContext spellContext) {
            return applyModifiers(builder, spellPart);
        }

        AugmentBuilder getSpec() {
            return spec;
        }
    }
}
