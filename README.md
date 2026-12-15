# Shatterbit

A card-fighting roguelike where everything on screen is drawn in code from text characters,
mostly 1s and 0s. There are no image files. Enemies are built from bits; drag attack cards onto
their weak points, or break their parts to weaken the moves those parts make.

Java 21, LibGDX 1.13 (LWJGL3), Gradle.

## Run

```
./gradlew run
./gradlew test
```

`./gradlew test` also writes `build/reports/balance.txt` (400 autopilot runs) and the icon
previews in `build/reports/icon/`.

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
| `ascii.screen=title\|fight\|run\|gallery\|settings` | Screen to start on |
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
