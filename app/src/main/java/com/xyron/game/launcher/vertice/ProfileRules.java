package com.xyron.game.launcher.vertice;

import java.util.Collection;

public final class ProfileRules {
    public static final int LIMIT = 12;
    private ProfileRules() {}
    public static boolean validNickname(String value) {
        return value != null && value.matches("[A-Za-z][A-Za-z0-9_]{2,23}");
    }
    public static boolean duplicate(Collection<String> names, String nickname) {
        for (String name : names) if (name.equalsIgnoreCase(nickname)) return true;
        return false;
    }
    public static int avatar(int value) { return Math.max(0, Math.min(5, value)); }
}
