package com.hp.arsjs.mixin;

import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import com.hollingsworth.arsnouveau.api.util.SourceUtil;
import com.hp.arsjs.kubejs.event.ArsEventBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 挂接 SourceUtil.takeSource（takeSourceWithParticles 内部直接委托至 takeSource）：确保普通魔源罐抽取链路单次完整触发 ArsEvents.sourceChange。
 */
@Mixin(value = SourceUtil.class, remap = false)
public abstract class SourceUtilMixin {

    private static final ThreadLocal<Boolean> ARSJS_REENTRANT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "takeSource", at = @At("HEAD"), cancellable = true)
    private static void arsjs$beforeTakeSource(BlockPos pos, Level level, int range, int source, CallbackInfoReturnable<ISpecialSourceProvider> cir) {
        if (Boolean.TRUE.equals(ARSJS_REENTRANT.get())) {
            return;
        }
        int modified = ArsEventBridge.fireSourceTake(level, pos, range, source);
        if (modified < 0) {
            cir.setReturnValue(null);
            return;
        }
        if (modified != source) {
            ARSJS_REENTRANT.set(Boolean.TRUE);
            try {
                cir.setReturnValue(SourceUtil.takeSource(pos, level, range, modified));
            } finally {
                ARSJS_REENTRANT.remove();
            }
        }
    }
}
