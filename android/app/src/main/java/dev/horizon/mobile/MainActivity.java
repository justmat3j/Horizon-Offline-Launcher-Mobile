package dev.horizon.mobile;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class MainActivity extends Activity {
    private static final int PICK_RESOURCES = 1;
    private static final long MAX_UNCOMPRESSED_BYTES = 8L * 1024 * 1024 * 1024;
    private static final int PURPLE = Color.rgb(139, 92, 246);
    private static final int DEEP_PURPLE = Color.rgb(124, 58, 237);

    private TextView status;
    private Button play;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(17, 14, 28));
        getWindow().setNavigationBarColor(Color.rgb(17, 14, 28));
        showHome();
    }

    private void showHome() {
        int background = Color.rgb(17, 14, 28);
        int foreground = Color.rgb(245, 243, 255);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(28), dp(44), dp(28), dp(28));
        content.setBackgroundColor(background);

        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextColor(foreground);
        title.setTextSize(36);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        content.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText(R.string.subtitle);
        subtitle.setTextColor(Color.rgb(196, 181, 253));
        subtitle.setTextSize(16);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = matchWrap();
        subtitleParams.topMargin = dp(12);
        content.addView(subtitle, subtitleParams);

        TextView instructions = new TextView(this);
        instructions.setText(R.string.resource_instructions);
        instructions.setTextColor(Color.rgb(203, 199, 216));
        instructions.setTextSize(14);
        instructions.setLineSpacing(dp(4), 1f);
        instructions.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams instructionsParams = matchWrap();
        instructionsParams.topMargin = dp(28);
        content.addView(instructions, instructionsParams);

        Button importButton = new Button(this);
        importButton.setText(R.string.import_resources);
        importButton.setTextColor(foreground);
        importButton.setOnClickListener(v -> chooseResources());
        LinearLayout.LayoutParams importParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        importParams.topMargin = dp(24);
        content.addView(importButton, importParams);

        status = new TextView(this);
        status.setTextColor(Color.rgb(196, 181, 253));
        status.setTextSize(14);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(12);
        content.addView(status, statusParams);

        play = new Button(this);
        play.setText(R.string.play);
        play.setTextColor(Color.WHITE);
        play.setTextSize(18);
        play.setBackgroundTintList(android.content.res.ColorStateList.valueOf(PURPLE));
        play.setOnClickListener(v -> startActivity(new Intent(this, GameActivity.class)));
        LinearLayout.LayoutParams playParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(58));
        playParams.topMargin = dp(28);
        content.addView(play, playParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);
        scroll.addView(content);
        setContentView(scroll);
        updateReadyState();
    }

    private void chooseResources() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("application/zip");
        startActivityForResult(pick, PICK_RESOURCES);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_RESOURCES || resultCode != RESULT_OK || data == null) {
            return;
        }
        Uri archive = data.getData();
        if (archive == null) {
            status.setText(R.string.import_failed);
            return;
        }
        status.setText(R.string.importing);
        new Thread(() -> {
            try {
                importPreparedResources(archive);
                runOnUiThread(() -> {
                    status.setText(R.string.resources_ready);
                    updateReadyState();
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    status.setText(getString(R.string.import_error, error.getMessage()));
                    play.setEnabled(resourcesReady());
                });
            }
        }, "horizon-resource-import").start();
    }

    private void importPreparedResources(Uri archive) throws Exception {
        File parent = new File(getFilesDir(), ".local/horizon-client");
        if (!parent.isDirectory() && !parent.mkdirs()) {
            throw new java.io.IOException("could not create the game data folder");
        }
        File staging = new File(parent, "26.3.importing");
        File current = new File(parent, "26.3");
        File backup = new File(parent, "26.3.previous");
        deleteTree(staging);
        if (!staging.mkdirs()) {
            throw new java.io.IOException("could not create the import folder");
        }

        long expanded = 0;
        InputStream source = getContentResolver().openInputStream(archive);
        if (source == null) {
            throw new java.io.IOException("the selected archive could not be opened");
        }
        try (InputStream input = source;
             ZipInputStream zip = new ZipInputStream(new BufferedInputStream(input))) {
            byte[] buffer = new byte[32 * 1024];
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                File output = new File(staging, entry.getName()).getCanonicalFile();
                String root = staging.getCanonicalPath() + File.separator;
                if (!output.getPath().equals(staging.getCanonicalPath())
                        && !output.getPath().startsWith(root)) {
                    throw new java.io.IOException("the archive contains an invalid path");
                }
                if (entry.isDirectory()) {
                    if (!output.isDirectory() && !output.mkdirs()) {
                        throw new java.io.IOException("could not create an import folder");
                    }
                } else {
                    File outputParent = output.getParentFile();
                    if (!outputParent.isDirectory() && !outputParent.mkdirs()) {
                        throw new java.io.IOException("could not create an import folder");
                    }
                    try (FileOutputStream file = new FileOutputStream(output)) {
                        int count;
                        while ((count = zip.read(buffer)) != -1) {
                            expanded += count;
                            if (expanded > MAX_UNCOMPRESSED_BYTES) {
                                throw new java.io.IOException("the archive is too large");
                            }
                            file.write(buffer, 0, count);
                        }
                    }
                }
                zip.closeEntry();
            }
            if (!new File(staging, "horizon-resources.json").isFile()) {
                throw new java.io.IOException("the archive root must contain horizon-resources.json");
            }
            deleteTree(backup);
            if (current.exists() && !current.renameTo(backup)) {
                throw new java.io.IOException("could not replace the previous resource files");
            }
            if (!staging.renameTo(current)) {
                if (backup.exists()) {
                    backup.renameTo(current);
                }
                throw new java.io.IOException("could not install the imported resource files");
            }
            deleteTree(backup);
        } catch (Exception error) {
            deleteTree(staging);
            throw error;
        }
    }

    private static void deleteTree(File path) throws java.io.IOException {
        if (!path.exists()) {
            return;
        }
        if (path.isDirectory()) {
            File[] children = path.listFiles();
            if (children == null) {
                throw new java.io.IOException("could not read an import folder");
            }
            for (File child : children) {
                deleteTree(child);
            }
        }
        if (!path.delete()) {
            throw new java.io.IOException("could not clean up an import folder");
        }
    }

    private void updateReadyState() {
        boolean ready = resourcesReady();
        play.setEnabled(ready);
        play.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ready ? PURPLE : DEEP_PURPLE));
        status.setText(ready ? R.string.resources_ready : R.string.resources_missing);
    }

    private boolean resourcesReady() {
        return new File(
                getFilesDir(), ".local/horizon-client/26.3/horizon-resources.json").isFile();
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
