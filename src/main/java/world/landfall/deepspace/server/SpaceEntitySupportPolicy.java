package world.landfall.deepspace.server;

import java.util.LinkedHashSet;
import java.util.Set;

/** Bounded support for any entity in the terrain-free galaxy coordinate system. */
public final class SpaceEntitySupportPolicy {
    public static final int ENTITY_RANGE = 4096;
    public static final int LOOKAHEAD_TICKS = 4;
    public static final int MAX_LOOKAHEAD_BLOCKS = 128;
    private SpaceEntitySupportPolicy() { }

    public static double activeDistanceSquared() {
        // Every entity type uses the same finite support radius in galaxy dimensions.
        return (double) ENTITY_RANGE * ENTITY_RANGE;
    }
    public static int trackingRange(int original, boolean galaxy) {
        // Vanilla clamps entity tracking to the terrain view distance, which space deliberately disables.
        return galaxy ? Math.max(original, ENTITY_RANGE) : original;
    }

    public static boolean survivesBelowWorld(boolean galaxy) {
        // Galaxy ship coordinates are not restricted to the terrain build interval.
        return galaxy;
    }

    public static boolean visible(double distanceSquared) {
        return distanceSquared >= 0 && distanceSquared <= (double) ENTITY_RANGE * ENTITY_RANGE;
    }

    public static Set<Chunk> movementChunks(double x, double z, double velocityX, double velocityZ) {
        Set<Chunk> chunks = new LinkedHashSet<>();
        if (!Double.isFinite(x) || !Double.isFinite(z)) return chunks;
        chunks.add(new Chunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4));
        if (!Double.isFinite(velocityX) || !Double.isFinite(velocityZ)) return chunks;
        double dx = velocityX * LOOKAHEAD_TICKS, dz = velocityZ * LOOKAHEAD_TICKS;
        double length = Math.hypot(dx, dz);
        if (!Double.isFinite(length)) return chunks;
        if (length > MAX_LOOKAHEAD_BLOCKS) {
            dx *= MAX_LOOKAHEAD_BLOCKS / length;
            dz *= MAX_LOOKAHEAD_BLOCKS / length;
            length = MAX_LOOKAHEAD_BLOCKS;
        }
        // Half-chunk samples plus the ticket's readiness halo cover crossed chunks, including fast diagonal flight.
        int samples = Math.max(1, (int) Math.ceil(length / 8));
        for (int i = 1; i <= samples; i++) {
            double progress = (double) i / samples;
            chunks.add(new Chunk((int) Math.floor(x + dx * progress) >> 4,
                    (int) Math.floor(z + dz * progress) >> 4));
        }
        return chunks;
    }

    public record Chunk(int x, int z) { }
}
