# Tensura: Charybdis

An unofficial addon for [Tensura: Reincarnated](https://modrinth.com/mod/tensura-reincarnated/version/WuoYFS45). Charybdis grows to 60 blocks long, with an animated manga-inspired model and hit detection that follows its wings, jaw and tail.

![Charybdis in flight over the coast at sunset](docs/sunset-flight.jpg)

*Captured in Minecraft with Complementary Unbound shaders. Shaders are optional.*

[Download Charybdis 1.0.0](https://github.com/nsergiuioan-coder/Tensura-Charybdis/releases/download/v1.0.0/midnight-charybdis-1.0.0.jar) · [SHA-256](https://github.com/nsergiuioan-coder/Tensura-Charybdis/releases/download/v1.0.0/SHA256.txt) · [Release notes](https://github.com/nsergiuioan-coder/Tensura-Charybdis/releases/tag/v1.0.0)

## Compatibility

Minecraft 1.21.1 · NeoForge 21.1.268 · Tensura 2.0.1.5 · Java 21

Version 1.0.0 was tested in single-player. Dedicated multiplayer is unverified. The encounter includes bright beam and particle effects.

## Play

Keep Tensura and its dependencies installed. Put midnight-charybdis-1.0.0.jar into the profile's mods directory. For multiplayer install the same addon on both client and server. Remove just this addon JAR to return to the original renderer and fight. Keep the dependencies that Tensura uses.

The addon uses the original tensura:charybdis entity, spawn egg and core. Use the original spawning process or try `/summon tensura:charybdis ~ ~30 ~` in a cheats-enabled test world with plenty of open space. Creative mode lets you inspect the model. Tensura decides whom to attack. A fresh player may lack the power to attract or hurt the boss.

F3+B displays contours through the animated collision geometry. Mouse picks and Minecraft projectile rays are tested against the triangles on both sides. Area queries for living entities include the owning boss once when they touch its outlying parts. Navigation and block interaction still use Tensura's central entity bounds. Mods that calculate distance only to the base entity or implement their own targeting can behave differently.

## Encounter

The full-size adult spans 60 blocks along the forward axis. The mesh animates through 40 poses exported from Charybdis - Midnight.blend, with dynamic jaw, roll and death transforms. The white eye is the source for Tensura's own two-layer Wicked Light Ray. The addon uses Tensura’s attack routines, sounds, stats, resistances, minions, rewards and core drop. It leaves the original mod file untouched.

Wild Charybdis calls three Megalodons on engagement, four more at 67% health and six more at 33%. The thresholds and timing are gameplay choices. The thirteen total come from the [Megalodon account](https://tensura.fandom.com/wiki/Megalodon). The [manga chapter summary](https://tensura.fandom.com/wiki/Tyrant_of_Destruction) describes the advance of the Megalodons and the scale attack. Summons require valid space and an active target. Unlocked waves persist through regeneration. Tamed bosses skip the schedule.

## Rebuild

Create `run/mods` and place the dependency JARs there. On Linux or macOS, use `./gradlew` in place of `gradlew.bat`. The tested set is Tensura 2.0.1.5, Architectury 13.0.12, GeckoLib 4.9.6, ManasCore 4.0.0.2, SmartBrainLib 1.16.11 and TerraBlender 4.1.0.8 for NeoForge 1.21.1. No third-party mod JARs are bundled here.

- `gradlew.bat build` builds the distributable into build/libs.
- `gradlew.bat runClient` opens the development client.
- `gradlew.bat -Pshowcase runClient` opens a new creative flat world with a primed core near the player. This launcher is excluded from the release.
- `gradlew.bat -Pprobe runClient` runs the automated test in checkrun. Copy the dependencies to checkrun/mods first. It creates a temporary test world, exercises the encounter and closes the test client automatically.
- The baked assets are included. The original Blender scene is separate and is unnecessary for building the addon. To re-export, run Blender 5.2 in background mode with the Midnight .blend and `--python export.py` from the project root. `python validate.py` requires NumPy. It compares all triangle indices across the render and collision files and checks pose length before runtime interpolation correction.

## Credits

The model adapts the Charybdis design from *That Time I Got Reincarnated as a Slime*. The base encounter and its effects come from Tensura: Reincarnated. This is an independent fan project.

## License

[All Rights Reserved (ARR)](LICENSE) · © 2026 blockaggio. This notice covers only the author’s original contributions. Third-party works remain subject to their own terms.

The [original 1.0.0 build](https://github.com/nsergiuioan-coder/Tensura-Charybdis/tree/f2a0e4fc990a37c83b20fcff9f5a984c69d25303) used the placeholder “Private local addon” in its metadata. The current source uses the same license label as Modrinth.
