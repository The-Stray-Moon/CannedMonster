package cc.sighs.cannedmonster.mixin;

import cc.sighs.cannedmonster.space.SpaceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class SpaceEntitySaveMixin {
    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void cannedmonster$anchorSave(ValueOutput output, CallbackInfo ci) {
        Vec3 anchor = SpaceManager.saveAnchor((Entity) (Object) this);
        if (anchor != null) output.store("Pos", Vec3.CODEC, anchor);
    }

    @Inject(method = "shouldBeSaved", at = @At("HEAD"), cancellable = true)
    private void cannedmonster$ownedNotSaved(CallbackInfoReturnable<Boolean> cir) {
        if (SpaceManager.isSpaceOwned((Entity) (Object) this)) cir.setReturnValue(false);
    }
}
