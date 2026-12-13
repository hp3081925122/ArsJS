package com.hp.arsjs.mixin;

import com.hollingsworth.arsnouveau.api.ritual.AbstractRitual;
import com.hollingsworth.arsnouveau.common.block.tile.RitualBrazierTile;
import com.hp.arsjs.kubejs.event.ArsEventBridge;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 挂接 RitualBrazierTile 启动与结束时机，触发 ArsEvents.ritualStart（可取消）与 ArsEvents.ritualComplete。
 */
@Mixin(value = RitualBrazierTile.class, remap = false)
public abstract class RitualBrazierTileMixin {

    @Shadow
    public AbstractRitual ritual;

    @Inject(method = "startRitual(Lnet/minecraft/world/entity/player/Player;)V", at = @At("HEAD"), cancellable = true)
    private void arsjs$onRitualStart(Player player, CallbackInfo ci) {
        if (this.ritual == null || this.ritual.isRunning() || !this.ritual.canStart(player)) {
            return;
        }
        RitualBrazierTile self = (RitualBrazierTile) (Object) this;
        if (!ArsEventBridge.fireRitualStart(self, this.ritual, player)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "tick()V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/hollingsworth/arsnouveau/api/ritual/AbstractRitual;onEnd()V"
            )
    )
    private void arsjs$onRitualComplete(CallbackInfo ci) {
        if (this.ritual != null) {
            RitualBrazierTile self = (RitualBrazierTile) (Object) this;
            ArsEventBridge.fireRitualComplete(self, this.ritual);
        }
    }
}
