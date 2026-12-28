package dev.nstut.questweft.create;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;

/** One pending, single-use proof per occupied carriage slot. */
final class RailLedger<T> {
    private static final java.util.regex.Pattern CONSENT =
        java.util.regex.Pattern.compile("questweft:[a-z0-9_-]{1,32}");

    static boolean orderAddress(String address, String destination) {
        return address != null && address.equals(destination) && CONSENT.matcher(address).matches();
    }

    record Endpoint(UUID station, Object postbox) {}
    private record Load<T>(UUID train, Endpoint source, long departure, WeakReference<T> parcel, T copy) {}
    private final Map<Integer, Load<T>> loads = new HashMap<>();
    private long movement;

    void dispatched(int slot, UUID train, Endpoint source, T parcel, T snapshot) {
        loads.put(slot, new Load<>(train, source, movement, new WeakReference<>(parcel), snapshot));
    }

    void travelled(double distance) {
        if (Double.isFinite(distance) && Math.abs(distance) > 1e-6) movement++;
    }

    boolean received(int slot, UUID train, Endpoint target, T parcel, BiPredicate<T,T> matches) {
        Load<T> load = loads.remove(slot);
        return load != null && load.departure != movement && train.equals(load.train)
            && !target.station.equals(load.source.station) && !target.postbox.equals(load.source.postbox)
            && load.parcel.get() == parcel && matches.test(parcel, load.copy);
    }

    boolean empty() {
        return loads.isEmpty();
    }
}
