package com.example.updaterblock;

import android.content.Context;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

import static com.example.updaterblock.UpdatePolicy.Action;
import static com.example.updaterblock.UpdatePolicy.Action.*;

public class MainModule extends XposedModule {

    private static final String TAG = "UpdaterBlock";
    private static final String PKG = "com.android.updater";

    private String myProcess = "";
    private int nOk = 0;
    private int nMiss = 0;
    private static ClassLoader sHostCl = null;
    private static volatile String sLastLockSig = null;
    private final UpdatePolicy policy = new UpdatePolicy();

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        myProcess = String.valueOf(param.getProcessName());
        info("[LIFECYCLE] process=" + myProcess);
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        String pkg = param.getPackageName();
        if (!PKG.equals(pkg)) return;
        if (!PKG.equals(myProcess)) {
            info("[SKIP] non-main process=" + myProcess);
            return;
        }
        ClassLoader cl = param.getClassLoader();
        sHostCl = cl;
        Class<?> k = load(cl, PKG + ".K");
        if (k != null) {
            installCore(k, load(cl, PKG + ".UpdateInfo"), load(cl, PKG + ".q"));
        }
        if (nMiss > 0) warn("[CORE] incomplete protection, missing=" + nMiss);
        else info("[CORE] all entry and effect hooks registered");
        installSettings(cl, k);
        installUi(cl);
        info("[HOOK] summary ok=" + nOk + " miss=" + nMiss);
    }

    private Class<?> load(ClassLoader cl, String name) {
        try {
            return Class.forName(name, false, cl);
        } catch (Throwable t) {
            nMiss++;
            warn("[HOOK] missing " + name + ": " + t);
            return null;
        }
    }

    private void installCore(Class<?> k, Class<?> update, Class<?> cb) {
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
        hookM(k, name, signature, "entry." + name, chain -> {
            boolean manual = UpdatePolicy.manual(Binder.getCallingUid() == Process.myUid(),
                    new Throwable().getStackTrace());
            if (!manual && ("Z0".equals(name) || "T".equals(name))) {
                warn("[BLOCK] external install " + name);
                return null;
            }
            Object target = action == DOWNLOAD ? arg(chain, 0) : null;
            return policy.enter(action, target, manual, () -> chain.proceed());
        });
    }

    private void effect(Class<?> k, String name, Action action, Class<?>... signature) {
        hookM(k, name, signature, "effect." + name, chain -> {
            Object target = action == DOWNLOAD ? arg(chain, 0) : null;
            if (policy.allows(action, target)) return chain.proceed();
            warn("[BLOCK] " + action + " " + name);
            return null;
        });
    }

    private void installSettings(ClassLoader cl, Class<?> k) {
        Class<?> app = load(cl, PKG + ".Application");
        if (app != null) hookM(app, "onCreate", new Class[]{}, "app.onCreate", chain -> {
            Object result = chain.proceed();
            if (chain.getThisObject() instanceof Context c) writeAutoDownloadOff(c);
            return result;
        });
        if (k != null) hookM(k, "z0", new Class[]{boolean.class}, "settings.z0",
                chain -> chain.proceed(new Object[]{Boolean.FALSE}));
        Class<?> v = load(cl, "q0.v");
        if (v == null) return;
        hookM(v, "b", new Class[]{Context.class}, "settings.read", chain -> {
            chain.proceed();
            writeAutoDownloadOff((Context) arg(chain, 0));
            return Boolean.FALSE;
        });
        hookM(v, "s", new Class[]{Context.class, boolean.class}, "settings.write",
                chain -> chain.proceed(new Object[]{arg(chain, 0), Boolean.FALSE}));
    }

    private void installUi(ClassLoader cl) {
        Class<?> f = load(cl, PKG + ".F");
        if (f == null) return;
        hookM(f, "j2", new Class[]{Bundle.class, String.class}, "ui.j2", chain -> {
            Object result = chain.proceed();
            lockAutoUpdate(field(chain.getThisObject(), "V0"));
            return result;
        });
        hookM(f, "v3", new Class[]{}, "ui.v3", chain -> {
            Object result = chain.proceed();
            Object pref = field(chain.getThisObject(), "V0");
            lockAutoUpdate(pref);
            writeAutoDownloadOff(ctxOfPref(pref));
            return result;
        });
        Class<?> pref = load(cl, "androidx.preference.Preference");
        if (pref != null) {
            hookM(f, "c", new Class[]{pref, Object.class}, "ui.change",
                    chain -> locked(chain) ? Boolean.FALSE : chain.proceed());
            hookM(f, "e", new Class[]{pref}, "ui.click",
                    chain -> locked(chain) ? Boolean.TRUE : chain.proceed());
        }
        try {
            Class<?> fa = Class.forName("com.android.updater.F$a", false, cl);
            for (Method m : fa.getDeclaredMethods()) {
                if ("onServiceConnected".equals(m.getName()) && m.getParameterCount() == 2) {
                    hookM(fa, m.getName(), m.getParameterTypes(), "ui.svcConnected", chain -> {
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
            warn("[UI] F$a hook failed: " + t);
        }
    }

    private boolean locked(XposedInterface.Chain chain) {
        Object pref = arg(chain, 0);
        if (pref == null || pref != field(chain.getThisObject(), "V0")) return false;
        lockAutoUpdate(pref);
        return true;
    }

    private void lockAutoUpdate(Object pref) {
        if (pref == null) {
            warn("[UI] V0 not found");
            return;
        }
        boolean c1 = callQuiet(pref, "setChecked", new Class[]{boolean.class}, false);
        boolean c2 = callQuiet(pref, "setEnabled", new Class[]{boolean.class}, false);
        boolean c3 = callQuiet(pref, "setSelectable", new Class[]{boolean.class}, false);
        boolean c4 = callQuiet(pref, "setPersistent", new Class[]{boolean.class}, false);
        boolean nl = installNoopListener(pref);
        String sig = "setChecked=" + c1 + " setEnabled=" + c2 + " setSelectable=" + c3
                + " setPersistent=" + c4 + " noopListener=" + nl;
        if (!sig.equals(sLastLockSig)) {
            sLastLockSig = sig;
            info("[UI] auto_download row kept visible; " + sig + " (F.c/F.e reject change/click)");
        }
    }

    private boolean installNoopListener(Object pref) {
        if (pref == null || sHostCl == null) return false;

        try {
            Class<?> cif = Class.forName("androidx.preference.Preference$c", false, sHostCl);
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(sHostCl, new Class<?>[]{cif},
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
                info("[UI] noop change listener installed");
                return true;
            }
            warn("[UI] D0 listener install failed");
            return false;
        } catch (Throwable t) {
            warn("[UI] proxy listener failed: " + t);
            return false;
        }
    }

    private static Context ctxOfPref(Object pref) {
        Object c = callRet(pref, "getContext", new Class[]{});
        return c instanceof Context ? (Context) c : null;
    }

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

    private static Object callRet(Object o, String name, Class<?>[] sig, Object... args) {
        if (o == null) return null;
        try {
            Method m = findMethod(o.getClass(), name, sig);
            return m == null ? null : m.invoke(o, args);
        } catch (Throwable t) {
            return null;
        }
    }

    private boolean callQuiet(Object o, String name, Class<?>[] sig, Object... args) {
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

    private void writeAutoDownloadOff(Context c) {
        if (c == null) return;
        for (String key : new String[]{"auto_download", "auto_update"}) {
            try {
                var resolver = c.getContentResolver();
                if (Settings.Secure.getInt(resolver, key, 0) != 0
                        && !Settings.Secure.putInt(resolver, key, 0)) {
                    warn("[SETTINGS] write rejected: " + key);
                }
            } catch (RuntimeException failure) {
                warn("[SETTINGS] " + key + ": " + failure);
            }
        }
    }

    private void hookM(Class<?> c, String name, Class<?>[] sig, String id, XposedInterface.Hooker h) {
        try {
            Method m = c.getDeclaredMethod(name, sig);
            ((XposedInterface) this).hook(m)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(h);
            nOk++;
        } catch (Throwable t) {
            nMiss++;
            warn("[HOOK] " + id + " MISS: " + t);
        }
    }

    private static Object arg(XposedInterface.Chain chain, int i) {
        try {
            java.util.List<?> a = chain.getArgs();
            return a != null && i >= 0 && i < a.size() ? a.get(i) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object field(Object o, String name) {
        if (o == null) return null;
        try {
            Field f = o.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(o);
        } catch (Throwable t) {
            return null;
        }
    }

    private void info(String s) {
        log(Log.INFO, TAG, s);
    }

    private void warn(String s) {
        log(Log.WARN, TAG, s);
    }

}
