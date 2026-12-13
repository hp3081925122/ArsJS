package com.hp.arsjs.kubejs.recipe;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.common.crafting.recipes.CrushRecipe;
import com.hp.arsjs.kubejs.wrapper.ArsCrushOutputWrapper;
import dev.latvian.mods.kubejs.plugin.builtin.wrapper.ItemWrapper;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.SimpleRecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.UniqueIdBuilder;
import dev.latvian.mods.kubejs.recipe.filter.RecipeMatchContext;
import dev.latvian.mods.kubejs.recipe.match.ItemMatch;
import dev.latvian.mods.kubejs.recipe.match.ReplacementMatchInfo;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.world.item.ItemStack;

/**
 * 粉碎魔符输出配方组件：支持 '2x minecraft:gravel @ 50%' 概率简写与 replaceOutput 替换。
 */
public final class CrushOutputRecipeComponent extends SimpleRecipeComponent<CrushRecipe.CrushOutput> {
    public static final TypeInfo TYPE_INFO = TypeInfo.of(CrushRecipe.CrushOutput.class);
    public static final RecipeComponentType<CrushRecipe.CrushOutput> TYPE = RecipeComponentType.unit(
            ArsNouveau.prefix("crush_output"),
            CrushOutputRecipeComponent::new
    );

    public CrushOutputRecipeComponent(RecipeComponentType<?> type) {
        super(type, CrushRecipe.CrushOutput.CODEC, TYPE_INFO);
    }

    @Override
    public boolean hasPriority(RecipeMatchContext cx, Object from) {
        return from instanceof CrushRecipe.CrushOutput || ItemWrapper.isItemStackLike(from);
    }

    @Override
    public CrushRecipe.CrushOutput wrap(RecipeScriptContext cx, Object from) {
        return ArsCrushOutputWrapper.wrap(cx.cx(), from);
    }

    @Override
    public boolean matches(RecipeMatchContext cx, CrushRecipe.CrushOutput value, ReplacementMatchInfo match) {
        return match.match() instanceof ItemMatch itemMatch && itemMatch.matches(cx, value.stack(), match.exact());
    }

    @Override
    public CrushRecipe.CrushOutput replace(RecipeScriptContext cx, CrushRecipe.CrushOutput original, ReplacementMatchInfo match, Object with) {
        if (!matches(cx, original, match)) {
            return original;
        }
        if (with instanceof CrushRecipe.CrushOutput out) {
            return out;
        }
        if (with instanceof ItemStack stack) {
            return new CrushRecipe.CrushOutput(stack, original.chance(), original.maxRange());
        }
        CrushRecipe.CrushOutput wrapped = ArsCrushOutputWrapper.wrap(cx.cx(), with);
        if (wrapped.stack().isEmpty()) {
            return original;
        }
        float chance = wrapped.chance() != 1.0F ? wrapped.chance() : original.chance();
        int maxRange = wrapped.maxRange() != 1 ? wrapped.maxRange() : original.maxRange();
        return new CrushRecipe.CrushOutput(wrapped.stack(), chance, maxRange);
    }

    @Override
    public boolean isEmpty(CrushRecipe.CrushOutput value) {
        return value == null || value.stack().isEmpty();
    }

    @Override
    public void buildUniqueId(UniqueIdBuilder builder, CrushRecipe.CrushOutput value) {
        if (!isEmpty(value)) {
            builder.append(value.stack().kjs$getIdLocation());
        }
    }
}
