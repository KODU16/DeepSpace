package world.landfall.deepspace.server;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.slf4j.Logger;
import world.landfall.deepspace.Deepspace;
import world.landfall.deepspace.physics.StoredGravityAccess;

/** Repairs player flags saved by the old space-transfer gravity snapshot once per player. */
@EventBusSubscriber(modid = Deepspace.MODID)
public final class PlayerGravityRecovery {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MIGRATED = "deepspace:stored_gravity_repaired_v1";

    private PlayerGravityRecovery() { }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(MIGRATED)) return;
        // Dimension weightlessness is computed separately; clear the legacy persisted player freeze once.
        if (((StoredGravityAccess) player).deepspace$hasStoredNoGravity()) {
            player.setNoGravity(false);
            player.fallDistance = 0.0F;
            LOGGER.info("[DEEPSPACE-GRAVITY] event=LEGACY_PLAYER_FLAG_REPAIRED player={} dimension={}",
                    player.getUUID(), player.level().dimension().location());
        }
        // Keep the migration marker through respawns as well as saves and dimension changes.
        persisted.putBoolean(MIGRATED, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }
}
