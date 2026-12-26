package world.landfall.deepspace.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import world.landfall.deepspace.planet.GalaxyDimensions;
import world.landfall.deepspace.server.SpaceEntitySupportPolicy;

/** Entity-specific distance overrides must not hide already synchronized space entities. */
@Mixin(value = EntityRenderer.class, remap = false)
public abstract class MixinSpaceEntityRenderer {
    @WrapOperation(method = "shouldRender",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;shouldRender(DDD)Z"))
    private boolean deepspace$spaceEntityDistance(Entity entity, double x, double y, double z,
                                                  Operation<Boolean> original) {
        // Keep the normal result, and extend only the distance gate; the renderer still applies its frustum checks.
        return original.call(entity, x, y, z) || GalaxyDimensions.isGalaxy(entity.level().dimension())
                && SpaceEntitySupportPolicy.visible(entity.distanceToSqr(x, y, z));
    }
}
