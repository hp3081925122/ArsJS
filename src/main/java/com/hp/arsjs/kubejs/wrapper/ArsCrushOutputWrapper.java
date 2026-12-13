package com.hp.arsjs.kubejs.wrapper;

import com.hollingsworth.arsnouveau.common.crafting.recipes.CrushRecipe;
import dev.latvian.mods.kubejs.plugin.builtin.wrapper.ItemWrapper;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 粉碎魔符输出工具（ArsCrushOutput）：支持标准对象、ItemStack 以及 '2x minecraft:gravel @ 50%' 概率简写。
 */
public final class ArsCrushOutputWrapper {
    private static final Pattern CHANCE_PATTERN = Pattern.compile("^(.*?)\\s*@\\s*([0-9]+(?:\\.[0-9]+)?)\\s*(%?)\\s*$");

    private ArsCrushOutputWrapper() {
    }

    public static CrushRecipe.CrushOutput of(ItemStack stack) {
        return new CrushRecipe.CrushOutput(stack, 1.0F, 1);
    }

    public static CrushRecipe.CrushOutput of(ItemStack stack, float chance) {
        return new CrushRecipe.CrushOutput(stack, clampChance(chance), 1);
    }

    public static CrushRecipe.CrushOutput of(ItemStack stack, float chance, int maxRange) {
        return new CrushRecipe.CrushOutput(stack, clampChance(chance), Math.max(1, maxRange));
    }

    @HideFromJS
    public static CrushRecipe.CrushOutput wrap(Context cx, Object from) {
        if (from == null) {
            return new CrushRecipe.CrushOutput(ItemStack.EMPTY, 1.0F, 1);
        }
        if (from instanceof CrushRecipe.CrushOutput output) {
            return output;
        }
        if (from instanceof ItemStack stack) {
            return new CrushRecipe.CrushOutput(stack, 1.0F, 1);
        }
        if (from instanceof CharSequence seq) {
            String raw = seq.toString().trim();
            Matcher matcher = CHANCE_PATTERN.matcher(raw);
            if (matcher.matches()) {
                String itemPart = matcher.group(1).trim();
                float val = Float.parseFloat(matcher.group(2));
                boolean isPercent = !matcher.group(3).isEmpty();
                float chance = isPercent ? val / 100.0F : (val > 1.0F ? val / 100.0F : val);
                ItemStack stack = ItemWrapper.wrap(cx, itemPart);
                return new CrushRecipe.CrushOutput(stack, clampChance(chance), 1);
            }
            ItemStack stack = ItemWrapper.wrap(cx, raw);
            return new CrushRecipe.CrushOutput(stack, 1.0F, 1);
        }
        if (from instanceof Map<?, ?> map) {
            Object itemObj = map.containsKey("stack") ? map.get("stack") : map.get("item");
            ItemStack stack = ItemWrapper.wrap(cx, itemObj);
            if (map.containsKey("count") && map.get("count") instanceof Number countNum) {
                stack = stack.copy();
                stack.setCount(Math.max(1, countNum.intValue()));
            }
            float chance = 1.0F;
            if (map.get("chance") instanceof Number chanceNum) {
                chance = chanceNum.floatValue();
            }
            int maxRange = 1;
            if (map.get("maxRange") instanceof Number rangeNum) {
                maxRange = rangeNum.intValue();
            }
            return new CrushRecipe.CrushOutput(stack, clampChance(chance), Math.max(1, maxRange));
        }
        ItemStack stack = ItemWrapper.wrap(cx, from);
        return new CrushRecipe.CrushOutput(stack, 1.0F, 1);
    }

    private static float clampChance(float chance) {
        return Math.max(0.0F, Math.min(1.0F, chance));
    }
}
