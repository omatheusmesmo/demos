# java/modern-desktop

The same desktop application written once per Java toolkit, to compare how it looks, how fast it starts, how much
memory it uses and how much code it needs.

The application is **heapscope**, a monitor of Java processes: a list with a search field and small charts, a chart
of the memory of the last minute, a map with every region of the heap, and a button that runs the garbage collector.
All its data is invented and comes from a fixed seed, so every version shows the same numbers.

## Labs

| Lab | Toolkit | Framework | How it draws |
|---|---|---|---|
| `labs/swing` | Swing with FlatLaf | none | Java 2D, inside the JDK |
| `labs/swing-quarkus` | Swing with FlatLaf | Quarkus Desktop | the same screen |
| `labs/swing-spring` | Swing with FlatLaf | Spring Boot | the same screen |
| `labs/javafx` | JavaFX with AtlantaFX | none | scene graph and CSS |
| `labs/javafx-quarkus` | JavaFX with AtlantaFX | Quarkus FX | the same screen |
| `labs/javafx-spring` | JavaFX with AtlantaFX | Spring Boot | the same screen |
| `labs/swt` | SWT | none | the widgets of the system |
| `labs/swt-quarkus` | SWT | Quarkus Desktop | the same screen |
| `labs/gtk` | GTK 4 and libadwaita, with Java-GI | none | the FFM API |
| `labs/qt` | Qt 6 Widgets, with Qt Jambi | none | JNI |
| `labs/compose` | Compose Multiplatform | none | Skia, in Kotlin |
| `labs/imgui` | Dear ImGui, with imgui-java | none | OpenGL, every frame from zero |
| `labs/sdl` | SDL3 | none | the FFM API, with no library in between |
| `labs/browser` | HTML, CSS and JavaScript in Chromium, with JCEF | none | a browser inside the window |

Every toolkit but SDL3 and the browser also has a second window, `Preferences`, made only with its standard
components and no styling. The first window shows what each toolkit can reach. The second one shows what it gives for
free.

## Run it

```shell
make test                       # unit tests, and the package of every lab
make run LAB=swing              # one lab
make preferences LAB=swing      # its window with the standard components
```

It needs JDK 25. Some labs need libraries of the system: GTK 3 (`swt`), GTK 4 and libadwaita (`gtk`), Qt 6 (`qt`,
in the version of Qt Jambi in its `pom.xml`) and SDL3 (`sdl`). The first run of `browser` downloads Chromium into
`labs/browser/chromium`; set `DEMO_CHROMIUM` to use another folder. The labs were only run on Linux.

## What the tests prove

The unit tests in `shared/monitor` cover everything that does not depend on a toolkit: the simulated heap, the
search, the selection, the garbage collection and the transition between two samples. `make test` also proves that
every lab compiles and packages. No test opens a window.

## Benchmark

```shell
make benchmark                  # start up and memory on the JVM
make benchmark MODE=jvm,aot     # and with the AOT cache of the JVM
make verbosity                  # lines of code of each lab
make pictures                   # a screenshot of each lab in docs/
```

It needs Linux with [sway](https://swaywm.org) and [grim](https://gitlab.freedesktop.org/emersion/grim). The windows open on a desktop without a monitor, so
they never show up on yours.

`MODE=native` measures `swing-quarkus`, `swt-quarkus` and `sdl`, after building them with GraalVM Community 25:

```shell
./mvnw package -Dquarkus.native.enabled=true -pl labs/swt-quarkus,labs/swing-quarkus -am
./mvnw package -Pnative -pl labs/sdl -am
```

Quarkus 4 does not build with Oracle GraalVM 25.0.5 or older
([quarkus#58350](https://github.com/quarkusio/quarkus/issues/58350)).

- **Start up** goes from the start of the process until the main button is on the screen, read from the pixels of
  the desktop. It is the only definition that is fair to every toolkit.
- **Memory** is the RSS and the PSS of the application and its child processes, 3 seconds after the button shows up.
- Every lab runs with `-Xmx256m` from a copy in the temporary folder, after one run that does not count.
- **Lines** leave out blank lines, comments, imports and packages. `glue` is the code that only exists because the
  library lacks something: bindings, text and curves.

Run it on a quiet machine, and do not compare the numbers with the ones of another machine.

### Results

Median of two or three rounds of 10 runs, on 2026-12-25 and 2026-12-26, on a Ryzen 5 5600GT with Linux and Temurin
25.0.5, rounded to the nearest ten. Start up in milliseconds, memory in megabytes. One look at the screen takes 16 ms,
so a difference of 20 or 30 ms is a tie.

| Lab | JVM | AOT cache | Native | RSS on the JVM | PSS on the JVM | RSS native |
|---|---|---|---|---|---|---|
| `sdl` | 340 | 280 | 120 | 210 | 150 | 140 |
| `swing` | 470 | 270 |  | 140 | 130 |  |
| `swt` | 530 | 440 |  | 140 | 110 |  |
| `browser` | 650 | 520 |  | 980 | 450 |  |
| `imgui` | 660 | 500 |  | 240 | 180 |  |
| `swing-quarkus` | 660 | 430 | 80 | 170 | 150 | 110 |
| `swt-quarkus` | 720 | 600 | 260 | 160 | 130 | 80 |
| `qt` | 920 | 670 |  | 280 | 250 |  |
| `javafx` | 1010 | 660 |  | 320 | 260 |  |
| `swing-spring` | 1160 | 580 |  | 180 | 160 |  |
| `javafx-quarkus` | 1190 | 920 |  | 320 | 260 |  |
| `compose` | 1210 | 440 |  | 290 | 230 |  |
| `gtk` | 1580 | 750 |  | 350 | 310 |  |
| `javafx-spring` | 1700 | 920 |  | 370 | 310 |  |

In a few runs the window of a Swing lab never reached the hidden desktop. `measure.py` repeats those runs and tells how
many there were in `lost_windows`.

## Fonts

[Recursive](https://www.recursive.design), by Arrow Type, under the SIL Open Font License
(`shared/monitor/src/main/resources/fonts/OFL.txt`). `scripts/fonts.py` cuts the three files in use out of the
variable font.
