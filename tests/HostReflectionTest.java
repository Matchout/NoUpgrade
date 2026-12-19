package com.example.updaterblock;

import static com.example.updaterblock.HostReflection.*;

public class HostReflectionTest {
    private static class BasePreference {
        private boolean checked = true;
        private void setChecked(boolean value) { checked = value; }
        private boolean isChecked() { return checked; }
        private void broken() { throw new IllegalStateException(); }
    }

    private static final class Preference extends BasePreference {
        private final Object V0 = new Object();
    }

    public static void main(String[] args) {
        var pref = new Preference();
        var bool = new Class<?>[]{boolean.class};
        var empty = new Class<?>[]{};
        assert field(pref, "V0") == pref.V0;
        assert field(pref, "missing") == null;
        assert field(null, "V0") == null;
        assert Boolean.TRUE.equals(callRet(pref, "isChecked", empty));
        assert !callQuiet(pref, "setEnabled", bool, false);
        assert !callQuiet(pref, "broken", empty);
        assert callQuiet(pref, "setChecked", bool, false);
        assert Boolean.FALSE.equals(callRet(pref, "isChecked", empty));
        System.out.println("Host reflection tests passed");
    }
}
