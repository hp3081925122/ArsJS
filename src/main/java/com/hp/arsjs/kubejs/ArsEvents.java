package com.hp.arsjs.kubejs;

import com.hp.arsjs.kubejs.event.ManaSummonEventJS;
import com.hp.arsjs.kubejs.event.RitualSourceEventJS;
import com.hp.arsjs.kubejs.event.SpellLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;

/**
 * ArsJS 运行时事件组（ArsEvents，1.20.1 Forge）：桥接新生魔艺原生事件及仪式/源质扩展钩子。
 */
public interface ArsEvents {
    EventGroup GROUP = EventGroup.of("ArsEvents");

    // 施法与魔符生命周期事件
    EventHandler SPELL_CAST = GROUP.server("spellCast", () -> SpellLifecycleEventJS.SpellCast.class).hasResult();
    EventHandler SPELL_COST_CALC = GROUP.server("spellCostCalc", () -> SpellLifecycleEventJS.SpellCostCalc.class);
    EventHandler SPELL_MODIFIER = GROUP.server("spellModifier", () -> SpellLifecycleEventJS.SpellModifier.class);
    EventHandler SPELL_RESOLVE_PRE = GROUP.server("spellResolvePre", () -> SpellLifecycleEventJS.SpellResolvePre.class).hasResult();
    EventHandler SPELL_RESOLVE_POST = GROUP.server("spellResolvePost", () -> SpellLifecycleEventJS.SpellResolvePost.class);
    EventHandler EFFECT_RESOLVE_PRE = GROUP.server("effectResolvePre", () -> SpellLifecycleEventJS.EffectResolvePre.class).hasResult();
    EventHandler EFFECT_RESOLVE_POST = GROUP.server("effectResolvePost", () -> SpellLifecycleEventJS.EffectResolvePost.class);
    EventHandler SPELL_DAMAGE_PRE = GROUP.server("spellDamagePre", () -> SpellLifecycleEventJS.SpellDamagePre.class).hasResult();
    EventHandler SPELL_DAMAGE_POST = GROUP.server("spellDamagePost", () -> SpellLifecycleEventJS.SpellDamagePost.class);
    EventHandler SPELL_PROJECTILE_HIT = GROUP.server("spellProjectileHit", () -> SpellLifecycleEventJS.SpellProjectileHit.class).hasResult();
    EventHandler DISPEL_PRE = GROUP.server("dispelPre", () -> SpellLifecycleEventJS.DispelPre.class).hasResult();
    EventHandler DISPEL_POST = GROUP.server("dispelPost", () -> SpellLifecycleEventJS.DispelPost.class);

    // 魔力、召唤与魔宠事件
    EventHandler MAX_MANA_CALC = GROUP.server("maxManaCalc", () -> ManaSummonEventJS.MaxManaCalc.class);
    EventHandler MANA_REGEN_CALC = GROUP.server("manaRegenCalc", () -> ManaSummonEventJS.ManaRegenCalc.class);
    EventHandler SUMMON = GROUP.server("summon", () -> ManaSummonEventJS.Summon.class);
    EventHandler SUMMON_DEATH = GROUP.server("summonDeath", () -> ManaSummonEventJS.SummonDeath.class);
    EventHandler FAMILIAR_SUMMON = GROUP.server("familiarSummon", () -> ManaSummonEventJS.FamiliarSummon.class).hasResult();

    // 仪式与源质扩展事件（轻量 Mixin 钩子）
    EventHandler RITUAL_START = GROUP.server("ritualStart", () -> RitualSourceEventJS.RitualStart.class).hasResult();
    EventHandler RITUAL_COMPLETE = GROUP.server("ritualComplete", () -> RitualSourceEventJS.RitualComplete.class);
    EventHandler SOURCE_CHANGE = GROUP.server("sourceChange", () -> RitualSourceEventJS.SourceChange.class).hasResult();
}
