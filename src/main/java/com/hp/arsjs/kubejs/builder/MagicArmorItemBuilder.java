package com.hp.arsjs.kubejs.builder;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.mana.IManaDiscountEquipment;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.client.renderer.item.ArmorRenderer;
import com.hollingsworth.arsnouveau.client.renderer.tile.GenericModel;
import com.hollingsworth.arsnouveau.common.armor.AnimatedMagicArmor;
import com.hollingsworth.arsnouveau.common.capability.ManaCap;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hollingsworth.arsnouveau.setup.registry.MaterialRegistry;
import com.hp.arsjs.kubejs.custom.ArsPerkArmorSupport;
import com.hp.arsjs.kubejs.custom.CustomPerkSlotsEventJS;
import dev.latvian.mods.kubejs.item.custom.ArmorItemBuilder;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.model.GeoModel;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 自定义带天赋槽魔艺护甲 Builder（'ars_nouveau:helmet' / 'chestplate' / 'leggings' / 'boots'）：
 * - 默认：标准原版护甲模型（layer_1 / layer_2，零建模门槛，开箱带天赋槽 + 魔力自修复 + 魔力/法术属性）；
 * - 进阶：.geoPreset('light' | 'medium' | 'heavy') 一键复用新生魔艺 3 套 3D 法袍 GeckoLib 模型（支持染色或换皮）；
 * - 高阶：.geoModel(...) + .armorTexture(...) + .geoAnimation(...) 挂载自定义 3D GeckoLib 盔甲模型。
 */
public abstract class MagicArmorItemBuilder extends ArmorItemBuilder {
    public transient List<List<PerkSlot>> perkSlots = CustomPerkSlotsEventJS.defaultTieredSlots();
    public transient int initialTier = 0;
    public transient DyeColor defaultColor = DyeColor.PURPLE;
    public transient boolean manaRepair = true;
    public transient int manaDiscount = 0;
    public transient double maxManaBonus = 0.0D;
    public transient double manaRegenBonus = 0.0D;
    public transient double spellPowerBonus = 0.0D;

    // 3D 模型配置（均为空时走原版标准护甲模型）
    public transient String geoPreset = null;
    public transient ResourceLocation customGeoModel = null;
    public transient ResourceLocation customArmorTexture = null;
    public transient ResourceLocation customGeoAnimation = null;

    protected MagicArmorItemBuilder(ResourceLocation id, ArmorItem.Type armorType) {
        super(id, armorType);
    }

    public MagicArmorItemBuilder perkSlots(List<?> tieredSlots) {
        this.perkSlots = CustomPerkSlotsEventJS.parseTieredSlots(tieredSlots);
        return this;
    }

    /**
     * 设置初始护甲阶位（0=一阶，1=二阶，2=三阶）。
     */
    public MagicArmorItemBuilder initialTier(int tier) {
        this.initialTier = Math.max(0, Math.min(2, tier));
        return this;
    }

    public MagicArmorItemBuilder defaultColor(String colorName) {
        if (colorName != null && !colorName.isBlank()) {
            DyeColor parsed = DyeColor.byName(colorName.trim().toLowerCase(Locale.ROOT), null);
            if (parsed != null) {
                this.defaultColor = parsed;
            }
        }
        return this;
    }

    public MagicArmorItemBuilder manaRepair(boolean enabled) {
        this.manaRepair = enabled;
        return this;
    }

    public MagicArmorItemBuilder manaDiscount(int discount) {
        this.manaDiscount = Math.max(0, discount);
        return this;
    }

    public MagicArmorItemBuilder maxManaBonus(double bonus) {
        this.maxManaBonus = bonus;
        return this;
    }

    public MagicArmorItemBuilder manaRegenBonus(double bonus) {
        this.manaRegenBonus = bonus;
        return this;
    }

    public MagicArmorItemBuilder spellPowerBonus(double bonus) {
        this.spellPowerBonus = bonus;
        return this;
    }

    /**
     * 复用新生魔艺内置 3D GeckoLib 法袍模型：'light' / 'medium' / 'heavy'。
     */
    public MagicArmorItemBuilder geoPreset(String preset) {
        if (preset != null && !preset.isBlank()) {
            this.geoPreset = preset.trim().toLowerCase(Locale.ROOT);
        }
        return this;
    }

    /**
     * 指定自定义 GeckoLib 3D 模型（如 'kubejs:geo/void_armor.geo.json'）。
     */
    public MagicArmorItemBuilder geoModel(String geoPath) {
        if (geoPath != null && !geoPath.isBlank()) {
            this.customGeoModel = ResourceLocation.parse(geoPath.trim());
        }
        return this;
    }

    /**
     * 指定自定义 3D 护甲贴图（如 'kubejs:textures/armor/void_armor.png'）。
     */
    public MagicArmorItemBuilder armorTexture(String texturePath) {
        if (texturePath != null && !texturePath.isBlank()) {
            ResourceLocation rl = ResourceLocation.parse(texturePath.trim());
            String path = rl.getPath();
            if (!path.startsWith("textures/")) {
                path = "textures/" + path;
            }
            if (!path.endsWith(".png")) {
                path = path + ".png";
            }
            this.customArmorTexture = ResourceLocation.fromNamespaceAndPath(rl.getNamespace(), path);
        }
        return this;
    }

