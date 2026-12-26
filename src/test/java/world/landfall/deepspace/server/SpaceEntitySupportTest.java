package world.landfall.deepspace.server;

/** Replays combat distances without launching Minecraft or loading its registries. */
public final class SpaceEntitySupportTest {
    public static void main(String[] args) {
        // Captured approaches occur roughly 160-200 metres from the target, outside the old 64m rule.
        for (double distance : new double[] {160, 200, 256, 2048}) {
            require(distance * distance <= SpaceEntitySupportPolicy.activeDistanceSquared(),
                    "A cannon projectile stalls outside the support boundary at " + distance + "m");
        }
        require(SpaceEntitySupportPolicy.activeDistanceSquared() == 4096.0 * 4096.0,
                "Items, vehicles and custom entities must share long-range support");
        require(SpaceEntitySupportPolicy.activeDistanceSquared() == 4096.0 * 4096.0,
                "Entity support must have a finite combat boundary");
        require(SpaceEntitySupportPolicy.trackingRange(64, true) == 4096,
                "A small terrain view distance must not hide a distant incoming shell");
        require(SpaceEntitySupportPolicy.trackingRange(64, false) == 64,
                "Entities in other dimensions must preserve their normal tracking range");
        require(SpaceEntitySupportPolicy.visible(200 * 200), "Small shells must render at the captured combat distance");
        require(!SpaceEntitySupportPolicy.visible(Double.NaN)
                && !SpaceEntitySupportPolicy.visible(4097.0 * 4097.0), "Render support must remain finite");
        // The trace is far below space.json's -1936 build floor; vanilla deletes these shells on their first tick.
        double recordedProjectileY = -8924.57961;
        int spaceMinBuildHeight = -1936;
        require(recordedProjectileY < spaceMinBuildHeight - 64, "The fixture must actually enter vanilla void cleanup");
        require(SpaceEntitySupportPolicy.survivesBelowWorld(true),
                "A cannon shell at the recorded space height is deleted on its first tick");
        require(!SpaceEntitySupportPolicy.survivesBelowWorld(false),
                "Entities in planetary and other dimensions must retain their original void behavior");
        var positive = SpaceEntitySupportPolicy.movementChunks(15.5, 8, 11, 0);
        for (int x = 0; x <= 3; x++) require(positive.contains(new SpaceEntitySupportPolicy.Chunk(x, 0)),
                "The flight corridor omitted crossed chunk " + x);
        var negative = SpaceEntitySupportPolicy.movementChunks(-0.5, -0.5, -11, -11);
        require(negative.contains(new SpaceEntitySupportPolicy.Chunk(-3, -3)),
                "Negative coordinates must use floor-based chunk positions");
        var fast = SpaceEntitySupportPolicy.movementChunks(0, 0, 1000000, 0);
        require(fast.size() <= 17 && fast.contains(new SpaceEntitySupportPolicy.Chunk(8, 0)),
                "Extreme speed must prefetch a bounded corridor rather than arbitrary terrain");
        require(SpaceEntitySupportPolicy.movementChunks(0, 0, 0, 0).size() == 1,
                "Stationary entities need only their own chunk");
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
