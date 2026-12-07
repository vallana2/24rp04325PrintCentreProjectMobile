package com.printcentre.app;

import android.content.Context;
import android.content.SharedPreferences;

public class Session {
    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("session", Context.MODE_PRIVATE);
    }
    public static void save(Context c, String token, String name, String role) {
        sp(c).edit().putString("token", token).putString("name", name).putString("role", role).apply();
    }
    public static String token(Context c) { return sp(c).getString("token", ""); }
    public static String name(Context c) { return sp(c).getString("name", ""); }
    public static String role(Context c) { return sp(c).getString("role", ""); }
    public static boolean isOperator(Context c) { return "print_operator".equals(role(c)); }
    public static void clear(Context c) { sp(c).edit().clear().apply(); }
}
