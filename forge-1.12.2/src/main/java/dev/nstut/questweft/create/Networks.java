package dev.nstut.questweft.create;

import com.melonstudios.createapi.network.NetworkContext;
import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.tileentity.TileEntity;

/** Server thread only. Keep no references to worlds or to the context's machine map. */
public final class Networks {
    private static final Map<TileEntity, Watch> WATCHED = new WeakHashMap<>();

    static final class Watch {
        long requested;
        Snapshot snapshot;

        Snapshot request(long tick) {
            requested = tick;
            // FTB's player tick is before this dimension's tile updates in World.updateEntities.
            // A dimension already ticked this frame may have a current result instead.
            return snapshot != null && (snapshot.tick == tick
                    || tick > snapshot.tick && snapshot.tick == tick - 1) ? snapshot : null;
        }

        boolean active(long tick) {
            return tick >= requested && tick - requested <= 40;
        }
    }

    /** Compare the observed members by instance. The upstream map uses tile keys. */
    static final class Topology {
        private final WeakReference<?>[] members;

        Topology(Map<?, ?> machines) {
            members = new WeakReference<?>[machines.size()];
            int index = 0;
            for (Object machine : machines.keySet()) members[index++] = new WeakReference<>(machine);
        }

        boolean matches(Map<?, ?> machines) {
            if (machines.size() != members.length) return false;
            for (WeakReference<?> member : members) {
                Object tile = member.get();
                if (tile == null || !machines.containsKey(tile)) return false;
            }
            return true;
        }
    }

    static final class Snapshot {
        final Topology identity;
        final long tick, capacity, stress, spare, utilization, members, overloaded;

        Snapshot(long tick, double supplied, double used, boolean infinite, boolean overloaded,
                 Map<?, ?> machines, Snapshot prior) {
            identity = prior != null && (prior.tick == tick || prior.tick == tick - 1)
                    && prior.identity.matches(machines) ? prior.identity : new Topology(machines);
            this.tick = tick;
            this.members = machines.size();
            this.overloaded = overloaded ? 1 : 0;
            capacity = infinite ? -1 : Units.whole(supplied);
            stress = Units.whole(used);
            spare = capacity < 0 || stress < 0 ? -1 : Units.whole(Math.max(0, supplied - used));
            utilization = capacity < 0 || stress < 0 ? -1 : Units.utilization(used, supplied);
        }
    }

    static void expire() {
        if (WATCHED.isEmpty()) return;
        WATCHED.entrySet().removeIf(entry -> {
            TileEntity tile = entry.getKey();
            return tile == null || tile.isInvalid() || tile.getWorld() == null
                    || !entry.getValue().active(tile.getWorld().getTotalWorldTime());
        });
    }

    static boolean current(TileEntity tile) {
        return tile != null && !tile.isInvalid() && tile.getWorld() != null
                && tile.getWorld().isBlockLoaded(tile.getPos(), false)
                && tile.getWorld().getTileEntity(tile.getPos()) == tile;
    }

    static Snapshot request(TileEntity tile) {
        if (!current(tile)) return null;
        return WATCHED.computeIfAbsent(tile, t -> new Watch()).request(tile.getWorld().getTotalWorldTime());
    }

    static Object identity(TileEntity tile) {
        Snapshot state = request(tile);
        return state == null ? null : state.identity;
    }

    public static void completed(NetworkContext context, Map<?, ?> machines) {
        if (context.getWorld().isRemote || WATCHED.isEmpty()) return;
        long tick = context.getWorld().getTotalWorldTime();
        java.util.ArrayList<Watch> targets = null;
        Snapshot prior = null;
        // Only compare membership once per observed network and never for unobserved networks.
        boolean subscriptionsFirst = WATCHED.size() < machines.size();
        Iterator<?> keys = (subscriptionsFirst ? WATCHED : machines).keySet().iterator();
        while (keys.hasNext()) {
            Object machine = keys.next();
            if (subscriptionsFirst && !machines.containsKey(machine)) continue;
            Watch watch = WATCHED.get(machine);
            if (watch == null) continue;
            if (!watch.active(tick)) {
                if (subscriptionsFirst) keys.remove();
                else WATCHED.remove(machine);
                continue;
            }
            if (targets == null) targets = new java.util.ArrayList<>();
            targets.add(watch);
            // A newly linked probe must not reset existing observers of the same group.
            if (watch.snapshot != null && (prior == null || watch.snapshot.tick > prior.tick))
                prior = watch.snapshot;
        }
        if (targets == null) return;
        Snapshot shared = new Snapshot(tick, context.totalSU(), context.consumedSU(),
                context.hasInfiniteSU(), context.overstressed(), machines, prior);
        for (Watch watch : targets) watch.snapshot = shared;
    }
}
