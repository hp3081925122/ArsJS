package com.hp.arsjs.kubejs.event;

import com.hollingsworth.arsnouveau.api.event.DispelEvent;
import com.hollingsworth.arsnouveau.api.event.EffectResolveEvent;
import com.hollingsworth.arsnouveau.api.event.SpellCastEvent;
import com.hollingsworth.arsnouveau.api.event.SpellCostCalcEvent;
import com.hollingsworth.arsnouveau.api.event.SpellDamageEvent;
import com.hollingsworth.arsnouveau.api.event.SpellModifierEvent;
import com.hollingsworth.arsnouveau.api.event.SpellProjectileHitEvent;
import com.hollingsworth.arsnouveau.api.event.SpellResolveEvent;
import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.common.entity.EntityProjectileSpell;
import com.hp.arsjs.kubejs.wrapper.ArsSpellWrapper;
import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * 施法、魔力消耗、属性修正、魔符结算、伤害、弹射物与驱散生命周期事件封装。
 */
public final class SpellLifecycleEventJS {
    private SpellLifecycleEventJS() {
    }

    public static class SpellCast implements KubeEvent {
        private final SpellCastEvent raw;

        public SpellCast(SpellCastEvent raw) {
            this.raw = raw;
        }

        public LivingEntity getEntity() {
            return raw.getEntity();
        }

        public Level getLevel() {
            return raw.getWorld();
        }

        public Spell getSpell() {
            return raw.spell;
        }

        public void setSpell(Object spellObj) {
            Spell unwrapped = ArsSpellWrapper.unwrapSpell(spellObj);
            if (unwrapped != null) {
                raw.spell = unwrapped;
            }
        }

        public SpellContext getContext() {
            return raw.context;
        }

        public ItemStack getCasterTool() {
            return raw.context != null ? raw.context.getCasterTool() : ItemStack.EMPTY;
        }

        public SpellCastEvent getRawEvent() {
            return raw;
        }
    }

    public static class SpellCostCalc implements KubeEvent {
        private final SpellCostCalcEvent raw;

        public SpellCostCalc(SpellCostCalcEvent raw) {
            this.raw = raw;
        }

        public int getCurrentCost() {
            return raw.currentCost;
        }

        public int getCost() {
            return raw.currentCost;
        }

        public void setCurrentCost(int cost) {
            raw.currentCost = Math.max(0, cost);
        }

        public void setCost(int cost) {
            setCurrentCost(cost);
        }

        public SpellContext getContext() {
            return raw.context;
        }

        @Nullable
        public LivingEntity getCaster() {
            return raw.context != null ? raw.context.getUnwrappedCaster() : null;
        }

        @Nullable
        public Spell getSpell() {
            return raw.context != null ? raw.context.getSpell() : null;
        }

        public SpellCostCalcEvent getRawEvent() {
            return raw;
        }
    }

    public static class SpellModifier implements KubeEvent {
        private final SpellModifierEvent raw;

        public SpellModifier(SpellModifierEvent raw) {
            this.raw = raw;
        }

        public SpellStats.Builder getStatsBuilder() {
            return raw.builder;
        }

        public SpellStats.Builder getBuilder() {
            return raw.builder;
        }

        @Nullable
        public LivingEntity getCaster() {
            return raw.caster;
        }

        @Nullable
        public AbstractSpellPart getSpellPart() {
            return raw.spellPart;
        }

        @Nullable
        public String getSpellPartId() {
            return raw.spellPart != null ? raw.spellPart.getRegistryName().toString() : null;
        }

        @Nullable
        public HitResult getHitResult() {
            return raw.rayTraceResult;
        }

        @Nullable
        public Level getLevel() {
            return raw.world;
        }

        public SpellContext getContext() {
            return raw.spellContext;
        }

        public SpellModifierEvent getRawEvent() {
            return raw;
        }
    }

    public static class SpellResolveBase implements KubeEvent {
        protected final SpellResolveEvent raw;

        public SpellResolveBase(SpellResolveEvent raw) {
            this.raw = raw;
        }

        public Level getLevel() {
            return raw.world;
        }

        @Nullable
        public LivingEntity getShooter() {
            return raw.shooter;
        }

        @Nullable
        public LivingEntity getCaster() {
            return raw.shooter;
        }

        public HitResult getHitResult() {
            return raw.rayTraceResult;
        }

        @Nullable
        public Entity getTargetEntity() {
            return raw.rayTraceResult instanceof EntityHitResult ehr ? ehr.getEntity() : null;
        }

        @Nullable
        public BlockHitResult getBlockHit() {
            return raw.rayTraceResult instanceof BlockHitResult bhr ? bhr : null;
        }

        public Spell getSpell() {
            return raw.spell;
        }

        public SpellContext getContext() {
            return raw.context;
        }

        public SpellResolver getResolver() {
            return raw.resolver;
        }

        public SpellResolveEvent getRawEvent() {
            return raw;
        }
    }

    public static class SpellResolvePre extends SpellResolveBase {
        public SpellResolvePre(SpellResolveEvent.Pre raw) {
            super(raw);
        }
    }

