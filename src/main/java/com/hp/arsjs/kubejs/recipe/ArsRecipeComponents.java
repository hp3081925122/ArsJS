package com.hp.arsjs.kubejs.recipe;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.registry.SpellSoundRegistry;
import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.api.sound.SpellSound;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hollingsworth.arsnouveau.common.crafting.recipes.SummonRitualRecipe;
import com.hp.arsjs.kubejs.wrapper.ArsColorWrapper;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.SimpleRecipeComponent;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Locale;
import java.util.Map;

/**
 * ArsJS 自定义配方组件集合：粒子颜色、法术音效、加权召唤实体、召唤来源与战利品条件。
 */
public final class ArsRecipeComponents {
    private ArsRecipeComponents() {
    }

    // 1. 粒子颜色组件
    public static final RecipeComponentType<ParticleColor> PARTICLE_COLOR = RecipeComponentType.unit(
            ArsNouveau.prefix("particle_color"),
            ParticleColorComponent::new
    );

    // 2. 法术音效组件
    public static final RecipeComponentType<ConfiguredSpellSound> SPELL_SOUND = RecipeComponentType.unit(
            ArsNouveau.prefix("spell_sound"),
            SpellSoundComponent::new
    );

    // 3. 召唤仪式加权实体组件
    public static final RecipeComponentType<SummonRitualRecipe.WeightedMobType> WEIGHTED_MOB = RecipeComponentType.unit(
            ArsNouveau.prefix("weighted_mob"),
            WeightedMobComponent::new
    );

    // 4. 召唤仪式来源组件（对应 JSON {"mobSource": "MOB_LIST" | "CURRENT_BIOME"}）
    public static final RecipeComponentType<SummonRitualRecipe.MobSource> MOB_SOURCE = RecipeComponentType.unit(
            ArsNouveau.prefix("mob_source"),
            MobSourceComponent::new
    );

    // 5. 战利品条件组件（用于 dispel_entity）
    public static final RecipeComponentType<LootItemCondition> LOOT_CONDITION = RecipeComponentType.unit(
            ArsNouveau.prefix("loot_condition"),
            LootConditionComponent::new
    );

    // 6. ResourceLocation 组件（用于法术魔符 ID、方块 ID、战利品表 ID、实体 ID 等）
    public static final RecipeComponentType<ResourceLocation> RESOURCE_LOCATION = RecipeComponentType.unit(
            ArsNouveau.prefix("resource_location"),
            ResourceLocationComponent::new
    );

    public static final class ParticleColorComponent extends SimpleRecipeComponent<ParticleColor> {
        public ParticleColorComponent(RecipeComponentType<?> type) {
            super(type, ParticleColor.CODEC.codec(), TypeInfo.of(ParticleColor.class));
        }

        @Override
        public ParticleColor wrap(RecipeScriptContext cx, Object from) {
            return ArsColorWrapper.wrap(cx.cx(), from);
        }
    }

    public static final class SpellSoundComponent extends SimpleRecipeComponent<ConfiguredSpellSound> {
        public SpellSoundComponent(RecipeComponentType<?> type) {
            super(type, ConfiguredSpellSound.CODEC.codec(), TypeInfo.of(ConfiguredSpellSound.class));
        }

        @Override
        public ConfiguredSpellSound wrap(RecipeScriptContext cx, Object from) {
            return wrapSpellSound(from);
        }

        public static ConfiguredSpellSound wrapSpellSound(Object from) {
            if (from == null) {
                return ConfiguredSpellSound.DEFAULT;
            }
            if (from instanceof ConfiguredSpellSound configured) {
                return configured;
            }
            if (from instanceof SpellSound sound) {
                return new ConfiguredSpellSound(sound);
            }
            if (from instanceof CharSequence seq) {
                String raw = seq.toString().trim();
                if (raw.isEmpty()) {
                    return ConfiguredSpellSound.DEFAULT;
                }
                ResourceLocation id = raw.contains(":")
                        ? ResourceLocation.parse(raw)
                        : ArsNouveau.prefix(raw);
                SpellSound sound = SpellSoundRegistry.get(id);
                return sound != null ? new ConfiguredSpellSound(sound) : ConfiguredSpellSound.DEFAULT;
            }
            if (from instanceof Map<?, ?> map) {
                if (map.isEmpty()) {
                    return ConfiguredSpellSound.DEFAULT;
                }
                Object soundObj = map.get("sound");
                SpellSound base = ConfiguredSpellSound.DEFAULT.getSound();
                if (soundObj instanceof SpellSound ss) {
                    base = ss;
                } else if (soundObj instanceof CharSequence seq && !seq.toString().isBlank()) {
                    String raw = seq.toString().trim();
                    ResourceLocation id = raw.contains(":") ? ResourceLocation.parse(raw) : ArsNouveau.prefix(raw);
                    SpellSound found = SpellSoundRegistry.get(id);
                    if (found != null) {
                        base = found;
                    }
                }
                float volume = map.get("volume") instanceof Number n ? n.floatValue() : 1.0F;
                float pitch = map.get("pitch") instanceof Number n ? n.floatValue() : 1.0F;
                return new ConfiguredSpellSound(base, volume, pitch);
            }
            return ConfiguredSpellSound.DEFAULT;
        }
    }

