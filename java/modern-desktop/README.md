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

`MODE=native` measures `swing-quarkus` and `swt-quarkus`, after building them with GraalVM Community 25:

```shell
./mvnw package -Dquarkus.native.enabled=true -pl labs/swt-quarkus,labs/swing-quarkus -am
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

Median of 10 runs on 2026-12-25, on a Ryzen 5 5600GT with Linux and Temurin 25.0.5. Start up in milliseconds, memory
on the JVM in megabytes. The native executables use 110 MB of RSS (`swing-quarkus`) and 81 MB (`swt-quarkus`).

| Lab | JVM | AOT cache | Native | RSS | PSS |
|---|---|---|---|---|---|
| `sdl` | 355 | 276 |  | 206 | 156 |
| `swing` | 467 | 274 |  | 141 | 126 |
| `swt` | 547 | 450 |  | 141 | 110 |
| `browser` | 645 | 517 |  | 974 | 450 |
| `swing-quarkus` | 660 | 428 | 73 | 166 | 153 |
| `imgui` | 668 | 492 |  | 241 | 181 |
| `swt-quarkus` | 894 | 603 | 256 | 159 | 127 |
| `qt` | 1091 | 679 |  | 280 | 249 |
| `javafx` | 1159 | 659 |  | 321 | 262 |
| `swing-spring` | 1169 | 582 |  | 176 | 161 |
| `javafx-quarkus` | 1189 | 925 |  | 326 | 265 |
| `compose` | 1271 | 451 |  | 290 | 235 |
| `gtk` | 1641 | 789 |  | 351 | 308 |
| `javafx-spring` | 1719 | 917 |  | 368 | 309 |

In a few runs the window of a Swing lab never reached the hidden desktop. `measure.py` repeats those runs and tells how
many there were in `lost_windows`.

## Fonts

[Recursive](https://www.recursive.design), by Arrow Type, under the SIL Open Font License
(`shared/monitor/src/main/resources/fonts/OFL.txt`). `scripts/fonts.py` cuts the three files in use out of the
variable font.
