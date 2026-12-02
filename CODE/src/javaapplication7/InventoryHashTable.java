import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class InventoryHashTable<V> {
    private static class Entry<V> {
        String key;
        V value;
        Entry(String k, V v) { key = k; value = v; }
    }

    private final int capacity;
    private final List<LinkedList<Entry<V>>> buckets;
    private int size = 0;

    public InventoryHashTable(int capacity) {
        this.capacity = capacity;
        buckets = new ArrayList<>(capacity);
        for (int i = 0; i < capacity; i++) buckets.add(new LinkedList<>());
    }

    private int hash(String key) {
        int h = 0;
        for (int i = 0; i < key.length(); i++) {
            h = (h * 31 + key.charAt(i)) % capacity;
        }
        return Math.abs(h);
    }

    public void put(String key, V value) {
        int idx = hash(key);
        for (Entry<V> e : buckets.get(idx)) {
            if (e.key.equals(key)) { e.value = value; return; }
        }
        buckets.get(idx).add(new Entry<>(key, value));
        size++;
    }

    public V get(String key) {
        int idx = hash(key);
        for (Entry<V> e : buckets.get(idx)) {
            if (e.key.equals(key)) return e.value;
        }
        return null;
    }

    public List<V> values() {
        List<V> list = new ArrayList<>();
        for (LinkedList<Entry<V>> bucket : buckets) {
            for (Entry<V> e : bucket) list.add(e.value);
        }
        return list;
    }

    public int size() { return size; }
}