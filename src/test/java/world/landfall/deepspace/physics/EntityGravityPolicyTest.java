package world.landfall.deepspace.physics;

/** Checks space predicates, gravity boots and leaving space without persisting a contextual flag. */
public final class EntityGravityPolicyTest {
    public static void main(String[] args) {
        boolean stored = false;
        require(EntityGravityPolicy.noGravity(stored, true, false), "Space must report no gravity through isNoGravity");
        require(!EntityGravityPolicy.noGravity(stored, false, false), "Leaving space must restore native gravity");
        require(!EntityGravityPolicy.noGravity(stored, true, true), "Active gravity boots must retain normal gravity");
        require(EntityGravityPolicy.noGravity(true, true, true), "Explicit freeze must survive active boots");
        require(EntityGravityPolicy.noGravity(true, false, false), "Preserve an entity's explicit no-gravity flag");
        require(!stored, "Space must never mutate the saved no-gravity flag");
    }
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
