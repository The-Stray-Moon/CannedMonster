package cc.sighs.cannedmonster.mixin;

import cc.sighs.cannedmonster.space.SpaceClientView;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The client space view uses a fixed height profile instead of the real dimension
 * type, so the local room works in custom dimensions with min Y above 0 or max Y
 * below the room top. The real type comes back as soon as the view is inactive.
 */
@Mixin(Level.class)
public abstract class SpaceClientDimensionMixin {
    @Inject(method = "dimensionType", at = @At("RETURN"), cancellable = true)
    private void cannedmonster$viewDimensionType(CallbackInfoReturnable<DimensionType> cir) {
        if ((Object) this instanceof ClientLevel && SpaceClientView.active() && !SpaceClientView.realHeight()) {
            cir.setReturnValue(SpaceClientView.viewDimensionType(cir.getReturnValue()));
        }
    }
}
