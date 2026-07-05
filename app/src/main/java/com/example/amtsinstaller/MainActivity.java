package com.example.amtsinstaller;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {
    private static final String AMTS_PACKAGE = "com.amtscitybus.mobileticketingapp";
    private static final String SPLIT_DIR = "splits";

    private TextView statusView;
    private Button permissionButton;
    private Button installButton;
    private Button openButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshState();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(44, 44, 44, 44);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("AMTS Installer");
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        statusView = new TextView(this);
        statusView.setTextSize(16);
        statusView.setPadding(0, 28, 0, 28);
        root.addView(statusView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        permissionButton = new Button(this);
        permissionButton.setText("Allow Install Permission");
        permissionButton.setOnClickListener(v -> openInstallPermissionSettings());
        root.addView(permissionButton);

        installButton = new Button(this);
        installButton.setText("Install AMTS");
        installButton.setOnClickListener(v -> installAmts());
        root.addView(installButton);

        openButton = new Button(this);
        openButton.setText("Open AMTS");
        openButton.setOnClickListener(v -> openAmts());
        root.addView(openButton);

        setContentView(root);
    }

    private void refreshState() {
        boolean canInstall = canRequestInstalls();
        boolean hasAmts = getPackageManager().getLaunchIntentForPackage(AMTS_PACKAGE) != null;
        List<String> splits = listSplitAssets();

        StringBuilder status = new StringBuilder();
        status.append("Embedded APK parts: ").append(splits.size()).append("\n");
        status.append("Install permission: ").append(canInstall ? "allowed" : "needed").append("\n");
        status.append("AMTS status: ").append(hasAmts ? "installed" : "not installed");
        statusView.setText(status.toString());

        permissionButton.setVisibility(canInstall ? View.GONE : View.VISIBLE);
        installButton.setEnabled(canInstall && !splits.isEmpty());
        openButton.setVisibility(hasAmts ? View.VISIBLE : View.GONE);
    }

    private boolean canRequestInstalls() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return true;
        }
        return getPackageManager().canRequestPackageInstalls();
    }

    private void openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName())
            );
            startActivity(intent);
        }
    }

    private void installAmts() {
        if (!canRequestInstalls()) {
            openInstallPermissionSettings();
            return;
        }

        List<String> splits = listSplitAssets();
        if (splits.isEmpty()) {
            show("No APK files embedded in assets/splits.");
            return;
        }

        try {
            PackageInstaller packageInstaller = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params =
                    new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(AMTS_PACKAGE);

            int sessionId = packageInstaller.createSession(params);
            PackageInstaller.Session session = packageInstaller.openSession(sessionId);

            for (String splitName : splits) {
                writeAssetToSession(session, splitName);
            }

            Intent callbackIntent = new Intent(this, InstallResultReceiver.class);
            callbackIntent.setAction(InstallResultReceiver.ACTION_INSTALL_STATUS);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    this,
                    sessionId,
                    callbackIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE
            );

            IntentSender statusReceiver = pendingIntent.getIntentSender();
            session.commit(statusReceiver);
            session.close();
            show("Install started. Confirm Android prompts if shown.");
        } catch (Exception ex) {
            show("Install failed: " + ex.getMessage());
        }
    }

    private void writeAssetToSession(PackageInstaller.Session session, String splitName) throws Exception {
        String assetPath = SPLIT_DIR + "/" + splitName;
        try (InputStream input = getAssets().open(assetPath);
             OutputStream output = session.openWrite(splitName, 0, -1)) {
            byte[] buffer = new byte[1024 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            session.fsync(output);
        }
    }

    private List<String> listSplitAssets() {
        try {
            String[] names = getAssets().list(SPLIT_DIR);
            if (names == null) {
                return new ArrayList<>();
            }

            List<String> apks = new ArrayList<>();
            for (String name : names) {
                if (name.toLowerCase().endsWith(".apk")) {
                    apks.add(name);
                }
            }

            apks.sort(Comparator
                    .comparingInt((String name) ->
                            (name.contains("mobileticketingapp") || name.equalsIgnoreCase("base.apk")) ? 0 : 1)
                    .thenComparing(name -> name));
            return apks;
        } catch (Exception ex) {
            return new ArrayList<>();
        }
    }

    private void openAmts() {
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage(AMTS_PACKAGE);
        if (launchIntent == null) {
            show("AMTS is not installed yet.");
            return;
        }
        startActivity(launchIntent);
    }

    private void show(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        refreshState();
    }
}
