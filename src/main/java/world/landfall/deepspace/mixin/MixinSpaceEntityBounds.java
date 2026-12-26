package world.landfall.deepspace.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import world.landfall.deepspace.planet.GalaxyDimensions;
import world.landfall.deepspace.server.SpaceEntitySupportPolicy;

/** Ship combat in galaxy coordinates remains valid below the terrain generation interval. */
@Mixin(value = Entity.class, remap = false)
public abstract class MixinSpaceEntityBounds {
    @Inject(method = "checkBelowWorld()V", at = @At("HEAD"), cancellable = true)
    private void deepspace$preserveSpaceEntity(CallbackInfo callback) {
        Entity entity = (Entity) (Object) this;
        // CBC calls Entity.baseTick before scanning impacts, so vanilla void cleanup otherwise deletes it immediately.
        if (SpaceEntitySupportPolicy.survivesBelowWorld(
                GalaxyDimensions.isGalaxy(entity.level().dimension()))) callback.cancel();
    }
}
