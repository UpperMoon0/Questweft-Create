package dev.nstut.questweft.create;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Iterator;

/** Bounded evidence for a bulk roll. Never retain item stacks or world references. */
final class Rolls<K,V> {
    private static final class Entry<K,V> extends WeakReference<K> {
        final V id;
        Entry(K key, V id) { super(key); this.id = id; }
    }
    private final ArrayDeque<Entry<K,V>> pending = new ArrayDeque<>();

    void remember(K key, V id) {
        if (pending.size() == 128) pending.removeFirst();
        pending.addLast(new Entry<>(key, id));
    }

    V consume(K key) {
        if (key == null) return null;
        Iterator<Entry<K,V>> it = pending.descendingIterator();
        while (it.hasNext()) {
            Entry<K,V> item = it.next();
            K live = item.get();
            if (live == null) it.remove();
            else if (live == key) {
                it.remove();
                return item.id;
            }
        }
        return null;
    }
}
