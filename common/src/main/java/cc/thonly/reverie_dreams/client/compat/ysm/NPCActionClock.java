package cc.thonly.reverie_dreams.client.compat.ysm;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;

/** Absolute time for RD's modern NPC action channel only; no provider linkage outside this scope. */
public final class NPCActionClock {
    private static final ThreadLocal<Scope> CURRENT = new ThreadLocal<>();
    private static final ClassValue<Playback> PLAYBACK = new ClassValue<>() {
        @Override protected Playback computeValue(Class<?> type) { return new Playback(type); }
    };
    private static final ClassValue<Field> CONTROLLER = new ClassValue<>() {
        @Override protected Field computeValue(Class<?> type) { return field(type, "controllerScope"); }
    };
    private static final ClassValue<Schedule> SCHEDULE = new ClassValue<>() {
        @Override protected Schedule computeValue(Class<?> type) { return new Schedule(type); }
    };

    private NPCActionClock() {}

    public static Scope open(String animation, double seconds) {
        Scope scope = new Scope(animation, Math.max(0, Double.isFinite(seconds) ? seconds : 0), CURRENT.get());
        CURRENT.set(scope);
        return scope;
    }

    /** Called after core resets/selects the clip, immediately before it computes the sample time. */
    public static double sample(double nativeSeconds, Object playback, Object context, long step) {
        Scope scope = CURRENT.get();
        if (scope == null || scope.animation.isEmpty()) return nativeSeconds;
        try {
            if (!"player.cap".equals(CONTROLLER.get(context.getClass()).get(context))) return nativeSeconds;
            Playback access = PLAYBACK.get(playback.getClass());
            if (!scope.animation.equals(access.selected.get(playback))) return nativeSeconds;
            double previous = access.previous.getDouble(playback);
            boolean initial = access.initial.getBoolean(playback);
            double elapsed = scope.seconds;
            // A late observer or a clock discontinuity must not replay past sound/particle events.
            boolean seek = (initial && elapsed > 0.1) || elapsed < previous
                    || elapsed - previous > 0.25;
            if (seek) {
                Object schedule = access.schedule.get(playback);
                if (schedule != null) {
                    SCHEDULE.get(schedule.getClass()).seek(schedule, elapsed, step, context);
                }
                access.previous.setDouble(playback, elapsed);
                access.initial.setBoolean(playback, false);
            }
            return elapsed;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unsupported Sparkle NPC action clock ABI", e);
        }
    }

    public static final class Scope implements AutoCloseable {
        private final String animation;
        private final double seconds;
        private final Scope previous;
        private boolean closed;
        private Scope(String animation, double seconds, Scope previous) {
            this.animation = animation;
            this.seconds = seconds;
            this.previous = previous;
        }
        @Override public void close() {
            if (!closed) {
                closed = true;
                if (previous == null) CURRENT.remove(); else CURRENT.set(previous);
            }
        }
    }

    private static final class Playback {
        final Field selected, previous, initial, schedule;
        Playback(Class<?> type) {
            selected = field(type, "selected"); previous = field(type, "previousRunning");
            initial = field(type, "initial"); schedule = field(type, "schedule");
        }
    }

    private static final class Schedule {
        final Field clip, delay, cycleStart, previous, needsStart, active, localTime;
        final Method advance;
        Schedule(Class<?> type) {
            clip = field(type, "clip"); delay = field(type, "initialDelay");
            cycleStart = field(type, "cycleStart"); previous = field(type, "previous");
            needsStart = field(type, "needsStart"); active = field(type, "active");
            localTime = field(type, "localTime");
            advance = method(type, "advance");
        }
        void seek(Object schedule, double elapsed, long step, Object context) throws ReflectiveOperationException {
            Object animation = clip.get(schedule);
            Class<?> type = animation.getClass();
            double duration = ((Number) method(type, "duration").invoke(animation)).doubleValue();
            Object loopDelay = method(type, "loopDelay").invoke(animation);
            Object expression = loopDelay == null ? null : method(loopDelay.getClass(), "expression").invoke(loopDelay);
            boolean constant = expression == null;
            double pause = loopDelay == null ? 0 : ((Number) method(loopDelay.getClass(), "constant").invoke(loopDelay)).doubleValue();
            if (expression != null) {
                // YSM also stores literal delays as Molang strings such as "1.0".
                Object root = field(expression.getClass(), "root").get(expression);
                byte sequence = field(expression.getClass(), "K_SEQ").getByte(null);
                while (field(root.getClass(), "kind").getByte(root) == sequence) {
                    Object[] statements = (Object[]) field(root.getClass(), "children").get(root);
                    if (statements.length != 1) break;
                    root = statements[0];
                }
                if (field(root.getClass(), "kind").getByte(root)
                        == field(expression.getClass(), "K_LITERAL").getByte(null)) {
                    constant = true;
                    pause = field(root.getClass(), "num").getDouble(root);
                }
            }
            boolean loop = "LOOP".equals(method(type, "loop").invoke(animation).toString());
            double beginning = delay.getDouble(schedule);
            // Arithmetic seek avoids replaying thousands of already elapsed constant-delay cycles.
            double cycle = beginning;
            if (loop && constant && Double.isFinite(duration + pause) && duration + pause > 0) {
                cycle += Math.max(0, Math.floor((elapsed - beginning) / (duration + pause))) * (duration + pause);
            }
            cycleStart.setDouble(schedule, cycle);
            previous.setDouble(schedule, Math.min(elapsed, Math.max(0, cycle)));
            needsStart.setBoolean(schedule, true);
            active.setBoolean(schedule, false);
            localTime.setDouble(schedule, 0);
            advance.invoke(schedule, elapsed, step, context, new ArrayList<>(), false);
        }
    }

    private static Field field(Class<?> type, String name) {
        try {
            Field value = type.getDeclaredField(name); value.setAccessible(true); return value;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unsupported Sparkle action field " + name, e);
        }
    }
    private static Method method(Class<?> type, String name) {
        for (Method value : type.getDeclaredMethods()) {
            if (value.getName().equals(name)) { value.setAccessible(true); return value; }
        }
        throw new IllegalStateException("Unsupported Sparkle action method " + name);
    }
}
