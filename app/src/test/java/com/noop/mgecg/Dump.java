package com.noop.mgecg;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Map;

/** Reflection dump of an object's numeric and boolean fields into GoldenTest's map (arrays up to 64 values, nested app objects to a depth). Strings are skipped. */
final class Dump {
    private Dump() {}

    /** false: arrays and lists give only their length (keeps big results short). */
    static boolean arrays = true;

    static void into(String prefix, Object o, int depth, String... skip) {
        if (o == null) { GoldenTest.put(prefix + ".null", 1); return; }
        Field[] fs = o.getClass().getDeclaredFields();
        java.util.Arrays.sort(fs, new java.util.Comparator<Field>() { @Override public int compare(Field a, Field b) { return a.getName().compareTo(b.getName()); } });
        outer:
        for (Field f : fs) {
            int m = f.getModifiers();
            if (Modifier.isStatic(m) || Modifier.isTransient(m) || f.isSynthetic()) continue;
            for (String s : skip) if (f.getName().equals(s)) continue outer;
            f.setAccessible(true);
            Object v;
            try { v = f.get(o); } catch (Exception e) { continue; }
            value(prefix + "." + f.getName(), v, depth);
        }
    }

    static void value(String k, Object v, int depth) {
        if (v == null) return;
        if (v instanceof Number) { GoldenTest.put(k, ((Number) v).doubleValue()); return; }
        if (v instanceof Boolean) { GoldenTest.put(k, ((Boolean) v) ? 1 : 0); return; }
        if (v instanceof String || v instanceof Character || v instanceof Enum) return;
        Class<?> c = v.getClass();
        if (c.isArray()) {
            int n = Array.getLength(v);
            Class<?> t = c.getComponentType();
            if (!arrays) { GoldenTest.put(k + ".len", n); return; }
            if (t.isPrimitive()) { GoldenTest.put(k + ".len", n); for (int i = 0; i < Math.min(n, 64); i++) { Object e = Array.get(v, i); value(k + "." + i, e, depth); } }
            else if (t.isArray() || t.getName().startsWith("com.noop")) { GoldenTest.put(k + ".len", n); for (int i = 0; i < Math.min(n, 64); i++) value(k + "." + i, Array.get(v, i), depth - 1); }
            return;
        }
        if (v instanceof Collection) { Collection<?> col = (Collection<?>) v; GoldenTest.put(k + ".size", col.size()); if (!arrays) return; int i = 0; for (Object e : col) { if (i >= 40) break; value(k + "." + i, e, depth - 1); i++; } return; }
        if (v instanceof Map) { GoldenTest.put(k + ".size", ((Map<?, ?>) v).size()); return; }
        if (depth > 0 && c.getName().startsWith("com.noop.mgecg")) into(k, v, depth, new String[0]);
    }
}
