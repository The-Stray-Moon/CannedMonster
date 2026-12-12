package cc.sighs.cannedmonster.mixin;

import cc.sighs.cannedmonster.space.SpaceClientView;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Queued light updates are applied outside packet handling. They address real light
 * sections, so they must run with the real height profile; the room has its own light
 * values and never depends on this queue.
 */
@Mixin(ClientLevel.class)
public abstract class SpaceClientLightQueueMixin {
    @Inject(method = "pollLightUpdates", at = @At("HEAD"))
    private void cannedmonster$realLightSectionsHead(CallbackInfo ci) {
        SpaceClientView.pushRealHeight();
    }

    @Inject(method = "pollLightUpdates", at = @At("RETURN"))
    private void cannedmonster$realLightSectionsReturn(CallbackInfo ci) {
        SpaceClientView.popRealHeight();
    }
}
