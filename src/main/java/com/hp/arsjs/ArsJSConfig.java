package com.hp.arsjs;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Set;

/**
 * ArsJS 通用配置：控制配方 Schema 注册策略以及与 KubeJS Ars Nouveau（kubejsarsnouveau）的共存避让逻辑。
 */
public final class ArsJSConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<RecipeSchemaMode> RECIPE_SCHEMA_MODE;

    /**
     * 与旧附属 KubeJS Ars Nouveau 重叠的 6 个配方类型 ID。
     */
    private static final Set<ResourceLocation> LEGACY_OVERLAP_SCHEMAS = Set.of(
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "enchanting_apparatus"),
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "enchantment"),
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "crush"),
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "imbuement"),
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "glyph"),
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "caster_tome")
    );

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("recipes");
        RECIPE_SCHEMA_MODE = builder
                .comment(
                        "配方 Schema 注册模式：",
                        "AUTO - 未安装 kubejsarsnouveau 时注册全部 18 种新生魔艺配方；检测到 kubejsarsnouveau 时自动跳过重叠的 6 种配方，仅注册对方缺失的 12 种配方，确保共存不冲突。",
                        "FORCE_ALL - 强制由 ArsJS 注册全部 18 种新生魔艺配方 Schema。",
                        "DISABLE_RECIPES - 关闭全部配方 Schema 注册，仅启用 ArsJS 事件、运行时 API 与自定义内容注册。"
                )
                .defineEnum("recipeSchemaMode", RecipeSchemaMode.AUTO);
        builder.pop();
        SPEC = builder.build();
    }

    private ArsJSConfig() {
    }

    /**
     * 安全读取当前配方模式（在配置尚未加载完成阶段回退至 AUTO）。
     */
    public static RecipeSchemaMode getRecipeSchemaMode() {
        try {
            return SPEC.isLoaded() ? RECIPE_SCHEMA_MODE.get() : RecipeSchemaMode.AUTO;
        } catch (IllegalStateException ex) {
            return RecipeSchemaMode.AUTO;
        }
    }

    /**
     * 判断指定配方类型 ID 当前是否应由 ArsJS 注册 Schema。
     */
    public static boolean shouldRegisterRecipeSchema(ResourceLocation recipeTypeId) {
        RecipeSchemaMode mode = getRecipeSchemaMode();
        if (mode == RecipeSchemaMode.DISABLE_RECIPES) {
            return false;
        }
        if (mode == RecipeSchemaMode.FORCE_ALL) {
            return true;
        }
        boolean legacyLoaded = ModList.get().isLoaded("kubejsarsnouveau");
        if (legacyLoaded && LEGACY_OVERLAP_SCHEMAS.contains(recipeTypeId)) {
            return false;
        }
        return true;
    }

    public enum RecipeSchemaMode {
        AUTO,
        FORCE_ALL,
        DISABLE_RECIPES
    }
}
