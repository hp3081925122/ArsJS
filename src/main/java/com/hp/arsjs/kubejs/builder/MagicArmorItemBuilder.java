package com.hp.arsjs.kubejs.builder;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.mana.IManaCap;
import com.hollingsworth.arsnouveau.api.mana.IManaDiscountEquipment;
import com.hollingsworth.arsnouveau.api.perk.IPerkHolder;
import com.hollingsworth.arsnouveau.api.perk.ITickablePerk;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.perk.PerkInstance;
import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.util.PerkUtil;
import com.hollingsworth.arsnouveau.client.renderer.item.ArmorRenderer;
import com.hollingsworth.arsnouveau.client.renderer.tile.GenericModel;
import com.hollingsworth.arsnouveau.common.armor.AnimatedMagicArmor;
import com.hollingsworth.arsnouveau.common.armor.Materials;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.kubejs.custom.ArsPerkArmorSupport;
import com.hp.arsjs.kubejs.custom.CustomPerkSlotsEventJS;
import dev.latvian.mods.kubejs.generator.AssetJsonGenerator;
import dev.latvian.mods.kubejs.item.custom.ArmorItemBuilder;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import dev.latvian.mods.kubejs.item.MutableArmorTier;

/**
 * 自定义带天赋槽魔艺护甲 Builder（'ars_nouveau:helmet' / 'chestplate' / 'leggings' / 'boots'，1.20.1 Forge）：
 * 完整支持三档模型（默认原版护甲模型、.geoPreset('light'|'medium'|'heavy') 3D 法袍、.geoModel(...) 自定义 3D 盔甲）。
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

    public transient String geoPreset = null;
    public transient ResourceLocation customGeoModel = null;
    public transient ResourceLocation customArmorTexture = null;
    public transient ResourceLocation customGeoAnimation = null;
    public transient boolean hasCustomArmorTier = false;

    protected MagicArmorItemBuilder(ResourceLocation id, ArmorItem.Type armorType) {
        super(id, armorType);
    }

    @Override
    public ArmorItemBuilder tier(ArmorMaterial material) {
        this.hasCustomArmorTier = true;
        return super.tier(material);
    }

    @Override
    public ArmorItemBuilder modifyTier(Consumer<MutableArmorTier> callback) {
        this.hasCustomArmorTier = true;
        return super.modifyTier(callback);
    }

    public MagicArmorItemBuilder perkSlots(List<?> tieredSlots) {
        this.perkSlots = CustomPerkSlotsEventJS.parseTieredSlots(tieredSlots);
        return this;
    }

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

    public MagicArmorItemBuilder geoPreset(String preset) {
        if (preset != null && !preset.isBlank()) {
            this.geoPreset = preset.trim().toLowerCase(Locale.ROOT);
        }
        return this;
    }

    public MagicArmorItemBuilder geoModel(String geoPath) {
        if (geoPath != null && !geoPath.isBlank()) {
            this.customGeoModel = new ResourceLocation(geoPath.trim());
        }
        return this;
    }

    public MagicArmorItemBuilder armorTexture(String texturePath) {
        if (texturePath != null && !texturePath.isBlank()) {
            ResourceLocation rl = new ResourceLocation(texturePath.trim());
            String path = rl.getPath();
            if (!path.startsWith("textures/")) {
                path = "textures/" + path;
            }
            if (!path.endsWith(".png")) {
                path = path + ".png";
            }
            this.customArmorTexture = new ResourceLocation(rl.getNamespace(), path);
        }
        return this;
    }

    public MagicArmorItemBuilder geoAnimation(String animPath) {
        if (animPath != null && !animPath.isBlank()) {
            this.customGeoAnimation = new ResourceLocation(animPath.trim());
        }
        return this;
    }

    private ArmorMaterial resolveMaterial() {
        if (this.hasCustomArmorTier && this.armorTier != null) {
            return this.armorTier;
        }
        if ("light".equals(geoPreset)) {
            return Materials.LIGHT;
        }
        if ("heavy".equals(geoPreset)) {
            return Materials.HEAVY;
        }
        return Materials.MEDIUM;
    }

    @Override
    public Item createObject() {
        Item.Properties props = createItemProperties().stacksTo(1);
        ArsPerkArmorSupport.registerBuilderArmor(id, perkSlots, initialTier, defaultColor);

        if (geoPreset != null || customGeoModel != null) {
            return new CustomGeoMagicArmorItem(resolveMaterial(), armorType, props, buildGeoModel(), this);
        }
        return new CustomVanillaMagicArmorItem(resolveMaterial(), armorType, props, this);
    }

    private GeoModel<AnimatedMagicArmor> buildGeoModel() {
        if (customGeoModel != null) {
            ResourceLocation tex = customArmorTexture != null
                    ? customArmorTexture
                    : ArsJS.arsId("textures/item/medium_armor/medium_armor_purple.png");
            ResourceLocation anim = customGeoAnimation != null
                    ? customGeoAnimation
                    : ArsJS.arsId("animations/empty.json");
            return new CustomArmorGeoModel(customGeoModel, tex, anim);
        }
        String presetKey = switch (geoPreset == null ? "medium" : geoPreset) {
            case "light" -> "light_armor";
            case "heavy" -> "heavy_armor";
            default -> "medium_armor";
        };
        if (customArmorTexture != null) {
            return new CustomArmorGeoModel(
                    ArsJS.arsId("geo/" + presetKey + ".geo.json"),
                    customArmorTexture,
                    customGeoAnimation != null ? customGeoAnimation : ArsJS.arsId("animations/empty.json")
            );
        }
        return new GenericModel<AnimatedMagicArmor>(presetKey, "item/" + presetKey).withEmptyAnim();
    }

    @Override
    public void generateAssetJsons(AssetJsonGenerator generator) {
        boolean hasCustomModel = modelJson != null || (parentModel != null && !parentModel.isBlank());
        boolean hasCustomTexture = textureJson != null && textureJson.size() > 0;
        if (hasCustomModel || hasCustomTexture) {
            super.generateAssetJsons(generator);
            return;
        }
        if (geoPreset != null) {
            String prefix = switch (geoPreset) {
                case "light" -> "sorcerer";
                case "heavy" -> "battlemage";
                default -> "arcanist";
            };
            String part = switch (armorType) {
                case HELMET -> "hood";
                case CHESTPLATE -> "robes";
                case LEGGINGS -> "leggings";
                case BOOTS -> "boots";
            };
            generator.itemModel(id, model -> model.parent("ars_nouveau:item/" + prefix + "_" + part));
            return;
        }
        super.generateAssetJsons(generator);
    }

    static Multimap<Attribute, AttributeModifier> appendBonusAttributes(Multimap<Attribute, AttributeModifier> base, MagicArmorItemBuilder spec, EquipmentSlot slot, EquipmentSlot expectedSlot) {
        if (slot != expectedSlot || (spec.maxManaBonus == 0.0D && spec.manaRegenBonus == 0.0D && spec.spellPowerBonus == 0.0D)) {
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

    static void tickManaRepair(ItemStack stack, Level level, Entity entity) {
        if (level.isClientSide || stack.getDamageValue() <= 0 || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (level.getGameTime() % 200L != 0L) {
            return;
        }
        IManaCap cap = CapabilityRegistry.getMana(living).orElse(null);
        if (cap != null && cap.getCurrentMana() >= 20.0D) {
            cap.removeMana(20.0D);
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - 1));
        }
    }

    // --- 默认标准原版护甲模型实现 ---
    public static class CustomVanillaMagicArmorItem extends ArmorItem implements IManaDiscountEquipment {
        private final MagicArmorItemBuilder spec;

        public CustomVanillaMagicArmorItem(ArmorMaterial material, Type type, Properties properties, MagicArmorItemBuilder spec) {
            super(material, type, properties);
            this.spec = spec;
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
            return appendBonusAttributes(super.getAttributeModifiers(slot, stack), spec, slot, getEquipmentSlot());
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

        @Override
        public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
            if (spec.customArmorTexture != null) {
                return spec.customArmorTexture.toString();
            }
            // 未显式配置原版护甲材质时，默认回退到 Ars Materials.MEDIUM（无原版 models/armor 贴图），
            // 此处自动兜底至原版铁甲贴图层，避免穿戴时出现紫黑格
            if (!spec.hasCustomArmorTier) {
                int layer = slot == EquipmentSlot.LEGS ? 2 : 1;
                return "minecraft:textures/models/armor/iron_layer_" + layer + ".png";
            }
            return super.getArmorTexture(stack, entity, slot, type);
        }
    }

    // --- 3D GeckoLib 魔艺护甲实现（3 套预设法袍或自定义 .geo.json） ---
    public static class CustomGeoMagicArmorItem extends AnimatedMagicArmor implements IManaDiscountEquipment {
        private final MagicArmorItemBuilder spec;

        public CustomGeoMagicArmorItem(ArmorMaterial material, Type type, Properties properties, GeoModel<AnimatedMagicArmor> model, MagicArmorItemBuilder spec) {
            super(material, type, properties, model);
            this.spec = spec;
        }

        @Override
        public ItemStack getDefaultInstance() {
            ItemStack stack = super.getDefaultInstance();
            if (spec.defaultColor != null && spec.defaultColor != DyeColor.PURPLE) {
                onDye(stack, spec.defaultColor);
            }
            return stack;
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
            return appendBonusAttributes(super.getAttributeModifiers(slot, stack), spec, slot, getEquipmentSlot());
        }

        @Override
        public void onArmorTick(ItemStack stack, Level level, Player player) {
            if (spec.manaRepair) {
                super.onArmorTick(stack, level, player);
                return;
            }
            // 关闭魔力修复时仍需触发护甲上的 ITickablePerk，避免词条周期逻辑失效
            if (level.isClientSide) {
                return;
            }
            IPerkHolder<ItemStack> holder = PerkUtil.getPerkHolder(stack);
            if (holder == null) {
                return;
            }
            for (PerkInstance instance : holder.getPerkInstances()) {
                if (instance.getPerk() instanceof ITickablePerk tickable) {
                    tickable.tick(stack, level, player, instance);
                }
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
        public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
            if (spec.customArmorTexture != null) {
                return spec.customArmorTexture.toString();
            }
            if (this.model instanceof GenericModel<?>) {
                return super.getArmorTexture(stack, entity, slot, type);
            }
            return ArsJS.arsId("textures/item/medium_armor/medium_armor_purple.png").toString();
        }

        @Override
        public void initializeClient(@NotNull Consumer<IClientItemExtensions> consumer) {
            // 注意：Forge 1.20.1 在 Item 构造器内调用 initializeClient，此时 this.spec 尚未赋值，必须延迟到渲染时再读取 this.spec
            consumer.accept(new IClientItemExtensions() {
                private ArmorRenderer renderer;

                @Override
                public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack, EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                    if (this.renderer == null) {
                        if (spec != null && spec.customArmorTexture != null) {
                            this.renderer = new CustomTextureArmorRenderer(getArmorModel(), spec.customArmorTexture);
                        } else {
                            this.renderer = new ArmorRenderer(getArmorModel());
                        }
                    }
                    this.renderer.prepForRender(livingEntity, itemStack, equipmentSlot, original);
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