    /**
     * 指定自定义 GeckoLib 动画文件（可选，默认 ars_nouveau:animations/empty.json）。
     */
    public MagicArmorItemBuilder geoAnimation(String animPath) {
        if (animPath != null && !animPath.isBlank()) {
            this.customGeoAnimation = ResourceLocation.parse(animPath.trim());
        }
        return this;
    }

    private Holder<ArmorMaterial> resolveMaterial() {
        if (this.material != null) {
            return this.material;
        }
        if ("light".equals(geoPreset)) {
            return MaterialRegistry.LIGHT;
        }
        if ("heavy".equals(geoPreset)) {
            return MaterialRegistry.HEAVY;
        }
        return MaterialRegistry.MEDIUM;
    }

    @Override
    public Item createObject() {
        ArmorPerkHolder initHolder = new ArmorPerkHolder().setTier(initialTier);
        Item.Properties props = createItemProperties()
                .stacksTo(1)
                .component(DataComponentRegistry.ARMOR_PERKS.get(), initHolder)
                .component(DataComponents.BASE_COLOR, defaultColor);

        ArsPerkArmorSupport.registerBuilderPerkSlots(id, perkSlots);

        if (geoPreset != null || customGeoModel != null) {
            GeoModel<AnimatedMagicArmor> geoModel = buildGeoModel();
            return new CustomGeoMagicArmorItem(resolveMaterial(), armorType, props, geoModel, this);
        }
        return new CustomVanillaMagicArmorItem(resolveMaterial(), armorType, props, this);
    }

    private GeoModel<AnimatedMagicArmor> buildGeoModel() {
        if (customGeoModel != null) {
            ResourceLocation tex = customArmorTexture != null
                    ? customArmorTexture
                    : ArsNouveau.prefix("textures/armor/medium_armor_purple.png");
            ResourceLocation anim = customGeoAnimation != null
                    ? customGeoAnimation
                    : ArsNouveau.prefix("animations/empty.json");
            return new CustomArmorGeoModel(customGeoModel, tex, anim);
        }
        String presetKey = switch (geoPreset == null ? "medium" : geoPreset) {
            case "light" -> "light_armor";
            case "heavy" -> "heavy_armor";
            default -> "medium_armor";
        };
        if (customArmorTexture != null) {
            return new CustomArmorGeoModel(
                    ArsNouveau.prefix("geo/" + presetKey + ".geo.json"),
                    customArmorTexture,
                    customGeoAnimation != null ? customGeoAnimation : ArsNouveau.prefix("animations/empty.json")
            );
        }
        return new GenericModel<AnimatedMagicArmor>(presetKey, "item/" + presetKey).withEmptyAnim();
    }

    static ItemAttributeModifiers appendBonusAttributes(ItemAttributeModifiers base, MagicArmorItemBuilder spec, EquipmentSlot slot) {
        if (spec.maxManaBonus == 0.0D && spec.manaRegenBonus == 0.0D && spec.spellPowerBonus == 0.0D) {
            return base;
        }
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(slot);
        ItemAttributeModifiers result = base;
        if (spec.maxManaBonus != 0.0D) {
            result = result.withModifierAdded(
                    PerkAttributes.MAX_MANA,
                    new AttributeModifier(ResourceLocation.fromNamespaceAndPath(spec.id.getNamespace(), spec.id.getPath() + "_max_mana"), spec.maxManaBonus, AttributeModifier.Operation.ADD_VALUE),
                    group
            );
        }
        if (spec.manaRegenBonus != 0.0D) {
            result = result.withModifierAdded(
                    PerkAttributes.MANA_REGEN_BONUS,
                    new AttributeModifier(ResourceLocation.fromNamespaceAndPath(spec.id.getNamespace(), spec.id.getPath() + "_mana_regen"), spec.manaRegenBonus, AttributeModifier.Operation.ADD_VALUE),
                    group
            );
        }
        if (spec.spellPowerBonus != 0.0D) {
            result = result.withModifierAdded(
                    PerkAttributes.SPELL_DAMAGE_BONUS,
                    new AttributeModifier(ResourceLocation.fromNamespaceAndPath(spec.id.getNamespace(), spec.id.getPath() + "_spell_power"), spec.spellPowerBonus, AttributeModifier.Operation.ADD_VALUE),
                    group
            );
        }
        return result;
    }

