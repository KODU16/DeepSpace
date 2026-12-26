package world.landfall.deepspace.server;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** Optional chunk-loading entity recognition without linking against CBC classes. */
public final class SpaceEntityChunkExceptions {
    private static final TagKey<EntityType<?>> CHUNK_AWARE = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("deepspace", "independent_chunk_entities"));
    private static final ClassValue<Boolean> CHUNK_AWARE_CLASSES = new ClassValue<>() {
        @Override protected Boolean computeValue(Class<?> type) {
            // Subclasses of CBC's flight and smoke bases share their chunk-loading contract.
            for (Class<?> base = type; base != null; base = base.getSuperclass()) {
                if (SpaceEntityLifecyclePolicy.chunkAwareClass(base.getName())) return true;
            }
            return false;
        }
    };
    private SpaceEntityChunkExceptions() { }

    public static boolean ownsChunkLifetime(Entity entity) {
        // Datapacks can opt other mods into the same lifetime exception.
        return entity.getType().is(CHUNK_AWARE) || CHUNK_AWARE_CLASSES.get(entity.getClass());
    }
}
