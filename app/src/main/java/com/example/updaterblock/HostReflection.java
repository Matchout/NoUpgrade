package com.example.updaterblock;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

final class HostReflection {
    private HostReflection() {}

    private static Method findMethod(Class<?> c, String name, Class<?>[] sig) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try {
                Method m = k.getDeclaredMethod(name, sig);
                m.setAccessible(true);
                return m;
            } catch (Throwable ignored) {
            }
        }
        try {
            return c.getMethod(name, sig);
        } catch (Throwable t) {
            return null;
        }
    }

    static Object callRet(Object o, String name, Class<?>[] sig, Object... args) {
        if (o == null) return null;
        try {
            Method m = findMethod(o.getClass(), name, sig);
            return m == null ? null : m.invoke(o, args);
        } catch (Throwable t) {
            return null;
        }
    }

    static boolean callQuiet(Object o, String name, Class<?>[] sig, Object... args) {
        if (o == null) return false;
        try {
            Method m = findMethod(o.getClass(), name, sig);
            if (m == null) return false;
            m.invoke(o, args);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static Object field(Object o, String name) {
        if (o == null) return null;
        try {
            Field f = o.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(o);
        } catch (Throwable t) {
            return null;
        }
    }
}
