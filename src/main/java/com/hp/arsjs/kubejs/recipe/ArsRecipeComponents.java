package com.hp.arsjs.kubejs.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.registry.SpellSoundRegistry;
import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.api.sound.SpellSound;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hollingsworth.arsnouveau.common.crafting.recipes.CrushRecipe;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.kubejs.wrapper.ArsColorWrapper;
import com.hp.arsjs.kubejs.wrapper.ArsCrushOutputWrapper;
import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.item.ItemStackJS;
import dev.latvian.mods.kubejs.item.OutputItem;
import dev.latvian.mods.kubejs.recipe.InputReplacement;
import dev.latvian.mods.kubejs.recipe.OutputReplacement;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.ReplacementMatch;
import dev.latvian.mods.kubejs.recipe.component.ComponentRole;
import dev.latvian.mods.kubejs.recipe.component.ItemComponents;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.util.MapJS;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

/**
 * ArsJS 1.20.1 KubeJS 6 自定义配方组件集合：
 * 精确适配 Ars Nouveau 4.12.7 JSON 格式（包含 reagent 数组、包装式 pedestalItems/inputItems、扁平 CrushOutput、ParticleColor 与 ConfiguredSpellSound）。
 */
public final class ArsRecipeComponents {
    private ArsRecipeComponents() {
    }

    /**
     * 包装式输入组件：读取时同时兼容 {"item": <ingredient>} 与扁平 <ingredient>，写出时统一为 {"item": <ingredient>} 以兼容 4.12.7 全部序列化器。
     */
    public static final RecipeComponent<InputItem> WRAPPED_INGREDIENT = new RecipeComponent<>() {
        @Override
        public ComponentRole role() {
            return ComponentRole.INPUT;
        }

        @Override
        public Class<?> componentClass() {
            return InputItem.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, InputItem value) {
            JsonObject wrapper = new JsonObject();
            wrapper.add("item", recipe.writeInputItem(value));
            return wrapper;
        }

        @Override
        public InputItem read(RecipeJS recipe, Object from) {
            if (from instanceof JsonObject obj && obj.has("item") && (obj.get("item").isJsonObject() || obj.get("item").isJsonArray())) {
                return recipe.readInputItem(obj.get("item"));
            }
            if (from instanceof Map<?, ?> map && map.get("item") instanceof Map<?, ?> inner) {
                return recipe.readInputItem(inner);
            }
            return recipe.readInputItem(from);
        }

        @Override
        public boolean isInput(RecipeJS recipe, InputItem value, ReplacementMatch match) {
            return ItemComponents.INPUT.isInput(recipe, value, match);
        }

        @Override
        public InputItem replaceInput(RecipeJS recipe, InputItem original, ReplacementMatch match, InputReplacement with) {
            return ItemComponents.INPUT.replaceInput(recipe, original, match, with);
        }
    };

    /**
     * 扁平/兼容包装输入组件：读取时兼容旧 {"item": <ingredient>} 与扁平 <ingredient>，写出时输出 Ars Nouveau 4.12.7 推荐的扁平 <ingredient>（消除 enchanting_apparatus 弃用格式 WARN）。
     */
    public static final RecipeComponent<InputItem> FLAT_OR_WRAPPED_INGREDIENT = new RecipeComponent<>() {
        @Override
        public ComponentRole role() {
            return ComponentRole.INPUT;
        }

        @Override
        public Class<?> componentClass() {
            return InputItem.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, InputItem value) {
            return recipe.writeInputItem(value);
        }

        @Override
        public InputItem read(RecipeJS recipe, Object from) {
            if (from instanceof JsonObject obj && obj.has("item") && (obj.get("item").isJsonObject() || obj.get("item").isJsonArray())) {
                return recipe.readInputItem(obj.get("item"));
            }
            if (from instanceof Map<?, ?> map && map.get("item") instanceof Map<?, ?> inner) {
                return recipe.readInputItem(inner);
            }
            return recipe.readInputItem(from);
        }

        @Override
        public boolean isInput(RecipeJS recipe, InputItem value, ReplacementMatch match) {
            return ItemComponents.INPUT.isInput(recipe, value, match);
        }

        @Override
        public InputItem replaceInput(RecipeJS recipe, InputItem original, ReplacementMatch match, InputReplacement with) {
            return ItemComponents.INPUT.replaceInput(recipe, original, match, with);
        }
    };

