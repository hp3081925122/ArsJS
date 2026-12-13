package com.hp.arsjs.kubejs.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hollingsworth.arsnouveau.common.crafting.recipes.CrushRecipe;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.ArsJSConfig;
import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.item.OutputItem;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.BooleanComponent;
import dev.latvian.mods.kubejs.recipe.component.ItemComponents;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeNamespace;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 新生魔艺 4.12.7 全量 16 种配方 Schema 注册表（1.20.1 Forge），保持与 1.21.1 ArsJS 一致的脚本写法。
 */
public final class ArsRecipeSchemas {
    private ArsRecipeSchemas() {
    }

    // --- 通用键定义 ---
    private static final RecipeKey<OutputItem> OUTPUT_STACK = ItemComponents.OUTPUT.key("output");
    private static final RecipeKey<OutputItem> RESULT_STACK = ItemComponents.OUTPUT.key("result");
    private static final RecipeKey<InputItem> REAGENT = ArsRecipeComponents.REAGENT_ARRAY_INGREDIENT.key("reagent");
    private static final RecipeKey<InputItem> INPUT = ItemComponents.INPUT.key("input");
    private static final RecipeKey<InputItem> AUGMENT_INPUT = ItemComponents.INPUT.key("augment");
    private static final RecipeKey<InputItem[]> PEDESTAL_REQ = ArsRecipeComponents.WRAPPED_INGREDIENT.asArray().key("pedestalItems");
    private static final RecipeKey<InputItem[]> PEDESTAL_OPT = ArsRecipeComponents.WRAPPED_INGREDIENT.asArray().key("pedestalItems").optional(new InputItem[0]).alwaysWrite();
    private static final RecipeKey<InputItem[]> APPARATUS_PEDESTAL_OPT = ArsRecipeComponents.FLAT_OR_WRAPPED_INGREDIENT.asArray().key("pedestalItems").optional(new InputItem[0]).alwaysWrite();
    private static final RecipeKey<InputItem[]> GLYPH_INPUTS = ArsRecipeComponents.WRAPPED_INGREDIENT.asArray().key("inputItems");
    private static final RecipeKey<InputItem[]> INGREDIENTS = ItemComponents.INPUT_ARRAY.key("ingredients");
    private static final RecipeKey<Integer> SOURCE_ZERO = NumberComponent.intRange(0, Integer.MAX_VALUE).key("sourceCost").optional(0).alwaysWrite();
    private static final RecipeKey<Integer> SOURCE_2500 = NumberComponent.intRange(0, Integer.MAX_VALUE).key("sourceCost").optional(2500).alwaysWrite();
    private static final RecipeKey<Integer> SOURCE_3000 = NumberComponent.intRange(0, Integer.MAX_VALUE).key("sourceCost").optional(3000).alwaysWrite();
    private static final RecipeKey<Integer> IMBUEMENT_SOURCE = NumberComponent.intRange(0, Integer.MAX_VALUE).key("source").optional(500).alwaysWrite();
    private static final RecipeKey<Boolean> KEEP_NBT = BooleanComponent.BOOLEAN.key("keepNbtOfReagent").optional(false).alwaysWrite();

    // Imbuement / Glyph 专用：支持传入 '2x ars_nouveau:source_gem' 自动拆分为 output (string) + count (int)
    private static final RecipeKey<String> OUTPUT_ITEM_ID = ArsRecipeComponents.CLEAN_ID.key("output");
    private static final RecipeKey<Integer> OUTPUT_COUNT = NumberComponent.intRange(1, 64).key("count").optional(1).alwaysWrite();

    public static class IdCountOutputRecipeJS extends RecipeJS {
        @Override
        public void afterLoaded() {
            super.afterLoaded();
            String rawOut = getValue(OUTPUT_ITEM_ID);
            if (rawOut != null && rawOut.contains("x ")) {
                OutputItem parsed = OutputItem.of(rawOut);
                ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(parsed.item.getItem());
                if (itemId != null) {
                    setValue(OUTPUT_ITEM_ID, itemId.toString());
                    setValue(OUTPUT_COUNT, Math.max(1, parsed.item.getCount()));
                }
            }
        }
    }

    /**
     * Codec 驱动的 4.12.7 配方（budding_conversion / scry_ritual / dispel_entity）强制要求 JSON 顶层存在 "id" 字段，
     * 缺失时 Serializer.fromJson 会静默返回 null。此类在写出 JSON 时自动补齐当前配方的 ResourceLocation。
     */
    public static class JsonIdRecipeJS extends RecipeJS {
        @Override
        public void serialize() {
            super.serialize();
            if (json != null && !json.has("id")) {
                ResourceLocation recipeId = getOrCreateId();
                if (recipeId != null) {
                    json.addProperty("id", recipeId.toString());
                }
            }
        }
    }

