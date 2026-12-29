package com.accesstechhub.japadeepam;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * The Backup and restore folder. Two rows only: Backup first, Restore second, in that order.
 * Backups go into Download/Japa Deepam, the folder every phone shows in its Files app,
 * and Restore reads them back from the same place, asking before it replaces saved japa.
 */
public class BackupActivity extends SettingsActivity {

    @Override
    void render() {
        column.removeAllViews();
        Button top = Ui.topBack(this, palette, getString(R.string.back_to_settings));
        top.setOnClickListener(v -> finish());
        Clicks.sound(top);
        LinearLayout.LayoutParams topParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topParams.topMargin = Ui.dp(this, 6);
        column.addView(top, topParams);


        TextView title = new TextView(this);
        title.setText(R.string.backup_folder);
        title.setTextColor(palette.text);
        title.setTextSize(Ui.textSp(title.getContext(), 1.7143f));
        title.setTypeface(null, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setPadding(0, 0, 0, Ui.dp(this, 8));
        column.addView(title);

        TextView where = new TextView(this);
        where.setText(R.string.backup_location);
        where.setTextColor(palette.muted);
        where.setTextSize(Ui.textSp(where.getContext(), 1.3571f));
        where.setLineSpacing(Ui.dp(this, 3), 1f);
        where.setPadding(0, 0, 0, Ui.dp(this, 12));
        column.addView(where);

        row(getString(R.string.backup), null, v -> backup());

        row(getString(R.string.restore), null, v -> restore());

        applyAnimations();
    }

    /** Writes the backup into the folder and says the file's name and where it went. */
    private void backup() {
        String name = prefs.writeBackup(this);
        if (name == null) {
            speakNow(getString(R.string.export_failed));
            return;
        }
        speakNow(getString(R.string.backup_saved, name));
    }

    /** Lists the backups in that folder and reads the chosen one back, asking before replacing. */
    private void restore() {
        final List<String[]> files = prefs.listBackups(this);
        if (files.isEmpty()) {
            speakNow(getString(R.string.restore_none));
            return;
        }
        if (files.size() == 1) {
            askReplace(files.get(0));
            return;
        }
        String[] names = new String[files.size()];
        for (int i = 0; i < files.size(); i++) names[i] = files.get(i)[0];
        new AlertDialog.Builder(this)
                .setTitle(R.string.restore)
                .setItems(names, (d, which) -> askReplace(files.get(which)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Reads one file; if dhikr are already saved, asks before replacing them. */
    private void askReplace(final String[] file) {
        final String json = prefs.readBackup(this, file[1]);
        final int incoming = prefs.countRecords(json);
        if (incoming < 0) {
            speakNow(getString(R.string.restore_failed));
            return;
        }
        final int existing = prefs.library().length();
        if (existing == 0) {
            finishRestore(json);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.restore)
                .setMessage(getString(R.string.restore_message, existing, incoming))
                .setPositiveButton(R.string.yes, (d, w) -> finishRestore(json))
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void finishRestore(String json) {
        int restored = prefs.importLibrary(json);
        if (restored < 0) {
            speakNow(getString(R.string.restore_failed));
            return;
        }
        speakNow(getString(R.string.restore_done, restored));
    }
}
