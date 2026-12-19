package com.example.updaterblock;

import android.content.Context;
import android.os.Bundle;
import java.lang.reflect.Method;
import io.github.libxposed.api.XposedInterface;
import static com.example.updaterblock.HostReflection.*;

final class PreferenceHooks {
    private final HookRegistry hooks;
    private final SettingsHooks settings;
    private volatile String lastLockSig;

    PreferenceHooks(HookRegistry hooks, SettingsHooks settings) {
        this.hooks = hooks;
        this.settings = settings;
    }

    void install() {
        Class<?> f = hooks.load("com.android.updater.F");
        if (f == null) return;
        hooks.hook(f, "j2", new Class<?>[]{Bundle.class, String.class}, "ui.j2", chain -> {
            Object result = chain.proceed();
            lockAutoUpdate(field(chain.getThisObject(), "V0"));
            return result;
        });
        hooks.hook(f, "v3", new Class<?>[]{}, "ui.v3", chain -> {
            Object result = chain.proceed();
            Object pref = field(chain.getThisObject(), "V0");
            lockAutoUpdate(pref);
            settings.writeAutoDownloadOff(ctxOfPref(pref));
            return result;
        });
        Class<?> pref = hooks.load("androidx.preference.Preference");
        if (pref != null) {
            hooks.hook(f, "c", new Class<?>[]{pref, Object.class}, "ui.change",
                    chain -> locked(chain) ? Boolean.FALSE : chain.proceed());
            hooks.hook(f, "e", new Class<?>[]{pref}, "ui.click",
                    chain -> locked(chain) ? Boolean.TRUE : chain.proceed());
        }
        try {
            Class<?> fa = Class.forName("com.android.updater.F$a", false, hooks.loader);
            for (Method m : fa.getDeclaredMethods()) {
                if ("onServiceConnected".equals(m.getName()) && m.getParameterCount() == 2) {
                    hooks.hook(fa, m.getName(), m.getParameterTypes(), "ui.svcConnected", chain -> {
                        Object r = chain.proceed();
                        Object self = chain.getThisObject();
                        Object fo = field(self, "a");
                        Object v0 = fo == null ? null : field(fo, "V0");
                        lockAutoUpdate(v0);
                        return r;
                    });
                    break;
                }
            }
        } catch (Throwable t) {
            hooks.warn("[UI] F$a hook failed: " + t);
        }
    }

    private boolean locked(XposedInterface.Chain chain) {
        Object pref = HookRegistry.arg(chain, 0);
        if (pref == null || pref != field(chain.getThisObject(), "V0")) return false;
        lockAutoUpdate(pref);
        return true;
    }

    private void lockAutoUpdate(Object pref) {
        if (pref == null) {
            hooks.warn("[UI] V0 not found");
            return;
        }
        boolean c1 = callQuiet(pref, "setChecked", new Class<?>[]{boolean.class}, false);
        boolean c2 = callQuiet(pref, "setEnabled", new Class<?>[]{boolean.class}, false);
        boolean c3 = callQuiet(pref, "setSelectable", new Class<?>[]{boolean.class}, false);
        boolean c4 = callQuiet(pref, "setPersistent", new Class<?>[]{boolean.class}, false);
        boolean nl = installNoopListener(pref);
        String sig = "setChecked=" + c1 + " setEnabled=" + c2 + " setSelectable=" + c3
                + " setPersistent=" + c4 + " noopListener=" + nl;
        if (!sig.equals(lastLockSig)) {
            lastLockSig = sig;
            hooks.info("[UI] auto_download row kept visible; " + sig + " (F.c/F.e reject change/click)");
        }
    }

    private boolean installNoopListener(Object pref) {
        if (pref == null || hooks.loader == null) return false;

        try {
            Class<?> cif = Class.forName("androidx.preference.Preference$c", false, hooks.loader);
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(hooks.loader, new Class<?>[]{cif},
                    (p, m, a) -> {
                        if (m.getReturnType() == boolean.class && m.getParameterCount() == 2) {
                            return Boolean.FALSE;
                        }
                        if ("toString".equals(m.getName())) return "UpdaterBlockNoop";
                        if ("hashCode".equals(m.getName())) return System.identityHashCode(p);
                        if ("equals".equals(m.getName())) {
                            return a != null && a.length > 0 && p == a[0];
                        }
                        return null;
                    });
            if (callQuiet(pref, "D0", new Class<?>[]{cif}, proxy)) {
                return true;
            }
            hooks.warn("[UI] D0 listener install failed");
            return false;
        } catch (Throwable t) {
            hooks.warn("[UI] proxy listener failed: " + t);
            return false;
        }
    }

    private static Context ctxOfPref(Object pref) {
        Object c = callRet(pref, "getContext", new Class<?>[]{});
        return c instanceof Context ? (Context) c : null;
    }
}
