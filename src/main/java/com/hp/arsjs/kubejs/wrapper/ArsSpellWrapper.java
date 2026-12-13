package com.hp.arsjs.kubejs.wrapper;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.registry.SpellCasterRegistry;
import com.hollingsworth.arsnouveau.api.sound.ConfiguredSpellSound;
import com.hollingsworth.arsnouveau.api.spell.AbstractCaster;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.EntitySpellResolver;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.LivingCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.PlayerCaster;
import com.hollingsworth.arsnouveau.client.particle.ParticleColor;
import com.hp.arsjs.kubejs.recipe.ArsRecipeComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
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
 * 法术构筑、主动施放与物品法术读写工具绑定（ArsSpell）。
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

    public static Spell fromJson(String json) {
        return Spell.fromJson(json);
    }

    /**
     * 让生物或玩家施放指定法术（consumeMana 为 false 时免费施放，为 true 时按原版魔力规则消耗）。
     */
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

    /**
     * 直接对指定目标实体结算一段法术（无需弹射物飞行）。
     */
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

    /**
     * 直接对指定方块坐标结算一段法术。
     */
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
        return stack != null && !stack.isEmpty() && SpellCasterRegistry.hasCaster(stack);
    }

    public static Spell getItemSpell(ItemStack stack) {
        AbstractCaster<?> caster = stack != null ? SpellCasterRegistry.from(stack) : null;
        return caster != null ? caster.getSpell() : new Spell();
    }

    public static Spell getItemSpell(ItemStack stack, int slot) {
        AbstractCaster<?> caster = stack != null ? SpellCasterRegistry.from(stack) : null;
        return caster != null ? caster.getSpell(slot) : new Spell();
    }

    public static boolean setItemSpell(ItemStack stack, Object spellObj) {
        AbstractCaster<?> caster = stack != null ? SpellCasterRegistry.from(stack) : null;
        Spell spell = unwrapSpell(spellObj);
        if (caster == null || spell == null) {
            return false;
        }
        AbstractCaster<?> updated = caster.setSpell(spell);
        updated.saveToStack(stack);
        return true;
    }

    public static boolean setItemSpell(ItemStack stack, Object spellObj, int slot) {
        AbstractCaster<?> caster = stack != null ? SpellCasterRegistry.from(stack) : null;
        Spell spell = unwrapSpell(spellObj);
        if (caster == null || spell == null) {
            return false;
        }
        AbstractCaster<?> updated = caster.setSpell(spell, slot);
        updated.saveToStack(stack);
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
            ResourceLocation id = raw.contains(":") ? ResourceLocation.parse(raw) : ArsNouveau.prefix(raw);
            AbstractSpellPart found = GlyphRegistry.getSpellPart(id);
            if (found == null && !raw.contains(":") && !raw.startsWith("glyph_")) {
                found = GlyphRegistry.getSpellPart(ArsNouveau.prefix("glyph_" + raw));
            }
            return found;
        }
        return null;
    }

    /**
     * 链式法术构筑器，支持设置名称、颜色、音效与魔符序列，并可直接传给 ArsSpell.cast 或 setItemSpell。
     */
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
            this.sound = ArsRecipeComponents.SpellSoundComponent.wrapSpellSound(soundObj);
            return this;
        }

        public Spell build() {
            return new Spell(new ArrayList<>(parts))
                    .withName(name)
                    .withColor(color)
                    .withSound(sound);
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
