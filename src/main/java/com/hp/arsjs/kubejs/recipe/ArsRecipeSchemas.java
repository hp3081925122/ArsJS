package com.hp.arsjs.kubejs.recipe;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hollingsworth.arsnouveau.common.crafting.recipes.CrushRecipe;
import com.hollingsworth.arsnouveau.common.crafting.recipes.SummonRitualRecipe;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.ArsJSConfig;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.BooleanComponent;
import dev.latvian.mods.kubejs.recipe.component.IngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.ItemStackComponent;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.util.IntBounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;

/**
 * 新生魔艺 5.x 全量 18 种配方 Schema 注册表，按 ArsJSConfig 自动处理与旧附属 kubejsarsnouveau 的共存避让。
 */
public final class ArsRecipeSchemas {
    private ArsRecipeSchemas() {
    }

    // --- 通用可复用配方键定义 ---
    private static final RecipeKey<ItemStack> RESULT = ItemStackComponent.ITEM_STACK.outputKey("result");
    private static final RecipeKey<ItemStack> OUTPUT = ItemStackComponent.ITEM_STACK.outputKey("output");
    private static final RecipeKey<Ingredient> REAGENT = IngredientComponent.INGREDIENT.inputKey("reagent");
    private static final RecipeKey<Ingredient> INPUT = IngredientComponent.INGREDIENT.inputKey("input");
    private static final RecipeKey<Ingredient> AUGMENT_INPUT = IngredientComponent.INGREDIENT.inputKey("augment");
    private static final RecipeKey<List<Ingredient>> PEDESTAL_ITEMS_REQ = IngredientComponent.INGREDIENT.instance().asList().inputKey("pedestalItems");
    private static final RecipeKey<List<Ingredient>> PEDESTAL_ITEMS_OPT = IngredientComponent.INGREDIENT.instance().asList().withBounds(IntBounds.OPTIONAL).inputKey("pedestalItems").optional(List.of()).alwaysWrite();
    private static final RecipeKey<List<Ingredient>> INPUTS_LIST = IngredientComponent.INGREDIENT.instance().asList().inputKey("inputs");
    private static final RecipeKey<List<Ingredient>> INGREDIENTS_LIST = IngredientComponent.INGREDIENT.instance().asList().inputKey("ingredients");
    private static final RecipeKey<Integer> SOURCE_COST_ZERO = NumberComponent.NON_NEGATIVE_INT.otherKey("sourceCost").optional(0).alwaysWrite();
    private static final RecipeKey<Integer> SOURCE_COST_2500 = NumberComponent.NON_NEGATIVE_INT.otherKey("sourceCost").optional(2500).alwaysWrite();
    private static final RecipeKey<Integer> SOURCE_COST_3000 = NumberComponent.NON_NEGATIVE_INT.otherKey("sourceCost").optional(3000).alwaysWrite();
    private static final RecipeKey<Integer> IMBUEMENT_SOURCE = NumberComponent.NON_NEGATIVE_INT.otherKey("source").optional(500).alwaysWrite();
    private static final RecipeKey<Boolean> KEEP_NBT = BooleanComponent.BOOLEAN.otherKey("keepNbtOfReagent").optional(false).alwaysWrite();
    private static final RecipeKey<String> CATEGORY_MISC = StringComponent.STRING.otherKey("category").optional("misc").alwaysWrite();

    // 1. 附魔装置（ars_nouveau:enchanting_apparatus）
    public static final RecipeSchema ENCHANTING_APPARATUS = new RecipeSchema(
            RESULT, REAGENT, PEDESTAL_ITEMS_OPT, SOURCE_COST_ZERO, KEEP_NBT
    )
            .constructor(RESULT, REAGENT, PEDESTAL_ITEMS_OPT)
            .constructor(RESULT, REAGENT, PEDESTAL_ITEMS_OPT, SOURCE_COST_ZERO)
            .constructor(RESULT, REAGENT, PEDESTAL_ITEMS_OPT, SOURCE_COST_ZERO, KEEP_NBT);

