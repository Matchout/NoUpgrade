package com.example.updaterblock;

/** A grant lives only for the synchronous duration of a verified UI entry. */
final class UpdatePolicy {
    enum Action { DOWNLOAD, INSTALL, REBOOT }

    private static final String HOST = "com.android.updater.";
    private final ThreadLocal<Grant> active = new ThreadLocal<>();

    private static final class Grant {
        final Action action;
        final Object target;

        Grant(Action action, Object target) {
            this.action = action;
            this.target = target;
        }
    }

    static boolean manual(boolean ownUid, StackTraceElement[] stack) {
        if (!ownUid) return false;
        boolean updater = false;
        boolean click = false;
        for (StackTraceElement frame : stack) {
            String name = frame.getClassName();
            String method = frame.getMethodName();
            if (("android.os.Binder".equals(name) && method.startsWith("execTransact"))
                    || (name.startsWith(HOST) && "onTransact".equals(method))) return false;
            if (name.startsWith(HOST) && ("onClick".equals(method)
                    || "onPreferenceClick".equals(method))) updater = true;
            if ("android.view.View".equals(name) && "performClick".equals(method)
                    || "androidx.preference.Preference".equals(name) && "performClick".equals(method)
                    || "android.app.AlertController$ButtonHandler".equals(name)
                    || "com.android.internal.app.AlertController$ButtonHandler".equals(name)
                    || "androidx.appcompat.app.AlertController$ButtonHandler".equals(name)) click = true;
        }
        return updater && click;
    }

    interface Operation { Object run() throws Throwable; }

    Object enter(Action action, Object target, boolean manual, Operation operation) throws Throwable {
        Grant previous = active.get();
        if (manual) active.set(new Grant(action, target));
        else active.remove();
        try {
            return operation.run();
        } finally {
            if (previous == null) active.remove();
            else active.set(previous);
        }
    }

    boolean allows(Action action, Object target) {
        Grant grant = active.get();
        return grant != null && grant.action == action
                && (action != Action.DOWNLOAD || target != null && grant.target == target);
    }
}
