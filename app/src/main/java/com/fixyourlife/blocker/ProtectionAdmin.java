package com.fixyourlife.blocker;

import android.app.admin.DeviceAdminReceiver;

/** Receiver for explicitly authorized Android management only; no activation or provisioning tricks. */
public final class ProtectionAdmin extends DeviceAdminReceiver {}