    // 2. 附魔装置附魔书（ars_nouveau:enchantment）
    private static final RecipeKey<ResourceLocation> ENCHANTMENT_ID = ArsRecipeComponents.RESOURCE_LOCATION.otherKey("enchantment");
    private static final RecipeKey<Integer> ENCHANTMENT_LEVEL = NumberComponent.POSITIVE_INT.otherKey("level");
    public static final RecipeSchema ENCHANTMENT = new RecipeSchema(
            PEDESTAL_ITEMS_REQ, ENCHANTMENT_ID, ENCHANTMENT_LEVEL, SOURCE_COST_ZERO
    )
            .constructor(PEDESTAL_ITEMS_REQ, ENCHANTMENT_ID, ENCHANTMENT_LEVEL)
            .constructor(PEDESTAL_ITEMS_REQ, ENCHANTMENT_ID, ENCHANTMENT_LEVEL, SOURCE_COST_ZERO);

    // 3. 灌注室（ars_nouveau:imbuement）
    public static final RecipeSchema IMBUEMENT = new RecipeSchema(
            INPUT, OUTPUT, IMBUEMENT_SOURCE, PEDESTAL_ITEMS_OPT
    )
            .constructor(INPUT, OUTPUT)
            .constructor(INPUT, OUTPUT, IMBUEMENT_SOURCE)
            .constructor(INPUT, OUTPUT, IMBUEMENT_SOURCE, PEDESTAL_ITEMS_OPT);

    // 4. 粉碎魔符（ars_nouveau:crush）
    private static final RecipeKey<List<CrushRecipe.CrushOutput>> CRUSH_OUTPUTS = CrushOutputRecipeComponent.TYPE.instance().asListOrSelf().outputKey("output");
    private static final RecipeKey<Boolean> SKIP_BLOCK_PLACE = BooleanComponent.BOOLEAN.otherKey("skip_block_place")
            .optional(false)
            .functionNames("skipBlockPlace", "skip_block_place");
    public static final RecipeSchema CRUSH = new RecipeSchema(
            INPUT, CRUSH_OUTPUTS, SKIP_BLOCK_PLACE
    )
            .constructor(INPUT, CRUSH_OUTPUTS)
            .constructor(INPUT, CRUSH_OUTPUTS, SKIP_BLOCK_PLACE);

    // 5. 抄写台魔符配方（ars_nouveau:glyph）
    private static final RecipeKey<Integer> GLYPH_EXP = NumberComponent.NON_NEGATIVE_INT.otherKey("exp").optional(27).alwaysWrite();
    public static final RecipeSchema GLYPH = new RecipeSchema(
            OUTPUT, INPUTS_LIST, GLYPH_EXP
    )
            .constructor(OUTPUT, INPUTS_LIST)
            .constructor(OUTPUT, INPUTS_LIST, GLYPH_EXP);

    // 6. 法术典籍（ars_nouveau:caster_tome）
    private static final RecipeKey<String> TOME_NAME = StringComponent.OPTIONAL_STRING.otherKey("name");
    private static final RecipeKey<List<ResourceLocation>> TOME_SPELL = ArsRecipeComponents.RESOURCE_LOCATION.instance().asList().otherKey("spell");
    private static final RecipeKey<ResourceLocation> TOME_TYPE = ArsRecipeComponents.RESOURCE_LOCATION.otherKey("tome_type")
            .optional(ArsNouveau.prefix("caster_tome"))
            .alwaysWrite()
            .functionNames("tomeType", "tome_type");
    private static final RecipeKey<String> TOME_FLAVOUR = StringComponent.OPTIONAL_STRING.otherKey("flavour_text")
            .optional("")
            .alwaysWrite()
            .functionNames("flavourText", "flavorText", "flavour_text");
    private static final RecipeKey<ParticleColor> TOME_COLOR = ArsRecipeComponents.PARTICLE_COLOR.otherKey("color")
            .optional(ParticleColor.defaultParticleColor())
            .alwaysWrite();
    private static final RecipeKey<ConfiguredSpellSound> TOME_SOUND = ArsRecipeComponents.SPELL_SOUND.otherKey("sound")
            .optional(ConfiguredSpellSound.DEFAULT)
            .alwaysWrite();
    public static final RecipeSchema CASTER_TOME = new RecipeSchema(
            TOME_NAME, TOME_SPELL, TOME_TYPE, TOME_FLAVOUR, TOME_COLOR, TOME_SOUND
    )
            .constructor(TOME_NAME, TOME_SPELL)
            .constructor(TOME_NAME, TOME_SPELL, TOME_FLAVOUR)
            .constructor(TOME_NAME, TOME_SPELL, TOME_FLAVOUR, TOME_COLOR)
            .constructor(TOME_NAME, TOME_SPELL, TOME_FLAVOUR, TOME_COLOR, TOME_SOUND)
            .constructor(TOME_NAME, TOME_SPELL, TOME_TYPE, TOME_FLAVOUR, TOME_COLOR, TOME_SOUND);

