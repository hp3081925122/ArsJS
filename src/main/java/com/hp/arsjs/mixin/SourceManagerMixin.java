package com.hp.arsjs.mixin;

import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import com.hollingsworth.arsnouveau.api.source.SourceManager;
import com.hp.arsjs.kubejs.event.ArsEventBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 挂接 SourceManager.takeSourceNearby：触发 ArsEvents.sourceChange，支持取消源质抽取或动态调整抽取量。
 */
@Mixin(value = SourceManager.class, remap = false)
public abstract class SourceManagerMixin {

    private static final ThreadLocal<Boolean> ARSJS_REENTRANT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Shadow
    public abstract ISpecialSourceProvider takeSourceNearby(BlockPos pos, Level level, int range, int amount);

    @Inject(method = "takeSourceNearby", at = @At("HEAD"), cancellable = true)
    private void arsjs$beforeTakeSource(BlockPos pos, Level level, int range, int amount, CallbackInfoReturnable<ISpecialSourceProvider> cir) {
        if (Boolean.TRUE.equals(ARSJS_REENTRANT.get())) {
            return;
        }
        int modified = ArsEventBridge.fireSourceTake(level, pos, range, amount);
        if (modified < 0) {
            cir.setReturnValue(null);
            return;
        }
        if (modified != amount) {
            ARSJS_REENTRANT.set(Boolean.TRUE);
            try {
                cir.setReturnValue(this.takeSourceNearby(pos, level, range, modified));
            } finally {
                ARSJS_REENTRANT.remove();
            }
        }
    }
}
