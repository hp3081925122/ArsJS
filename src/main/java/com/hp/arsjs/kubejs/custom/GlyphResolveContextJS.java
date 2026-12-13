package com.hp.arsjs.kubejs.custom;

import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import dev.latvian.mods.kubejs.level.BlockContainerJS;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 自定义效果魔符结算回调上下文（1.20.1 Forge）。
 */
public final class GlyphResolveContextJS {
    private final HitResult hitResult;
    private final Level level;
    @Nullable
    private final LivingEntity shooter;
    private final SpellStats stats;
    private final SpellContext spellContext;
    private final SpellResolver resolver;

    public GlyphResolveContextJS(
            HitResult hitResult,
            Level level,
            @Nullable LivingEntity shooter,
            SpellStats stats,
            SpellContext spellContext,
            SpellResolver resolver
    ) {
        this.hitResult = hitResult;
        this.level = level;
        this.shooter = shooter;
        this.stats = stats;
        this.spellContext = spellContext;
        this.resolver = resolver;
    }

    public HitResult getHitResult() {
        return hitResult;
    }

    public Level getLevel() {
        return level;
    }

    @Nullable
    public LivingEntity getShooter() {
        return shooter;
    }

    @Nullable
    public LivingEntity getCaster() {
        return shooter;
    }

    @Nullable
    public Entity getEntity() {
        return hitResult instanceof EntityHitResult ehr ? ehr.getEntity() : null;
    }

    @Nullable
    public Entity getTarget() {
        return getEntity();
    }

    @Nullable
    public BlockPos getPos() {
        if (hitResult instanceof BlockHitResult bhr) {
            return bhr.getBlockPos();
        }
        return BlockPos.containing(hitResult.getLocation());
    }

    @Nullable
    public Direction getDirection() {
        return hitResult instanceof BlockHitResult bhr ? bhr.getDirection() : null;
    }

    @Nullable
    public BlockContainerJS getBlock() {
        BlockPos pos = getPos();
        return pos != null && level != null ? new BlockContainerJS(level, pos) : null;
    }

    public Vec3 getLocation() {
        return hitResult.getLocation();
    }

    public SpellStats getStats() {
        return stats;
    }

    public SpellContext getSpellContext() {
        return spellContext;
    }

    public Spell getSpell() {
        return spellContext.getSpell();
    }

    public SpellResolver getResolver() {
        return resolver;
    }
}