    // 7. 魔艺护甲升阶（ars_nouveau:armor_upgrade）
    private static final RecipeKey<Integer> ARMOR_TIER = NumberComponent.NON_NEGATIVE_INT.otherKey("tier");
    public static final RecipeSchema ARMOR_UPGRADE = new RecipeSchema(
            ARMOR_TIER, PEDESTAL_ITEMS_REQ, SOURCE_COST_2500
    )
            .constructor(ARMOR_TIER, PEDESTAL_ITEMS_REQ)
            .constructor(ARMOR_TIER, PEDESTAL_ITEMS_REQ, SOURCE_COST_2500);

    // 8. 反应附魔（ars_nouveau:reactive_enchantment）
    public static final RecipeSchema REACTIVE_ENCHANTMENT = new RecipeSchema(
            PEDESTAL_ITEMS_REQ, SOURCE_COST_3000
    )
            .constructor(PEDESTAL_ITEMS_REQ)
            .constructor(PEDESTAL_ITEMS_REQ, SOURCE_COST_3000);

    // 9. 法术铭刻（ars_nouveau:spell_write）
    public static final RecipeSchema SPELL_WRITE = new RecipeSchema(
            PEDESTAL_ITEMS_REQ, SOURCE_COST_3000
    )
            .constructor(PEDESTAL_ITEMS_REQ)
            .constructor(PEDESTAL_ITEMS_REQ, SOURCE_COST_3000);

    // 10. 戏法铭刻（ars_nouveau:prestidigitation）
    public static final RecipeSchema PRESTIDIGITATION = new RecipeSchema(
            PEDESTAL_ITEMS_REQ, SOURCE_COST_ZERO
    )
            .constructor(PEDESTAL_ITEMS_REQ)
            .constructor(PEDESTAL_ITEMS_REQ, SOURCE_COST_ZERO);

    // 11. 源质母岩转化（ars_nouveau:budding_conversion）
    private static final RecipeKey<ResourceLocation> BLOCK_INPUT = ArsRecipeComponents.RESOURCE_LOCATION.otherKey("input");
    private static final RecipeKey<ResourceLocation> BLOCK_RESULT = ArsRecipeComponents.RESOURCE_LOCATION.otherKey("result");
    public static final RecipeSchema BUDDING_CONVERSION = new RecipeSchema(
            BLOCK_INPUT, BLOCK_RESULT
    ).constructor(BLOCK_INPUT, BLOCK_RESULT);

    // 12. 阿拉卡基诺斯考古转换（ars_nouveau:alakarkinos_conversion）
    private static final RecipeKey<ResourceLocation> ALAKARKINOS_TABLE = ArsRecipeComponents.RESOURCE_LOCATION.otherKey("table");
    private static final RecipeKey<Integer> ALAKARKINOS_WEIGHT = NumberComponent.POSITIVE_INT.otherKey("weight").optional(100).alwaysWrite();
    public static final RecipeSchema ALAKARKINOS_CONVERSION = new RecipeSchema(
            BLOCK_INPUT, ALAKARKINOS_TABLE, ALAKARKINOS_WEIGHT
    )
            .constructor(BLOCK_INPUT, ALAKARKINOS_TABLE)
            .constructor(BLOCK_INPUT, ALAKARKINOS_TABLE, ALAKARKINOS_WEIGHT);

    // 13. 占卜仪式映射（ars_nouveau:scry_ritual）
    private static final RecipeKey<ResourceLocation> SCRY_AUGMENT = ArsRecipeComponents.RESOURCE_LOCATION.otherKey("augment");
    private static final RecipeKey<ResourceLocation> SCRY_HIGHLIGHT = ArsRecipeComponents.RESOURCE_LOCATION.otherKey("highlight");
    public static final RecipeSchema SCRY_RITUAL = new RecipeSchema(
            SCRY_AUGMENT, SCRY_HIGHLIGHT
    ).constructor(SCRY_AUGMENT, SCRY_HIGHLIGHT);

