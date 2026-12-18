package com.example.updaterblock;

import static com.example.updaterblock.UpdatePolicy.Action.*;

public class PolicyTest {
    static StackTraceElement frame(String type, String name) {
        return new StackTraceElement(type, name, null, 1);
    }

    public static void main(String[] args) throws Throwable {
        var handler = frame("com.android.updater.UpdateActivity$1", "onClick");
        var click = frame("android.view.View", "performClick");
        var binder = frame("android.os.Binder", "execTransactInternal");
        var ui = new StackTraceElement[]{handler, click};
        assert UpdatePolicy.manual(true, ui);
        assert !UpdatePolicy.manual(false, ui);
        assert !UpdatePolicy.manual(true, Thread.currentThread().getStackTrace());
        assert !UpdatePolicy.manual(true, new StackTraceElement[]{handler});
        assert !UpdatePolicy.manual(true, new StackTraceElement[]{click, binder, handler});
        assert !UpdatePolicy.manual(true, new StackTraceElement[]{
                frame("com.android.updater.MainActivity", "onResume"), click});
        var policy = new UpdatePolicy();
        Object id = new Object();
        assert !policy.allows(INSTALL, null);
        policy.enter(DOWNLOAD, id, true, () -> {
            assert policy.allows(DOWNLOAD, id);
            assert !policy.allows(DOWNLOAD, new Object());
            assert !policy.allows(DOWNLOAD, null);
            assert !policy.allows(INSTALL, null);
            var async = new java.util.concurrent.FutureTask<Boolean>(() -> policy.allows(DOWNLOAD, id));
            new Thread(async).start();
            assert !async.get();
            policy.enter(DOWNLOAD, id, false, () -> {
                assert !policy.allows(DOWNLOAD, id);
                return null;
            });
            assert policy.allows(DOWNLOAD, id);
            return null;
        });
        assert !policy.allows(DOWNLOAD, id);
        try {
            policy.enter(INSTALL, null, true, () -> {
                assert policy.allows(INSTALL, null);
                assert !policy.allows(REBOOT, null);
                throw new IllegalStateException();
            });
            throw new AssertionError();
        } catch (IllegalStateException expected) {
            assert !policy.allows(INSTALL, null);
        }
        assert Boolean.TRUE.equals(policy.enter(REBOOT, null, true, () -> policy.allows(REBOOT, null)));
        assert !policy.allows(REBOOT, null);
        System.out.println("Update policy tests passed");
    }
}
