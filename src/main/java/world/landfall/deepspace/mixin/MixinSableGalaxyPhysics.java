package world.landfall.deepspace.mixin;

import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import world.landfall.deepspace.planet.GalaxyDimensions;

/** Applies Sable's native terrain-free physics policy to built-in and procedural galaxies. */
@Mixin(value = DimensionPhysics.class, remap = false)
public abstract class MixinSableGalaxyPhysics {
    @Shadow @Final private ResourceLocation dimension;

    @Inject(method = "ignoreChunks()Z", at = @At("HEAD"), cancellable = true)
    private void deepspace$ignoreGalaxyTerrain(CallbackInfoReturnable<Boolean> callback) {
        // Skip Sable's swept terrain tickets and collider generation, while retaining ship plot storage.
        if (GalaxyDimensions.isGalaxy(this.dimension)) callback.setReturnValue(true);
    }
}
