package com.hp.arsjs.kubejs.builder;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.mana.IManaDiscountEquipment;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.spell.AbstractCastMethod;
import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.ISpellCaster;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellCaster;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;
import com.hollingsworth.arsnouveau.client.gui.radial_menu.RadialMenuSlot;
import com.hollingsworth.arsnouveau.client.renderer.item.SpellBookModel;
import com.hollingsworth.arsnouveau.client.renderer.item.SpellBookRenderer;
import com.hollingsworth.arsnouveau.common.items.SpellBook;
import com.hp.arsjs.ArsJS;
import dev.latvian.mods.kubejs.generator.AssetJsonGenerator;
import dev.latvian.mods.kubejs.item.ItemBuilder;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 自定义新生魔艺法术书 Builder（'ars_nouveau:spell_book'，1.20.1 Forge）：
 * 完整支持高阶 tier（含 >3）、自定义槽位数、默认染色、魔力减免、最大魔力/回复/法术伤害加成以及自定义 3D 贴图/模型。
 */
public class SpellBookItemBuilder extends ItemBuilder {
    public transient int bookTier = 1;
    public transient int maxSlots = 10;
    public transient DyeColor defaultColor = DyeColor.PURPLE;
    public transient int manaDiscount = 0;
    public transient double maxManaBonus = 0.0D;
    public transient double manaRegenBonus = 0.0D;
    public transient double spellPowerBonus = 0.0D;
    public transient ResourceLocation bookTexture = null;
    public transient ResourceLocation openGeoModel = null;
    public transient ResourceLocation closedGeoModel = null;

    public SpellBookItemBuilder(ResourceLocation i) {
        super(i);
        unstackable();
    }

    public SpellBookItemBuilder tier(int tier) {
        this.bookTier = Math.max(1, tier);
        return this;
    }

    public SpellBookItemBuilder maxSlots(int maxSlots) {
        this.maxSlots = Math.max(1, Math.min(30, maxSlots));
        return this;
    }

    public SpellBookItemBuilder defaultColor(String colorName) {
        if (colorName != null && !colorName.isBlank()) {
            DyeColor parsed = DyeColor.byName(colorName.trim().toLowerCase(Locale.ROOT), null);
            if (parsed != null) {
                this.defaultColor = parsed;
            }
        }
        return this;
    }

    public SpellBookItemBuilder manaDiscount(int discount) {
        this.manaDiscount = Math.max(0, discount);
        return this;
    }

    public SpellBookItemBuilder maxManaBonus(double bonus) {
        this.maxManaBonus = bonus;
        return this;
    }

    public SpellBookItemBuilder manaRegenBonus(double bonus) {
        this.manaRegenBonus = bonus;
        return this;
    }

    public SpellBookItemBuilder spellPowerBonus(double bonus) {
        this.spellPowerBonus = bonus;
        return this;
    }

    public SpellBookItemBuilder bookTexture(String texture) {
        if (texture != null && !texture.isBlank()) {
            this.bookTexture = normalizeTexture(texture.trim());
        }
        return this;
    }

    public SpellBookItemBuilder geoModel(String geoPath) {
        if (geoPath != null && !geoPath.isBlank()) {
            ResourceLocation rl = new ResourceLocation(geoPath.trim());
            this.openGeoModel = rl;
            this.closedGeoModel = rl;
        }
        return this;
    }

    public SpellBookItemBuilder geoModel(String openGeoPath, String closedGeoPath) {
        if (openGeoPath != null && !openGeoPath.isBlank()) {
            this.openGeoModel = new ResourceLocation(openGeoPath.trim());
        }
        if (closedGeoPath != null && !closedGeoPath.isBlank()) {
            this.closedGeoModel = new ResourceLocation(closedGeoPath.trim());
        }
        return this;
    }

    private static ResourceLocation normalizeTexture(String raw) {
        ResourceLocation rl = new ResourceLocation(raw);
        String path = rl.getPath();
        if (!path.startsWith("textures/")) {
            path = "textures/" + path;
        }
        if (!path.endsWith(".png")) {
            path = path + ".png";
        }
        return new ResourceLocation(rl.getNamespace(), path);
    }

    private SpellTier resolveSpellTier() {
        if (bookTier == 1) {
            return SpellTier.ONE;
        }
        if (bookTier == 2) {
            return SpellTier.TWO;
        }
        if (bookTier == 3) {
            return SpellTier.THREE;
        }
        if (bookTier >= 99) {
            return SpellTier.CREATIVE;
        }
        SpellTier existing = SpellTier.SPELL_TIER_MAP.get(bookTier);
        if (existing != null) {
            return existing;
        }
        return SpellTier.createTier(ArsJS.id("tier_" + bookTier), bookTier);
    }

    @Override
    public Item createObject() {
        Item.Properties props = createItemProperties().stacksTo(1);
        return new CustomSpellBookItem(props, resolveSpellTier(), this);
    }

    @Override
    public void generateAssetJsons(AssetJsonGenerator generator) {
        if (modelJson != null || (parentModel != null && !parentModel.isBlank())) {
            super.generateAssetJsons(generator);
            return;
        }
        generator.itemModel(id, model -> model.parent("ars_nouveau:item/novice_spell_book"));
    }

    public static class CustomSpellBookItem extends SpellBook implements IManaDiscountEquipment {
        private final SpellBookItemBuilder spec;

        public CustomSpellBookItem(Item.Properties properties, SpellTier tier, SpellBookItemBuilder spec) {
            super(properties, tier);
            this.spec = spec;
        }

