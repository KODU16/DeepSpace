package world.landfall.deepspace.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import world.landfall.deepspace.planet.PlanetRegistry;

@Mixin(value = GameRenderer.class)
@SuppressWarnings("MixinObfuscation")
public abstract class MixinGameRenderer {
    private static final float DEFAULT_NEAR_PLANE = 0.05F;
    private static final double RING_OBJ_LOCAL_RADIUS = 42.0;
    private static final double RING_OBJ_SLAB_HEIGHT = 7.0;
    private static final double CELESTIAL_FAR_PLANE_MARGIN = 256.0;
    // The outer atmosphere shell extends at most 18 percent beyond the planet mesh.
    private static final double PLANET_ATMOSPHERE_BOUND_SCALE = 1.18;

    @Shadow(remap = false) private float zoom = 1.0F;
    @Shadow(remap = false) private float zoomX;
    @Shadow(remap = false) private float zoomY;
    @Final @Shadow(remap = false) Minecraft minecraft;
    @Inject(at = @At(value = "HEAD"), method = "getProjectionMatrix", remap = false, cancellable = true)
    protected void getProjectionMatrix(double fov, CallbackInfoReturnable<Matrix4f> cir) {
        Matrix4f matrix4f = new Matrix4f();
        if (this.zoom != 1.0F) {
            matrix4f.translate(this.zoomX, -this.zoomY, 0.0F);
            matrix4f.scale(this.zoom, this.zoom, 1.0F);
        }

        cir.setReturnValue(matrix4f.perspective(
                (float)(fov * (float) (Math.PI / 180.0)),
                (float)this.minecraft.getWindow().getWidth() / (float)this.minecraft.getWindow().getHeight(),
                deepspace$requiredNearPlane(),
                deepspace$requiredFarPlane()
        ));
        cir.cancel();
    }

    /** Keeps ring-world rendering on the vanilla near plane; depth ordering already handles occlusion. */
    private float deepspace$requiredNearPlane() {
        return DEFAULT_NEAR_PLANE;
    }

    /** Includes scaled galaxy planets and atmospheres as well as ring-world edges. */
    private float deepspace$requiredFarPlane() {
        float requiredFar = this.getDepthFar() * 16.0F;
        if (this.minecraft.level == null) {
            return requiredFar;
        }
        var galaxy = PlanetRegistry.getGalaxyByDimension(this.minecraft.level.dimension());
        boolean galaxyView = galaxy != null;
        if (galaxy == null) {
            // Surface dimensions inherit their ring system's celestial bounds.
            var planet = PlanetRegistry.getPlanetByDimension(this.minecraft.level.dimension());
            if (planet != null) {
                galaxy = PlanetRegistry.getGalaxyByDimension(planet.getGalaxy());
            }
        }
        if (galaxy == null) {
            return requiredFar;
        }

        var cameraPosition = this.minecraft.gameRenderer.getMainCamera().getPosition();
        for (var planet : PlanetRegistry.getPlanetsForGalaxy(galaxy.dimension())) {
            // Surface skies use compressed planet meshes; only their rings need physical bounds.
            if (!planet.isRingWorldEdge() && (!galaxyView || planet.isHyperRelay())) {
                continue;
            }
            var size = planet.getBoundingBoxMax().subtract(planet.getBoundingBoxMin());
            double surfaceRadius = size.length() * 0.5;
            double edgeRadius;
            if (planet.isRingWorldEdge()) {
                double scale = size.y / RING_OBJ_SLAB_HEIGHT;
                double objRadius = scale * RING_OBJ_LOCAL_RADIUS;
                edgeRadius = Math.max(objRadius, surfaceRadius);
            } else {
                // Already-scaled bounds cover both size and orbital distance settings.
                edgeRadius = surfaceRadius * PLANET_ATMOSPHERE_BOUND_SCALE;
            }
            double farEdge = cameraPosition.distanceTo(planet.getCenter())
                    + edgeRadius
                    + CELESTIAL_FAR_PLANE_MARGIN;
            requiredFar = Math.max(requiredFar, (float) farEdge);
        }
        return requiredFar;
    }

    @Shadow(remap = false) public abstract float getDepthFar();
}