    // 1. 附魔装置（ars_nouveau:enchanting_apparatus）
    public static final RecipeSchema ENCHANTING_APPARATUS = new RecipeSchema(
            OUTPUT_STACK, REAGENT, APPARATUS_PEDESTAL_OPT, SOURCE_ZERO, KEEP_NBT
    );

    // 2. 附魔书配方（ars_nouveau:enchantment）
    private static final RecipeKey<String> ENCHANTMENT_ID = ArsRecipeComponents.CLEAN_ID.key("enchantment");
    private static final RecipeKey<Integer> ENCHANTMENT_LEVEL = NumberComponent.intRange(1, 255).key("level");
    public static final RecipeSchema ENCHANTMENT = new RecipeSchema(
            PEDESTAL_REQ, ENCHANTMENT_ID, ENCHANTMENT_LEVEL, SOURCE_ZERO
    );

    // 3. 灌注室（ars_nouveau:imbuement）
    public static final RecipeSchema IMBUEMENT = new RecipeSchema(
            IdCountOutputRecipeJS.class,
            IdCountOutputRecipeJS::new,
            INPUT, OUTPUT_ITEM_ID, IMBUEMENT_SOURCE, PEDESTAL_OPT, OUTPUT_COUNT
    );

    // 4. 粉碎魔符（ars_nouveau:crush）
    private static final RecipeKey<CrushRecipe.CrushOutput[]> CRUSH_OUTPUTS = ArsRecipeComponents.CRUSH_OUTPUT.asArrayOrSelf().key("output");
    private static final RecipeKey<Boolean> SKIP_BLOCK_PLACE = BooleanComponent.BOOLEAN.key("skip_block_place").optional(false).preferred("skipBlockPlace");
    public static final RecipeSchema CRUSH = new RecipeSchema(
            INPUT, CRUSH_OUTPUTS, SKIP_BLOCK_PLACE
    );

    // 5. 抄写台魔符配方（ars_nouveau:glyph）
    private static final RecipeKey<Integer> GLYPH_EXP = NumberComponent.intRange(0, Integer.MAX_VALUE).key("exp").optional(27).alwaysWrite();
    public static final RecipeSchema GLYPH = new RecipeSchema(
            IdCountOutputRecipeJS.class,
            IdCountOutputRecipeJS::new,
            OUTPUT_ITEM_ID, GLYPH_INPUTS, GLYPH_EXP, OUTPUT_COUNT
    );

    // 6. 法术典籍（ars_nouveau:caster_tome）
    private static final RecipeKey<String> TOME_NAME = StringComponent.ANY.key("name");
    private static final RecipeKey<String[]> TOME_SPELL = ArsRecipeComponents.CLEAN_ID.asArray().key("spell");
    private static final RecipeKey<String> TOME_FLAVOUR = StringComponent.ANY.key("flavour_text").optional("").alwaysWrite().preferred("flavourText");
    private static final RecipeKey<ParticleColor> TOME_COLOR = ArsRecipeComponents.PARTICLE_COLOR.key("color").optional(ParticleColor.defaultParticleColor()).alwaysWrite();
    private static final RecipeKey<ConfiguredSpellSound> TOME_SOUND = ArsRecipeComponents.SPELL_SOUND.key("sound").optional(ConfiguredSpellSound.DEFAULT).alwaysWrite();
    private static final RecipeKey<String> TOME_TYPE = ArsRecipeComponents.CLEAN_ID.key("tome_type").optional("ars_nouveau:caster_tome").alwaysWrite().preferred("tomeType");
    public static final RecipeSchema CASTER_TOME = new RecipeSchema(
            TOME_NAME, TOME_SPELL, TOME_FLAVOUR, TOME_COLOR, TOME_SOUND, TOME_TYPE
    );

    // 7. 魔艺护甲升阶（ars_nouveau:armor_upgrade）
    private static final RecipeKey<Integer> ARMOR_TIER = NumberComponent.intRange(0, 10).key("tier");
    public static final RecipeSchema ARMOR_UPGRADE = new RecipeSchema(
            ARMOR_TIER, PEDESTAL_REQ, SOURCE_2500
    );

    // 8. 反应附魔（ars_nouveau:reactive_enchantment）
    public static final RecipeSchema REACTIVE_ENCHANTMENT = new RecipeSchema(
            PEDESTAL_REQ, SOURCE_3000
    );

    // 9. 法术铭刻（ars_nouveau:spell_write）
    public static final RecipeSchema SPELL_WRITE = new RecipeSchema(
            PEDESTAL_REQ, SOURCE_3000
    );

