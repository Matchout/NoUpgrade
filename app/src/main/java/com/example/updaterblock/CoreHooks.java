package com.example.updaterblock;

import android.os.Binder;
import android.os.Process;
import static com.example.updaterblock.UpdatePolicy.Action;
import static com.example.updaterblock.UpdatePolicy.Action.*;

final class CoreHooks {
    private final HookRegistry hooks;
    private final UpdatePolicy policy = new UpdatePolicy();

    CoreHooks(HookRegistry hooks) {
        this.hooks = hooks;
    }

    void install(Class<?> k, Class<?> update, Class<?> cb) {
        Class<?> b = boolean.class;
        Class<?> str = String.class;
        if (cb != null) {
            if (update != null) entry(k, "P0", DOWNLOAD, update, int.class, cb);
            entry(k, "c1", INSTALL, cb, b);
            entry(k, "Z0", INSTALL, str, str, cb, b);
            entry(k, "T", INSTALL, cb, str, str, str, b);
        }
        entry(k, "e0", REBOOT, b);
        if (update != null) effect(k, "F5", DOWNLOAD, update, int.class, b, b);
        effect(k, "R3", INSTALL, b, b);
        effect(k, "O3", INSTALL, str, str, str, b);
        effect(k, "P3", INSTALL, str, str, str, b, b, b);
        effect(k, "F4", REBOOT, b, b, b);
    }

    private void entry(Class<?> k, String name, Action action, Class<?>... signature) {
        hooks.hook(k, name, signature, "entry." + name, chain -> {
            boolean manual = UpdatePolicy.manual(Binder.getCallingUid() == Process.myUid(),
                    new Throwable().getStackTrace());
            if (!manual && ("Z0".equals(name) || "T".equals(name))) {
                hooks.warn("[BLOCK] external install " + name);
                return null;
            }
            Object target = action == DOWNLOAD ? HookRegistry.arg(chain, 0) : null;
            return policy.enter(action, target, manual, () -> chain.proceed());
        });
    }

    private void effect(Class<?> k, String name, Action action, Class<?>... signature) {
        hooks.hook(k, name, signature, "effect." + name, chain -> {
            Object target = action == DOWNLOAD ? HookRegistry.arg(chain, 0) : null;
            if (policy.allows(action, target)) return chain.proceed();
            hooks.warn("[BLOCK] " + action + " " + name);
            return null;
        });
    }
}
