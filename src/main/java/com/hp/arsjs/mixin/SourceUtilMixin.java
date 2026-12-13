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

import java.util.List;

/**
 * 挂接 SourceUtil.takeSource 与 SourceUtil.takeSourceMultiple：
 * 新生魔艺 5.x 的标准魔源罐抽取均走 SourceUtil（不经 SourceManager.takeSourceNearby），
 * 在此统一触发 ArsEvents.sourceChange，支持动态修改抽取量或取消本次抽取。
 */
@Mixin(value = SourceUtil.class, remap = false)
public abstract class SourceUtilMixin {

    private static final ThreadLocal<Boolean> ARSJS_REENTRANT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @SuppressWarnings("removal")
    @Inject(method = "takeSource", at = @At("HEAD"), cancellable = true)
    private static void arsjs$beforeTakeSourceSingle(BlockPos pos, Level level, int range, int source, CallbackInfoReturnable<ISpecialSourceProvider> cir) {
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

    @Inject(method = "takeSourceMultiple", at = @At("HEAD"), cancellable = true)
    private static void arsjs$beforeTakeSourceMultiple(BlockPos pos, Level level, int range, int source, CallbackInfoReturnable<List<ISpecialSourceProvider>> cir) {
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
                cir.setReturnValue(SourceUtil.takeSourceMultiple(pos, level, range, modified));
            } finally {
                ARSJS_REENTRANT.remove();
            }
        }
    }
}
