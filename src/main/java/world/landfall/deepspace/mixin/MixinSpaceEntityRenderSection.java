package world.landfall.deepspace.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import world.landfall.deepspace.planet.GalaxyDimensions;

/** Space entity models do not depend on a terrain section being sent and compiled. */
@Mixin(value = LevelRenderer.class, remap = false)
public abstract class MixinSpaceEntityRenderSection {
    @ModifyExpressionValue(method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiled(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean deepspace$renderWithoutTerrain(boolean original, @Local Entity entity) {
        // Retain normal frustum, camera and invisibility checks; bypass only the absent terrain mesh gate.
        return original || GalaxyDimensions.isGalaxy(entity.level().dimension());
    }
}