    /**
     * 附魔装置 reagent 数组组件：脚本可直接传单个物品或数组，写出为 4.12.7 要求的 JsonArray。
     */
    public static final RecipeComponent<InputItem> REAGENT_ARRAY_INGREDIENT = new RecipeComponent<>() {
        @Override
        public ComponentRole role() {
            return ComponentRole.INPUT;
        }

        @Override
        public Class<?> componentClass() {
            return InputItem.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, InputItem value) {
            JsonElement elem = recipe.writeInputItem(value);
            if (elem.isJsonArray()) {
                return elem;
            }
            JsonArray array = new JsonArray();
            array.add(elem);
            return array;
        }

        @Override
        public InputItem read(RecipeJS recipe, Object from) {
            if (from instanceof JsonArray arr && arr.size() == 1) {
                return recipe.readInputItem(arr.get(0));
            }
            return recipe.readInputItem(from);
        }

        @Override
        public boolean isInput(RecipeJS recipe, InputItem value, ReplacementMatch match) {
            return ItemComponents.INPUT.isInput(recipe, value, match);
        }

        @Override
        public InputItem replaceInput(RecipeJS recipe, InputItem original, ReplacementMatch match, InputReplacement with) {
            return ItemComponents.INPUT.replaceInput(recipe, original, match, with);
        }
    };

    /**
     * 粉碎魔符输出组件：4.12.7 JSON 格式为 {"item": "ns:id", "count": n, "chance": f, "maxRange": m}，支持概率简写与 replaceOutput。
     */
    public static final RecipeComponent<CrushRecipe.CrushOutput> CRUSH_OUTPUT = new RecipeComponent<>() {
        @Override
        public ComponentRole role() {
            return ComponentRole.OUTPUT;
        }

        @Override
        public Class<?> componentClass() {
            return CrushRecipe.CrushOutput.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, CrushRecipe.CrushOutput value) {
            JsonObject obj = new JsonObject();
            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(value.stack.getItem());
            obj.addProperty("item", itemId != null ? itemId.toString() : "minecraft:air");
            obj.addProperty("count", Math.max(1, value.stack.getCount()));
            obj.addProperty("chance", value.chance);
            obj.addProperty("maxRange", Math.max(1, value.maxRange));
            return obj;
        }

        @Override
        public CrushRecipe.CrushOutput read(RecipeJS recipe, Object from) {
            if (from instanceof JsonObject obj) {
                String itemStr = obj.has("item") ? obj.get("item").getAsString() : "minecraft:air";
                int count = obj.has("count") ? obj.get("count").getAsInt() : 1;
                float chance = obj.has("chance") ? obj.get("chance").getAsFloat() : 1.0F;
                int maxRange = obj.has("maxRange") ? obj.get("maxRange").getAsInt() : 1;
                ItemStack stack = ItemStackJS.of(itemStr);
                stack.setCount(Math.max(1, count));
                return new CrushRecipe.CrushOutput(stack, chance, Math.max(1, maxRange));
            }
            return ArsCrushOutputWrapper.wrapRaw(from);
        }

        @Override
        public boolean isOutput(RecipeJS recipe, CrushRecipe.CrushOutput value, ReplacementMatch match) {
            return value != null && !value.stack.isEmpty() && match instanceof dev.latvian.mods.kubejs.recipe.ItemMatch im && im.contains(value.stack);
        }

        @Override
        public CrushRecipe.CrushOutput replaceOutput(RecipeJS recipe, CrushRecipe.CrushOutput original, ReplacementMatch match, OutputReplacement with) {
            if (!isOutput(recipe, original, match)) {
                return original;
            }
            Object replaced = with.replaceOutput(recipe, match, OutputItem.of(original.stack, original.chance));
            CrushRecipe.CrushOutput replacement = replaced instanceof OutputItem oi
                    ? new CrushRecipe.CrushOutput(oi.item, Double.isNaN(oi.getChance()) ? original.chance : (float) oi.getChance(), original.maxRange)
                    : ArsCrushOutputWrapper.wrapRaw(replaced);
            if (replacement.stack.isEmpty()) {
                return original;
            }
            float chance = replacement.chance != 1.0F ? replacement.chance : original.chance;
            int maxRange = replacement.maxRange != 1 ? replacement.maxRange : original.maxRange;
            return new CrushRecipe.CrushOutput(replacement.stack, chance, maxRange);
        }
    };

