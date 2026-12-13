package com.hp.arsjs.kubejs.wrapper;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.item.ICasterTool;
import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.EntitySpellResolver;
import com.hollingsworth.arsnouveau.api.spell.ISpellCaster;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.LivingCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.PlayerCaster;
import com.hollingsworth.arsnouveau.api.util.CasterUtil;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.kubejs.recipe.ArsRecipeComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 法术构筑、主动施放与物品法术读写工具绑定（ArsSpell，1.20.1 Forge）。
 */
public final class ArsSpellWrapper {
    private ArsSpellWrapper() {
    }

    public static SpellBuilder of(List<?> glyphIds) {
        SpellBuilder builder = new SpellBuilder();
        if (glyphIds != null) {
            for (Object entry : glyphIds) {
                builder.add(entry);
            }
        }
        return builder;
    }

    public static SpellBuilder empty() {
        return new SpellBuilder();
    }

    public static boolean cast(LivingEntity caster, Object spellObj) {
        return cast(caster, spellObj, false);
    }

    public static boolean cast(LivingEntity caster, Object spellObj, boolean consumeMana) {
        if (caster == null || caster.level().isClientSide) {
            return false;
        }
        Spell spell = unwrapSpell(spellObj);
        if (spell == null || spell.isEmpty()) {
            return false;
        }
        SpellContext context = new SpellContext(
                caster.level(),
                spell,
                caster,
                caster instanceof Player p ? new PlayerCaster(p) : LivingCaster.from(caster),
                caster.getMainHandItem()
        );
        SpellResolver resolver = consumeMana
                ? new SpellResolver(context)
                : new EntitySpellResolver(context);
        return resolver.onCast(caster.getMainHandItem(), caster.level());
    }

    public static boolean resolveOnEntity(LivingEntity caster, Entity target, Object spellObj) {
        if (caster == null || target == null || caster.level().isClientSide) {
            return false;
        }
        Spell spell = unwrapSpell(spellObj);
        if (spell == null || spell.isEmpty()) {
            return false;
        }
        SpellContext context = new SpellContext(
                caster.level(),
                spell,
                caster,
                caster instanceof Player p ? new PlayerCaster(p) : LivingCaster.from(caster),
                caster.getMainHandItem()
        );
        EntitySpellResolver resolver = new EntitySpellResolver(context);
        resolver.onResolveEffect(caster.level(), new EntityHitResult(target));
        return true;
    }

    public static boolean resolveOnBlock(Level level, LivingEntity caster, BlockPos pos, Object spellObj) {
        if (level == null || pos == null || level.isClientSide) {
            return false;
        }
        Spell spell = unwrapSpell(spellObj);
        if (spell == null || spell.isEmpty()) {
            return false;
        }
        SpellContext context = new SpellContext(
                level,
                spell,
                caster,
                caster instanceof Player p ? new PlayerCaster(p) : LivingCaster.from(caster),
                caster != null ? caster.getMainHandItem() : ItemStack.EMPTY
        );
        EntitySpellResolver resolver = new EntitySpellResolver(context);
        resolver.onResolveEffect(level, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        return true;
    }

    // --- 物品法术槽位读写 ---

    public static boolean hasCaster(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof ICasterTool || CasterUtil.getCaster(stack) != null;
    }

    public static Spell getItemSpell(ItemStack stack) {
        ISpellCaster caster = stack != null && !stack.isEmpty() ? CasterUtil.getCaster(stack) : null;
        return caster != null ? caster.getSpell() : new Spell();
    }

    public static Spell getItemSpell(ItemStack stack, int slot) {
        ISpellCaster caster = stack != null && !stack.isEmpty() ? CasterUtil.getCaster(stack) : null;
        return caster != null ? caster.getSpell(slot) : new Spell();
    }

    public static boolean setItemSpell(ItemStack stack, Object spellObj) {
        ISpellCaster caster = stack != null && !stack.isEmpty() ? CasterUtil.getCaster(stack) : null;
        Spell spell = unwrapSpell(spellObj);
        if (caster == null || spell == null) {
            return false;
        }
        caster.setSpell(spell);
        if (spell.name != null && !spell.name.isEmpty()) {
            caster.setSpellName(spell.name);
        }
        if (spell.color != null) {
            caster.setColor(spell.color);
        }
        if (spell.sound != null) {
            caster.setSound(spell.sound);
        }
        return true;
    }

    public static boolean setItemSpell(ItemStack stack, Object spellObj, int slot) {
        ISpellCaster caster = stack != null && !stack.isEmpty() ? CasterUtil.getCaster(stack) : null;
        Spell spell = unwrapSpell(spellObj);
        if (caster == null || spell == null) {
            return false;
        }
        caster.setSpell(spell, slot);
        if (spell.name != null && !spell.name.isEmpty()) {
            caster.setSpellName(spell.name, slot);
        }
        if (spell.color != null) {
            caster.setColor(spell.color, slot);
        }
        if (spell.sound != null) {
            caster.setSound(spell.sound, slot);
        }
        return true;
    }

    public static Spell unwrapSpell(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof Spell spell) {
            return spell;
        }
        if (obj instanceof SpellBuilder builder) {
            return builder.build();
        }
        if (obj instanceof List<?> list) {
            return of(list).build();
        }
        return null;
    }

    public static AbstractSpellPart resolvePart(Object obj) {
        if (obj instanceof AbstractSpellPart part) {
            return part;
        }
        if (obj instanceof ResourceLocation rl) {
            return GlyphRegistry.getSpellPart(rl);
        }
        if (obj instanceof CharSequence seq) {
            String raw = seq.toString().trim();
            if (raw.isEmpty()) {
                return null;
            }
            ResourceLocation id = raw.contains(":") ? new ResourceLocation(raw) : ArsJS.arsId(raw);
            AbstractSpellPart found = GlyphRegistry.getSpellPart(id);
            if (found == null && !raw.contains(":") && !raw.startsWith("glyph_")) {
                found = GlyphRegistry.getSpellPart(ArsJS.arsId("glyph_" + raw));
            }
            return found;
        }
        return null;
    }

    public static final class SpellBuilder {
        private final List<AbstractSpellPart> parts = new ArrayList<>();
        private String name = "";
        private ParticleColor color = ParticleColor.defaultParticleColor();
        private ConfiguredSpellSound sound = ConfiguredSpellSound.DEFAULT;

        public SpellBuilder add(Object glyph) {
            AbstractSpellPart part = resolvePart(glyph);
            if (part != null) {
                parts.add(part);
            }
            return this;
        }

        public SpellBuilder name(String name) {
            this.name = name != null ? name : "";
            return this;
        }

        public SpellBuilder color(Object colorObj) {
            this.color = ArsColorWrapper.wrapRaw(colorObj);
            return this;
        }

        public SpellBuilder sound(Object soundObj) {
            this.sound = ArsRecipeComponents.wrapSpellSound(soundObj);
            return this;
        }

        public Spell build() {
            Spell spell = new Spell(new ArrayList<>(parts));
            spell.name = name;
            spell.withColor(color);
            spell.withSound(sound);
            return spell;
        }

        public int getCost() {
            return build().getCost();
        }

        public boolean cast(LivingEntity caster) {
            return ArsSpellWrapper.cast(caster, build(), false);
        }

        public boolean cast(LivingEntity caster, boolean consumeMana) {
            return ArsSpellWrapper.cast(caster, build(), consumeMana);
        }
    }
}
