package com.hp.arsjs.kubejs;

import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hollingsworth.arsnouveau.common.crafting.recipes.CrushRecipe;
import com.hp.arsjs.kubejs.builder.CasterItemBuilder;
import com.hp.arsjs.kubejs.builder.MagicArmorItemBuilder;
import com.hp.arsjs.kubejs.builder.SpellBookItemBuilder;
import com.hp.arsjs.kubejs.custom.ArsCustomRegistry;
import com.hp.arsjs.kubejs.custom.ArsPerkArmorSupport;
import com.hp.arsjs.kubejs.recipe.ArsRecipeComponents;
import com.hp.arsjs.kubejs.recipe.ArsRecipeSchemas;
import com.hp.arsjs.kubejs.wrapper.ArsColorWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsCrushOutputWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsManaWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsRegistryWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsSourceWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsSpellWrapper;
import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.client.LangEventJS;
import dev.latvian.mods.kubejs.generator.AssetJsonGenerator;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;
import dev.latvian.mods.kubejs.registry.RegistryInfo;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.rhino.util.wrap.TypeWrappers;

/**
 * ArsJS 的 KubeJS 6 核心插件入口（1.20.1 Forge）：
 * 串联全部 16 种配方 Schema、20 组事件、6 个运行时绑定、4 组启动期自定义内容及 6 个物品 Builder。
 */
public class ArsJSPlugin extends KubeJSPlugin {

    @Override
    public void init() {
        RegistryInfo.ITEM.addType("ars_nouveau:spell_book", SpellBookItemBuilder.class, SpellBookItemBuilder::new);
        RegistryInfo.ITEM.addType("ars_nouveau:caster_item", CasterItemBuilder.class, CasterItemBuilder::new);
        RegistryInfo.ITEM.addType("ars_nouveau:helmet", MagicArmorItemBuilder.Helmet.class, MagicArmorItemBuilder.Helmet::new);
        RegistryInfo.ITEM.addType("ars_nouveau:chestplate", MagicArmorItemBuilder.Chestplate.class, MagicArmorItemBuilder.Chestplate::new);
        RegistryInfo.ITEM.addType("ars_nouveau:leggings", MagicArmorItemBuilder.Leggings.class, MagicArmorItemBuilder.Leggings::new);
        RegistryInfo.ITEM.addType("ars_nouveau:boots", MagicArmorItemBuilder.Boots.class, MagicArmorItemBuilder.Boots::new);
    }

    @Override
    public void registerEvents() {
        ArsEvents.GROUP.register();
        ArsStartupEvents.GROUP.register();
    }

    @Override
    public void registerBindings(BindingsEvent event) {
        event.add("ArsMana", ArsManaWrapper.class);
        event.add("ArsSource", ArsSourceWrapper.class);
        event.add("ArsSpell", ArsSpellWrapper.class);
        event.add("ArsRegistry", ArsRegistryWrapper.class);
        event.add("ArsColor", ArsColorWrapper.class);
        event.add("ArsCrushOutput", ArsCrushOutputWrapper.class);
    }

    @Override
    public void registerTypeWrappers(ScriptType type, TypeWrappers typeWrappers) {
        typeWrappers.register(ParticleColor.class, ArsColorWrapper::wrap);
        typeWrappers.register(CrushRecipe.CrushOutput.class, ArsCrushOutputWrapper::wrap);
        typeWrappers.register(ConfiguredSpellSound.class, (cx, from) -> ArsRecipeComponents.wrapSpellSound(from));
    }

    @Override
    public void registerRecipeSchemas(RegisterRecipeSchemasEvent event) {
        ArsRecipeSchemas.registerAll(event);
    }

    @Override
    public void initStartup() {
        ArsCustomRegistry.ensureStartupCollected();
        ArsPerkArmorSupport.ensureStartupCollected();
    }

    @Override
    public void generateAssetJsons(AssetJsonGenerator generator) {
        ArsCustomRegistry.generateFallbackAssets(generator);
    }

    @Override
    public void generateLang(LangEventJS lang) {
        ArsCustomRegistry.generateFallbackLang(lang);
    }
}
