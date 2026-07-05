# AMTS Installer

This project builds one Android APK that embeds the AMTS split APK files and installs them together using Android's PackageInstaller API.

## Add AMTS Files

Copy only these APK files into:

`app/src/main/assets/splits/`

- `com.amtscitybus.mobileticketingapp.apk`
- `config.arm64_v8a.apk`
- `config.en.apk`
- `config.mdpi.apk`

Do not copy `icon.png` or `manifest.json`.

On Windows, you can run:

```powershell
.\prepare-amts-splits.ps1 "C:\Users\YOUR_NAME\Downloads\APP test"
```

## Build With GitHub Actions

1. Create a new GitHub repository.
2. Upload all files from this folder.
3. Make sure the four AMTS APK files are inside `app/src/main/assets/splits/`.
4. Open the repository's **Actions** tab.
5. Run **Build AMTS Installer APK**.
6. Download the artifact named `AMTS-Installer-debug-apk`.
7. Upload `app-debug.apk` to LambdaTest/TestMu.

## Use In LambdaTest

1. Start the virtual device with `app-debug.apk`.
2. Open **AMTS Installer**.
3. Tap **Allow Install Permission** if shown.
4. Enable permission for AMTS Installer.
5. Return and tap **Install AMTS**.
6. Confirm Android's install prompt.

After install succeeds, AMTS Installer tries to open AMTS automatically.
