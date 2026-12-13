package com.hp.arsjs.kubejs;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hollingsworth.arsnouveau.common.crafting.recipes.CrushRecipe;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.kubejs.builder.CasterItemBuilder;
import com.hp.arsjs.kubejs.builder.MagicArmorItemBuilder;
import com.hp.arsjs.kubejs.builder.SpellBookItemBuilder;
import com.hp.arsjs.kubejs.custom.ArsCustomRegistry;
import com.hp.arsjs.kubejs.custom.ArsPerkArmorSupport;
import com.hp.arsjs.kubejs.recipe.ArsRecipeComponents;
import com.hp.arsjs.kubejs.recipe.ArsRecipeSchemas;
import com.hp.arsjs.kubejs.recipe.CrushOutputRecipeComponent;
import com.hp.arsjs.kubejs.wrapper.ArsColorWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsCrushOutputWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsManaWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsRegistryWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsSourceWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsSpellWrapper;
import dev.latvian.mods.kubejs.client.LangKubeEvent;
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentTypeRegistry;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.DataComponentTypeInfoRegistry;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.script.TypeWrapperRegistry;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/**
 * ArsJS 的 KubeJS 7 核心插件入口：串联事件组、运行时工具绑定、配方组件与 18 种全量配方 Schema、自定义内容与客户端资产兜底生成。
 */
public class ArsJSPlugin implements KubeJSPlugin {

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(ArsEvents.GROUP);
        registry.register(ArsStartupEvents.GROUP);
    }

    @Override
    public void registerBuilderTypes(BuilderTypeRegistry registry) {
        registry.of(Registries.ITEM, callback -> {
            callback.add(ArsNouveau.prefix("spell_book"), SpellBookItemBuilder.class, SpellBookItemBuilder::new);
            callback.add(ArsNouveau.prefix("caster_item"), CasterItemBuilder.class, CasterItemBuilder::new);
            callback.add(ArsNouveau.prefix("helmet"), MagicArmorItemBuilder.Helmet.class, MagicArmorItemBuilder.Helmet::new);
            callback.add(ArsNouveau.prefix("chestplate"), MagicArmorItemBuilder.Chestplate.class, MagicArmorItemBuilder.Chestplate::new);
            callback.add(ArsNouveau.prefix("leggings"), MagicArmorItemBuilder.Leggings.class, MagicArmorItemBuilder.Leggings::new);
            callback.add(ArsNouveau.prefix("boots"), MagicArmorItemBuilder.Boots.class, MagicArmorItemBuilder.Boots::new);
        });
    }

    @Override
    public void registerBindings(BindingRegistry bindings) {
        bindings.add("ArsMana", ArsManaWrapper.class);
        bindings.add("ArsSource", ArsSourceWrapper.class);
        bindings.add("ArsSpell", ArsSpellWrapper.class);
        bindings.add("ArsRegistry", ArsRegistryWrapper.class);
        bindings.add("ArsColor", ArsColorWrapper.class);
        bindings.add("ArsCrushOutput", ArsCrushOutputWrapper.class);
    }

    @Override
    public void registerTypeWrappers(TypeWrapperRegistry registry) {
        registry.register(ParticleColor.class, ArsColorWrapper::wrap);
        registry.register(CrushRecipe.CrushOutput.class, ArsCrushOutputWrapper::wrap);
        registry.register(ConfiguredSpellSound.class, (dev.latvian.mods.rhino.Context cx, Object from) -> ArsRecipeComponents.SpellSoundComponent.wrapSpellSound(from));
    }

    @Override
    public void registerRecipeComponents(RecipeComponentTypeRegistry registry) {
        registry.register(CrushOutputRecipeComponent.TYPE);
        registry.register(ArsRecipeComponents.PARTICLE_COLOR);
        registry.register(ArsRecipeComponents.SPELL_SOUND);
        registry.register(ArsRecipeComponents.WEIGHTED_MOB);
        registry.register(ArsRecipeComponents.MOB_SOURCE);
        registry.register(ArsRecipeComponents.LOOT_CONDITION);
        registry.register(ArsRecipeComponents.RESOURCE_LOCATION);
    }

    @Override
    public void registerRecipeSchemas(RecipeSchemaRegistry registry) {
        ArsRecipeSchemas.registerAll(registry);
    }

    @Override
    public void registerDataComponentTypeDescriptions(DataComponentTypeInfoRegistry registry) {
        // 自动注册新生魔艺全部公开 DataComponentType，便于 KubeJS 与 ProbeJS 识别物品数据组件结构
        try {
            for (Field field : DataComponentRegistry.class.getDeclaredFields()) {
                if (Modifier.isPublic(field.getModifiers())
                        && Modifier.isStatic(field.getModifiers())
                        && DeferredHolder.class.isAssignableFrom(field.getType())
                        && field.getGenericType() instanceof ParameterizedType holderType
                        && holderType.getActualTypeArguments().length >= 2) {
                    Type secondArg = holderType.getActualTypeArguments()[1];
                    if (secondArg instanceof ParameterizedType componentType && componentType.getActualTypeArguments().length >= 1) {
                        DeferredHolder<?, ?> holder = (DeferredHolder<?, ?>) field.get(null);
                        if (holder != null && holder.isBound() && holder.get() instanceof DataComponentType<?> dct) {
                            registry.register(dct, TypeInfo.of(componentType.getActualTypeArguments()[0]));
                        }
                    }
                }
            }
        } catch (Exception ex) {
            ArsJS.LOGGER.error("[ArsJS] Failed to register Ars Nouveau DataComponentType descriptions", ex);
        }
    }

    @Override
    public void afterScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType == ScriptType.STARTUP) {
            ArsCustomRegistry.ensureStartupCollected();
            ArsPerkArmorSupport.ensureStartupCollected();
        }
    }

    @Override
    public void generateAssets(KubeAssetGenerator generator) {
        ArsCustomRegistry.generateFallbackAssets(generator);
    }

    @Override
    public void generateLang(LangKubeEvent lang) {
        ArsCustomRegistry.generateFallbackLang(lang);
    }
}
