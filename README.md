# Horizon Mobile Launcher and Native Tools

## What this is

Horizon includes an Android launcher, a native Rust client for Minecraft Java Edition 26.3 gameplay, and `horizon-prepare`, a Rust tool that imports and prepares game resources from your own Minecraft installation.

`horizon-prepare` does not convert Mojang's Java game JAR into Rust. It verifies your game files and prepares the resources used by `horizon-client`. The client is the game runtime. Mojang's game JAR and assets are not included. This project is not affiliated with Microsoft, Mojang Studios, or Xbox Game Studios.

## Release downloads

Each release includes:

- `horizon-android-<version>.apk`: installable Android app.
- `horizon-client-linux-x86_64`: Linux x86_64 game client.
- `horizon-prepare-linux-x86_64`: Linux x86_64 resource preparer.

The Linux binaries need the matching release's **Source code (zip)** too. The source archive provides `research-lock.json` and the exporter sources that `horizon-prepare` uses.

## Run on Android

1. Download the `.apk` file from [Releases](../../releases/latest) and install it on your Android device.
2. Open the app and import the Minecraft Java Edition 26.3 JAR and Horizon assets from your own game installation.
3. Select the imported game and tap **Play**.

## Prepare and run on Linux x86_64

You need a Linux x86_64 desktop, a working graphics driver, Java 25, and your own licensed Minecraft Java Edition 26.3 installation. Launch Minecraft 26.3 once from the official launcher so its client JAR, libraries, and assets exist locally.

1. From [Releases](../../releases/latest), download `horizon-prepare-linux-x86_64`, `horizon-client-linux-x86_64`, and the matching **Source code (zip)**. Extract the source archive.
2. Put both downloaded binaries in the extracted source tree's root, beside `research-lock.json`.
3. From that directory, prepare the resources. Replace `$HOME/.minecraft` with your official launcher's Minecraft game directory if it is elsewhere:

   ```sh
   chmod +x horizon-prepare-linux-x86_64 horizon-client-linux-x86_64
   ./horizon-prepare-linux-x86_64 --prepare --complete --minecraft-dir "$HOME/.minecraft" --root "$PWD"
   ```

   The preparer verifies the pinned game files and writes the resources to `.local/horizon-client/26.3`. `--complete` also copies sounds from the official launcher's asset store; omit it if you do not need sound files.

4. Start the native client with a separate instance folder for worlds and settings:

   ```sh
   mkdir -p "$HOME/horizon-instance"
   ./horizon-client-linux-x86_64 \
     --resources "$PWD/.local/horizon-client/26.3" \
     --game-dir "$HOME/horizon-instance" \
     --home "$HOME/horizon-instance"
   ```

For authenticated online multiplayer, start the client with a Microsoft session supplied through `--session-stdin`; do not put account tokens on the command line. The launcher's **Play** flow handles that session setup.

