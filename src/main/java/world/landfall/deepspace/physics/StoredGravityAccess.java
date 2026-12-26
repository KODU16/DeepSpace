package world.landfall.deepspace.physics;

/** Reads the explicit entity flag independently of a dimension's contextual weightlessness. */
public interface StoredGravityAccess {
    boolean deepspace$hasStoredNoGravity();
}
