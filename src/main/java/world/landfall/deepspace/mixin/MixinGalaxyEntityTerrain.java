package world.landfall.deepspace.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import world.landfall.deepspace.planet.GalaxyDimensions;

/** Prevents player movement through empty galaxy coordinates from synchronously generating terrain. */
@Mixin(value = Entity.class, remap = false)
public abstract class MixinGalaxyEntityTerrain {
    @WrapOperation(method = "setPosRaw(DDD)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getChunk(II)Lnet/minecraft/world/level/chunk/LevelChunk;"))
    private LevelChunk deepspace$moveWithoutTerrain(Level level, int x, int z, Operation<LevelChunk> original) {
        if ((Object) this instanceof Player && GalaxyDimensions.isGalaxy(level.dimension())) {
            var container = SubLevelContainer.getContainer(level);
            if (container == null || !container.inBounds(new ChunkPos(x, z))) {
                // NeoForge discards this result; retain position/section callbacks and never request a missing chunk.
                return level.getChunkSource().getChunkNow(x, z);
            }
        }
        // Other entities retain their normal support; Sable plots still contain real ship blocks.
        return original.call(level, x, z);
    }
}
