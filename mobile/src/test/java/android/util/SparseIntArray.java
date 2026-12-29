package android.util;

import java.util.ArrayList;
import java.util.TreeMap;

/** Keeps numbers sorted by their keys. The one in Android's library for tests does nothing. */
public class SparseIntArray {
    private final TreeMap<Integer, Integer> values = new TreeMap<>();

    public void put(int key, int value) {
        values.put(key, value);
    }

    public int get(int key, int valueIfKeyNotFound) {
        return values.getOrDefault(key, valueIfKeyNotFound);
    }

    public int size() {
        return values.size();
    }

    public int keyAt(int index) {
        return new ArrayList<>(values.keySet()).get(index);
    }

    public int valueAt(int index) {
        return new ArrayList<>(values.values()).get(index);
    }
}
