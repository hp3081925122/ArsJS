package com.hp.arsjs.kubejs.custom;

import com.hollingsworth.arsnouveau.api.perk.ITickablePerk;
import com.hollingsworth.arsnouveau.api.perk.PerkInstance;
import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import com.hollingsworth.arsnouveau.api.registry.PerkRegistry;
import com.hollingsworth.arsnouveau.api.util.PerkUtil;
import com.hollingsworth.arsnouveau.common.armor.AnimatedMagicArmor;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.kubejs.ArsStartupEvents;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 任意护甲天赋槽（Perk Slots）运行时支持中心：
 * 1. 收集 ArsStartupEvents.perkSlots 与自定义魔艺护甲 Builder 的槽位配置并注册到 PerkRegistry；
 * 2. 通过 ModifyDefaultComponentsEvent 为目标非魔艺护甲自动附加默认 ARMOR_PERKS 组件，使其可直接进入改造台与升阶配方；
 * 3. 通过 ItemAttributeModifierEvent / ItemTooltipEvent / PlayerTickEvent 让普通护甲完整吃满魔艺之线的属性、Tooltip 与 ITickablePerk 效果。
 */
public final class ArsPerkArmorSupport {
    private static final AtomicBoolean SLOTS_COLLECTED = new AtomicBoolean(false);
    private static final Map<ResourceLocation, List<List<PerkSlot>>> BUILDER_PERK_SLOTS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, List<List<PerkSlot>>> EXTERNAL_PERK_SLOTS = new LinkedHashMap<>();

    private ArsPerkArmorSupport() {
    }

    public static void registerModBusListeners(IEventBus modEventBus) {
        modEventBus.addListener(ArsPerkArmorSupport::onModifyDefaultComponents);
        modEventBus.addListener(ArsPerkArmorSupport::onCommonSetup);

        NeoForge.EVENT_BUS.addListener(ArsPerkArmorSupport::onItemAttributeModifiers);
        NeoForge.EVENT_BUS.addListener(ArsPerkArmorSupport::onItemTooltip);
        NeoForge.EVENT_BUS.addListener(ArsPerkArmorSupport::onPlayerTick);
    }

    public static void registerBuilderPerkSlots(ResourceLocation itemId, List<List<PerkSlot>> slots) {
        if (itemId != null && slots != null && !slots.isEmpty()) {
            BUILDER_PERK_SLOTS.put(itemId, slots);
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

    private static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        ensureStartupCollected();
        if (EXTERNAL_PERK_SLOTS.isEmpty()) {
            return;
        }
        for (ResourceLocation itemId : EXTERNAL_PERK_SLOTS.keySet()) {
            if (!BuiltInRegistries.ITEM.containsKey(itemId)) {
                continue;
            }
            Item item = BuiltInRegistries.ITEM.get(itemId);
            if (!(item instanceof AnimatedMagicArmor)) {
                event.modify(item, builder -> builder.set(DataComponentRegistry.ARMOR_PERKS.get(), new ArmorPerkHolder()));
            }
        }
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        ensureStartupCollected();
        event.enqueueWork(() -> {
            int count = 0;
            for (Map.Entry<ResourceLocation, List<List<PerkSlot>>> entry : BUILDER_PERK_SLOTS.entrySet()) {
                if (BuiltInRegistries.ITEM.containsKey(entry.getKey())) {
                    PerkRegistry.registerPerkProvider(BuiltInRegistries.ITEM.get(entry.getKey()), entry.getValue());
                    count++;
                }
            }
            for (Map.Entry<ResourceLocation, List<List<PerkSlot>>> entry : EXTERNAL_PERK_SLOTS.entrySet()) {
                if (BuiltInRegistries.ITEM.containsKey(entry.getKey())) {
                    PerkRegistry.registerPerkProvider(BuiltInRegistries.ITEM.get(entry.getKey()), entry.getValue());
                    count++;
                } else {
                    ArsJS.LOGGER.warn("[ArsJS] perkSlots target item not found in registry: {}", entry.getKey());
                }
            }
            if (count > 0) {
                ArsJS.LOGGER.info("[ArsJS] Registered PerkRegistry slot providers for {} armor items", count);
            }
        });
    }

    /**
     * 为挂载了 ARMOR_PERKS 的非 AnimatedMagicArmor 护甲注入所镶嵌魔艺之线的属性加成。
     */
    private static void onItemAttributeModifiers(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || stack.getItem() instanceof AnimatedMagicArmor) {
            return;
        }
        ArmorPerkHolder holder = PerkUtil.getPerkHolder(stack);
        if (holder == null || holder.isEmpty()) {
            return;
        }
        EquipmentSlotGroup slotGroup = resolveSlotGroup(stack);
        ItemAttributeModifiers computed = ItemAttributeModifiers.EMPTY;
        for (PerkInstance instance : holder.getPerkInstances(stack)) {
            computed = instance.getPerk().applyAttributeModifiers(computed, stack, instance.getSlot().value(), slotGroup);
        }
        for (ItemAttributeModifiers.Entry entry : computed.modifiers()) {
            event.addModifier(entry.attribute(), entry.modifier(), entry.slot());
        }
    }

    /**
     * 为挂载了 ARMOR_PERKS 的非 AnimatedMagicArmor 护甲追加魔艺之线槽位 Tooltip。
     */
    private static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || stack.getItem() instanceof AnimatedMagicArmor) {
            return;
        }
        ArmorPerkHolder holder = PerkUtil.getPerkHolder(stack);
        if (holder != null && PerkRegistry.getPerkProvider(stack) != null) {
            holder.appendPerkTooltip(event.getToolTip(), stack);
        }
    }

    /**
     * 为穿戴的非 AnimatedMagicArmor 护甲上镶嵌的 ITickablePerk 执行服务端 tick。
     */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        for (ItemStack armorStack : player.getArmorSlots()) {
            if (armorStack.isEmpty() || armorStack.getItem() instanceof AnimatedMagicArmor) {
                continue;
            }
            ArmorPerkHolder holder = PerkUtil.getPerkHolder(armorStack);
            if (holder == null || holder.isEmpty()) {
                continue;
            }
            for (PerkInstance instance : holder.getPerkInstances(armorStack)) {
                if (instance.getPerk() instanceof ITickablePerk tickable) {
                    tickable.tick(armorStack, player.level(), player, instance);
                }
            }
        }
    }

    private static EquipmentSlotGroup resolveSlotGroup(ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem armor) {
            return EquipmentSlotGroup.bySlot(armor.getEquipmentSlot());
        }
        return EquipmentSlotGroup.ARMOR;
    }
}
