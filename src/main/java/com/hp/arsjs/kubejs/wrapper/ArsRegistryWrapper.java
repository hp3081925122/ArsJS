package com.hp.arsjs.kubejs.wrapper;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.perk.IPerk;
import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.registry.PerkRegistry;
import com.hollingsworth.arsnouveau.api.registry.RitualRegistry;
import com.hollingsworth.arsnouveau.api.registry.SpellSoundRegistry;
import com.hollingsworth.arsnouveau.api.ritual.AbstractRitual;
import com.hollingsworth.arsnouveau.api.sound.SpellSound;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.SpellSchool;
import com.hollingsworth.arsnouveau.api.spell.SpellSchools;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 注册表查询与魔符参数微调绑定（ArsRegistry）。
 */
public final class ArsRegistryWrapper {
    private ArsRegistryWrapper() {
    }

    public static AbstractSpellPart getGlyph(String id) {
        return ArsSpellWrapper.resolvePart(id);
    }

    public static List<String> getAllGlyphIds() {
        List<String> list = new ArrayList<>();
        for (ResourceLocation id : GlyphRegistry.getSpellpartMap().keySet()) {
            list.add(id.toString());
        }
        return list;
    }

    public static AbstractRitual getRitual(String id) {
        ResourceLocation rl = parseArsId(id);
        return rl != null ? RitualRegistry.getRitual(rl) : null;
    }

    public static List<String> getAllRitualIds() {
        List<String> list = new ArrayList<>();
        for (ResourceLocation id : RitualRegistry.getRitualMap().keySet()) {
            list.add(id.toString());
        }
        return list;
    }

    public static IPerk getPerk(String id) {
        ResourceLocation rl = parseArsId(id);
        return rl != null ? PerkRegistry.getPerkMap().get(rl) : null;
    }

    public static List<String> getAllPerkIds() {
        List<String> list = new ArrayList<>();
        for (ResourceLocation id : PerkRegistry.getPerkMap().keySet()) {
            list.add(id.toString());
        }
        return list;
    }

    public static SpellSound getSound(String id) {
        ResourceLocation rl = parseArsId(id);
        return rl != null ? SpellSoundRegistry.get(rl) : null;
    }

    public static List<String> getAllSoundIds() {
        List<String> list = new ArrayList<>();
        for (SpellSound sound : SpellSoundRegistry.getSpellSounds()) {
            list.add(sound.getId().toString());
        }
        return list;
    }

    /**
     * 按简写名或完整 ID 解析新生魔艺内置学派。
     */
    public static SpellSchool getSchool(String id) {
        if (id == null || id.isBlank()) {
            return SpellSchools.MANIPULATION;
        }
        String key = id.trim().toLowerCase(Locale.ROOT);
        if (key.contains(":")) {
            key = key.substring(key.indexOf(':') + 1);
        }
        return switch (key) {
            case "abjuration" -> SpellSchools.ABJURATION;
            case "conjuration" -> SpellSchools.CONJURATION;
            case "necromancy" -> SpellSchools.NECROMANCY;
            case "manipulation" -> SpellSchools.MANIPULATION;
            case "air", "elemental_air" -> SpellSchools.ELEMENTAL_AIR;
            case "earth", "elemental_earth" -> SpellSchools.ELEMENTAL_EARTH;
            case "fire", "elemental_fire" -> SpellSchools.ELEMENTAL_FIRE;
            case "water", "elemental_water" -> SpellSchools.ELEMENTAL_WATER;
            case "elemental" -> SpellSchools.ELEMENTAL;
            default -> SpellSchools.MANIPULATION;
        };
    }

    /**
     * 动态调整已注册魔符的服务端配置魔力消耗（需在配置已加载后调用）。
     */
    public static boolean setGlyphCost(String id, int cost) {
        AbstractSpellPart part = getGlyph(id);
        if (part != null && part.COST != null) {
            try {
                part.COST.set(Math.max(0, cost));
                return true;
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public static boolean setGlyphEnabled(String id, boolean enabled) {
        AbstractSpellPart part = getGlyph(id);
        if (part != null && part.ENABLED != null) {
            try {
                part.ENABLED.set(enabled);
                return true;
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public static boolean setGlyphTier(String id, int tier) {
        AbstractSpellPart part = getGlyph(id);
        if (part != null && part.GLYPH_TIER != null) {
            try {
                part.GLYPH_TIER.set(Math.max(1, Math.min(3, tier)));
                return true;
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public static ResourceLocation parseArsId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.contains(":") ? ResourceLocation.parse(trimmed) : ArsNouveau.prefix(trimmed);
    }
}