    /**
     * 粒子颜色组件：4.12.7 JSON 格式为 {"type": "ars_nouveau:constant", "red": r, "green": g, "blue": b}。
     */
    public static final RecipeComponent<ParticleColor> PARTICLE_COLOR = new RecipeComponent<>() {
        @Override
        public Class<?> componentClass() {
            return ParticleColor.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, ParticleColor value) {
            ParticleColor pc = value != null ? value : ParticleColor.defaultParticleColor();
            JsonObject obj = new JsonObject();
            obj.addProperty("type", pc.getRegistryName().toString());
            obj.addProperty("red", Math.round(pc.getRed() * 255.0F));
            obj.addProperty("green", Math.round(pc.getGreen() * 255.0F));
            obj.addProperty("blue", Math.round(pc.getBlue() * 255.0F));
            return obj;
        }

        @Override
        public ParticleColor read(RecipeJS recipe, Object from) {
            if (from instanceof JsonObject obj) {
                int r = obj.has("red") ? obj.get("red").getAsInt() : (obj.has("r") ? obj.get("r").getAsInt() : 255);
                int g = obj.has("green") ? obj.get("green").getAsInt() : (obj.has("g") ? obj.get("g").getAsInt() : 25);
                int b = obj.has("blue") ? obj.get("blue").getAsInt() : (obj.has("b") ? obj.get("b").getAsInt() : 180);
                return ArsColorWrapper.rgb(r, g, b);
            }
            return ArsColorWrapper.wrapRaw(from);
        }
    };

    /**
     * 法术音效组件：4.12.7 JSON 格式为 {"family": "ars_nouveau:...", "volume": 1.0, "pitch": 1.0}。
     */
    public static final RecipeComponent<ConfiguredSpellSound> SPELL_SOUND = new RecipeComponent<>() {
        @Override
        public Class<?> componentClass() {
            return ConfiguredSpellSound.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, ConfiguredSpellSound value) {
            ConfiguredSpellSound sound = value != null ? value : ConfiguredSpellSound.DEFAULT;
            JsonObject obj = new JsonObject();
            if (sound.sound != null && sound.sound.getId() != null) {
                obj.addProperty("family", sound.sound.getId().toString());
                obj.addProperty("volume", sound.volume);
                obj.addProperty("pitch", sound.pitch);
            }
            return obj;
        }

        @Override
        public ConfiguredSpellSound read(RecipeJS recipe, Object from) {
            return wrapSpellSound(from);
        }
    };

    /**
     * 召唤仪式加权实体组件：支持 'minecraft:bat'、'minecraft:bat*3' 与 {mob, weight}。
     */
    public static final RecipeComponent<JsonObject> WEIGHTED_MOB = new RecipeComponent<>() {
        @Override
        public Class<?> componentClass() {
            return JsonObject.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, JsonObject value) {
            return value;
        }

        @Override
        public JsonObject read(RecipeJS recipe, Object from) {
            if (from instanceof JsonObject obj) {
                return obj;
            }
            JsonObject out = new JsonObject();
            if (from instanceof CharSequence seq) {
                String raw = seq.toString().trim();
                if (raw.contains("*")) {
                    String[] parts = raw.split("\\*", 2);
                    out.addProperty("mob", parts[0].trim());
                    out.addProperty("weight", Math.max(1, Integer.parseInt(parts[1].trim())));
                } else {
                    out.addProperty("mob", raw);
                    out.addProperty("weight", 1);
                }
                return out;
            }
            Map<?, ?> map = MapJS.of(from);
            if (map != null) {
                Object mob = map.containsKey("mob") ? map.get("mob") : map.get("entity");
                int weight = map.get("weight") instanceof Number n ? Math.max(1, n.intValue()) : 1;
                out.addProperty("mob", String.valueOf(mob));
                out.addProperty("weight", weight);
                return out;
            }
            out.addProperty("mob", String.valueOf(from));
            out.addProperty("weight", 1);
            return out;
        }
    };

