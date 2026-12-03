# Hydrogen

> # IMPORTANT
> This project **is not** affiliated in anyway with Microsoft, Mojang Studios or Xbox Game Studios

## What this is

Hydrogen includes an Android launcher, a native Rust client for Minecraft Java Edition 26.3 gameplay, and `hydrogen-prepare`, a Rust tool that imports and prepares game resources from your own Minecraft installation.

`hydrogen-prepare` does not convert Mojang's Java game JAR into Rust. It verifies your game files and prepares the resources used by `hydrogen-client`. The client is the game runtime. Mojang's game JAR and assets are not included. This project is not affiliated with Microsoft, Mojang Studios, or Xbox Game Studios.

## Release downloads

Each release includes:

- `hydrogen-android-<version>.apk`: installable Android app.
- `hydrogen-client-linux-x86_64`: Linux x86_64 game client.
- `hydrogen-prepare-linux-x86_64`: Linux x86_64 resource preparer.

The Linux binaries need the matching release's **Source code (zip)** too. The source archive provides `research-lock.json` and the exporter sources that `hydrogen-prepare` uses.

## Run on Android

1. Download the `.apk` file from [Releases](../../releases/latest) and install it on your Android device.
2. Open the app and import the Minecraft Java Edition 26.3 JAR and Hydrogen assets from your own game installation.
3. Select the imported game and tap **Play**.

## Prepare and run on Linux x86_64

You need a Linux x86_64 desktop, Java 25, and your own licensed Minecraft Java Edition 26.3 installation. Launch Minecraft 26.3 once from the official launcher so its client JAR, libraries, and assets exist locally.

1. From [Releases](../../releases/latest), download `hydrogen-prepare-linux-x86_64`, and the matching **Source code (zip)**. Extract the source archive.
2. Put both downloaded binaries in the extracted source tree's root, beside `research-lock.json`.
3. From that directory, prepare the resources. Replace `$HOME/.minecraft` with your official launcher's Minecraft game directory if it is elsewhere:

   ```sh
   chmod +x hydrogen-prepare-linux-x86_64
   ./hydrogen-prepare-linux-x86_64 --prepare --complete --minecraft-dir "$HOME/.minecraft" --root "$PWD"
   ```


