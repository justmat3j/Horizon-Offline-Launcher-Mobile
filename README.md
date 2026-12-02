# Horizon Mobile Launcher and Native Client

## What this is

Horizon is a native Rust implementation of Minecraft Java Edition 26.3 gameplay, with an Android launcher. The Linux release binary is built from the `horizon-client` Rust package.

This does **not** translate Mojang's Java game JAR into Rust. Mojang's game JAR and assets are not included; use your own licensed Minecraft files. This project is not affiliated with Microsoft, Mojang Studios, or Xbox Game Studios.

## Releases

Each GitHub Release includes:

- `horizon-android-<version>.apk`: installable Android app.
- `horizon-client-linux-x86_64`: native Linux x86_64 game client.

## Run on Android

1. Download the `.apk` file from [Releases](../../releases/latest) and install it on your Android device.
2. Open the app and import your Minecraft Java Edition 26.3 JAR and Horizon assets from your own game installation.
3. Select the imported game and tap **Play**.

## Run the native Linux client

1. Download `horizon-client-linux-x86_64` from [Releases](../../releases/latest).
2. Download the Horizon desktop launcher from [playhorizon.dev](https://playhorizon.dev) and open it.
3. In the launcher, choose **Import a game build…** and select the downloaded `horizon-client-linux-x86_64` file.
4. Select the imported build and click **Play**. The launcher prepares the game from your own Minecraft Java Edition 26.3 installation and assets, then starts the Rust client.

The Linux binary is for x86_64 Linux desktops with a working graphics driver and display session. The launcher handles the game paths and startup arguments.