        @Override
        public ItemStack getDefaultInstance() {
            ItemStack stack = super.getDefaultInstance();
            if (spec.defaultColor != null && spec.defaultColor != DyeColor.PURPLE) {
                stack.getOrCreateTag().putString("color", spec.defaultColor.getName());
            }
            return stack;
        }

        @Override
        public ISpellCaster getSpellCaster(ItemStack stack) {
            return CustomSlotSpellCaster.of(stack, spec.maxSlots);
        }

        @Override
        public ISpellCaster getSpellCaster(CompoundTag tag) {
            return CustomSlotSpellCaster.of(tag, spec.maxSlots);
        }

        @Override
        public List<RadialMenuSlot<AbstractSpellPart>> getRadialMenuSlotsForSpellpart(ItemStack stack) {
            // 覆盖父类硬编码的 BookCaster，改用自定义槽位上限的 ISpellCaster
            ISpellCaster caster = getSpellCaster(stack);
            List<RadialMenuSlot<AbstractSpellPart>> radialSlots = new ArrayList<>();
            for (int i = 0; i < caster.getMaxSlots(); i++) {
                Spell spell = caster.getSpell(i);
                AbstractSpellPart primaryIcon = null;
                List<AbstractSpellPart> secondaryIcons = new ArrayList<>();
                for (AbstractSpellPart part : spell.recipe) {
                    if (part instanceof AbstractCastMethod) {
                        secondaryIcons.add(part);
                    }
                    if (part instanceof AbstractEffect) {
                        primaryIcon = part;
                        break;
                    }
                }
                radialSlots.add(new RadialMenuSlot<>(caster.getSpellName(i), primaryIcon, secondaryIcons));
            }
            return radialSlots;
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

        @Override
        public void initializeClient(@NotNull Consumer<IClientItemExtensions> consumer) {
            // 注意：Forge 1.20.1 在 Item 构造器内调用 initializeClient，此时 this.spec 尚未赋值，必须延迟到渲染时再读取 this.spec
            consumer.accept(new IClientItemExtensions() {
                private SpellBookRenderer renderer;

                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    if (this.renderer == null) {
                        if (spec != null && (spec.bookTexture != null || spec.openGeoModel != null || spec.closedGeoModel != null)) {
                            this.renderer = new CustomSpellBookRenderer(spec);
                        } else {
                            this.renderer = new SpellBookRenderer();
                        }
                    }
                    return this.renderer;
                }
            });
        }
    }

    public static class CustomSlotSpellCaster extends SpellCaster {
        // 避免父类 SpellCaster 构造器在子类字段赋值前调用 getMaxSlots() 返回 0 导致无法从 NBT 读取法术槽
        private static final ThreadLocal<Integer> CONSTRUCTING_MAX_SLOTS = new ThreadLocal<>();
        private final int customMaxSlots;

        public static CustomSlotSpellCaster of(ItemStack stack, int customMaxSlots) {
            int safeSlots = Math.max(1, customMaxSlots);
            CONSTRUCTING_MAX_SLOTS.set(safeSlots);
            try {
                return new CustomSlotSpellCaster(stack, safeSlots);
            } finally {
                CONSTRUCTING_MAX_SLOTS.remove();
            }
        }

        public static CustomSlotSpellCaster of(CompoundTag tag, int customMaxSlots) {
            int safeSlots = Math.max(1, customMaxSlots);
            CONSTRUCTING_MAX_SLOTS.set(safeSlots);
            try {
                return new CustomSlotSpellCaster(tag, safeSlots);
            } finally {
                CONSTRUCTING_MAX_SLOTS.remove();
            }
        }

        public CustomSlotSpellCaster(ItemStack stack, int customMaxSlots) {
            super(stack);
            this.customMaxSlots = Math.max(1, customMaxSlots);
        }

        public CustomSlotSpellCaster(CompoundTag tag, int customMaxSlots) {
            super(tag);
            this.customMaxSlots = Math.max(1, customMaxSlots);
        }

        @Override
        public int getMaxSlots() {
            if (this.customMaxSlots > 0) {
                return this.customMaxSlots;
            }
            Integer pending = CONSTRUCTING_MAX_SLOTS.get();
            return pending != null && pending > 0 ? pending : 1;
        }
    }

    private static class CustomSpellBookRenderer extends SpellBookRenderer {
        private final SpellBookItemBuilder spec;

        CustomSpellBookRenderer(SpellBookItemBuilder spec) {
            super();
            this.spec = spec;
            if (spec.openGeoModel != null || spec.closedGeoModel != null) {
                ResourceLocation open = spec.openGeoModel != null ? spec.openGeoModel : SpellBookModel.OPEN;
                ResourceLocation closed = spec.closedGeoModel != null ? spec.closedGeoModel : SpellBookModel.CLOSED;
                this.closedModel = new CustomBookGeoModel(open, closed);
            }
        }

        @Override
        public ResourceLocation getTextureLocation(SpellBook animatable) {
            if (spec.bookTexture != null) {
                return spec.bookTexture;
            }
            return super.getTextureLocation(animatable);
        }
    }

    private static class CustomBookGeoModel extends SpellBookModel {
        private final ResourceLocation customClosed;

        CustomBookGeoModel(ResourceLocation open, ResourceLocation closed) {
            super(open);
            this.customClosed = closed;
        }

        @Override
        public ResourceLocation getModelResource(SpellBook object, ItemDisplayContext transformType) {
            if (transformType == ItemDisplayContext.GUI || transformType == ItemDisplayContext.FIXED) {
                return customClosed;
            }
            return modelLoc;
        }
    }
}
