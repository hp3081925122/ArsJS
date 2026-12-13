package com.hp.arsjs.kubejs.builder;

import com.hollingsworth.arsnouveau.api.item.ICasterTool;
import com.hollingsworth.arsnouveau.api.mana.IManaDiscountEquipment;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.registry.SpellCasterRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractCaster;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellCaster;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import dev.latvian.mods.kubejs.item.ItemBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * 自定义通用施法道具 Builder（'ars_nouveau:caster_item'）：
 * 可用普通 2D 物品贴图快速创建支持抄写台铭刻、右键施法、魔力减免与法术加成的自定义魔杖/法器。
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
        Item.Properties props = createItemProperties()
                .stacksTo(1)
                .component(DataComponentRegistry.SPELL_CASTER.get(), new SpellCaster(maxSlots));

        if (maxManaBonus != 0.0D || manaRegenBonus != 0.0D || spellPowerBonus != 0.0D) {
            ItemAttributeModifiers.Builder attrBuilder = ItemAttributeModifiers.builder();
            if (maxManaBonus != 0.0D) {
                attrBuilder.add(
                        PerkAttributes.MAX_MANA,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "_max_mana"), maxManaBonus, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.HAND
                );
            }
            if (manaRegenBonus != 0.0D) {
                attrBuilder.add(
                        PerkAttributes.MANA_REGEN_BONUS,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "_mana_regen"), manaRegenBonus, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.HAND
                );
            }
            if (spellPowerBonus != 0.0D) {
                attrBuilder.add(
                        PerkAttributes.SPELL_DAMAGE_BONUS,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "_spell_power"), spellPowerBonus, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.HAND
                );
            }
            props.attributes(attrBuilder.build());
        }

        int slots = this.maxSlots;
        SpellCasterRegistry.register(id, stack -> stack.getOrDefault(DataComponentRegistry.SPELL_CASTER.get(), new SpellCaster(slots)));
        return new CustomCasterItem(props, this);
    }

    public static class CustomCasterItem extends Item implements ICasterTool, IManaDiscountEquipment {
        private final CasterItemBuilder spec;

        public CustomCasterItem(Item.Properties properties, CasterItemBuilder spec) {
            super(properties);
            this.spec = spec;
        }

        @Override
        public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            AbstractCaster<?> caster = getSpellCaster(stack);
            if (caster != null) {
                return caster.castSpell(level, player, hand, Component.translatable("ars_nouveau.invalid_spell"));
            }
            return InteractionResultHolder.pass(stack);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            getInformation(stack, context, tooltip, flag);
            super.appendHoverText(stack, context, tooltip, flag);
        }

        @Override
        public int getManaDiscount(ItemStack stack, Spell spell) {
            return spec.manaDiscount;
        }
    }
}
