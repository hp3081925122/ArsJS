package com.hp.arsjs.kubejs.event;

import com.hollingsworth.arsnouveau.api.entity.ISummon;
import com.hollingsworth.arsnouveau.api.event.FamiliarSummonEvent;
import com.hollingsworth.arsnouveau.api.event.ManaRegenCalcEvent;
import com.hollingsworth.arsnouveau.api.event.MaxManaCalcEvent;
import com.hollingsworth.arsnouveau.api.event.SummonEvent;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * 魔力属性计算、召唤物与魔宠相关事件封装。
 */
public final class ManaSummonEventJS {
    private ManaSummonEventJS() {
    }

    public static class MaxManaCalc implements KubeEvent {
        private final MaxManaCalcEvent raw;

        public MaxManaCalc(MaxManaCalcEvent raw) {
            this.raw = raw;
        }

        public LivingEntity getEntity() {
            return raw.getEntity();
        }

        public int getMax() {
            return raw.getMax();
        }

        public void setMax(int max) {
            raw.setMax(Math.max(0, max));
        }

        public float getReserve() {
            return raw.getReserve();
        }

        public void setReserve(float reserve) {
            raw.setReserve(Math.max(0.0F, Math.min(1.0F, reserve)));
        }

        public MaxManaCalcEvent getRawEvent() {
            return raw;
        }
    }

    public static class ManaRegenCalc implements KubeEvent {
        private final ManaRegenCalcEvent raw;

        public ManaRegenCalc(ManaRegenCalcEvent raw) {
            this.raw = raw;
        }

        public LivingEntity getEntity() {
            return raw.getEntity();
        }

        public double getRegen() {
            return raw.getRegen();
        }

        public void setRegen(double regen) {
            raw.setRegen(Math.max(0.0D, regen));
        }

        public ManaRegenCalcEvent getRawEvent() {
            return raw;
        }
    }

    public static class Summon implements KubeEvent {
        private final SummonEvent raw;

        public Summon(SummonEvent raw) {
            this.raw = raw;
        }

        public Level getLevel() {
            return raw.world;
        }

        @Nullable
        public LivingEntity getShooter() {
            return raw.shooter;
        }

        public ISummon getSummon() {
            return raw.summon;
        }

        @Nullable
        public Entity getSummonEntity() {
            return raw.summon instanceof Entity e ? e : null;
        }

        public HitResult getHitResult() {
            return raw.rayTraceResult;
        }

        public SpellStats getStats() {
            return raw.stats;
        }

        public SpellContext getContext() {
            return raw.context;
        }

        public SummonEvent getRawEvent() {
            return raw;
        }
    }

    public static class SummonDeath implements KubeEvent {
        private final SummonEvent.Death raw;

        public SummonDeath(SummonEvent.Death raw) {
            this.raw = raw;
        }

        public Level getLevel() {
            return raw.world;
        }

        public ISummon getSummon() {
            return raw.summon;
        }

        @Nullable
        public Entity getSummonEntity() {
            return raw.summon instanceof Entity e ? e : null;
        }

        @Nullable
        public DamageSource getDamageSource() {
            return raw.source;
        }

        public boolean wasExpiration() {
            return raw.wasExpiration;
        }

        public SummonEvent.Death getRawEvent() {
            return raw;
        }
    }

    public static class FamiliarSummon implements KubeEvent {
        private final FamiliarSummonEvent raw;

        public FamiliarSummon(FamiliarSummonEvent raw) {
            this.raw = raw;
        }

        public Entity getEntity() {
            return raw.getEntity();
        }

        @Nullable
        public Entity getOwner() {
            return raw.owner;
        }

        public FamiliarSummonEvent getRawEvent() {
            return raw;
        }
    }
}