    public static final class WeightedMobComponent extends SimpleRecipeComponent<SummonRitualRecipe.WeightedMobType> {
        public WeightedMobComponent(RecipeComponentType<?> type) {
            super(type, SummonRitualRecipe.WeightedMobType.CODEC.codec(), TypeInfo.of(SummonRitualRecipe.WeightedMobType.class));
        }

        @Override
        public SummonRitualRecipe.WeightedMobType wrap(RecipeScriptContext cx, Object from) {
            if (from instanceof SummonRitualRecipe.WeightedMobType wmt) {
                return wmt;
            }
            if (from instanceof CharSequence seq) {
                String raw = seq.toString().trim();
                if (raw.contains("*")) {
                    String[] parts = raw.split("\\*", 2);
                    int weight = Math.max(1, Integer.parseInt(parts[1].trim()));
                    return new SummonRitualRecipe.WeightedMobType(ResourceLocation.parse(parts[0].trim()), weight);
                }
                return new SummonRitualRecipe.WeightedMobType(ResourceLocation.parse(raw), 1);
            }
            if (from instanceof Map<?, ?> map) {
                Object mobObj = map.containsKey("mob") ? map.get("mob") : map.get("entity");
                ResourceLocation mobId = mobObj instanceof ResourceLocation rl
                        ? rl
                        : ResourceLocation.parse(String.valueOf(mobObj));
                int weight = map.get("weight") instanceof Number n ? Math.max(1, n.intValue()) : 1;
                return new SummonRitualRecipe.WeightedMobType(mobId, weight);
            }
            return super.wrap(cx, from);
        }
    }

    public static final class MobSourceComponent extends SimpleRecipeComponent<SummonRitualRecipe.MobSource> {
        private static final Codec<SummonRitualRecipe.MobSource> SOURCE_OBJECT_CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Codec.STRING.fieldOf("mobSource").forGetter(Enum::name)
                ).apply(instance, raw -> {
                    try {
                        return SummonRitualRecipe.MobSource.valueOf(raw.trim().toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException ex) {
                        return SummonRitualRecipe.MobSource.MOB_LIST;
                    }
                })
        );

        public MobSourceComponent(RecipeComponentType<?> type) {
            super(type, SOURCE_OBJECT_CODEC, TypeInfo.of(SummonRitualRecipe.MobSource.class));
        }

        @Override
        public SummonRitualRecipe.MobSource wrap(RecipeScriptContext cx, Object from) {
            if (from instanceof SummonRitualRecipe.MobSource ms) {
                return ms;
            }
            if (from instanceof CharSequence seq) {
                String upper = seq.toString().trim().toUpperCase(Locale.ROOT);
                try {
                    return SummonRitualRecipe.MobSource.valueOf(upper);
                } catch (IllegalArgumentException ex) {
                    return SummonRitualRecipe.MobSource.MOB_LIST;
                }
            }
            if (from instanceof Map<?, ?> map && map.get("mobSource") != null) {
                return wrap(cx, map.get("mobSource"));
            }
            return SummonRitualRecipe.MobSource.MOB_LIST;
        }
    }

    public static final class LootConditionComponent extends SimpleRecipeComponent<LootItemCondition> {
        public LootConditionComponent(RecipeComponentType<?> type) {
            super(type, LootItemCondition.DIRECT_CODEC, TypeInfo.of(LootItemCondition.class));
        }
    }

    public static final class ResourceLocationComponent extends SimpleRecipeComponent<ResourceLocation> {
        public ResourceLocationComponent(RecipeComponentType<?> type) {
            super(type, ResourceLocation.CODEC, TypeInfo.of(ResourceLocation.class));
        }

        @Override
        public ResourceLocation wrap(RecipeScriptContext cx, Object from) {
            if (from instanceof ResourceLocation rl) {
                return rl;
            }
            if (from instanceof CharSequence seq) {
                String raw = seq.toString().trim();
                if (raw.startsWith("#")) {
                    raw = raw.substring(1);
                }
                return ResourceLocation.parse(raw);
            }
            return super.wrap(cx, from);
        }
    }
}
