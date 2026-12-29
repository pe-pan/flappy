package net.panuska.tlappy;

import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** A preference file kept in memory. Changes are visible at once, so a test does not see a forgotten apply(). */
class MemoryPreferences implements SharedPreferences, SharedPreferences.Editor {
    private final Map<String, Object> values = new HashMap<>();

    @Override
    public Map<String, ?> getAll() {
        return new HashMap<>(values);
    }

    @SuppressWarnings("unchecked")
    private <T> T get(String key, T defValue) {
        return (T) values.getOrDefault(key, defValue);
    }

    private Editor put(String key, Object value) {
        values.put(key, value);
        return this;
    }

    @Override
    public String getString(String key, String defValue) {
        return get(key, defValue);
    }

    @Override
    public Set<String> getStringSet(String key, Set<String> defValues) {
        return get(key, defValues);
    }

    @Override
    public int getInt(String key, int defValue) {
        return get(key, defValue);
    }

    @Override
    public long getLong(String key, long defValue) {
        return get(key, defValue);
    }

    @Override
    public float getFloat(String key, float defValue) {
        return get(key, defValue);
    }

    @Override
    public boolean getBoolean(String key, boolean defValue) {
        return get(key, defValue);
    }

    @Override
    public boolean contains(String key) {
        return values.containsKey(key);
    }

    @Override
    public Editor edit() {
        return this;
    }

    @Override
    public Editor putString(String key, String value) {
        return put(key, value);
    }

    @Override
    public Editor putStringSet(String key, Set<String> values) {
        return put(key, values);
    }

    @Override
    public Editor putInt(String key, int value) {
        return put(key, value);
    }

    @Override
    public Editor putLong(String key, long value) {
        return put(key, value);
    }

    @Override
    public Editor putFloat(String key, float value) {
        return put(key, value);
    }

    @Override
    public Editor putBoolean(String key, boolean value) {
        return put(key, value);
    }

    @Override
    public Editor remove(String key) {
        values.remove(key);
        return this;
    }

    @Override
    public Editor clear() {
        values.clear();
        return this;
    }

    @Override
    public boolean commit() {
        return true;
    }

    @Override
    public void apply() {
    }

    @Override
    public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
    }

    @Override
    public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
    }
}
