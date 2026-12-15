# Shatterbit

A card-fighting roguelike where everything on screen is drawn in code from text characters,
mostly 1s and 0s. The game loads no image files. Enemies are built from bits; drag attack cards
onto their weak points, or break their parts to weaken the moves those parts make.

![Shatterbit title screen](docs/screenshots/title.png)

Java 21, LibGDX 1.13 (LWJGL3), Gradle.

## Screenshots

| | |
| --- | --- |
| ![Aiming a Slash at the Warden's tower shield](docs/screenshots/aim-at-part.png) | ![The Warden's shield breaks, so its next guard is wasted](docs/screenshots/part-broken.png) |
| Aim at a part to see how much the card wears it down. | Break it, and every move that part makes is weakened. |
| ![Aiming at the Corrupted Knight's sword arm](docs/screenshots/boss.png) | ![Choosing a reward card after a fight](docs/screenshots/reward.png) |
| The boss, the Corrupted Knight, has three parts and mends them at half HP. | After each fight, take one of three cards or skip. |
| ![The run path: three fights, an elite and the boss](docs/screenshots/run-path.png) | |
| A run is three fights, an elite and the boss. | |

## Run

```
./gradlew run
./gradlew test
```

`./gradlew test` also writes `game/build/reports/balance.txt` (400 autopilot runs) and the icon
previews in `game/build/reports/icon/`.

## Project layout

Shatterbit is built on [bitgrid](https://github.com/Splodgebox/bitgrid), its own engine for games
drawn from 0s and 1s. bitgrid draws the character grid, builds pictures from bit-art masks, breaks
them apart bit by bit, and provides effects, text and menu widgets, sound, saved settings and the
borderless window. This repository holds only the game, in `game/` (packages `shatterbit.*`).

Gradle downloads bitgrid from JitPack. To work on both at once, clone bitgrid next to this
folder (`../bitgrid`); the build then uses that copy instead, so engine changes show up straight
away. Change `bitgridVersion` in `build.gradle` to move to a newer engine release.

## Download

Each [release](https://github.com/Splodgebox/shatterbit/releases) has two files:

- `shatterbit-<version>-windows.zip`: unzip it and run `Shatterbit.exe`. Java is included.
- `shatterbit-<version>.jar`: for any system with Java 21 or newer, run `java -jar shatterbit-<version>.jar`.

## Build and release

```
./gradlew dist             # game/build/libs/shatterbit-<version>.jar
./gradlew packageWindows   # game/build/jpackage/output/Shatterbit/Shatterbit.exe (Windows only)
```

To publish a release, push a version tag. The Release workflow runs the tests, builds both files
and attaches them to a new GitHub release:

```
git tag v0.1.0
git push origin v0.1.0
```

Running the workflow by hand from the Actions tab builds the files and keeps them on that run,
without making a release.

## Controls

| Key | Action |
| --- | --- |
| Mouse | Drag a card onto the enemy to play it |
| Arrows / 1-9 | Pick a card |
| Enter | Play the picked card |
| Tab | Change the keyboard target (weak point or a part) |
| E | End the turn |
| M | Mute |
| F11 | Fullscreen |
| Esc | Back / menu |

## Dev options

Pass these as `-D` system properties, for example
`./gradlew run "-Dascii.screen=fight" "-Dascii.enemy=warden"`.

| Property | Effect |
| --- | --- |
| `ascii.screen=title\|fight\|run\|gallery\|settings\|tutorial\|newrun` | Screen to start on (`newrun` opens the first-run tutorial question) |
| `ascii.tutorialskip=<n>` | Skips the first n tutorial steps that wait for Enter |
| `ascii.enemy=sentinel\|wisp\|scuttler\|warden\|knight` | Enemy for `screen=fight` |
| `ascii.seed=<n>` | Fixed seed for a fight |
| `ascii.select=<i>` | Menu cursor position |
| `ascii.runfights=<n>` | With `screen=run`, the autopilot plays the first n fights |
| `ascii.runpick=true` | With `runfights`, also takes the first reward |
| `ascii.autoplay=<n>` | Takes n automatic actions on the first fight frame |
| `ascii.endturn=true` | Then ends the turn |
| `ascii.drag=<i>` | Shows hand card i being dragged onto the weak point |
| `ascii.target=<part id>` | Aims `drag` and `autoplay` at that part instead |
| `ascii.time=<seconds>` | Starts the clock there |
| `ascii.screenshot=<file.png>` | Saves frame `ascii.frames` (default 10) and exits; sound off |
| `ascii.sound=true` | Keeps sound on in screenshot mode |
| `ascii.mute=true` | Starts muted |
| `ascii.fullscreen=true` | Forces fullscreen in screenshot mode |

Settings are saved in `~/.prefs/bit-armory`.

## License

MIT. See [LICENSE](LICENSE).
