package world.landfall.deepspace.integration;

import java.util.List;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.InvocationTargetException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Resolves Infinite Dimensions classes across its legacy and current Java package names. */
final class InfiniteDimensionsApi {
    private static final List<String> PACKAGE_ROOTS = List.of(
            "net.codexarchonic.infinity",
            "net.lerariemann.infinity"
    );
    private static volatile String resolvedRoot;

    private InfiniteDimensionsApi() {
    }

    static List<String> classCandidates(String relativeName) {
        return PACKAGE_ROOTS.stream().map(root -> root + "." + relativeName).toList();
    }

    /** Invokes an exact server-side signature without reflecting over unrelated client methods. */
    static Object invoke(MethodHandle handle, Object... arguments) throws ReflectiveOperationException {
        try {
            return handle.invokeWithArguments(arguments);
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new InvocationTargetException(failure);
        }
    }

    /** Missing classes or members cannot become available by retrying the same installed mod. */
    static boolean isPermanentFailure(Throwable failure) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable cause = failure; cause != null && visited.add(cause); cause = cause.getCause()) {
            if (cause instanceof LinkageError || cause instanceof ClassNotFoundException
                    || cause instanceof NoSuchMethodException || cause instanceof NoSuchFieldException
                    || cause instanceof IllegalAccessException) return true;
            // NeoForge's dist cleaner reports forbidden client-class loading as a runtime exception.
            String message = cause.getMessage();
            if (message != null && message.contains("Attempted to load class")
                    && (message.contains("net/minecraft/client/") || message.contains("net.minecraft.client."))) {
                return true;
            }
        }
        return false;
    }

    static Class<?> loadClass(String relativeName) throws ClassNotFoundException {
        String root = resolvedRoot;
        if (root != null) {
            return Class.forName(root + "." + relativeName);
        }
        synchronized (InfiniteDimensionsApi.class) {
            if (resolvedRoot != null) {
                return Class.forName(resolvedRoot + "." + relativeName);
            }
            ClassNotFoundException failure = null;
            for (String candidate : classCandidates(relativeName)) {
                try {
                    Class<?> resolved = Class.forName(candidate);
                    resolvedRoot = candidate.substring(0, candidate.length() - relativeName.length() - 1);
                    return resolved;
                } catch (ClassNotFoundException exception) {
                    failure = exception;
                }
            }
            throw new ClassNotFoundException(
                    "No supported Infinite Dimensions API package contains " + relativeName,
                    failure
            );
        }
    }
}
