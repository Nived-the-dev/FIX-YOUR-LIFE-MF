package com.fixyourlife.blocker;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/** Transparent, reversible Android administrator protection; no Settings interception. */
final class UninstallProtection {
    private final Context context;
    private final DevicePolicyManager policy;
    private final ComponentName admin;

    UninstallProtection(Context context) {
        this.context = context.getApplicationContext();
        policy = context.getSystemService(DevicePolicyManager.class);
        admin = new ComponentName(context, ProtectionAdmin.class);
    }
    boolean isActive() {
        try { return policy != null && policy.isAdminActive(admin); }
        catch (RuntimeException e) { return false; }
    }
    boolean isManaged() {
        try {
            return policy != null && (policy.isDeviceOwnerApp(context.getPackageName())
                || policy.isProfileOwnerApp(context.getPackageName()));
        } catch (RuntimeException e) { return false; }
    }
    Intent activationIntent() {
        return new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Adds an extra step before uninstalling this content filter. You can always deactivate this permission in Android settings. No other device administration powers are requested.");
    }
    void releasePersonal() {
        if (isManaged()) return; // Device ownership is separate and must be managed externally.
        if (isActive()) policy.removeActiveAdmin(admin);
    }
}
