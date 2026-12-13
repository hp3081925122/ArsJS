package com.hp.arsjs.kubejs.custom;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hollingsworth.arsnouveau.api.event.EffectResolveEvent;
import com.hollingsworth.arsnouveau.api.event.SpellCastEvent;
import com.hollingsworth.arsnouveau.api.event.SpellDamageEvent;
import com.hollingsworth.arsnouveau.api.event.SpellResolveEvent;
import com.hollingsworth.arsnouveau.api.perk.IEffectResolvePerk;
import com.hollingsworth.arsnouveau.api.perk.ITickablePerk;
import com.hollingsworth.arsnouveau.api.perk.Perk;
import com.hollingsworth.arsnouveau.api.perk.PerkInstance;
import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import com.hp.arsjs.ArsJS;
import com.hp.arsjs.kubejs.event.SpellLifecycleEventJS;
import dev.latvian.mods.kubejs.event.EventJS;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 启动期自定义护甲线 / 词条注册事件（ArsStartupEvents.perk，1.20.1 Forge）。
 */
public final class CustomPerkEventJS extends EventJS {
    private final List<PerkBuilder> builders = new ArrayList<>();

    public PerkBuilder create(String id) {
        ResourceLocation rl = CustomGlyphEventJS.parseCustomId(id);
        PerkBuilder builder = new PerkBuilder(rl);
        builders.add(builder);
        return builder;
    }

    List<PerkBuilder> getBuilders() {
        return builders;
    }

    public record AttributeEntry(ResourceLocation attributeId, double amountPerSlot, AttributeModifier.Operation operation) {
    }

    public record PerkTickContextJS(ItemStack stack, Level level, Player entity, PerkInstance instance, int slotValue) {
    }

    public static final class PerkBuilder {
        final ResourceLocation id;
        String displayName;
        String description = "";
        int minSlot = 1;
        String texture = "ars_nouveau:item/blank_thread";
        final List<AttributeEntry> attributes = new ArrayList<>();
        BiConsumer<SpellLifecycleEventJS.SpellCast, Integer> onSpellCast;
        BiConsumer<SpellLifecycleEventJS.SpellResolvePre, Integer> onSpellPreResolve;
        BiConsumer<SpellLifecycleEventJS.SpellResolvePost, Integer> onSpellPostResolve;
        BiConsumer<SpellLifecycleEventJS.EffectResolvePre, Integer> onEffectPreResolve;
        BiConsumer<SpellLifecycleEventJS.EffectResolvePost, Integer> onEffectPostResolve;
        BiConsumer<SpellLifecycleEventJS.SpellDamagePre, Integer> onSpellDamagePre;
        BiConsumer<SpellLifecycleEventJS.SpellDamagePost, Integer> onSpellDamagePost;
        Consumer<PerkTickContextJS> onTick;

        PerkBuilder(ResourceLocation id) {
            this.id = id;
            this.displayName = id.getPath();
        }

        public PerkBuilder displayName(String name) {
            this.displayName = name;
            return this;
        }

        public PerkBuilder description(String desc) {
            this.description = desc != null ? desc : "";
            return this;
        }

        public PerkBuilder minSlot(int minSlot) {
            this.minSlot = Math.max(1, Math.min(3, minSlot));
            return this;
        }

        public PerkBuilder texture(String texture) {
            if (texture != null && !texture.isBlank()) {
                this.texture = texture.trim();
            }
            return this;
        }

        public PerkBuilder attribute(String attributeId, double amountPerSlot, String operation) {
            AttributeModifier.Operation op = switch (operation == null ? "addition" : operation.trim().toLowerCase(Locale.ROOT)) {
                case "multiply_base", "add_multiplied_base" -> AttributeModifier.Operation.MULTIPLY_BASE;
                case "multiply_total", "add_multiplied_total" -> AttributeModifier.Operation.MULTIPLY_TOTAL;
                default -> AttributeModifier.Operation.ADDITION;
            };
            this.attributes.add(new AttributeEntry(new ResourceLocation(attributeId.trim()), amountPerSlot, op));
            return this;
        }

        public PerkBuilder onSpellCast(BiConsumer<SpellLifecycleEventJS.SpellCast, Integer> callback) {
            this.onSpellCast = callback;
            return this;
        }

        public PerkBuilder onSpellPreResolve(BiConsumer<SpellLifecycleEventJS.SpellResolvePre, Integer> callback) {
            this.onSpellPreResolve = callback;
            return this;
        }

        public PerkBuilder onSpellPostResolve(BiConsumer<SpellLifecycleEventJS.SpellResolvePost, Integer> callback) {
            this.onSpellPostResolve = callback;
            return this;
        }

        public PerkBuilder onEffectPreResolve(BiConsumer<SpellLifecycleEventJS.EffectResolvePre, Integer> callback) {
            this.onEffectPreResolve = callback;
            return this;
        }

        public PerkBuilder onEffectPostResolve(BiConsumer<SpellLifecycleEventJS.EffectResolvePost, Integer> callback) {
            this.onEffectPostResolve = callback;
            return this;
        }

        public PerkBuilder onSpellDamagePre(BiConsumer<SpellLifecycleEventJS.SpellDamagePre, Integer> callback) {
            this.onSpellDamagePre = callback;
            return this;
        }

        public PerkBuilder onSpellDamagePost(BiConsumer<SpellLifecycleEventJS.SpellDamagePost, Integer> callback) {
            this.onSpellDamagePost = callback;
            return this;
        }

