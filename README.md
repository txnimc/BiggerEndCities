# Bigger End Cities

Bigger, branchier End Cities that always fit under the build limit. Formerly B.F. End Cities.

- **Bigger cities:** longer bridges near the middle, taller houses, fat towers up to seven floors, and up to three
  End ships per city.
- **More branches:** any floor of a tower can be a junction with bridges on several sides, and every fat tower floor
  sends out at least one bridge.
- **Never cut off:** a tower stops growing and gets its roof where the next floor would not fit under the top of the
  world, and nothing is built beyond the area the game generates a structure in.
- Uses the vanilla End City pieces, loot and shulkers: worlds made with the mod open fine without it, and loot
  table changes from data packs or other mods still apply.
- Needed on the server (or in single player) only.

Built from one source tree for Fabric, NeoForge and Forge across Minecraft versions with
[Stonecutter](https://stonecutter.kikugie.dev/). See
`dev/playtest/README.md` for the automated playtests.

| Minecraft | Loaders |
|---|---|
| 26.4.1 | Fabric, NeoForge |
| 26.1.2 | Fabric, NeoForge |
| 1.21.1 | Fabric, NeoForge |
| 1.20.1 | Fabric, Forge |

## Building

Needs JDK 25 for Gradle (other JDKs are downloaded as needed).

```
./gradlew dist          # all jars into dist/
./gradlew :26.4.1-fabric:runClient
```