    /**
     * 原始 JSON 元素透传组件（用于 dispel_entity 的 loot_conditions）。
     */
    public static final RecipeComponent<JsonElement> RAW_JSON = new RecipeComponent<>() {
        @Override
        public Class<?> componentClass() {
            return JsonElement.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, JsonElement value) {
            return value;
        }

        @Override
        public JsonElement read(RecipeJS recipe, Object from) {
            if (from instanceof JsonElement je) {
                return je;
            }
            return dev.latvian.mods.kubejs.util.JsonIO.of(from);
        }
    };

    /**
     * 去除前导 # 的资源路径字符串组件（兼容 tag ID 传入 '#forge:ores/diamond' 或 'forge:ores/diamond'）。
     */
    public static final RecipeComponent<String> CLEAN_ID = new RecipeComponent<>() {
        @Override
        public Class<?> componentClass() {
            return String.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, String value) {
            return new JsonPrimitive(value != null ? value : "");
        }

        @Override
        public String read(RecipeJS recipe, Object from) {
            if (from instanceof JsonPrimitive prim) {
                return stripHash(prim.getAsString());
            }
            return from != null ? stripHash(from.toString()) : "";
        }

        private String stripHash(String raw) {
            String trimmed = raw.trim();
            return trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
        }
    };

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
        if (from instanceof JsonObject obj) {
            if (obj.size() == 0) {
                return ConfiguredSpellSound.DEFAULT;
            }
            String family = obj.has("family") ? obj.get("family").getAsString()
                    : (obj.has("sound") ? obj.get("sound").getAsString() : "");
            SpellSound base = resolveSound(family);
            float volume = obj.has("volume") ? obj.get("volume").getAsFloat() : 1.0F;
            float pitch = obj.has("pitch") ? obj.get("pitch").getAsFloat() : 1.0F;
            return new ConfiguredSpellSound(base, volume, pitch);
        }
        if (from instanceof CharSequence seq) {
            String raw = seq.toString().trim();
            if (raw.isEmpty()) {
                return ConfiguredSpellSound.DEFAULT;
            }
            return new ConfiguredSpellSound(resolveSound(raw));
        }
        Map<?, ?> map = MapJS.of(from);
        if (map != null && !map.isEmpty()) {
            Object soundObj = map.containsKey("family") ? map.get("family") : map.get("sound");
            SpellSound base = soundObj instanceof SpellSound ss
                    ? ss
                    : resolveSound(soundObj != null ? soundObj.toString() : "");
            float volume = map.get("volume") instanceof Number n ? n.floatValue() : 1.0F;
            float pitch = map.get("pitch") instanceof Number n ? n.floatValue() : 1.0F;
            return new ConfiguredSpellSound(base, volume, pitch);
        }
        return ConfiguredSpellSound.DEFAULT;
    }

    private static SpellSound resolveSound(String raw) {
        if (raw == null || raw.isBlank()) {
            return ConfiguredSpellSound.DEFAULT.sound;
        }
        String trimmed = raw.trim();
        ResourceLocation id = trimmed.contains(":") ? new ResourceLocation(trimmed) : ArsJS.arsId(trimmed);
        SpellSound found = SpellSoundRegistry.getSpellSoundsRegistry().get(id);
        return found != null ? found : ConfiguredSpellSound.DEFAULT.sound;
    }
}
