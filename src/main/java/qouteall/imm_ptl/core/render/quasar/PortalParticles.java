package qouteall.imm_ptl.core.render.quasar;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Quasar MC: particles of background worlds (other dimensions seen through portals).
 *
 * <p>Minecraft has one particle engine, bound to the player's world. Particles a background world spawns (lava
 * pops, ash, crits and smoke from its mobs, block-break bits) used to land in that engine at the background
 * world's coordinates, so they showed up in the player's world, and Immersive Portals ticked the main engine a
 * second time per tick (particles near a portal aged twice as fast) after moving the main camera for the
 * particle distance check. Now each background world gets its own engine:</p>
 * <ul>
 * <li>{@code MixinClientLevel_Particles} / {@code MixinClientPacketListener_Particles} route a background world's
 *     particle calls to {@link #engineFor}.</li>
 * <li>{@link #tick} runs once per client tick per background world (from {@code ClientWorldLoader.tickRemoteWorld}).</li>
 * <li>The particle distance check uses {@link #observer}: where the player would be in that world (the player's
 *     position mapped through the nearest portal into it), instead of the moved main camera.</li>
 * <li>Portal views of that world draw its engine ({@link PortalEntities}).</li>
 * </ul>
 */
public final class PortalParticles {
    private static final Map<ClientLevel, ParticleEngine> ENGINES = new IdentityHashMap<>();
    private static final Map<ClientLevel, Vec3> OBSERVERS = new IdentityHashMap<>();
    /** Where the nearby portal comes out in each background world (its far side's centre). */
    private static final Map<ClientLevel, Vec3> PORTAL_EXITS = new IdentityHashMap<>();
    /** Spawn budget per background world per client tick, and what's left of it. */
    private static final int SPAWNS_PER_TICK = 24;
    private static final Map<ClientLevel, int[]> BUDGET = new IdentityHashMap<>();
    /** Particles accepted from beyond the portal only within this distance of its exit (blocks). */
    private static final double REACH = 20;
    /** How far a particle may sit on the near side of the portal and still count (frame, edges). */
    private static final double BEHIND_MARGIN = 1.5;
    private static long accepted, culled;
    private static long statAccepted, statCulled, statTime;
    private static ParticleResources resources;
    private static boolean failed;

    private PortalParticles() {}

    /** True when {@code level} is a client world the player is not in (a portal background world). */
    public static boolean isBackground(ClientLevel level) {
        Minecraft mc = Minecraft.getInstance();
        return level != null && mc.player != null && mc.player.level() != level;
    }

    /**
     * The engine for a background world's particles (created on first use), or null for the player's own world
     * (use the main engine). Render/client thread only.
     */
    @Nullable
    public static ParticleEngine engineFor(ClientLevel level) {
        if (!isBackground(level)) {
            // the player is in this world now: the main engine is its engine, drop the old background one
            if (level != null && !ENGINES.isEmpty()) ENGINES.remove(level);
            return null;
        }
        if (failed) return null;
        ParticleEngine engine = ENGINES.get(level);
        if (engine == null) {
            try {
                engine = new ParticleEngine(level, resources());
            }
            catch (Throwable t) {
                failed = true;
                org.slf4j.LoggerFactory.getLogger("Quasar Portals")
                    .error("[Quasar Portals] particle engine for background worlds unavailable; their particles are dropped", t);
                return null;
            }
            ENGINES.put(level, engine);
        }
        return engine;
    }

    /** The background world's engine if it already has one (does not create one). */
    @Nullable
    public static ParticleEngine existing(ClientLevel level) {
        return isBackground(level) ? ENGINES.get(level) : null;
    }

    /** Ages and removes the background world's particles; once per client tick. */
    public static void tick(ClientLevel level) {
        ParticleEngine engine = existing(level);
        if (engine != null) engine.tick();
        int[] budget = BUDGET.get(level);
        if (budget != null) budget[0] = SPAWNS_PER_TICK;
    }

    /** Sets the nearby portal's exit in {@code level} (null: no portal into it nearby). */
    public static void setPortalExit(ClientLevel level, @Nullable Vec3 exit) {
        if (exit == null) PORTAL_EXITS.remove(level);
        else PORTAL_EXITS.put(level, exit);
    }

    /**
     * Quasar MC particle culling for background worlds: whether a particle at x/y/z may spawn. Only particles you
     * could see through the portal: beyond its exit as seen from where you'd be in that world, within
     * {@link #REACH} of the exit, and at most {@link #SPAWNS_PER_TICK} new ones per tick. Particles that would
     * spawn anyway (override limiter) still count against the budget but are never refused.
     */
    public static boolean accept(ClientLevel level, double x, double y, double z, boolean force) {
        if (!isBackground(level)) return true;
        Vec3 observer = OBSERVERS.get(level);
        Vec3 exit = PORTAL_EXITS.get(level);
        boolean ok;
        if (observer == null || exit == null) {
            // no portal into this world nearby: nothing of it is on screen up close
            ok = force;
        }
        else {
            double ex = x - exit.x, ey = y - exit.y, ez = z - exit.z;
            double vx = exit.x - observer.x, vy = exit.y - observer.y, vz = exit.z - observer.z;
            double vlen = Math.sqrt(vx * vx + vy * vy + vz * vz);
            boolean beyond = vlen < 1e-3 || (ex * vx + ey * vy + ez * vz) / vlen > -BEHIND_MARGIN;
            ok = force || (beyond && ex * ex + ey * ey + ez * ez <= REACH * REACH);
            if (ok) {
                int[] budget = BUDGET.computeIfAbsent(level, l -> new int[] {SPAWNS_PER_TICK});
                if (budget[0] <= 0 && !force) ok = false;
                else budget[0]--;
            }
        }
        if (ok) accepted++;
        else culled++;
        return ok;
    }

    /** Where the player would be in {@code level} (through the nearest portal), for particle distance checks. */
    public static void setObserver(ClientLevel level, @Nullable Vec3 pos) {
        if (pos == null) OBSERVERS.remove(level);
        else OBSERVERS.put(level, pos);
    }

    @Nullable
    public static Vec3 observer(ClientLevel level) {
        return OBSERVERS.get(level);
    }

    public static void dispose(ClientLevel level) {
        ENGINES.remove(level);
        OBSERVERS.remove(level);
        PORTAL_EXITS.remove(level);
        BUDGET.remove(level);
    }

    public static void disposeAll() {
        ENGINES.clear();
        OBSERVERS.clear();
        PORTAL_EXITS.clear();
        BUDGET.clear();
    }

    /** For the F3 portal line: each background world's particle count and whether it has an observer. */
    public static String debugSummary() {
        long now = System.nanoTime();
        if (now - statTime > 2_000_000_000L) {
            statAccepted = accepted;
            statCulled = culled;
            accepted = culled = 0;
            statTime = now;
        }
        if (ENGINES.isEmpty()) return failed ? ", other-world particles: failed" : ", other-world particles: none";
        StringBuilder sb = new StringBuilder(", other-world particles (last 2 s: " + statAccepted + " spawned, " + statCulled + " culled):");
        for (Map.Entry<ClientLevel, ParticleEngine> e : ENGINES.entrySet()) {
            sb.append(' ').append(e.getKey().dimension().identifier().getPath())
                .append(' ').append(e.getValue().countParticles())
                .append(OBSERVERS.containsKey(e.getKey()) ? " (near portal)" : " (no portal near)");
        }
        return sb.toString();
    }

    /** The main engine's particle providers (shared; they are stateless factories). */
    private static ParticleResources resources() throws ReflectiveOperationException {
        if (resources != null) return resources;
        ParticleEngine main = Minecraft.getInstance().particleEngine;
        for (Class<?> c = main.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getType() == ParticleResources.class) {
                    f.setAccessible(true);
                    resources = (ParticleResources) f.get(main);
                    if (resources != null) return resources;
                }
            }
        }
        throw new NoSuchFieldException("ParticleEngine has no ParticleResources field");
    }
}
