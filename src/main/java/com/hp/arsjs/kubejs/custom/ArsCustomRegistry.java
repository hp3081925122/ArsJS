package com.hp.arsjs.kubejs.custom;

import com.hollingsworth.arsnouveau.api.perk.IPerk;
import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.registry.PerkRegistry;
import com.hollingsworth.arsnouveau.api.registry.RitualRegistry;
import com.hollingsworth.arsnouveau.api.ritual.AbstractRitual;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.common.items.Glyph;
import com.hollingsworth.arsnouveau.common.items.PerkItem;
import com.hollingsworth.arsnouveau.common.items.RitualTablet;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.kubejs.ArsStartupEvents;
import dev.latvian.mods.kubejs.client.LangEventJS;
import dev.latvian.mods.kubejs.generator.AssetJsonGenerator;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 自定义魔符、仪式、护甲线的统一收集、注册、物品兜底注册与客户端模型/翻译自动补齐中心（1.20.1 Forge）。
 */
public final class ArsCustomRegistry {
    private static final AtomicBoolean STARTUP_COLLECTED = new AtomicBoolean(false);

    private static final List<CustomGlyphEventJS.CustomEffectJS> CUSTOM_EFFECTS = new ArrayList<>();
    private static final List<CustomGlyphEventJS.CustomAugmentJS> CUSTOM_AUGMENTS = new ArrayList<>();
    private static final List<CustomRitualEventJS.CustomRitualJS> CUSTOM_RITUALS = new ArrayList<>();
    private static final List<CustomPerkEventJS.CustomPerkJS> CUSTOM_PERKS = new ArrayList<>();

    private ArsCustomRegistry() {
    }

    public static void ensureStartupCollected() {
        if (!STARTUP_COLLECTED.compareAndSet(false, true)) {
            return;
        }

        // 1. 收集并注册自定义魔符（切至 ArsJS 容器上下文，供 GlyphRegistry.registerSpell 注册服务端配置）
        if (ArsStartupEvents.GLYPH.hasListeners()) {
            CustomGlyphEventJS glyphEvent = new CustomGlyphEventJS();
            try {
                ArsStartupEvents.GLYPH.post(ScriptType.STARTUP, glyphEvent);
            } catch (Exception ex) {
                ArsJS.LOGGER.error("[ArsJS] Error executing ArsStartupEvents.glyph", ex);
            }

            ModContainer previousContainer = ModLoadingContext.get().getActiveContainer();
            ModContainer arsJsContainer = ArsJS.getModContainer();
            try {
                if (arsJsContainer != null) {
                    ModLoadingContext.get().setActiveContainer(arsJsContainer);
                }
                for (CustomGlyphEventJS.AugmentBuilder builder : glyphEvent.getAugmentBuilders()) {
                    CustomGlyphEventJS.CustomAugmentJS augment = builder.build();
                    GlyphRegistry.registerSpell(augment);
                    CUSTOM_AUGMENTS.add(augment);
                }
                for (CustomGlyphEventJS.EffectBuilder builder : glyphEvent.getEffectBuilders()) {
                    CustomGlyphEventJS.CustomEffectJS effect = builder.build();
                    GlyphRegistry.registerSpell(effect);
                    CUSTOM_EFFECTS.add(effect);
                }
                // 全部自定义魔符注册完成后统一刷新 compatibleAugments，确保引用同批自定义 Augment 也能正确解析
                for (CustomGlyphEventJS.CustomEffectJS effect : CUSTOM_EFFECTS) {
                    effect.refreshCompatibleAugments();
                }
            } finally {
                ModLoadingContext.get().setActiveContainer(previousContainer);
            }
        }

        // 2. 收集并注册自定义仪式
        if (ArsStartupEvents.RITUAL.hasListeners()) {
            CustomRitualEventJS ritualEvent = new CustomRitualEventJS();
            try {
                ArsStartupEvents.RITUAL.post(ScriptType.STARTUP, ritualEvent);
            } catch (Exception ex) {
                ArsJS.LOGGER.error("[ArsJS] Error executing ArsStartupEvents.ritual", ex);
            }
            for (CustomRitualEventJS.RitualBuilder builder : ritualEvent.getBuilders()) {
                CustomRitualEventJS.CustomRitualJS ritual = builder.buildTemplate();
                RitualRegistry.registerRitual(ritual);
                CUSTOM_RITUALS.add(ritual);
            }
        }

        // 3. 收集并注册自定义护甲线 / 词条
        if (ArsStartupEvents.PERK.hasListeners()) {
            CustomPerkEventJS perkEvent = new CustomPerkEventJS();
            try {
                ArsStartupEvents.PERK.post(ScriptType.STARTUP, perkEvent);
            } catch (Exception ex) {
                ArsJS.LOGGER.error("[ArsJS] Error executing ArsStartupEvents.perk", ex);
            }
            for (CustomPerkEventJS.PerkBuilder builder : perkEvent.getBuilders()) {
                CustomPerkEventJS.CustomPerkJS perk = builder.build();
                PerkRegistry.registerPerk(perk);
                CUSTOM_PERKS.add(perk);
            }
        }

        int total = CUSTOM_EFFECTS.size() + CUSTOM_AUGMENTS.size() + CUSTOM_RITUALS.size() + CUSTOM_PERKS.size();
        if (total > 0) {
            ArsJS.LOGGER.info(
                    "[ArsJS] Registered custom Ars Nouveau 1.20.1 content: {} effects, {} augments, {} rituals, {} perks",
                    CUSTOM_EFFECTS.size(), CUSTOM_AUGMENTS.size(), CUSTOM_RITUALS.size(), CUSTOM_PERKS.size()
            );
        }
    }