    static void tickManaRepair(ItemStack stack, Level level, Entity entity) {
        if (level.isClientSide || stack.getDamageValue() <= 0 || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (level.getGameTime() % 200L != 0L) {
            return;
        }
        ManaCap cap = CapabilityRegistry.getMana(living);
        if (cap != null && cap.getCurrentMana() >= 20.0D) {
            cap.removeMana(20.0D);
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - 1));
        }
    }

    // --- 默认标准原版护甲模型实现 ---
    public static class CustomVanillaMagicArmorItem extends ArmorItem implements IManaDiscountEquipment {
        private final MagicArmorItemBuilder spec;

        public CustomVanillaMagicArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties, MagicArmorItemBuilder spec) {
            super(material, type, properties);
            this.spec = spec;
        }

        @Override
        public @NotNull ItemAttributeModifiers getDefaultAttributeModifiers(@NotNull ItemStack stack) {
            return appendBonusAttributes(super.getDefaultAttributeModifiers(stack), spec, getEquipmentSlot());
        }

        @Override
        public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slotId, boolean isSelected) {
            super.inventoryTick(stack, level, entity, slotId, isSelected);
            if (spec.manaRepair) {
                tickManaRepair(stack, level, entity);
            }
        }

        @Override
        public int getManaDiscount(ItemStack stack, Spell spell) {
            return spec.manaDiscount;
        }
    }

    // --- 3D GeckoLib 魔艺护甲实现（预设 3 套法袍或自定义 .geo.json） ---
    public static class CustomGeoMagicArmorItem extends AnimatedMagicArmor implements IManaDiscountEquipment {
        private final MagicArmorItemBuilder spec;

        public CustomGeoMagicArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties, GeoModel<AnimatedMagicArmor> model, MagicArmorItemBuilder spec) {
            super(material, type, properties, model);
            this.spec = spec;
        }

        @Override
        public @NotNull ItemAttributeModifiers getDefaultAttributeModifiers(@NotNull ItemStack stack) {
            return appendBonusAttributes(super.getDefaultAttributeModifiers(stack), spec, getEquipmentSlot());
        }

        @Override
        public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slotId, boolean isSelected) {
            if (spec.manaRepair) {
                super.inventoryTick(stack, level, entity, slotId, isSelected);
            }
        }

        @Override
        public int getManaDiscount(ItemStack stack, Spell spell) {
            return spec.manaDiscount;
        }

        @Override
        public int getMinTier() {
            return spec.initialTier;
        }

        @Override
        public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
            if (spec.customArmorTexture != null) {
                return spec.customArmorTexture;
            }
            if (this.model instanceof GenericModel<?>) {
                return super.getArmorTexture(stack, entity, slot, layer, innerModel);
            }
            return ArsNouveau.prefix("textures/armor/medium_armor_purple.png");
        }

        @Override
        public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
            if (spec.customArmorTexture == null && spec.customGeoModel == null) {
                super.createGeoRenderer(consumer);
                return;
            }
            consumer.accept(new GeoRenderProvider() {
                private ArmorRenderer renderer;

                @Override
                public <T extends LivingEntity> @NotNull HumanoidModel<?> getGeoArmorRenderer(@Nullable T livingEntity, ItemStack itemStack, @Nullable EquipmentSlot equipmentSlot, @Nullable HumanoidModel<T> original) {
                    if (this.renderer == null) {
                        this.renderer = new CustomTextureArmorRenderer(getArmorModel(), spec.customArmorTexture);
                    }
                    return this.renderer;
                }
            });
        }
    }

    private static class CustomTextureArmorRenderer extends ArmorRenderer {
        @Nullable
        private final ResourceLocation fixedTexture;

        CustomTextureArmorRenderer(GeoModel<AnimatedMagicArmor> model, @Nullable ResourceLocation fixedTexture) {
            super(model);
            this.fixedTexture = fixedTexture;
        }

        @Override
        public ResourceLocation getTextureLocation(AnimatedMagicArmor animatable) {
            return fixedTexture != null ? fixedTexture : super.getTextureLocation(animatable);
        }
    }

    private static class CustomArmorGeoModel extends GeoModel<AnimatedMagicArmor> {
        private final ResourceLocation modelLoc;
        private final ResourceLocation textureLoc;
        private final ResourceLocation animLoc;

        CustomArmorGeoModel(ResourceLocation modelLoc, ResourceLocation textureLoc, ResourceLocation animLoc) {
            this.modelLoc = modelLoc;
            this.textureLoc = textureLoc;
            this.animLoc = animLoc;
        }

        @Override
        public ResourceLocation getModelResource(AnimatedMagicArmor animatable) {
            return modelLoc;
        }

        @Override
        public ResourceLocation getTextureResource(AnimatedMagicArmor animatable) {
            return textureLoc;
        }

        @Override
        public ResourceLocation getAnimationResource(AnimatedMagicArmor animatable) {
            return animLoc;
        }
    }

    public static class Helmet extends MagicArmorItemBuilder {
        public Helmet(ResourceLocation id) {
            super(id, ArmorItem.Type.HELMET);
        }
    }

    public static class Chestplate extends MagicArmorItemBuilder {
        public Chestplate(ResourceLocation id) {
            super(id, ArmorItem.Type.CHESTPLATE);
        }
    }

    public static class Leggings extends MagicArmorItemBuilder {
        public Leggings(ResourceLocation id) {
            super(id, ArmorItem.Type.LEGGINGS);
        }
    }

    public static class Boots extends MagicArmorItemBuilder {
        public Boots(ResourceLocation id) {
            super(id, ArmorItem.Type.BOOTS);
        }
    }
}
