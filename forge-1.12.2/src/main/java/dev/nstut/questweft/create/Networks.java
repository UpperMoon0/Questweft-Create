package dev.nstut.questweft.create;

import com.melonstudios.createapi.network.NetworkContext;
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
            return snapshot != null && snapshot.tick == tick ? snapshot : null;
        }

        boolean active(long tick) {
            return tick >= requested && tick - requested <= 40;
        }
    }

    static final class Snapshot {
        final long tick, capacity, stress, spare, utilization, members, overloaded;

        Snapshot(long tick, double supplied, double used, boolean infinite, boolean overloaded, int members) {
            this.tick = tick;
            this.members = members;
            this.overloaded = overloaded ? 1 : 0;
            capacity = infinite ? -1 : Units.whole(supplied);
            stress = Units.whole(used);
            spare = capacity < 0 || stress < 0 ? -1 : Units.whole(Math.max(0, supplied - used));
            utilization = capacity < 0 || stress < 0 ? -1 : Units.utilization(used, supplied);
        }
    }

    static Snapshot request(TileEntity tile) {
        return WATCHED.computeIfAbsent(tile, t -> new Watch()).request(tile.getWorld().getTotalWorldTime());
    }

    public static void completed(NetworkContext context, Map<?, ?> machines) {
        if (context.getWorld().isRemote || WATCHED.isEmpty()) return;
        long tick = context.getWorld().getTotalWorldTime();
        Snapshot shared = null;
        // Avoid walking a whole factory when only a few endpoints have active subscribers.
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
            if (shared == null) shared = new Snapshot(tick, context.totalSU(), context.consumedSU(),
                    context.hasInfiniteSU(), context.overstressed(), machines.size());
            watch.snapshot = shared;
        }
    }
}