    public static void onRegisterItemsFallback(RegisterEvent event) {
        if (!event.getRegistryKey().equals(ForgeRegistries.Keys.ITEMS)) {
            return;
        }
        ensureStartupCollected();
        event.register(ForgeRegistries.Keys.ITEMS, helper -> {
            for (CustomGlyphEventJS.CustomEffectJS effect : CUSTOM_EFFECTS) {
                registerGlyphItemIfMissing(helper, effect);
            }
            for (CustomGlyphEventJS.CustomAugmentJS augment : CUSTOM_AUGMENTS) {
                registerGlyphItemIfMissing(helper, augment);
            }
            for (CustomRitualEventJS.CustomRitualJS ritual : CUSTOM_RITUALS) {
                registerRitualItemIfMissing(helper, ritual);
            }
            for (CustomPerkEventJS.CustomPerkJS perk : CUSTOM_PERKS) {
                registerPerkItemIfMissing(helper, perk);
            }
        });
    }

    private static void registerGlyphItemIfMissing(RegisterEvent.RegisterHelper<Item> helper, AbstractSpellPart part) {
        ResourceLocation id = part.getRegistryName();
        if (!ForgeRegistries.ITEMS.containsKey(id)) {
            Glyph item = part.getGlyph();
            helper.register(id, item);
        }
    }

    private static void registerRitualItemIfMissing(RegisterEvent.RegisterHelper<Item> helper, AbstractRitual ritual) {
        ResourceLocation id = ritual.getRegistryName();
        if (!ForgeRegistries.ITEMS.containsKey(id)) {
            RitualTablet tablet = new RitualTablet(ritual);
            helper.register(id, tablet);
            RitualRegistry.getRitualItemMap().put(id, tablet);
        }
    }

    private static void registerPerkItemIfMissing(RegisterEvent.RegisterHelper<Item> helper, IPerk perk) {
        ResourceLocation id = perk.getRegistryName();
        if (!ForgeRegistries.ITEMS.containsKey(id)) {
            PerkItem perkItem = new PerkItem(perk);
            helper.register(id, perkItem);
            PerkRegistry.getPerkItemMap().put(id, perkItem);
        }
    }

    public static void generateFallbackAssets(AssetJsonGenerator generator) {
        for (CustomGlyphEventJS.CustomEffectJS effect : CUSTOM_EFFECTS) {
            CustomGlyphEventJS.EffectBuilder spec = effect.getSpec();
            generator.itemModel(spec.id, model -> {
                model.parent("minecraft:item/generated");
                model.texture("layer0", spec.texture);
            });
        }
        for (CustomGlyphEventJS.CustomAugmentJS augment : CUSTOM_AUGMENTS) {
            CustomGlyphEventJS.AugmentBuilder spec = augment.getSpec();
            generator.itemModel(spec.id, model -> {
                model.parent("minecraft:item/generated");
                model.texture("layer0", spec.texture);
            });
        }
        for (CustomRitualEventJS.CustomRitualJS ritual : CUSTOM_RITUALS) {
            CustomRitualEventJS.RitualBuilder spec = ritual.getSpec();
            generator.itemModel(spec.id, model -> {
                model.parent("minecraft:item/generated");
                model.texture("layer0", spec.texture);
            });
        }
        for (CustomPerkEventJS.CustomPerkJS perk : CUSTOM_PERKS) {
            CustomPerkEventJS.PerkBuilder spec = perk.getSpec();
            generator.itemModel(spec.id, model -> {
                model.parent("minecraft:item/generated");
                model.texture("layer0", spec.texture);
            });
        }
    }

    public static void generateFallbackLang(LangEventJS lang) {
        for (CustomGlyphEventJS.CustomEffectJS effect : CUSTOM_EFFECTS) {
            CustomGlyphEventJS.EffectBuilder spec = effect.getSpec();
            addGlyphLang(lang, spec.id, spec.displayName, spec.description);
        }
        for (CustomGlyphEventJS.CustomAugmentJS augment : CUSTOM_AUGMENTS) {
            CustomGlyphEventJS.AugmentBuilder spec = augment.getSpec();
            addGlyphLang(lang, spec.id, spec.displayName, spec.description);
        }
        for (CustomRitualEventJS.CustomRitualJS ritual : CUSTOM_RITUALS) {
            CustomRitualEventJS.RitualBuilder spec = ritual.getSpec();
            lang.add(spec.id.getNamespace(), "item." + spec.id.getNamespace() + "." + spec.id.getPath(), spec.displayName);
            lang.add(spec.id.getNamespace(), spec.id.getNamespace() + ".ritual_desc." + spec.id.getPath(), spec.description);
        }
        for (CustomPerkEventJS.CustomPerkJS perk : CUSTOM_PERKS) {
            CustomPerkEventJS.PerkBuilder spec = perk.getSpec();
            lang.add(spec.id.getNamespace(), "item." + spec.id.getNamespace() + "." + spec.id.getPath(), spec.displayName);
            lang.add(spec.id.getNamespace(), spec.id.getNamespace() + ".perk_desc." + spec.id.getPath(), spec.description);
        }
    }

    private static void addGlyphLang(LangEventJS lang, ResourceLocation id, String displayName, String desc) {
        String ns = id.getNamespace();
        String path = id.getPath();
        lang.add(ns, "item." + ns + "." + path, displayName);
        lang.add(ns, ns + ".glyph_name." + path, displayName);
        lang.add(ns, ns + ".glyph_desc." + path, desc);
    }
}
