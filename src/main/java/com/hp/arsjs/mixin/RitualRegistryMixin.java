package com.hp.arsjs.mixin;

import com.hollingsworth.arsnouveau.api.registry.RitualRegistry;
import com.hollingsworth.arsnouveau.api.ritual.AbstractRitual;
import com.hp.arsjs.kubejs.custom.CustomRitualEventJS;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截 RitualRegistry.getRitual：原生实现通过无参反射构造仪式实例，此处为脚本自定义仪式返回独立状态的新实例。
 */
@Mixin(value = RitualRegistry.class, remap = false)
public abstract class RitualRegistryMixin {

    @Inject(method = "getRitual", at = @At("HEAD"), cancellable = true)
    private static void arsjs$instantiateCustomRitual(ResourceLocation id, CallbackInfoReturnable<AbstractRitual> cir) {
        if (id == null) {
            return;
        }
        AbstractRitual registered = RitualRegistry.getRitualMap().get(id);
        if (registered instanceof CustomRitualEventJS.CustomRitualJS customRitual) {
            cir.setReturnValue(customRitual.createInstance());
        }
    }
}
