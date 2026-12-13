package com.hp.arsjs.kubejs.event;

import com.hollingsworth.arsnouveau.api.event.DispelEvent;
import com.hollingsworth.arsnouveau.api.event.EffectResolveEvent;
import com.hollingsworth.arsnouveau.api.event.FamiliarSummonEvent;
import com.hollingsworth.arsnouveau.api.event.ManaRegenCalcEvent;
import com.hollingsworth.arsnouveau.api.event.MaxManaCalcEvent;
import com.hollingsworth.arsnouveau.api.event.SpellCastEvent;
import com.hollingsworth.arsnouveau.api.event.SpellCostCalcEvent;
import com.hollingsworth.arsnouveau.api.event.SpellDamageEvent;
import com.hollingsworth.arsnouveau.api.event.SpellModifierEvent;
import com.hollingsworth.arsnouveau.api.event.SpellProjectileHitEvent;
import com.hollingsworth.arsnouveau.api.event.SpellResolveEvent;
import com.hollingsworth.arsnouveau.api.event.SummonEvent;
import com.hollingsworth.arsnouveau.api.ritual.AbstractRitual;
import com.hollingsworth.arsnouveau.common.block.tile.RitualBrazierTile;
import com.hp.arsjs.kubejs.ArsEvents;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.Nullable;

/**
 * 新生魔艺 4.12.7 原生 Forge 事件与 Mixin 扩展钩子统一桥接器（零监听零额外开销）。
 */
public final class ArsEventBridge {
    private ArsEventBridge() {
    }

