package world.landfall.deepspace.server;

/** Covers view boundaries, independent chunk loaders and living entities without a game instance. */
public final class SpaceEntityLifecycleTest {
    public static void main(String[] args) {
        require(SpaceEntityLifecyclePolicy.shouldDiscard(true, false, false, false),
                "Ordinary nonliving space entities must be removed beyond every player's view");
        require(!SpaceEntityLifecyclePolicy.shouldDiscard(true, false, false, true), "One nearby observer must retain an entity");
        require(!SpaceEntityLifecyclePolicy.shouldDiscard(true, true, false, false), "Living entities are exempt from this cleanup");
        require(!SpaceEntityLifecyclePolicy.shouldDiscard(true, false, true, false), "CBC-like chunk-aware entities are exempt");
        require(!SpaceEntityLifecyclePolicy.shouldDiscard(false, false, false, false), "Other dimensions keep native lifetimes");
        double radiusSquared = SpaceEntityLifecyclePolicy.viewDistanceSquared(8, 12);
        require(radiusSquared == 128 * 128, "Use client view distance when it is smaller");
        require(SpaceEntityLifecyclePolicy.viewDistanceSquared(32, 6) == 96 * 96, "Server view distance also limits visibility");
        require(!(128.0 * 128 > radiusSquared) && 129.0 * 129 > radiusSquared, "Discard strictly beyond the view boundary");
        require(SpaceEntityLifecyclePolicy.chunkAwareClass("rbasamoyai.createbigcannons.munitions.AbstractCannonProjectile"), "CBC base class exemption missing");
        require(!SpaceEntityLifecyclePolicy.chunkAwareClass("net.minecraft.world.entity.projectile.ThrownTrident"), "Ordinary projectiles must not inherit the exemption");
    }
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