    // 14. 驱散实体掉落（ars_nouveau:dispel_entity）
    private static final RecipeKey<ResourceLocation> DISPEL_ENTITY_ID = ArsRecipeComponents.RESOURCE_LOCATION.otherKey("entity");
    private static final RecipeKey<ResourceLocation> DISPEL_LOOT_TABLE = ArsRecipeComponents.RESOURCE_LOCATION.otherKey("loot_table")
            .functionNames("lootTable", "loot_table");
    private static final RecipeKey<List<LootItemCondition>> DISPEL_CONDITIONS = ArsRecipeComponents.LOOT_CONDITION.instance().asList().withBounds(IntBounds.OPTIONAL)
            .otherKey("loot_conditions")
            .optional(List.of())
            .alwaysWrite()
            .functionNames("lootConditions", "loot_conditions");
    public static final RecipeSchema DISPEL_ENTITY = new RecipeSchema(
            DISPEL_ENTITY_ID, DISPEL_LOOT_TABLE, DISPEL_CONDITIONS
    )
            .constructor(DISPEL_ENTITY_ID, DISPEL_LOOT_TABLE)
            .constructor(DISPEL_ENTITY_ID, DISPEL_LOOT_TABLE, DISPEL_CONDITIONS);

    // 15. 召唤仪式配方（ars_nouveau:summon_ritual）
    private static final RecipeKey<List<SummonRitualRecipe.WeightedMobType>> SUMMON_MOBS = ArsRecipeComponents.WEIGHTED_MOB.instance().asList().withBounds(IntBounds.OPTIONAL)
            .otherKey("mobs")
            .optional(List.of())
            .alwaysWrite();
    private static final RecipeKey<Integer> SUMMON_COUNT = NumberComponent.POSITIVE_INT.otherKey("count").optional(1).alwaysWrite();
    private static final RecipeKey<SummonRitualRecipe.MobSource> SUMMON_SOURCE = ArsRecipeComponents.MOB_SOURCE.otherKey("source")
            .optional(SummonRitualRecipe.MobSource.MOB_LIST)
            .alwaysWrite();
    public static final RecipeSchema SUMMON_RITUAL = new RecipeSchema(
            AUGMENT_INPUT, SUMMON_MOBS, SUMMON_COUNT, SUMMON_SOURCE
    )
            .constructor(AUGMENT_INPUT, SUMMON_MOBS)
            .constructor(AUGMENT_INPUT, SUMMON_MOBS, SUMMON_COUNT)
            .constructor(AUGMENT_INPUT, SUMMON_MOBS, SUMMON_COUNT, SUMMON_SOURCE);

    // 16~18. 无序工作台衍生配方（法术书升级、药水瓶灌装、染色）
    public static final RecipeSchema SHAPELESS_SPECIAL = new RecipeSchema(
            RESULT, INGREDIENTS_LIST, CATEGORY_MISC
    ).constructor(RESULT, INGREDIENTS_LIST);

    public static void registerAll(RecipeSchemaRegistry registry) {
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
                {"prestidigitation", PRESTIDIGITATION},
                {"budding_conversion", BUDDING_CONVERSION},
                {"alakarkinos_conversion", ALAKARKINOS_CONVERSION},
                {"scry_ritual", SCRY_RITUAL},
                {"dispel_entity", DISPEL_ENTITY},
                {"summon_ritual", SUMMON_RITUAL},
                {"book_upgrade", SHAPELESS_SPECIAL},
                {"potion_flask", SHAPELESS_SPECIAL},
                {"dye", SHAPELESS_SPECIAL}
        };

        for (Object[] entry : entries) {
            ResourceLocation id = ArsNouveau.prefix((String) entry[0]);
            RecipeSchema schema = (RecipeSchema) entry[1];
            if (ArsJSConfig.shouldRegisterRecipeSchema(id)) {
                registry.register(id, schema);
                registered++;
            } else {
                skipped++;
            }
        }

        ArsJS.LOGGER.info("[ArsJS] Registered {} Ars Nouveau recipe schemas (skipped {}, mode={})",
                registered, skipped, ArsJSConfig.getRecipeSchemaMode());
    }
}
