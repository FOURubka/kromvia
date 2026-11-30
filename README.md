<p align="center">
  <img src="design/logo-1024.png" width="96" alt="Kromvia logo">
</p>

<h1 align="center">Kromvia</h1>

<p align="center">
  A Minecraft launcher with its own in-game client, for Linux, Windows and macOS.<br>
  <a href="https://kromvia.com">kromvia.com</a> ·
  <a href="https://github.com/4rubka/kromvia/releases/latest">Download</a> ·
  <a href="https://discord.gg/vTh3e8YpgF">Discord</a>
</p>

<p align="center">
  <img src="docs/media/launcher.gif" width="760" alt="The Kromvia launcher: home screen, instances and the mod browser">
</p>

I wanted one app that does what Prism does for modpacks and what Lunar or Feather do in game, without
an account wall and without a closed-source client. Kromvia is that app. The launcher is Rust (Tauri) with a
React UI; the in-game client is a Fabric mod that the launcher adds to every instance by itself.

## Launcher

- Instances for vanilla, Fabric, Quilt, Forge, NeoForge, Legacy Fabric and Ornithe.
- Mod, modpack, resource pack, shader and datapack browser for Modrinth and CurseForge.
- Imports instances from Prism, MultiMC, CurseForge and TLauncher, plus `.mrpack` files.
- Microsoft, Ely.by and offline accounts. Singleplayer still starts without internet.
- Picks Java and memory for you. Downloads resume after a dropped connection and every file is hash-checked.
- After a crash it names the cause (out of memory, wrong Java, a broken or missing mod) and offers the fix,
  for example "Disable sodium-extra.jar and play".
- Every launch saves a restore point of the mods folder, so a bad update can be rolled back.
- Rooms: open your singleplayer world to friends without a server or port forwarding.

## In-game client

<p align="center">
  <img src="docs/media/client-menu.gif" width="760" alt="The Right Shift module menu in game">
</p>

Press Right Shift in game for the module menu. It runs on Minecraft 1.15.2 through 26.3 with Fabric and Quilt,
and on Forge and NeoForge from 1.20.6.

- HUD: FPS, CPS, ping, coordinates, keystrokes, armour, effects, TPS, biome and about 25 more; drag them where you want.
- PvP: hit colour and sound, target HUD, reach and combo counters, auto sprint, zoom, freelook, a frame time graph.
- Freecam, waypoints shared with your party, a death point marker and a death recap.
- Chat search, timestamps and copy.
- A profile per server, so one set of modules for Hypixel and another for your own server.

<p align="center">
  <img src="docs/media/cosmetics.gif" width="760" alt="Capes, wings and voxel cosmetics on a player">
</p>

Capes, wings, hats and voxel items are free. Other Kromvia players see them in game.

## Install

Grab the file for your system from [Releases](https://github.com/4rubka/kromvia/releases/latest):
`.AppImage`, `.deb` or `.rpm` on Linux, `.msi` or `.exe` on Windows, `.dmg` on macOS (Apple Silicon).
The launcher updates itself.

Windows builds are not code-signed yet, so SmartScreen will warn on the first start ("More info" → "Run anyway").

## Building

The launcher bundles the built-in client mod, so build it first (Loom needs Java 25 to run):

```sh
cd client && ./gradlew bundle   # -> src-tauri/resources/client/
cd .. && bun install && bun run tauri dev
```

Microsoft sign-in needs an Azure app id at build time: `KROMVIA_MS_CLIENT_ID=<id> bun run tauri build`.

## License

GPL-3.0. See [LICENSE](LICENSE).