    // 10. 源质母岩转化（ars_nouveau:budding_conversion）
    private static final RecipeKey<String> BLOCK_INPUT = ArsRecipeComponents.CLEAN_ID.key("input");
    private static final RecipeKey<String> BLOCK_RESULT = ArsRecipeComponents.CLEAN_ID.key("result");
    public static final RecipeSchema BUDDING_CONVERSION = new RecipeSchema(
            JsonIdRecipeJS.class,
            JsonIdRecipeJS::new,
            BLOCK_INPUT, BLOCK_RESULT
    );

    // 11. 占卜仪式映射（ars_nouveau:scry_ritual）
    private static final RecipeKey<String> SCRY_AUGMENT = ArsRecipeComponents.CLEAN_ID.key("augment");
    private static final RecipeKey<String> SCRY_HIGHLIGHT = ArsRecipeComponents.CLEAN_ID.key("highlight");
    public static final RecipeSchema SCRY_RITUAL = new RecipeSchema(
            JsonIdRecipeJS.class,
            JsonIdRecipeJS::new,
            SCRY_AUGMENT, SCRY_HIGHLIGHT
    );

    // 12. 驱散实体掉落（ars_nouveau:dispel_entity）
    private static final RecipeKey<String> DISPEL_ENTITY_ID = ArsRecipeComponents.CLEAN_ID.key("entity");
    private static final RecipeKey<String> DISPEL_LOOT_TABLE = ArsRecipeComponents.CLEAN_ID.key("loot_table").preferred("lootTable");
    private static final RecipeKey<JsonElement[]> DISPEL_CONDITIONS = ArsRecipeComponents.RAW_JSON.asArray().key("loot_conditions").optional(new JsonElement[0]).alwaysWrite().preferred("lootConditions");
    public static final RecipeSchema DISPEL_ENTITY = new RecipeSchema(
            JsonIdRecipeJS.class,
            JsonIdRecipeJS::new,
            DISPEL_ENTITY_ID, DISPEL_LOOT_TABLE, DISPEL_CONDITIONS
    );

    // 13. 召唤仪式（ars_nouveau:summon_ritual）
    private static final RecipeKey<JsonObject[]> SUMMON_MOBS = ArsRecipeComponents.WEIGHTED_MOB.asArray().key("mobs").optional(new JsonObject[0]).alwaysWrite();
    private static final RecipeKey<Integer> SUMMON_COUNT = NumberComponent.intRange(1, 64).key("count").optional(1).alwaysWrite();
    private static final RecipeKey<String> SUMMON_SOURCE = StringComponent.ANY.key("source").optional("MOB_LIST").alwaysWrite();
    public static final RecipeSchema SUMMON_RITUAL = new RecipeSchema(
            AUGMENT_INPUT, SUMMON_MOBS, SUMMON_COUNT, SUMMON_SOURCE
    );

    // 14~16. 无序工作台衍生配方（法术书升级、药水瓶灌装、染色）
    public static final RecipeSchema SHAPELESS_SPECIAL = new RecipeSchema(
            RESULT_STACK, INGREDIENTS
    );

    public static void registerAll(RegisterRecipeSchemasEvent event) {
        RecipeNamespace ns = event.namespace("ars_nouveau");
        int registered = 0;
        int skipped = 0;

        Object[][] entries = {
                {"enchanting_apparatus", ENCHANTING_APPARATUS},
                {"enchantment", ENCHANTMENT},
                {"imbuement", IMBUEMENT},
                {"crush", CRUSH},
                {"glyph", GLYPH},
                {"caster_tome", CASTER_TOME},
                {"armor_upgrade", ARMOR_UPGRADE},
                {"reactive_enchantment", REACTIVE_ENCHANTMENT},
                {"spell_write", SPELL_WRITE},
                {"budding_conversion", BUDDING_CONVERSION},
                {"scry_ritual", SCRY_RITUAL},
                {"dispel_entity", DISPEL_ENTITY},
                {"summon_ritual", SUMMON_RITUAL},
                {"book_upgrade", SHAPELESS_SPECIAL},
                {"potion_flask", SHAPELESS_SPECIAL},
                {"dye", SHAPELESS_SPECIAL}
        };

        for (Object[] entry : entries) {
            String path = (String) entry[0];
            ResourceLocation id = ArsJS.arsId(path);
            RecipeSchema schema = (RecipeSchema) entry[1];
            if (ArsJSConfig.shouldRegisterRecipeSchema(id)) {
                ns.register(path, schema);
                registered++;
            } else {
                skipped++;
            }
        }

        ArsJS.LOGGER.info("[ArsJS] Registered {} Ars Nouveau 1.20.1 recipe schemas (skipped {}, mode={})",
                registered, skipped, ArsJSConfig.getRecipeSchemaMode());
    }
}
