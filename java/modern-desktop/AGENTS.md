# AGENTS.md: java/modern-desktop

Instructions for coding agents working on this demo. The repository rules in `/AGENTS.md` also apply.

## What this demo is

The same two windows written once per desktop toolkit, to compare how they look, how fast they start, how much
memory they use and how much code they need. Toolkit (Swing, JavaFX, SWT...) and framework (none, Quarkus, Spring)
are separate axes: the Swing, JavaFX and SWT screens live in `shared/*-view` and every framework opens the same one.

## Rules

- The logic lives in `shared/monitor` and knows no toolkit. A lab only draws and reports clicks.
- All the data is invented and comes from a fixed seed, so every lab shows the same numbers in the first frame.
- The benchmark finds the window by the button `Run garbage collector`: it is the only thing in the colour
  `Palette.CREMA` in the column x=1000 of the hidden desktop. Keep its place and colour in every lab.
- `Preferences` windows use the standard components of the toolkit. Do not style them: that is what they show.
- Sampling runs outside the thread that draws, in every lab.
- Never compare numbers measured on different machines, or on a machine that was busy.
- `labs/compose` is a Gradle project, because Compose does not resolve in Maven. It writes to `target/` like the rest.

## Build and test

- `make test` runs the unit tests and packages every lab. It opens no window.
- `make run LAB=swing` opens one lab. `make preferences LAB=swing` opens its second window.
- `make benchmark` and `make pictures` need Linux with `sway` and `grim`. They use a hidden desktop.
- `scripts/fonts.py` and `scripts/BakeFont.java` recreate the fonts and the atlas of the SDL lab. Both are committed.
