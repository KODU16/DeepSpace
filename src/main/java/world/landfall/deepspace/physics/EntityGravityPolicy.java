package world.landfall.deepspace.physics;

/** Contextual gravity is computed from the dimension without mutating the stored entity flag. */
public final class EntityGravityPolicy {
    private EntityGravityPolicy() { }

    public static boolean noGravity(boolean storedFlag, boolean galaxy, boolean gravityBootsActive) {
        // Keep explicit flags and restore native gravity immediately when leaving space or using active boots.
        return storedFlag || galaxy && !gravityBootsActive;
    }
}
