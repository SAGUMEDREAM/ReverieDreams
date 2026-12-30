package cc.thonly.reverie_dreams.paper.specialweapons;

import org.bukkit.World;

import java.lang.reflect.Method;

/**
 * World.hasStorm() reads the weather switch. The source items call Level.isRaining() / isThundering(),
 * which check dimension support and interpolated intensity. Paper 26.1 exposes neither on World.
 */
public final class SpellWeather {
    private SpellWeather() {}

    private record Queries(Method handle, Method rain, Method thunder) {}

    private static final ClassValue<Queries> QUERIES = new ClassValue<>() {
        @Override protected Queries computeValue(Class<?> worldType) {
            try {
                var handle = worldType.getMethod("getHandle");
                var level = handle.getReturnType();
                return new Queries(handle, level.getMethod("isRaining"), level.getMethod("isThundering"));
            } catch (ReflectiveOperationException failure) {
                throw new IllegalStateException("Expected Paper 26.1 CraftWorld weather accessors", failure);
            }
        }
    };

    public static boolean raining(World world) { return query(world, false); }
    public static boolean thundering(World world) { return query(world, true); }

    private static boolean query(World world, boolean thunder) {
        var queries = QUERIES.get(world.getClass());
        try {
            Object level = queries.handle().invoke(world);
            return (boolean) (thunder ? queries.thunder() : queries.rain()).invoke(level);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot read the weather in " + world.getName(), failure);
        }
    }
}