    public static class SpellResolvePost extends SpellResolveBase {
        public SpellResolvePost(SpellResolveEvent.Post raw) {
            super(raw);
        }
    }

    public static class EffectResolveBase implements KubeEvent {
        protected final EffectResolveEvent raw;

        public EffectResolveBase(EffectResolveEvent raw) {
            this.raw = raw;
        }

        public Level getLevel() {
            return raw.world;
        }

        @Nullable
        public LivingEntity getShooter() {
            return raw.shooter;
        }

        @Nullable
        public LivingEntity getCaster() {
            return raw.shooter;
        }

        public HitResult getHitResult() {
            return raw.rayTraceResult;
        }

        @Nullable
        public Entity getTargetEntity() {
            return raw.rayTraceResult instanceof EntityHitResult ehr ? ehr.getEntity() : null;
        }

        @Nullable
        public BlockHitResult getBlockHit() {
            return raw.rayTraceResult instanceof BlockHitResult bhr ? bhr : null;
        }

        public Spell getSpell() {
            return raw.spell;
        }

        public SpellContext getContext() {
            return raw.context;
        }

        public AbstractEffect getResolveEffect() {
            return raw.resolveEffect;
        }

        public String getEffectId() {
            return raw.resolveEffect != null ? raw.resolveEffect.getRegistryName().toString() : "";
        }

        public SpellStats getSpellStats() {
            return raw.spellStats;
        }

        public SpellResolver getResolver() {
            return raw.resolver;
        }

        public EffectResolveEvent getRawEvent() {
            return raw;
        }
    }

    public static class EffectResolvePre extends EffectResolveBase {
        public EffectResolvePre(EffectResolveEvent.Pre raw) {
            super(raw);
        }
    }

    public static class EffectResolvePost extends EffectResolveBase {
        public EffectResolvePost(EffectResolveEvent.Post raw) {
            super(raw);
        }
    }

    public static class SpellDamageBase implements KubeEvent {
        protected final SpellDamageEvent raw;

        public SpellDamageBase(SpellDamageEvent raw) {
            this.raw = raw;
        }

        public DamageSource getDamageSource() {
            return raw.damageSource;
        }

        @Nullable
        public LivingEntity getCaster() {
            return raw.caster;
        }

        @Nullable
        public Entity getTarget() {
            return raw.target;
        }

        public float getDamage() {
            return raw.damage;
        }

        public void setDamage(float damage) {
            raw.damage = Math.max(0.0F, damage);
        }

        public SpellContext getContext() {
            return raw.context;
        }

        @Nullable
        public Spell getSpell() {
            return raw.context != null ? raw.context.getSpell() : null;
        }

        @Nullable
        public Level getLevel() {
            if (raw.target != null) {
                return raw.target.level();
            }
            return raw.caster != null ? raw.caster.level() : null;
        }

        public SpellDamageEvent getRawEvent() {
            return raw;
        }
    }

    public static class SpellDamagePre extends SpellDamageBase {
        public SpellDamagePre(SpellDamageEvent.Pre raw) {
            super(raw);
        }
    }

    public static class SpellDamagePost extends SpellDamageBase {
        public SpellDamagePost(SpellDamageEvent.Post raw) {
            super(raw);
        }
    }

    public static class SpellProjectileHit implements KubeEvent {
        private final SpellProjectileHitEvent raw;

        public SpellProjectileHit(SpellProjectileHitEvent raw) {
            this.raw = raw;
        }

        public EntityProjectileSpell getProjectile() {
            return raw.getProjectile();
        }

        public HitResult getHitResult() {
            return raw.getHitResult();
        }

        @Nullable
        public Entity getOwner() {
            return raw.getProjectile() != null ? raw.getProjectile().getOwner() : null;
        }

        @Nullable
        public Entity getTargetEntity() {
            return raw.getHitResult() instanceof EntityHitResult ehr ? ehr.getEntity() : null;
        }

        @Nullable
        public Level getLevel() {
            return raw.getProjectile() != null ? raw.getProjectile().level() : null;
        }

        public SpellProjectileHitEvent getRawEvent() {
            return raw;
        }
    }

    public static class DispelBase implements KubeEvent {
        protected final DispelEvent raw;

        public DispelBase(DispelEvent raw) {
            this.raw = raw;
        }

        public Level getLevel() {
            return raw.world;
        }

        @Nullable
        public LivingEntity getShooter() {
            return raw.shooter;
        }

        @Nullable
        public LivingEntity getCaster() {
            return raw.shooter;
        }

        public HitResult getHitResult() {
            return raw.rayTraceResult;
        }

        @Nullable
        public Entity getTargetEntity() {
            return raw.rayTraceResult instanceof EntityHitResult ehr ? ehr.getEntity() : null;
        }

        public SpellStats getSpellStats() {
            return raw.augments;
        }

        public SpellContext getContext() {
            return raw.context;
        }

        public DispelEvent getRawEvent() {
            return raw;
        }
    }

    public static class DispelPre extends DispelBase {
        public DispelPre(DispelEvent.Pre raw) {
            super(raw);
        }
    }

    public static class DispelPost extends DispelBase {
        public DispelPost(DispelEvent.Post raw) {
            super(raw);
        }
    }
}
