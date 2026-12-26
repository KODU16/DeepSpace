package world.landfall.deepspace.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import world.landfall.deepspace.planet.GalaxyDimensions;

/** Received space entities animate without requiring terrain chunks on the client. */
@Mixin(value = Entity.class, remap = false)
public abstract class MixinSpaceEntityClient {
    @Inject(method = "isAlwaysTicking()Z", at = @At("HEAD"), cancellable = true)
    private void deepspace$tickSpaceEntity(CallbackInfoReturnable<Boolean> callback) {
        Entity entity = (Entity) (Object) this;
        // Client section managers otherwise suspend animation when no terrain chunk was sent.
        if (entity.level().isClientSide
                && GalaxyDimensions.isGalaxy(entity.level().dimension())) callback.setReturnValue(true);
    }

}
