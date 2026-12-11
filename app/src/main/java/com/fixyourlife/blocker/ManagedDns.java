package com.fixyourlife.blocker;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.os.UserManager;

/** Only runs on a device already formally managed by this app with guardian authorization. */
final class ManagedDns {
    private final Context context;
    private final DevicePolicyManager dpm;
    private final ComponentName admin;
    ManagedDns(Context c) {
        context = c.getApplicationContext();
        dpm = c.getSystemService(DevicePolicyManager.class);
        admin = new ComponentName(c, ProtectionAdmin.class);
    }
    boolean available() {
        return Build.VERSION.SDK_INT >= 29 && dpm != null &&
            dpm.isDeviceOwnerApp(context.getPackageName()) && dpm.isAdminActive(admin);
    }
    boolean configured() {
        if (!available()) return false;
        try {
            return MainActivity.DNS.equalsIgnoreCase(dpm.getGlobalPrivateDnsHost(admin))
                && dpm.getGlobalPrivateDnsMode(admin) == DevicePolicyManager.PRIVATE_DNS_MODE_PROVIDER_HOSTNAME
                && dpm.getUserRestrictions(admin).getBoolean(UserManager.DISALLOW_CONFIG_PRIVATE_DNS);
        } catch (RuntimeException e) { return false; }
    }
    // Call off the UI thread. Never overwrite an existing unrelated specified-host policy.
    void enforce() {
        if (!available()) throw new IllegalStateException("Guardian-managed device required");
        String host = dpm.getGlobalPrivateDnsHost(admin);
        if (host != null && !host.isEmpty() && !MainActivity.DNS.equalsIgnoreCase(host))
            throw new IllegalStateException("Existing managed DNS policy must be reviewed by the administrator");
        int result = dpm.setGlobalPrivateDnsModeSpecifiedHost(admin, MainActivity.DNS);
        if (result != DevicePolicyManager.PRIVATE_DNS_SET_NO_ERROR)
            throw new IllegalStateException("Family DNS verification failed: " + result);
        dpm.addUserRestriction(admin, UserManager.DISALLOW_CONFIG_PRIVATE_DNS);
        if (!configured()) {
            dpm.clearUserRestriction(admin, UserManager.DISALLOW_CONFIG_PRIVATE_DNS);
            throw new IllegalStateException("Android did not confirm DNS policy");
        }
    }
    // Guardian PIN recovery releases only this app's DNS restriction.
    // Keep the family resolver selected; do not modify unrelated management policies.
    void release() {
        if (!available()) throw new IllegalStateException("Contact the device administrator");
        dpm.clearUserRestriction(admin, UserManager.DISALLOW_CONFIG_PRIVATE_DNS);
        if (dpm.getUserRestrictions(admin).getBoolean(UserManager.DISALLOW_CONFIG_PRIVATE_DNS))
            throw new IllegalStateException("DNS policy is still restricted");
    }
}
