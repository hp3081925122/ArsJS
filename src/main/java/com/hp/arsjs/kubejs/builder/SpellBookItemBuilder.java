package com.hp.arsjs.kubejs.builder;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.mana.IManaDiscountEquipment;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.registry.SpellCasterRegistry;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellCaster;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;
import com.hollingsworth.arsnouveau.client.renderer.item.SpellBookModel;
import com.hollingsworth.arsnouveau.client.renderer.item.SpellBookRenderer;
import com.hollingsworth.arsnouveau.common.items.SpellBook;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hp.arsjs.ArsJS;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.item.ItemBuilder;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * 自定义新生魔艺法术书 Builder（'ars_nouveau:spell_book'）：
 * 原生继承 SpellBook（完整支持 C 键编纂界面、V 键轮盘、快捷施法、抄写台铭刻、Curios 槽位、16 色染色与 3D 开合动画），
 * 额外支持自定义阶位（含 >3 的高阶）、槽位上限、魔力减免、最大魔力/回复/法术伤害加成以及自定义 3D 贴图/模型。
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

    /**
     * 自定义 3D 书本渲染贴图（如 'kubejs:textures/item/void_book.png'），不填则沿用原版可染色 3D 书本贴图。
     */
    public SpellBookItemBuilder bookTexture(String texture) {
        if (texture != null && !texture.isBlank()) {
            this.bookTexture = normalizeTexture(texture.trim());
        }
        return this;
    }

    /**
     * 自定义 GeckoLib 3D 模型路径（展开与闭合共用同一路径，或用重载分别指定）。
     */
    public SpellBookItemBuilder geoModel(String geoPath) {
        if (geoPath != null && !geoPath.isBlank()) {
            ResourceLocation rl = ResourceLocation.parse(geoPath.trim());
            this.openGeoModel = rl;
            this.closedGeoModel = rl;
        }
        return this;
    }

    public SpellBookItemBuilder geoModel(String openGeoPath, String closedGeoPath) {
        if (openGeoPath != null && !openGeoPath.isBlank()) {
            this.openGeoModel = ResourceLocation.parse(openGeoPath.trim());
        }
        if (closedGeoPath != null && !closedGeoPath.isBlank()) {
            this.closedGeoModel = ResourceLocation.parse(closedGeoPath.trim());
        }
        return this;
    }

    private static ResourceLocation normalizeTexture(String raw) {
        ResourceLocation rl = ResourceLocation.parse(raw);
        String path = rl.getPath();
        if (!path.startsWith("textures/")) {
            path = "textures/" + path;
        }
        if (!path.endsWith(".png")) {
            path = path + ".png";
        }
        return ResourceLocation.fromNamespaceAndPath(rl.getNamespace(), path);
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
        return SpellTier.createTier(ArsJS.id("tier_" + bookTier), bookTier, SpellTier.THREE.docInfo);
    }

    @Override
    public Item createObject() {
        Item.Properties props = createItemProperties()
                .stacksTo(1)
                .component(DataComponents.BASE_COLOR, defaultColor)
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
        return new CustomSpellBookItem(props, resolveSpellTier(), this);
    }

    @Override
    public void generateAssets(KubeAssetGenerator generator) {
        if (parentModel != null || modelGenerator != null) {
            super.generateAssets(generator);
            return;
        }
        // 继承原版初阶法术书的 builtin/entity 与全部 display 变换，保证 3D 开合动画书本在 GUI/手持角度完全正确
        generator.itemModel(id, model -> model.parent(ArsNouveau.prefix("item/novice_spell_book")));
    }

    public static class CustomSpellBookItem extends SpellBook implements IManaDiscountEquipment {
        private final SpellBookItemBuilder spec;

        public CustomSpellBookItem(Item.Properties properties, SpellTier tier, SpellBookItemBuilder spec) {
            super(properties, tier);
            this.spec = spec;
        }

        @Override
        public int getManaDiscount(ItemStack stack, Spell spell) {
            return spec.manaDiscount;
        }

        @Override
        public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
            if (spec.bookTexture == null && spec.openGeoModel == null && spec.closedGeoModel == null) {
                super.createGeoRenderer(consumer);
                return;
            }
            consumer.accept(new GeoRenderProvider() {
                private SpellBookRenderer renderer;

                @Override
                public @NotNull BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                    if (this.renderer == null) {
                        this.renderer = new CustomSpellBookRenderer(spec);
                    }
                    return this.renderer;
                }
            });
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
