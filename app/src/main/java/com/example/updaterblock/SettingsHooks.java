package com.example.updaterblock;

import android.content.Context;
import android.provider.Settings;

final class SettingsHooks {
    private final HookRegistry hooks;

    SettingsHooks(HookRegistry hooks) {
        this.hooks = hooks;
    }

    void install(Class<?> k) {
        Class<?> app = hooks.load("com.android.updater.Application");
        if (app != null) hooks.hook(app, "onCreate", new Class<?>[]{}, "app.onCreate", chain -> {
            Object result = chain.proceed();
            if (chain.getThisObject() instanceof Context c) writeAutoDownloadOff(c);
            return result;
        });
        if (k != null) hooks.hook(k, "z0", new Class<?>[]{boolean.class}, "settings.z0",
                chain -> chain.proceed(new Object[]{Boolean.FALSE}));
        Class<?> v = hooks.load("q0.v");
        if (v == null) return;
        hooks.hook(v, "b", new Class<?>[]{Context.class}, "settings.read", chain -> {
            chain.proceed();
            writeAutoDownloadOff((Context) HookRegistry.arg(chain, 0));
            return Boolean.FALSE;
        });
        hooks.hook(v, "s", new Class<?>[]{Context.class, boolean.class}, "settings.write",
                chain -> chain.proceed(new Object[]{HookRegistry.arg(chain, 0), Boolean.FALSE}));
    }

    void writeAutoDownloadOff(Context c) {
        if (c == null) return;
        for (String key : new String[]{"auto_download", "auto_update"}) {
            try {
                var resolver = c.getContentResolver();
                if (Settings.Secure.getInt(resolver, key, 0) != 0
                        && !Settings.Secure.putInt(resolver, key, 0)) {
                    hooks.warn("[SETTINGS] write rejected: " + key);
                }
            } catch (RuntimeException failure) {
                hooks.warn("[SETTINGS] " + key + ": " + failure);
            }
        }
    }
}
