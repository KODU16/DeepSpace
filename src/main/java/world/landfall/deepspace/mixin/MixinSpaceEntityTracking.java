package world.landfall.deepspace.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import world.landfall.deepspace.planet.GalaxyDimensions;
import world.landfall.deepspace.server.SpaceEntitySupportPolicy;

/** Space entity networking follows combat range rather than the disabled terrain view radius. */
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity", remap = false)
public abstract class MixinSpaceEntityTracking {
    @Shadow @Final private Entity entity;

    @ModifyExpressionValue(method = "updatePlayer(Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(II)I"))
    private int deepspace$entityTrackingRange(int original) {
        // Preserve vanilla player eligibility, chunk readiness, pairing, and removal handling.
        return SpaceEntitySupportPolicy.trackingRange(original,
                GalaxyDimensions.isGalaxy(entity.level().dimension()));
    }
}
