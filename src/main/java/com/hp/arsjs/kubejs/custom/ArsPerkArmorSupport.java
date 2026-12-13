package com.hp.arsjs.kubejs.custom;

import com.google.common.collect.Multimap;
import com.hollingsworth.arsnouveau.api.perk.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.api.perk.IPerkHolder;
import com.hollingsworth.arsnouveau.api.perk.ITickablePerk;
import com.hollingsworth.arsnouveau.api.perk.PerkInstance;
import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import com.hollingsworth.arsnouveau.api.registry.PerkRegistry;
import com.hollingsworth.arsnouveau.api.util.PerkUtil;
import com.hollingsworth.arsnouveau.common.armor.AnimatedMagicArmor;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.kubejs.ArsStartupEvents;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 任意护甲天赋槽（Perk Slots）运行时支持中心（1.20.1 Forge）：
 * 1. 通过 PerkRegistry.registerPerkProvider(item, stack -> new ArmorPerkHolder(stack, slots)) 将任意护甲接入改造台与升阶体系；
 * 2. 通过 ItemAttributeModifierEvent / ItemTooltipEvent / TickEvent.PlayerTickEvent 让非 AnimatedMagicArmor 护甲完整吃满线槽属性、Tooltip 与 ITickablePerk 效果。
 */
public final class ArsPerkArmorSupport {
    private static final AtomicBoolean SLOTS_COLLECTED = new AtomicBoolean(false);
    private static final Map<ResourceLocation, BuilderArmorConfig> BUILDER_ARMOR_CONFIGS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, List<List<PerkSlot>>> EXTERNAL_PERK_SLOTS = new LinkedHashMap<>();

    private record BuilderArmorConfig(List<List<PerkSlot>> slots, int initialTier, DyeColor defaultColor) {
    }

    private ArsPerkArmorSupport() {
    }

    public static void registerListeners(IEventBus modEventBus) {
        modEventBus.addListener(ArsPerkArmorSupport::onCommonSetup);

        MinecraftForge.EVENT_BUS.addListener(ArsPerkArmorSupport::onItemAttributeModifiers);
        MinecraftForge.EVENT_BUS.addListener(ArsPerkArmorSupport::onItemTooltip);
        MinecraftForge.EVENT_BUS.addListener(ArsPerkArmorSupport::onPlayerTick);
    }

    public static void registerBuilderPerkSlots(ResourceLocation itemId, List<List<PerkSlot>> slots) {
        registerBuilderArmor(itemId, slots, 0, DyeColor.PURPLE);
    }

    public static void registerBuilderArmor(ResourceLocation itemId, List<List<PerkSlot>> slots, int initialTier, DyeColor defaultColor) {
        if (itemId != null && slots != null && !slots.isEmpty()) {
            int clampedTier = Math.max(0, Math.min(slots.size() - 1, initialTier));
            DyeColor color = defaultColor != null ? defaultColor : DyeColor.PURPLE;
            BUILDER_ARMOR_CONFIGS.put(itemId, new BuilderArmorConfig(slots, clampedTier, color));
        }
    }

    public static void ensureStartupCollected() {
        if (!SLOTS_COLLECTED.compareAndSet(false, true)) {
            return;
        }
        if (ArsStartupEvents.PERK_SLOTS.hasListeners()) {
            CustomPerkSlotsEventJS event = new CustomPerkSlotsEventJS();
            try {
                ArsStartupEvents.PERK_SLOTS.post(ScriptType.STARTUP, event);
                EXTERNAL_PERK_SLOTS.putAll(event.getRegistrations());
            } catch (Exception ex) {
                ArsJS.LOGGER.error("[ArsJS] Error executing ArsStartupEvents.perkSlots", ex);
            }
        }
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        ensureStartupCollected();
        event.enqueueWork(() -> {
            int count = 0;
            for (Map.Entry<ResourceLocation, BuilderArmorConfig> entry : BUILDER_ARMOR_CONFIGS.entrySet()) {
                Item item = ForgeRegistries.ITEMS.getValue(entry.getKey());
                if (item != null && ForgeRegistries.ITEMS.containsKey(entry.getKey())) {
                    BuilderArmorConfig cfg = entry.getValue();
                    PerkRegistry.registerPerkProvider(item, stack -> new ConfiguredArmorPerkHolder(stack, cfg.slots(), cfg.initialTier(), cfg.defaultColor()));
                    count++;
                }
            }
            for (Map.Entry<ResourceLocation, List<List<PerkSlot>>> entry : EXTERNAL_PERK_SLOTS.entrySet()) {
                Item item = ForgeRegistries.ITEMS.getValue(entry.getKey());
                if (item != null && ForgeRegistries.ITEMS.containsKey(entry.getKey())) {
                    List<List<PerkSlot>> slots = entry.getValue();
                    PerkRegistry.registerPerkProvider(item, stack -> new ArmorPerkHolder(stack, slots));
                    count++;
                } else {
                    ArsJS.LOGGER.warn("[ArsJS] perkSlots target item not found in registry: {}", entry.getKey());
                }
            }
            if (count > 0) {
                ArsJS.LOGGER.info("[ArsJS] Registered PerkRegistry slot providers for {} armor items (1.20.1)", count);
            }
        });
    }

