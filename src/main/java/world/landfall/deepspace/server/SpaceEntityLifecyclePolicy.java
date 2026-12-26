package world.landfall.deepspace.server;

/** Player-view lifetime rules without Minecraft registries or optional mod classes. */
public final class SpaceEntityLifecyclePolicy {
    private SpaceEntityLifecyclePolicy() { }

    public static boolean shouldDiscard(boolean galaxy, boolean living, boolean chunkAware, boolean inPlayerView) {
        // Only ordinary nonliving space entities expire; living entities and chunk-aware flights retain native lifetimes.
        return galaxy && !living && !chunkAware && !inPlayerView;
    }

    public static double viewDistanceSquared(int requestedChunks, int serverChunks) {
        double blocks = Math.max(2, Math.min(requestedChunks, serverChunks)) * 16.0;
        return blocks * blocks;
    }

    public static boolean chunkAwareClass(String name) {
        // Check base classes rather than every CBC entity; smoke emitters own loading as well as shells.
        return name.equals("rbasamoyai.createbigcannons.munitions.AbstractCannonProjectile")
                || name.equals("rbasamoyai.createbigcannons.munitions.big_cannon.smoke_shell.SmokeEmitterEntity");
    }
}