        public PerkBuilder onTick(Consumer<PerkTickContextJS> callback) {
            this.onTick = callback;
            return this;
        }

        CustomPerkJS build() {
            return new CustomPerkJS(this);
        }
    }

    public static final class CustomPerkJS extends Perk implements IEffectResolvePerk, ITickablePerk {
        private final PerkBuilder spec;

        CustomPerkJS(PerkBuilder spec) {
            super(spec.id);
            this.spec = spec;
        }

        @Override
        public PerkSlot minimumSlot() {
            return switch (spec.minSlot) {
                case 2 -> PerkSlot.TWO;
                case 3 -> PerkSlot.THREE;
                default -> PerkSlot.ONE;
            };
        }

        @Override
        public String getLangName() {
            return spec.displayName;
        }

        @Override
        public String getLangDescription() {
            return spec.description;
        }

        @Override
        public String getName() {
            // 复用 ars_nouveau.thread_of 模板，避免非 ars_nouveau 命名空间暴露原始翻译键
            String perkName = Component.translatable("item." + spec.id.getNamespace() + "." + spec.id.getPath()).getString();
            return Component.translatable("ars_nouveau.thread_of", perkName).getString();
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getModifiers(EquipmentSlot slot, ItemStack stack, int slotValue) {
            ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = attributeBuilder();
            int idx = 0;
            for (AttributeEntry entry : spec.attributes) {
                Attribute attr = ForgeRegistries.ATTRIBUTES.getValue(entry.attributeId());
                if (attr != null) {
                    String key = spec.id + "_attr_" + idx + "_" + slot.getName();
                    UUID uuid = UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
                    builder.put(attr, new AttributeModifier(uuid, key, entry.amountPerSlot() * slotValue, entry.operation()));
                }
                idx++;
            }
            return builder.build();
        }

        @Override
        public void onSpellCast(SpellCastEvent event, PerkInstance perkInstance) {
            if (spec.onSpellCast != null && !event.getWorld().isClientSide) {
                try {
                    spec.onSpellCast.accept(new SpellLifecycleEventJS.SpellCast(event), perkInstance.getSlot().value);
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom perk onSpellCast for {}", spec.id, ex);
                }
            }
        }

        @Override
        public void onSpellPreResolve(SpellResolveEvent.Pre event, PerkInstance perkInstance) {
            if (spec.onSpellPreResolve != null && !event.world.isClientSide) {
                try {
                    spec.onSpellPreResolve.accept(new SpellLifecycleEventJS.SpellResolvePre(event), perkInstance.getSlot().value);
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom perk onSpellPreResolve for {}", spec.id, ex);
                }
            }
        }

        @Override
        public void onSpellPostResolve(SpellResolveEvent.Post event, PerkInstance perkInstance) {
            if (spec.onSpellPostResolve != null && !event.world.isClientSide) {
                try {
                    spec.onSpellPostResolve.accept(new SpellLifecycleEventJS.SpellResolvePost(event), perkInstance.getSlot().value);
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom perk onSpellPostResolve for {}", spec.id, ex);
                }
            }
        }

        @Override
        public void onEffectPreResolve(EffectResolveEvent.Pre event, PerkInstance perkInstance) {
            if (spec.onEffectPreResolve != null && !event.world.isClientSide) {
                try {
                    spec.onEffectPreResolve.accept(new SpellLifecycleEventJS.EffectResolvePre(event), perkInstance.getSlot().value);
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom perk onEffectPreResolve for {}", spec.id, ex);
                }
            }
        }

        @Override
        public void onEffectPostResolve(EffectResolveEvent.Post event, PerkInstance perkInstance) {
            if (spec.onEffectPostResolve != null && !event.world.isClientSide) {
                try {
                    spec.onEffectPostResolve.accept(new SpellLifecycleEventJS.EffectResolvePost(event), perkInstance.getSlot().value);
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom perk onEffectPostResolve for {}", spec.id, ex);
                }
            }
        }

        @Override
        public void onPreSpellDamageEvent(SpellDamageEvent.Pre event, PerkInstance perkInstance) {
            if (spec.onSpellDamagePre != null && (event.caster == null || !event.caster.level().isClientSide)) {
                try {
                    spec.onSpellDamagePre.accept(new SpellLifecycleEventJS.SpellDamagePre(event), perkInstance.getSlot().value);
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom perk onSpellDamagePre for {}", spec.id, ex);
                }
            }
        }

        @Override
        public void onPostSpellDamageEvent(SpellDamageEvent.Post event, PerkInstance perkInstance) {
            if (spec.onSpellDamagePost != null && (event.caster == null || !event.caster.level().isClientSide)) {
                try {
                    spec.onSpellDamagePost.accept(new SpellLifecycleEventJS.SpellDamagePost(event), perkInstance.getSlot().value);
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom perk onSpellDamagePost for {}", spec.id, ex);
                }
            }
        }

        @Override
        public void tick(ItemStack stack, Level level, Player player, PerkInstance perkInstance) {
            if (spec.onTick != null && !level.isClientSide) {
                try {
                    spec.onTick.accept(new PerkTickContextJS(stack, level, player, perkInstance, perkInstance.getSlot().value));
                } catch (Exception ex) {
                    ArsJS.LOGGER.error("[ArsJS] Error in custom perk onTick for {}", spec.id, ex);
                }
            }
        }

        PerkBuilder getSpec() {
            return spec;
        }
    }
}
