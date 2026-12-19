package com.example.updaterblock;

import android.util.Log;
import io.github.libxposed.api.XposedModule;

public class MainModule extends XposedModule {

    private static final String TAG = "UpdaterBlock";
    private static final String PKG = "com.android.updater";

    private String myProcess = "";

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

        HookRegistry hooks = new HookRegistry(this, param.getClassLoader());
        Class<?> updater = hooks.load(PKG + ".K");
        if (updater != null) {
            new CoreHooks(hooks).install(updater, hooks.load(PKG + ".UpdateInfo"), hooks.load(PKG + ".q"));
        }
        if (hooks.missing() > 0) warn("[CORE] incomplete protection, missing=" + hooks.missing());
        else info("[CORE] all entry and effect hooks registered");

        SettingsHooks settings = new SettingsHooks(hooks);
        settings.install(updater);
        new PreferenceHooks(hooks, settings).install();
        info("[HOOK] summary ok=" + hooks.registered() + " miss=" + hooks.missing());
    }

    void info(String s) {
        log(Log.INFO, TAG, s);
    }

    void warn(String s) {
        log(Log.WARN, TAG, s);
    }
}
