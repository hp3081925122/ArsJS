package com.hp.arsjs;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;

import java.util.Set;

/**
 * ArsJS 通用配置（1.20.1 Forge）：控制配方 Schema 注册策略以及与旧附属 KubeJS Ars Nouveau（kubejsarsnouveau）的共存避让逻辑。
 */
public final class ArsJSConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.EnumValue<RecipeSchemaMode> RECIPE_SCHEMA_MODE;

    /**
     * 与旧附属 KubeJS Ars Nouveau 重叠的 6 个配方类型 ID。
     */
    private static final Set<ResourceLocation> LEGACY_OVERLAP_SCHEMAS = Set.of(
            new ResourceLocation("ars_nouveau", "enchanting_apparatus"),
            new ResourceLocation("ars_nouveau", "enchantment"),
            new ResourceLocation("ars_nouveau", "crush"),
            new ResourceLocation("ars_nouveau", "imbuement"),
            new ResourceLocation("ars_nouveau", "glyph"),
            new ResourceLocation("ars_nouveau", "caster_tome")
    );

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("recipes");
        RECIPE_SCHEMA_MODE = builder
                .comment(
                        "配方 Schema 注册模式：",
                        "AUTO - 未安装 kubejsarsnouveau 时注册全部 16 种新生魔艺配方；检测到 kubejsarsnouveau 时自动跳过重叠的 6 种配方，仅注册对方缺失的 10 种配方，确保共存不冲突。",
                        "FORCE_ALL - 强制由 ArsJS 注册全部 16 种新生魔艺配方 Schema。",
                        "DISABLE_RECIPES - 关闭全部配方 Schema 注册，仅启用 ArsJS 事件、运行时 API 与自定义内容注册。"
                )
                .defineEnum("recipeSchemaMode", RecipeSchemaMode.AUTO);
        builder.pop();
        SPEC = builder.build();
    }

    private ArsJSConfig() {
    }

    public static RecipeSchemaMode getRecipeSchemaMode() {
        try {
            return SPEC.isLoaded() ? RECIPE_SCHEMA_MODE.get() : RecipeSchemaMode.AUTO;
        } catch (IllegalStateException ex) {
            return RecipeSchemaMode.AUTO;
        }
    }

    public static boolean shouldRegisterRecipeSchema(ResourceLocation recipeTypeId) {
        RecipeSchemaMode mode = getRecipeSchemaMode();
        if (mode == RecipeSchemaMode.DISABLE_RECIPES) {
            return false;
        }
        if (mode == RecipeSchemaMode.FORCE_ALL) {
            return true;
        }
        boolean legacyLoaded = ModList.get().isLoaded("kubejsarsnouveau");
        return !(legacyLoaded && LEGACY_OVERLAP_SCHEMAS.contains(recipeTypeId));
    }

    public enum RecipeSchemaMode {
        AUTO,
        FORCE_ALL,
        DISABLE_RECIPES
    }
}
