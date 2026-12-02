package dev.horizon.mobile;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.net.TrafficStats;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.view.Gravity;
import android.view.ViewGroup;
import android.provider.OpenableColumns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class MainActivity extends Activity {
    private static final int PICK_RESOURCES = 1;
    private static final int PICK_MINECRAFT_JAR = 2;
    private static final long MAX_UNCOMPRESSED_BYTES = 8L * 1024 * 1024 * 1024;
    private static final long MAX_JAR_BYTES = 1024L * 1024 * 1024;
    private static final int PURPLE = Color.rgb(139, 92, 246);
    private static final int DEEP_PURPLE = Color.rgb(124, 58, 237);
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView status;
    private TextView jarSourceStatus;
    private Button play;
    private EditText playerName;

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

        TextView nameLabel = new TextView(this);
        nameLabel.setText(R.string.offline_name_label);
        nameLabel.setTextColor(foreground);
        nameLabel.setTextSize(14);
        LinearLayout.LayoutParams nameLabelParams = matchWrap();
        nameLabelParams.topMargin = dp(24);
        content.addView(nameLabel, nameLabelParams);

        playerName = new EditText(this);
        playerName.setSingleLine(true);
        playerName.setTextSize(16);
        playerName.setHint(R.string.offline_name_hint);
        playerName.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        playerName.setFilters(new android.text.InputFilter[] {
                new android.text.InputFilter.LengthFilter(16)
        });
        playerName.setText(getPreferences(MODE_PRIVATE).getString("offline_name", "Player"));
        content.addView(playerName, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        Button importButton = new Button(this);
        importButton.setText(R.string.import_resources);
        importButton.setTextColor(foreground);
        importButton.setOnClickListener(v -> chooseResources());
        LinearLayout.LayoutParams importParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        importParams.topMargin = dp(24);
        content.addView(importButton, importParams);

        Button jarButton = new Button(this);
        jarButton.setText(R.string.select_minecraft_jar);
        jarButton.setTextColor(foreground);
        jarButton.setOnClickListener(v -> chooseMinecraftJar());
        LinearLayout.LayoutParams jarParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        jarParams.topMargin = dp(8);
        content.addView(jarButton, jarParams);

        jarSourceStatus = new TextView(this);
        jarSourceStatus.setTextColor(Color.rgb(203, 199, 216));
        jarSourceStatus.setTextSize(12);
        jarSourceStatus.setGravity(Gravity.CENTER);
        updateJarSourceStatus();
        LinearLayout.LayoutParams jarStatusParams = matchWrap();
        jarStatusParams.topMargin = dp(4);
        content.addView(jarSourceStatus, jarStatusParams);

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
        play.setOnClickListener(v -> playGame());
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

    private void playGame() {
        String name = playerName.getText().toString().trim();
        if (!VALID_NAME.matcher(name).matches()) {
            playerName.setError(getString(R.string.offline_name_invalid));
            return;
        }
        getPreferences(MODE_PRIVATE).edit().putString("offline_name", name).apply();
        try {
            java.io.File nameFile = new java.io.File(getFilesDir(), ".horizon-mobile-player-name");
            try (FileOutputStream output = new FileOutputStream(nameFile, false)) {
                output.write(name.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (Exception error) {
            status.setText(getString(R.string.launch_error, error.getMessage()));
            return;
        }
        showResourceCheck();
    }

    private void showResourceCheck() {
        final LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24), dp(24), dp(24), dp(24));
        panel.setBackgroundColor(Color.rgb(27, 22, 43));
        TextView title = new TextView(this);
        title.setText(R.string.loading_title);
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        panel.addView(title, matchWrap());
        TextView progressText = new TextView(this);
        progressText.setTextColor(Color.rgb(203, 199, 216));
        progressText.setTextSize(14);
        LinearLayout.LayoutParams textParams = matchWrap();
        textParams.topMargin = dp(12);
        panel.addView(progressText, textParams);
        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        LinearLayout.LayoutParams progressParams = matchWrap();
        progressParams.topMargin = dp(12);
        panel.addView(progress, progressParams);
        TextView networkText = new TextView(this);
        networkText.setTextColor(Color.rgb(196, 181, 253));
        networkText.setTextSize(13);
        LinearLayout.LayoutParams networkParams = matchWrap();
        networkParams.topMargin = dp(8);
        panel.addView(networkText, networkParams);
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setView(panel).setCancelable(false).create();
        dialog.show();

        new Thread(() -> {
            java.io.File root = new java.io.File(getFilesDir(), ".local/horizon-client/26.3");
            ArrayDeque<java.io.File> pending = new ArrayDeque<>();
            pending.add(root);
            int total = countFiles(root);
            long previousBytes = TrafficStats.getUidRxBytes(Process.myUid());
            long previousTime = android.os.SystemClock.elapsedRealtime();
            int checked = 0;
            while (!pending.isEmpty()) {
                java.io.File folder = pending.removeFirst();
                java.io.File[] children = folder.listFiles();
                if (children == null) continue;
                for (java.io.File child : children) {
                    if (child.isDirectory()) pending.addLast(child);
                    else checked++;
                }
                final int percent = total == 0 ? 100 : Math.min(100, checked * 100 / total);
                long now = android.os.SystemClock.elapsedRealtime();
                long bytes = TrafficStats.getUidRxBytes(Process.myUid());
                long delta = bytes < 0 || previousBytes < 0 ? 0 : Math.max(0, bytes - previousBytes);
                long elapsed = Math.max(1, now - previousTime);
                String speed = android.text.format.Formatter.formatShortFileSize(
                        MainActivity.this, delta * 1000 / elapsed) + "/s";
                previousBytes = bytes;
                previousTime = now;
                mainHandler.post(() -> {
                    progress.setProgress(percent);
                    progressText.setText(getString(R.string.loading_progress, percent));
                    networkText.setText(getString(R.string.network_speed, speed));
                });
            }
            boolean ready = new java.io.File(root, "horizon-resources.json").isFile();
            mainHandler.post(() -> {
                dialog.dismiss();
                if (!ready) {
                    status.setText(R.string.resources_missing);
                    updateReadyState();
                    return;
                }
                startActivity(new Intent(this, GameActivity.class));
            });
        }, "horizon-mobile-start").start();
    }

    private static int countFiles(java.io.File root) {
        if (!root.isDirectory()) return 0;
        ArrayDeque<java.io.File> pending = new ArrayDeque<>();
        pending.add(root);
        int count = 0;
        while (!pending.isEmpty()) {
            java.io.File[] children = pending.removeFirst().listFiles();
            if (children == null) continue;
            for (java.io.File child : children) {
                if (child.isDirectory()) pending.addLast(child);
                else count++;
            }
        }
        return count;
    }

    private void chooseResources() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("application/zip");
        startActivityForResult(pick, PICK_RESOURCES);
    }

    private void chooseMinecraftJar() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("application/java-archive");
        pick.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {
                "application/java-archive", "application/zip", "application/octet-stream"
        });
        startActivityForResult(pick, PICK_MINECRAFT_JAR);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if ((requestCode != PICK_RESOURCES && requestCode != PICK_MINECRAFT_JAR)
                || resultCode != RESULT_OK || data == null) {
            return;
        }
        Uri archive = data.getData();
        if (archive == null) {
            status.setText(R.string.import_failed);
            return;
        }
        if (requestCode == PICK_MINECRAFT_JAR) {
            status.setText(R.string.importing_jar);
            new Thread(() -> {
                try {
                    importMinecraftJar(archive);
                    runOnUiThread(() -> {
                        updateJarSourceStatus();
                        status.setText(R.string.jar_imported);
                    });
                } catch (Exception error) {
                    runOnUiThread(() -> status.setText(getString(R.string.import_error,
                            error.getMessage())));
                }
            }, "horizon-jar-import").start();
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

    private void importMinecraftJar(Uri uri) throws Exception {
        String displayName = displayName(uri);
        if (!displayName.toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) {
            throw new java.io.IOException("select a file whose name ends in .jar");
        }
        File parent = new File(getFilesDir(), ".local/horizon-client/source");
        if (!parent.isDirectory() && !parent.mkdirs()) {
            throw new java.io.IOException("could not create the source folder");
        }
        File temporary = new File(parent, "client.jar.importing");
        File destination = new File(parent, "client.jar");
        File backup = new File(parent, "client.jar.previous");
        try {
            InputStream source = getContentResolver().openInputStream(uri);
            if (source == null) {
                throw new java.io.IOException("the selected JAR could not be opened");
            }
            long copied = 0;
            try (InputStream input = source; FileOutputStream output = new FileOutputStream(temporary)) {
                byte[] buffer = new byte[32 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    copied += count;
                    if (copied > MAX_JAR_BYTES) {
                        throw new java.io.IOException("the JAR exceeds the 1 GiB import limit");
                    }
                    output.write(buffer, 0, count);
                }
            }
            try (java.util.jar.JarFile jar = new java.util.jar.JarFile(temporary)) {
                if (!jar.entries().hasMoreElements()) {
                    throw new java.io.IOException("the selected file is not a readable JAR archive");
                }
            }
            if (backup.exists() && !backup.delete()) {
                throw new java.io.IOException("could not clean up the previous JAR backup");
            }
            if (destination.exists() && !destination.renameTo(backup)) {
                throw new java.io.IOException("could not replace the previously selected JAR");
            }
            if (!temporary.renameTo(destination)) {
                if (backup.exists()) backup.renameTo(destination);
                throw new java.io.IOException("could not save the selected JAR");
            }
            backup.delete();
        } catch (Exception error) {
            temporary.delete();
            throw error;
        }
    }

    private String displayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (column >= 0) return cursor.getString(column);
            }
        } catch (Exception ignored) {
            // Providers may not expose display names; archive validation still runs below.
        }
        return "selected.jar";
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

    private void updateJarSourceStatus() {
        if (jarSourceStatus == null) return;
        boolean selected = new File(getFilesDir(),
                ".local/horizon-client/source/client.jar").isFile();
        jarSourceStatus.setText(getString(R.string.jar_source_status,
                getString(selected ? R.string.jar_selected : R.string.jar_not_selected)));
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
