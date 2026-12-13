package com.hp.arsjs;

import com.hp.arsjs.kubejs.custom.ArsCustomRegistry;
import com.hp.arsjs.kubejs.custom.ArsPerkArmorSupport;
import com.hp.arsjs.kubejs.event.ArsEventBridge;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * ArsJS 模组主入口：面向新生魔艺（Ars Nouveau）与 KubeJS 7 的全功能附属。
 */
@Mod(ArsJS.MOD_ID)
public class ArsJS {
    public static final String MOD_ID = "arsjs";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static ModContainer modContainerInstance;

    public ArsJS(IEventBus modEventBus, ModContainer modContainer) {
        modContainerInstance = modContainer;
        modContainer.registerConfig(ModConfig.Type.COMMON, ArsJSConfig.SPEC, "arsjs-common.toml");
        modEventBus.addListener(EventPriority.LOW, ArsCustomRegistry::onRegisterItemsFallback);
        ArsPerkArmorSupport.registerModBusListeners(modEventBus);
        ArsEventBridge.register();
        LOGGER.info("[ArsJS] Initialized ArsJS for Minecraft 1.21.1 NeoForge");
    }

    public static ModContainer getModContainer() {
        return modContainerInstance;
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
