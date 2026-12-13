package com.hp.arsjs.kubejs.custom;

import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import dev.latvian.mods.kubejs.event.EventJS;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 启动期天赋槽挂载事件（ArsStartupEvents.perkSlots，1.20.1 Forge）：
 * 允许为任意原版护甲、其他模组护甲或 KubeJS 自定义护甲挂载新生魔艺 1~3 阶天赋槽（魔艺之线槽位）。
 */
public final class CustomPerkSlotsEventJS extends EventJS {
    private final Map<ResourceLocation, List<List<PerkSlot>>> registrations = new LinkedHashMap<>();

    public void register(String itemId, List<?> tieredSlots) {
        if (itemId == null || itemId.isBlank() || tieredSlots == null || tieredSlots.isEmpty()) {
            return;
        }
        ResourceLocation id = new ResourceLocation(itemId.trim());
        List<List<PerkSlot>> parsed = parseTieredSlots(tieredSlots);
        if (!parsed.isEmpty()) {
            registrations.put(id, parsed);
        }
    }

    public void registerDefault(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return;
        }
        registrations.put(new ResourceLocation(itemId.trim()), defaultTieredSlots());
    }

    public Map<ResourceLocation, List<List<PerkSlot>>> getRegistrations() {
        return registrations;
    }

    public static List<List<PerkSlot>> defaultTieredSlots() {
        return List.of(
                List.of(PerkSlot.ONE),
                List.of(PerkSlot.ONE, PerkSlot.TWO),
                List.of(PerkSlot.ONE, PerkSlot.TWO, PerkSlot.THREE)
        );
    }

    public static List<List<PerkSlot>> parseTieredSlots(List<?> raw) {
        List<List<PerkSlot>> tiers = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return defaultTieredSlots();
        }
        if (!(raw.get(0) instanceof List<?>)) {
            tiers.add(parseSingleTier(raw));
            return tiers;
        }
        for (Object tierObj : raw) {
            if (tierObj instanceof List<?> slotList) {
                tiers.add(parseSingleTier(slotList));
            }
        }
        return tiers.isEmpty() ? defaultTieredSlots() : tiers;
    }

    private static List<PerkSlot> parseSingleTier(List<?> slotList) {
        List<PerkSlot> slots = new ArrayList<>();
        for (Object entry : slotList) {
            if (entry instanceof PerkSlot ps) {
                slots.add(ps);
            } else if (entry instanceof Number num) {
                slots.add(toPerkSlot(num.intValue()));
            } else if (entry instanceof CharSequence seq) {
                try {
                    slots.add(toPerkSlot(Integer.parseInt(seq.toString().trim())));
                } catch (NumberFormatException ignored) {
                    slots.add(PerkSlot.ONE);
                }
            }
        }
        return slots;
    }

    private static PerkSlot toPerkSlot(int value) {
        return switch (value) {
            case 2 -> PerkSlot.TWO;
            case 3 -> PerkSlot.THREE;
            default -> PerkSlot.ONE;
        };
    }
}
