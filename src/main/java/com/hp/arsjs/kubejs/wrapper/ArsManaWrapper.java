package com.hp.arsjs.kubejs.wrapper;

import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.api.familiar.AbstractFamiliarHolder;
import com.hollingsworth.arsnouveau.api.mana.IManaCap;
import com.hollingsworth.arsnouveau.api.registry.FamiliarRegistry;
import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.util.ManaUtil;
import com.hollingsworth.arsnouveau.common.capability.FamiliarData;
import com.hollingsworth.arsnouveau.common.capability.IPlayerCap;
import com.hollingsworth.arsnouveau.common.network.Networking;
import com.hollingsworth.arsnouveau.common.network.PacketSyncPlayerCap;
import com.hollingsworth.arsnouveau.common.network.PacketUpdateMana;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.hp.arsjs.ArsJS;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 魔力与玩家魔艺进度工具绑定（ArsMana，1.20.1 Forge）：读写魔力、最大魔力、回复速率、书本阶位、已解锁魔符与魔宠并同步客户端。
 */
public final class ArsManaWrapper {
    private ArsManaWrapper() {
    }

    public static double get(LivingEntity entity) {
        IManaCap cap = getManaCap(entity);
        return cap != null ? cap.getCurrentMana() : 0.0D;
    }

    public static int getMax(LivingEntity entity) {
        if (entity == null) {
            return 0;
        }
        if (entity instanceof Player player) {
            return ManaUtil.getMaxMana(player);
        }
        IManaCap cap = getManaCap(entity);
        return cap != null ? cap.getMaxMana() : 0;
    }

    public static double set(LivingEntity entity, double amount) {
        IManaCap cap = getManaCap(entity);
        if (cap == null) {
            return 0.0D;
        }
        double result = cap.setMana(Math.max(0.0D, amount));
        syncMana(entity, cap);
        return result;
    }

    public static double add(LivingEntity entity, double amount) {
        IManaCap cap = getManaCap(entity);
        if (cap == null) {
            return 0.0D;
        }
        double result = cap.addMana(amount);
        syncMana(entity, cap);
        return result;
    }

    public static double remove(LivingEntity entity, double amount) {
        IManaCap cap = getManaCap(entity);
        if (cap == null) {
            return 0.0D;
        }
        double result = cap.removeMana(amount);
        syncMana(entity, cap);
        return result;
    }

    public static double getRegen(Player player) {
        return player != null ? ManaUtil.getManaRegen(player) : 0.0D;
    }

    public static int getBookTier(LivingEntity entity) {
        IManaCap cap = getManaCap(entity);
        return cap != null ? cap.getBookTier() : 0;
    }

    public static void setBookTier(LivingEntity entity, int tier) {
        IManaCap cap = getManaCap(entity);
        if (cap != null) {
            cap.setBookTier(Math.max(0, tier));
            syncMana(entity, cap);
        }
    }

    public static int getGlyphBonus(LivingEntity entity) {
        IManaCap cap = getManaCap(entity);
        return cap != null ? cap.getGlyphBonus() : 0;
    }

    public static void setGlyphBonus(LivingEntity entity, int bonus) {
        IManaCap cap = getManaCap(entity);
        if (cap != null) {
            cap.setGlyphBonus(Math.max(0, bonus));
            syncMana(entity, cap);
        }
    }

    // --- 玩家魔符解锁管理 ---

    public static boolean hasGlyph(LivingEntity entity, String glyphId) {
        IPlayerCap cap = getPlayerCap(entity);
        AbstractSpellPart part = resolveGlyph(glyphId);
        return cap != null && part != null && cap.knowsGlyph(part);
    }

    public static boolean unlockGlyph(LivingEntity entity, String glyphId) {
        IPlayerCap cap = getPlayerCap(entity);
        AbstractSpellPart part = resolveGlyph(glyphId);
        if (cap == null || part == null) {
            return false;
        }
        boolean unlocked = cap.unlockGlyph(part);
        syncPlayerData(entity, cap);
        return unlocked;
    }

