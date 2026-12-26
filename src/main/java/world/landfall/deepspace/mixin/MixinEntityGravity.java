package world.landfall.deepspace.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.network.syncher.EntityDataAccessor;
import org.spongepowered.asm.mixin.Final;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import world.landfall.deepspace.physics.EntityGravityPolicy;
import world.landfall.deepspace.physics.StoredGravityAccess;
import world.landfall.deepspace.planet.GalaxyDimensions;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import world.landfall.deepspace.physics.GravityBoots;
import world.landfall.deepspace.physics.EntityGravityRegistry;

/**
 * Removes galaxy gravity without changing persistent NoGravity flags or a planet's native acceleration.
 */
@Mixin(value = Entity.class, remap = false)
public abstract class MixinEntityGravity implements StoredGravityAccess {
    @Shadow @Final private static EntityDataAccessor<Boolean> DATA_NO_GRAVITY;

    @Override
    public boolean deepspace$hasStoredNoGravity() {
        // Transfer freezes must save the underlying flag before applying temporary weightlessness.
        return ((Entity) (Object) this).getEntityData().get(DATA_NO_GRAVITY);
    }

    @Inject(method = "isNoGravity()Z", at = @At("RETURN"), cancellable = true)
    private void deepspace$spaceNoGravity(CallbackInfoReturnable<Boolean> callback) {
        Entity entity = (Entity) (Object) this;
        boolean galaxy = GalaxyDimensions.isGalaxy(entity.level().dimension());
        boolean boots = galaxy && entity instanceof net.minecraft.world.entity.player.Player player
                && GravityBoots.isGravityActive(player);
        // Cover mods that inspect the predicate rather than calling Entity.getGravity().
        callback.setReturnValue(EntityGravityPolicy.noGravity(callback.getReturnValue(), galaxy, boots));
    }

    @WrapOperation(method = "saveWithoutId(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isNoGravity()Z"))
    private boolean deepspace$saveNativeGravity(Entity entity, Operation<Boolean> original) {
        // Persist only the explicit flag so saving or transferring in space cannot make weightlessness permanent.
        return GalaxyDimensions.isGalaxy(entity.level().dimension())
                ? entity.getEntityData().get(DATA_NO_GRAVITY) : original.call(entity);
    }

    // Use the entity's native virtual acceleration rather than a previous NoGravity-dependent result.
    @Shadow
    protected abstract double getDefaultGravity();
    @Inject(method = "getGravity", at = @At("RETURN"), cancellable = true)
    private void deepspace$adjustEntityGravity(CallbackInfoReturnable<Double> callback) {
        Entity entity = (Entity) (Object) this;
        // Recheck the equipped switch and current structure bounds on every gravity calculation.
        if (entity instanceof net.minecraft.world.entity.player.Player player && GravityBoots.isGravityActive(player)) {
            // Active boots must still respect an explicit freeze, including a pending ship transfer.
            if (player.isNoGravity()) return;
            callback.setReturnValue(getDefaultGravity());
            return;
        }
        String dimensionId = entity.level().dimension().location().toString();
        callback.setReturnValue(EntityGravityRegistry.adjustGravity(dimensionId, callback.getReturnValue()));
    }
}
