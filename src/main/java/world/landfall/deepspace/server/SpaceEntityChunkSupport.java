package world.landfall.deepspace.server;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import dev.ryanhcode.sable.Sable;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import world.landfall.deepspace.Deepspace;
import world.landfall.deepspace.planet.GalaxyDimensions;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Keeps all nearby space entities ticking without restoring player view-distance terrain loading. */
@EventBusSubscriber(modid = Deepspace.MODID)
public final class SpaceEntityChunkSupport {
    // Level 31 ticks the occupied chunk; surrounding empty chunks supply vanilla's readiness dependencies.
    private static final int TICKET_RADIUS = 2;
    private static final TicketType<ChunkPos> ENTITY_SUPPORT = TicketType.create(
            "deepspace_entity_support", Comparator.comparingLong(ChunkPos::toLong), 40);
    private static final Map<ServerLevel, Set<Entity>> ENTITIES = new HashMap<>();
    private static final Map<ServerLevel, Set<ChunkPos>> TICKETS = new HashMap<>();
    private record LoadedPlots(long tick,Set<Long> chunks) { }
    private static final Map<ServerLevel,LoadedPlots> LOADED_PLOTS=new HashMap<>();

    private SpaceEntityChunkSupport() { }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && GalaxyDimensions.isGalaxy(level.dimension())) {
            // Retain newly added entities even before an initially hidden section enters the vanilla tick list.
            ENTITIES.computeIfAbsent(level, ignored -> new HashSet<>()).add(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            Set<Entity> entities = ENTITIES.get(level);
            if (entities != null) entities.remove(event.getEntity());
        }
    }

    /** Entity pairing must use ready ship storage, even when no terrain chunk exists at world Y=0. */
    public static boolean isLoadedShipChunk(ServerLevel level,int x,int z) {
        LoadedPlots snapshot=LOADED_PLOTS.get(level);
        if (snapshot==null || snapshot.tick()!=level.getGameTime()) {
            Set<Long> ready=new HashSet<>();
            var container=SubLevelContainer.getContainer(level);
            if (container!=null) for(var ship:container.getAllSubLevels()) {
                if(ship.isRemoved()) continue;
                for(var holder:ship.getPlot().getLoadedChunks())
                    if(holder.getChunk()!=null) ready.add(holder.getPos().toLong());
            }
            snapshot=new LoadedPlots(level.getGameTime(),Set.copyOf(ready));
            LOADED_PLOTS.put(level,snapshot);
        }
        return snapshot.chunks().contains(ChunkPos.asLong(x,z));
    }

    private static boolean carriesPlayer(Entity entity) {
        for (Entity passenger:entity.getIndirectPassengers())
            if (passenger instanceof Player) return true;
        return false;
    }

    public static boolean isSupportedChunk(ServerLevel level, int x, int z) {
        Set<ChunkPos> chunks = TICKETS.get(level);
        if (chunks != null && chunks.contains(new ChunkPos(x, z))) return true;
        // Track players and their mounts even when the player's projected terrain position has no chunk.
        for (var player : level.players()) {
            for (Entity transport = player; transport != null; transport = transport.getVehicle()) {
                ChunkPos position = transport.chunkPosition();
                if (position.x == x && position.z == z) return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (!GalaxyDimensions.isGalaxy(level.dimension())) continue;
            Set<ChunkPos> desired = new HashSet<>();
            // Use the effective client/server view radius, projecting seated players out of Sable plot storage.
            var observers = level.players().stream().map(player -> new Observer(
                    Sable.HELPER.projectOutOfSubLevel(level, player.position()),
                    SpaceEntityLifecyclePolicy.viewDistanceSquared(player.requestedViewDistance(),
                            level.getServer().getPlayerList().getViewDistance()))).toList();
            Set<Entity> entities = ENTITIES.get(level);
            SubLevelContainer container = SubLevelContainer.getContainer(level);
            if (entities != null) {
                // Later event cancellation must not retain entities that were never admitted to the level.
                entities.removeIf(entity -> entity.isRemoved() || !entity.isAddedToLevel() || entity.level() != level);
                // discard() emits a leave event that mutates ENTITIES; iterate a stable snapshot.
                for (Entity entity : Set.copyOf(entities)) {
                    // Players already tick through their connection; other entities retain their normal rules below.
                    if (entity instanceof Player) continue;
                    ChunkPos chunk = entity.chunkPosition();
                    // Sable owns the lifetime of every entity in plot storage, not the terrain-view cleaner.
                    // This check must precede discard(), including the plot's loading/rebuild window.
                    if (container != null && container.inBounds(chunk)) continue;
                    boolean playerVehicle=carriesPlayer(entity);
                    Vec3 worldPosition = Sable.HELPER.projectOutOfSubLevel(level, entity.position());
                    boolean inView = observers.stream().anyMatch(observer ->
                            observer.position.distanceToSqr(worldPosition) <= observer.viewDistanceSquared);
                    if (!playerVehicle && SpaceEntityLifecyclePolicy.shouldDiscard(true, entity instanceof LivingEntity,
                            SpaceEntityChunkExceptions.ownsChunkLifetime(entity), inView)) {
                        entity.discard();
                        continue;
                    }
                    // Player vehicles keep bounded support even while their rider's projected pose is rebuilding.
                    if (playerVehicle || observers.stream().anyMatch(observer -> observer.position.distanceToSqr(worldPosition)
                            <= SpaceEntitySupportPolicy.activeDistanceSquared())) {
                        desired.add(chunk);
                        var velocity = entity.getDeltaMovement();
                        if (velocity.horizontalDistanceSqr() > 0) {
                            // Moving entities prefetch a short corridor; stationary entities retain only their own chunk.
                            for (var ahead : SpaceEntitySupportPolicy.movementChunks(
                                    entity.getX(), entity.getZ(), velocity.x, velocity.z)) {
                                ChunkPos future = new ChunkPos(ahead.x(), ahead.z());
                                if (container == null || !container.inBounds(future)) desired.add(future);
                            }
                        }
                    }
                }
            }
            if (container != null) desired.removeIf(container::inBounds);
            Set<ChunkPos> previous = TICKETS.getOrDefault(level, Set.of());
            for (ChunkPos chunk : previous) {
                if (!desired.contains(chunk)) level.getChunkSource().removeRegionTicket(ENTITY_SUPPORT, chunk, TICKET_RADIUS, chunk);
            }
            for (ChunkPos chunk : desired) {
                // Acquire moved/spawned entities immediately; refresh stationary tickets before their timeout.
                if (!previous.contains(chunk) || level.getGameTime() % 10L == 0L) {
                    level.getChunkSource().addRegionTicket(ENTITY_SUPPORT, chunk, TICKET_RADIUS, chunk);
                }
            }
            TICKETS.put(level, desired);
        }
    }

    private record Observer(Vec3 position, double viewDistanceSquared) { }

    @SubscribeEvent
    public static void unloaded(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            // Dynamic-dimension removal must release strong references before the entire server stops.
            ENTITIES.remove(level);
            TICKETS.remove(level);
            LOADED_PLOTS.remove(level);
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        // No references or tickets survive an integrated-server world switch.
        ENTITIES.clear();
        TICKETS.clear();
        LOADED_PLOTS.clear();
    }
}
