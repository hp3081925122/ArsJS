package com.hp.arsjs.kubejs.builder;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hollingsworth.arsnouveau.api.item.ICasterTool;
import com.hollingsworth.arsnouveau.api.mana.IManaDiscountEquipment;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.spell.ISpellCaster;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import dev.latvian.mods.kubejs.item.ItemBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * 自定义通用施法道具 Builder（'ars_nouveau:caster_item'，1.20.1 Forge）。
 */
public class CasterItemBuilder extends ItemBuilder {
    public transient int maxSlots = 1;
    public transient int manaDiscount = 0;
    public transient double maxManaBonus = 0.0D;
    public transient double manaRegenBonus = 0.0D;
    public transient double spellPowerBonus = 0.0D;

    public CasterItemBuilder(ResourceLocation i) {
        super(i);
        unstackable();
    }

    public CasterItemBuilder maxSlots(int maxSlots) {
        this.maxSlots = Math.max(1, Math.min(20, maxSlots));
        return this;
    }

    public CasterItemBuilder manaDiscount(int discount) {
        this.manaDiscount = Math.max(0, discount);
        return this;
    }

    public CasterItemBuilder maxManaBonus(double bonus) {
        this.maxManaBonus = bonus;
        return this;
    }

    public CasterItemBuilder manaRegenBonus(double bonus) {
        this.manaRegenBonus = bonus;
        return this;
    }

    public CasterItemBuilder spellPowerBonus(double bonus) {
        this.spellPowerBonus = bonus;
        return this;
    }

    @Override
    public Item createObject() {
        return new CustomCasterItem(createItemProperties().stacksTo(1), this);
    }

    public static class CustomCasterItem extends Item implements ICasterTool, IManaDiscountEquipment {
        private final CasterItemBuilder spec;

        public CustomCasterItem(Item.Properties properties, CasterItemBuilder spec) {
            super(properties);
            this.spec = spec;
        }

        @Override
        public ISpellCaster getSpellCaster(ItemStack stack) {
            return SpellBookItemBuilder.CustomSlotSpellCaster.of(stack, spec.maxSlots);
        }

        @Override
        public ISpellCaster getSpellCaster(CompoundTag tag) {
            return SpellBookItemBuilder.CustomSlotSpellCaster.of(tag, spec.maxSlots);
        }

        @Override
        public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            ISpellCaster caster = getSpellCaster(stack);
            if (caster != null) {
                return caster.castSpell(level, player, hand, Component.translatable("ars_nouveau.invalid_spell"));
            }
            return InteractionResultHolder.pass(stack);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            getInformation(stack, level, tooltip, flag);
            super.appendHoverText(stack, level, tooltip, flag);
        }

        @Override
        public int getManaDiscount(ItemStack stack, Spell spell) {
            return spec.manaDiscount;
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
            Multimap<Attribute, AttributeModifier> base = super.getAttributeModifiers(slot, stack);
            if ((slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND)
                    || (spec.maxManaBonus == 0.0D && spec.manaRegenBonus == 0.0D && spec.spellPowerBonus == 0.0D)) {
                return base;
            }
            ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
            builder.putAll(base);
            if (spec.maxManaBonus != 0.0D) {
                String key = spec.id + "_max_mana_" + slot.getName();
                builder.put(PerkAttributes.MAX_MANA.get(), new AttributeModifier(UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)), key, spec.maxManaBonus, AttributeModifier.Operation.ADDITION));
            }
            if (spec.manaRegenBonus != 0.0D) {
                String key = spec.id + "_mana_regen_" + slot.getName();
                builder.put(PerkAttributes.MANA_REGEN_BONUS.get(), new AttributeModifier(UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)), key, spec.manaRegenBonus, AttributeModifier.Operation.ADDITION));
            }
            if (spec.spellPowerBonus != 0.0D) {
                String key = spec.id + "_spell_power_" + slot.getName();
                builder.put(PerkAttributes.SPELL_DAMAGE_BONUS.get(), new AttributeModifier(UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)), key, spec.spellPowerBonus, AttributeModifier.Operation.ADDITION));
            }
            return builder.build();
        }
    }
}