    public static boolean forgetGlyph(LivingEntity entity, String glyphId) {
        IPlayerCap cap = getPlayerCap(entity);
        AbstractSpellPart part = resolveGlyph(glyphId);
        if (cap == null || part == null) {
            return false;
        }
        List<AbstractSpellPart> updated = new ArrayList<>(cap.getKnownGlyphs());
        boolean removed = updated.removeIf(p -> p.getRegistryName().equals(part.getRegistryName()));
        if (removed) {
            cap.setKnownGlyphs(updated);
            syncPlayerData(entity, cap);
        }
        return removed;
    }

    public static int unlockAllGlyphs(LivingEntity entity) {
        IPlayerCap cap = getPlayerCap(entity);
        if (cap == null) {
            return 0;
        }
        int count = 0;
        for (AbstractSpellPart part : GlyphRegistry.getSpellpartMap().values()) {
            if (cap.unlockGlyph(part)) {
                count++;
            }
        }
        syncPlayerData(entity, cap);
        return count;
    }

    public static List<String> getKnownGlyphs(LivingEntity entity) {
        IPlayerCap cap = getPlayerCap(entity);
        if (cap == null) {
            return List.of();
        }
        List<String> ids = new ArrayList<>();
        for (AbstractSpellPart part : cap.getKnownGlyphs()) {
            ids.add(part.getRegistryName().toString());
        }
        return ids;
    }

    // --- 玩家魔宠解锁管理 ---

    public static boolean ownsFamiliar(LivingEntity entity, String familiarId) {
        IPlayerCap cap = getPlayerCap(entity);
        AbstractFamiliarHolder holder = resolveFamiliar(familiarId);
        return cap != null && holder != null && cap.ownsFamiliar(holder);
    }

    public static boolean unlockFamiliar(LivingEntity entity, String familiarId) {
        IPlayerCap cap = getPlayerCap(entity);
        AbstractFamiliarHolder holder = resolveFamiliar(familiarId);
        if (cap == null || holder == null) {
            return false;
        }
        boolean unlocked = cap.unlockFamiliar(holder);
        syncPlayerData(entity, cap);
        return unlocked;
    }

    public static List<String> getUnlockedFamiliars(LivingEntity entity) {
        IPlayerCap cap = getPlayerCap(entity);
        if (cap == null) {
            return List.of();
        }
        Collection<FamiliarData> data = cap.getUnlockedFamiliars();
        List<String> ids = new ArrayList<>(data.size());
        for (FamiliarData fd : data) {
            ids.add(fd.entityTag.getString("id"));
        }
        return ids;
    }

    private static IManaCap getManaCap(LivingEntity entity) {
        return entity != null ? CapabilityRegistry.getMana(entity).orElse(null) : null;
    }

    private static IPlayerCap getPlayerCap(LivingEntity entity) {
        return entity != null ? CapabilityRegistry.getPlayerDataCap(entity).orElse(null) : null;
    }

    private static AbstractSpellPart resolveGlyph(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return null;
        }
        String trimmed = rawId.trim();
        ResourceLocation id = trimmed.contains(":") ? new ResourceLocation(trimmed) : ArsJS.arsId(trimmed);
        return GlyphRegistry.getSpellPart(id);
    }

    private static AbstractFamiliarHolder resolveFamiliar(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return null;
        }
        String trimmed = rawId.trim();
        ResourceLocation id = trimmed.contains(":") ? new ResourceLocation(trimmed) : ArsJS.arsId(trimmed);
        return FamiliarRegistry.getFamiliarHolderMap().get(id);
    }

    private static void syncMana(LivingEntity entity, IManaCap cap) {
        if (entity instanceof ServerPlayer serverPlayer) {
            Networking.sendToPlayerClient(
                    new PacketUpdateMana(cap.getCurrentMana(), cap.getMaxMana(), cap.getGlyphBonus(), cap.getBookTier()),
                    serverPlayer
            );
        }
    }

    private static void syncPlayerData(LivingEntity entity, IPlayerCap cap) {
        if (entity instanceof ServerPlayer serverPlayer) {
            Networking.sendToPlayerClient(new PacketSyncPlayerCap(cap.serializeNBT()), serverPlayer);
        }
    }
}