    public static void register() {
        var bus = MinecraftForge.EVENT_BUS;

        bus.addListener((SpellCastEvent event) -> {
            if (!ArsEvents.SPELL_CAST.hasListeners() || isClient(event.getWorld())) {
                return;
            }
            if (ArsEvents.SPELL_CAST.post(ScriptType.SERVER, new SpellLifecycleEventJS.SpellCast(event)).interruptFalse()) {
                event.setCanceled(true);
            }
        });

        bus.addListener((SpellCostCalcEvent event) -> {
            if (!ArsEvents.SPELL_COST_CALC.hasListeners()) {
                return;
            }
            LivingEntity caster = event.context != null ? event.context.getUnwrappedCaster() : null;
            if (caster != null && isClient(caster.level())) {
                return;
            }
            ArsEvents.SPELL_COST_CALC.post(ScriptType.SERVER, new SpellLifecycleEventJS.SpellCostCalc(event));
        });

        bus.addListener((SpellModifierEvent event) -> {
            if (!ArsEvents.SPELL_MODIFIER.hasListeners() || isClient(event.world)) {
                return;
            }
            ArsEvents.SPELL_MODIFIER.post(ScriptType.SERVER, new SpellLifecycleEventJS.SpellModifier(event));
        });

        bus.addListener((SpellResolveEvent.Pre event) -> {
            if (!ArsEvents.SPELL_RESOLVE_PRE.hasListeners() || isClient(event.world)) {
                return;
            }
            if (ArsEvents.SPELL_RESOLVE_PRE.post(ScriptType.SERVER, new SpellLifecycleEventJS.SpellResolvePre(event)).interruptFalse()) {
                event.setCanceled(true);
            }
        });

        bus.addListener((SpellResolveEvent.Post event) -> {
            if (!ArsEvents.SPELL_RESOLVE_POST.hasListeners() || isClient(event.world)) {
                return;
            }
            ArsEvents.SPELL_RESOLVE_POST.post(ScriptType.SERVER, new SpellLifecycleEventJS.SpellResolvePost(event));
        });

        bus.addListener((EffectResolveEvent.Pre event) -> {
            if (!ArsEvents.EFFECT_RESOLVE_PRE.hasListeners() || isClient(event.world)) {
                return;
            }
            if (ArsEvents.EFFECT_RESOLVE_PRE.post(ScriptType.SERVER, new SpellLifecycleEventJS.EffectResolvePre(event)).interruptFalse()) {
                event.setCanceled(true);
            }
        });

        bus.addListener((EffectResolveEvent.Post event) -> {
            if (!ArsEvents.EFFECT_RESOLVE_POST.hasListeners() || isClient(event.world)) {
                return;
            }
            ArsEvents.EFFECT_RESOLVE_POST.post(ScriptType.SERVER, new SpellLifecycleEventJS.EffectResolvePost(event));
        });

        bus.addListener((SpellDamageEvent.Pre event) -> {
            if (!ArsEvents.SPELL_DAMAGE_PRE.hasListeners()) {
                return;
            }
            Level level = event.target != null ? event.target.level() : (event.caster != null ? event.caster.level() : null);
            if (isClient(level)) {
                return;
            }
            if (ArsEvents.SPELL_DAMAGE_PRE.post(ScriptType.SERVER, new SpellLifecycleEventJS.SpellDamagePre(event)).interruptFalse()) {
                event.setCanceled(true);
            }
        });

        bus.addListener((SpellDamageEvent.Post event) -> {
            if (!ArsEvents.SPELL_DAMAGE_POST.hasListeners()) {
                return;
            }
            Level level = event.target != null ? event.target.level() : (event.caster != null ? event.caster.level() : null);
            if (isClient(level)) {
                return;
            }
            ArsEvents.SPELL_DAMAGE_POST.post(ScriptType.SERVER, new SpellLifecycleEventJS.SpellDamagePost(event));
        });

        bus.addListener((SpellProjectileHitEvent event) -> {
            if (!ArsEvents.SPELL_PROJECTILE_HIT.hasListeners()) {
                return;
            }
            if (event.getProjectile() != null && isClient(event.getProjectile().level())) {
                return;
            }
            if (ArsEvents.SPELL_PROJECTILE_HIT.post(ScriptType.SERVER, new SpellLifecycleEventJS.SpellProjectileHit(event)).interruptFalse()) {
                event.setCanceled(true);
            }
        });

        bus.addListener((DispelEvent.Pre event) -> {
            if (!ArsEvents.DISPEL_PRE.hasListeners() || isClient(event.world)) {
                return;
            }
            if (ArsEvents.DISPEL_PRE.post(ScriptType.SERVER, new SpellLifecycleEventJS.DispelPre(event)).interruptFalse()) {
                event.setCanceled(true);
            }
        });

        bus.addListener((DispelEvent.Post event) -> {
            if (!ArsEvents.DISPEL_POST.hasListeners() || isClient(event.world)) {
                return;
            }
            ArsEvents.DISPEL_POST.post(ScriptType.SERVER, new SpellLifecycleEventJS.DispelPost(event));
        });

        bus.addListener((MaxManaCalcEvent event) -> {
            if (!ArsEvents.MAX_MANA_CALC.hasListeners() || isClient(event.getEntity().level())) {
                return;
            }
            ArsEvents.MAX_MANA_CALC.post(ScriptType.SERVER, new ManaSummonEventJS.MaxManaCalc(event));
        });

        bus.addListener((ManaRegenCalcEvent event) -> {
            if (!ArsEvents.MANA_REGEN_CALC.hasListeners() || isClient(event.getEntity().level())) {
                return;
            }
            ArsEvents.MANA_REGEN_CALC.post(ScriptType.SERVER, new ManaSummonEventJS.ManaRegenCalc(event));
        });

        bus.addListener((SummonEvent event) -> {
            if (!ArsEvents.SUMMON.hasListeners() || isClient(event.world)) {
                return;
            }
            ArsEvents.SUMMON.post(ScriptType.SERVER, new ManaSummonEventJS.Summon(event));
        });

        bus.addListener((SummonEvent.Death event) -> {
            if (!ArsEvents.SUMMON_DEATH.hasListeners() || isClient(event.world)) {
                return;
            }
            ArsEvents.SUMMON_DEATH.post(ScriptType.SERVER, new ManaSummonEventJS.SummonDeath(event));
        });

        bus.addListener((FamiliarSummonEvent event) -> {
            if (!ArsEvents.FAMILIAR_SUMMON.hasListeners() || isClient(event.getEntity().level())) {
                return;
            }
            if (ArsEvents.FAMILIAR_SUMMON.post(ScriptType.SERVER, new ManaSummonEventJS.FamiliarSummon(event)).interruptFalse()) {
                event.setCanceled(true);
            }
        });
    }

    public static boolean fireRitualStart(RitualBrazierTile tile, AbstractRitual ritual, @Nullable Player player) {
        if (!ArsEvents.RITUAL_START.hasListeners() || tile == null || isClient(tile.getLevel())) {
            return true;
        }
        return !ArsEvents.RITUAL_START.post(ScriptType.SERVER, new RitualSourceEventJS.RitualStart(tile, ritual, player)).interruptFalse();
    }

    public static void fireRitualComplete(RitualBrazierTile tile, AbstractRitual ritual) {
        if (!ArsEvents.RITUAL_COMPLETE.hasListeners() || tile == null || isClient(tile.getLevel())) {
            return;
        }
        ArsEvents.RITUAL_COMPLETE.post(ScriptType.SERVER, new RitualSourceEventJS.RitualComplete(tile, ritual));
    }

    public static int fireSourceTake(Level level, BlockPos pos, int range, int amount) {
        if (!ArsEvents.SOURCE_CHANGE.hasListeners() || isClient(level)) {
            return amount;
        }
        RitualSourceEventJS.SourceChange event = new RitualSourceEventJS.SourceChange(level, pos, range, amount);
        if (ArsEvents.SOURCE_CHANGE.post(ScriptType.SERVER, event).interruptFalse()) {
            return -1;
        }
        return event.getAmount();
    }

    private static boolean isClient(@Nullable Level level) {
        return level != null && level.isClientSide;
    }
}
