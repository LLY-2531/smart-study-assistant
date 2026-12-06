package com.smartedcation.utils;

public class CurrentHolder {

    private static final ThreadLocal<Integer> CURRENT_LOCAL = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_ROLE = new ThreadLocal<>();

    public static void setCurrentId(Integer employeeId) {
        CURRENT_LOCAL.set(employeeId);
    }

    public static Integer getCurrentId() {
        return CURRENT_LOCAL.get();
    }

    public static void setCurrentRole(String role) {
        CURRENT_ROLE.set(role);
    }

    public static String getCurrentRole() {
        return CURRENT_ROLE.get();
    }

    /** 是否管理员（role = ADMIN） */
    public static boolean isAdmin() {
        return "ADMIN".equals(CURRENT_ROLE.get());
    }

    public static void remove() {
        CURRENT_LOCAL.remove();
        CURRENT_ROLE.remove();
    }
}