    private static void onItemAttributeModifiers(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || stack.getItem() instanceof AnimatedMagicArmor) {
            return;
        }
        EquipmentSlot expectedSlot = resolveEquipmentSlot(stack);
        if (expectedSlot == null || event.getSlotType() != expectedSlot) {
            return;
        }
        IPerkHolder<ItemStack> holder = PerkUtil.getPerkHolder(stack);
        if (holder == null || holder.isEmpty()) {
            return;
        }
        for (PerkInstance instance : holder.getPerkInstances()) {
            Multimap<Attribute, AttributeModifier> mods = instance.getPerk().getModifiers(expectedSlot, stack, instance.getSlot().value);
            for (Map.Entry<Attribute, AttributeModifier> entry : mods.entries()) {
                event.addModifier(entry.getKey(), entry.getValue());
            }
        }
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || stack.getItem() instanceof AnimatedMagicArmor) {
            return;
        }
        IPerkHolder<ItemStack> holder = PerkUtil.getPerkHolder(stack);
        if (holder != null) {
            holder.appendPerkTooltip(event.getToolTip(), stack);
        }
    }

    private static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player player = event.player;
        if (player.level().isClientSide) {
            return;
        }
        for (ItemStack armorStack : player.getArmorSlots()) {
            if (armorStack.isEmpty() || armorStack.getItem() instanceof AnimatedMagicArmor) {
                continue;
            }
            IPerkHolder<ItemStack> holder = PerkUtil.getPerkHolder(armorStack);
            if (holder == null || holder.isEmpty()) {
                continue;
            }
            for (PerkInstance instance : holder.getPerkInstances()) {
                if (instance.getPerk() instanceof ITickablePerk tickable) {
                    tickable.tick(armorStack, player.level(), player, instance);
                }
            }
        }
    }

    private static EquipmentSlot resolveEquipmentSlot(ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem armor) {
            return armor.getEquipmentSlot();
        }
        return null;
    }

    /**
     * 支持初始阶位（initialTier）与默认染色（defaultColor）的护甲天赋容器：
     * 在物品无 NBT（例如 /give 或合成产物）时自动生效，且后续升阶或重新染色后优先保留 NBT 中的新值。
     */
    public static final class ConfiguredArmorPerkHolder extends ArmorPerkHolder {
        private final int initialTier;
        private final String defaultColorName;
        private final boolean hasExplicitColor;

        public ConfiguredArmorPerkHolder(ItemStack stack, List<List<PerkSlot>> slotsForTier, int initialTier, DyeColor defaultColor) {
            super(stack, slotsForTier);
            this.initialTier = Math.max(0, Math.min(slotsForTier.size() - 1, initialTier));
            this.defaultColorName = (defaultColor != null ? defaultColor : DyeColor.PURPLE).getName();
            CompoundTag tag = getItemTag(stack);
            this.hasExplicitColor = tag != null && tag.contains("color") && !tag.getString("color").isEmpty();
        }

        @Override
        public int getTier() {
            return Math.max(super.getTier(), initialTier);
        }

        @Override
        public String getColor() {
            String raw = super.getColor();
            if (!hasExplicitColor && (raw == null || raw.isEmpty() || DyeColor.PURPLE.getName().equals(raw))) {
                return defaultColorName;
            }
            return raw;
        }
    }
}
