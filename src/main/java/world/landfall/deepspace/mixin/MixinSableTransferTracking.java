package world.landfall.deepspace.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelTrackingSystem;
import foundry.veil.api.network.VeilPacketManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sable plot-coordinate packets must never cross into a player's new dimension. */
@Mixin(value = SubLevelTrackingSystem.class, remap = false)
public abstract class MixinSableTransferTracking {
    @Shadow @Final private ServerLevel level;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target =
            "Lfoundry/veil/api/network/VeilPacketManager;player(Lnet/minecraft/server/level/ServerPlayer;)Lfoundry/veil/api/network/VeilPacketManager$PacketSink;"))
    private VeilPacketManager.PacketSink deepspace$scopeTrackingRemoval(ServerPlayer player,
            Operation<VeilPacketManager.PacketSink> original) {
        // Old-dimension removal contains only a plot index, which the destination may already reuse.
        if (player.serverLevel() != level) return packet -> { };
        return original.call(player);
    }

    @Inject(method = "serverWidePlayerSink", at = @At("HEAD"), cancellable = true)
    private void deepspace$scopeShipPackets(ServerSubLevel ship,
            CallbackInfoReturnable<VeilPacketManager.PacketSink> result) {
        result.setReturnValue(packet -> {
            for (var playerId : ship.getTrackingPlayers()) {
                var player = level.getServer().getPlayerList().getPlayer(playerId);
                if (player != null && player.serverLevel() == level) player.connection.send(packet);
            }
        });
    }
}
