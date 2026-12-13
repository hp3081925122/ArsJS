package com.hp.arsjs;

import com.hp.arsjs.kubejs.custom.ArsCustomRegistry;
import com.hp.arsjs.kubejs.custom.ArsPerkArmorSupport;
import com.hp.arsjs.kubejs.event.ArsEventBridge;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * ArsJS 模组主入口（1.20.1 Forge）：面向新生魔艺 4.x 与 KubeJS 6 的全功能附属。
 */
@Mod(ArsJS.MOD_ID)
public class ArsJS {
    public static final String MOD_ID = "arsjs";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static ModContainer modContainerInstance;

    public ArsJS() {
        modContainerInstance = ModLoadingContext.get().getActiveContainer();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ArsJSConfig.SPEC, "arsjs-common.toml");
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(EventPriority.LOW, ArsCustomRegistry::onRegisterItemsFallback);
        ArsPerkArmorSupport.registerListeners(modEventBus);
        ArsEventBridge.register();
        LOGGER.info("[ArsJS] Initialized ArsJS for Minecraft 1.20.1 Forge");
    }

    public static ModContainer getModContainer() {
        return modContainerInstance;
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    public static ResourceLocation arsId(String path) {
        return new ResourceLocation("ars_nouveau", path);
    }
}
