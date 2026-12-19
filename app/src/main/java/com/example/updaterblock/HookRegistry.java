package com.example.updaterblock;

import java.lang.reflect.Method;
import io.github.libxposed.api.XposedInterface;

final class HookRegistry {
    private final MainModule module;
    final ClassLoader loader;
    private int nOk;
    private int nMiss;

    HookRegistry(MainModule module, ClassLoader loader) {
        this.module = module;
        this.loader = loader;
    }

    int registered() { return nOk; }
    int missing() { return nMiss; }
    void info(String message) { module.info(message); }
    void warn(String message) { module.warn(message); }

    Class<?> load(String name) {
        try {
            return Class.forName(name, false, loader);
        } catch (Throwable t) {
            nMiss++;
            warn("[HOOK] missing " + name + ": " + t);
            return null;
        }
    }

    void hook(Class<?> c, String name, Class<?>[] sig, String id, XposedInterface.Hooker h) {
        try {
            Method m = c.getDeclaredMethod(name, sig);
            module.hook(m)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(h);
            nOk++;
        } catch (Throwable t) {
            nMiss++;
            warn("[HOOK] " + id + " MISS: " + t);
        }
    }

    static Object arg(XposedInterface.Chain chain, int i) {
        try {
            java.util.List<?> a = chain.getArgs();
            return a != null && i >= 0 && i < a.size() ? a.get(i) : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
