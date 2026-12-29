package com.accesstechhub.japadeepam;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

/**
 * The installer's answer to the in-app update: it either asks the person to confirm the install,
 * which this opens, or it reports how the install went.
 */
public class InstallReceiver extends BroadcastReceiver {

    static final String ACTION = "com.accesstechhub.japadeepam.INSTALL_STATUS";

    @Override
    public void onReceive(Context c, Intent intent) {
        if (c == null || intent == null) return;
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    c.startActivity(confirm);
                } catch (Throwable ignored) {
                    Toast.makeText(c, R.string.update_install_failed, Toast.LENGTH_LONG).show();
                }
            }
            return;
        }
        int message = status == PackageInstaller.STATUS_SUCCESS
                ? R.string.update_installed : R.string.update_install_failed;
        try {
            Toast.makeText(c, message, Toast.LENGTH_LONG).show();
        } catch (Throwable ignored) {
            // a missing toast must never take the app down
        }
    }
}
