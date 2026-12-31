# Ladybug, a maze game.
I wrote "Ladybug" as a Java application to relearn Java and get to know it better while having fun.

I tried to apply a few nice programming techniques: the MVC architecture pattern, the Spring framework, design patterns, class hierarchies, polymorphism, threads....

# What's new in 0.10.0

* **Ladybug in the browser**: alone, or with friends through a session code or an invitation link, with the sounds and the Xbox gamepad.
* **The desktop game joins the web**: the "Multiplayer" menu entry creates or joins a session on a Ladybug server (see [Playing online from the desktop game](#playing-online-from-the-desktop-game)).
* **Up to 4 Ladybugs in the same game**: the computer plays the ones nobody has chosen.
* **Play as a ghost**: catching a Ladybug wins a life; a ghost with no life left is taken over by the computer.
* **First-person view** (`F8`, desktop game), when only one person plays on the computer.
* **New desktop menu**: keyboard, mouse or gamepad, with the lamp and the starting level to choose.
* **A real ending**: complete level 30 and you win.
* **New atmosphere**: C'hoari Kylo intro, countdown before the start, new sounds and menu music, redrawn fruits.
* **In English and in French**, on the desktop and on the web.
* **The ghosts have new names**: Krok, Fizz, Blub and Zorg.

To play: download the jars from the [Releases](https://github.com/FredericLanic/ladybug/releases) page; you only need Java 21.

* desktop game: `java -jar ladybug-0.10.0.jar`
* web server: `java -jar ladybug-server-0.10.0.jar`, then open http://localhost:8080

# What is the goal of the game?

You are Ladybug, and you have only one goal in life: eating pellets. You are hungry for pellets. To do so, you put on your favourite blue OX T-shirt, which gives you the strength and the will to move through the levels.

Of course, life would be far too simple, and maybe boring, if you were alone in your world quietly enjoying your pellets: ghosts are prowling on your path and, unfortunately, touching them can be deadly.

![Introduction](/readme/introduction.png)

Luckily, if a clever enough ghost touches you, you have the chance and the ability to come back to life at your starting point in the level. When your game starts, fate allows you 3 mistakes. As your experience and your appetite grow, you can increase the number of mistakes you are allowed: your XP goes up, and so does your number of lives.

You finish a level once you have eaten all the pellets and mega-pellets, however many fruits are left. Look carefully everywhere in the level.

Tip: some pellets may be more or less hidden, especially on the teleport points ^^.

## The ghosts
Ghosts hold grudges; they remember their far too many, often annoying, encounters with your kind. Their only goal is to stop you, Ladybug, from eating the pellets.

Nature being imperfect, ghosts have a more or less smart, aggressive or even careless temper; they also move more or less fast, and faster at each level.

| Hey! Picture | Description |
| ------------- |-------------|
| ![I'm Krok](/readme/ghosts/krok.png) | Krok, the red ghost, is the one you should fear most. The higher your level, the more aggressive it is and the harder it chases you. <br/>Besides, the more pellets you eat in the level, the angrier it gets and the faster it moves. |
| ![I'm Blub](/readme/ghosts/blub.png) | Blub, the blue-green ghost, is very different. Fate made it careless; it goes wherever it likes, without paying attention to the outside world. <br/>Although it is quiet, its path can be surprising, especially when Ladybug gets too close. |
| ![I'm Fizz](/readme/ghosts/fizz.png) | Fizz, in her pink outfit, is the clever kind. The higher your level, the more she tends to come and meet you, ahead of you, and maybe catch you in a pincer move with Krok. |
| ![I'm Zorg](/readme/ghosts/zorg.png) | Zorg, the orange ghost, is rather the laid-back kind, like Blub. It only wakes up when Ladybug comes near.... |

Obviously, the higher you climb in the levels, the more their personalities show and the faster they move.

## Let's play!
When a level starts, you, Ladybug, are quite far from the ghosts.

They all start gathered on one precise spot: ![Ghost regeneration point](/readme/gamePoint/ghostRegenerationPoint.png), their starting point, which is also their regeneration point.
You can then calmly start enjoying the pellets all around you. But watch out, the ghosts arrive fast!!

To defend yourself, you have a powerful weapon: the mega-pellet ![mega gum](/readme/gamePoint/megaGum.png). There are a few in each level.

When you eat a mega-pellet, you get, for a while, the power to eat the "bodily" envelope of the ghosts. The ghosts then become extremely stressed at the idea of being swallowed; so stressed that they change colour and try to get away from you. Their stress is so strong that it weakens them: their speed drops.

If you do not manage to eat them, little by little they calm down and regain confidence. Their "initial" and "stressed" states alternate, which is why they start blinking, before going back to their initial behaviour and speed. Once they are "normal" again, the effects of the mega-pellet are gone.

Here is a stressed ghost: ![Scared ghost](/readme/ghosts/scared.png)

While the ghosts are in this advanced state of stress, even when they blink, you can eat their "bodily" envelope. Once crunched, they become completely harmless and instinctively head to their regeneration point to get back their initial state and their instinct towards you.

## The important elements of the game

To help you in your quest for pellets, here are the main graphical elements of the game

| | Description |
|-----|--------|
|![simple gum](/readme/gamePoint/simpleGum.png)| A pellet to eat. All the pellets of each level are your quest |
|![mega gum](/readme/gamePoint/megaGum.png)| Mega-pellet: ideal to stress the ghosts |
|![teleport point](/readme/gamePoint/teleportPoint.png)| Teleport point: it automatically takes you to another teleport point. Beware, the ghosts use these teleport points too |
|![Ghost regeneration point](/readme/gamePoint/ghostRegenerationPoint.png)| Starting point of the ghosts at the beginning of a level. It is also their regeneration point, where they get back their initial state after you have eaten them |
|![All fruits](/readme/gamePoint/allFruits.png)| Fruits appear during each level. They increase your experience, and so make it easier to win new lives |

## Keyboard controls

Here are the keyboard controls you will use

| Keys | Description |
|------|-------------|
| Arrows | Change Ladybug's direction |
| Z Q S D | Change the ghost's direction (two-player mode) |
| Arrows, Enter or Space | Move in the main menu and choose: solo, several players on this PC, online multiplayer, settings, credits (the mouse works too) |
| Escape or Backspace | Go back in the menu; on the main screen, leave the game |
| F1 | Show the help |
| F2 | Sound (on/off) |
| F3 | Remove / show the logo on Ladybug's T-shirt |
| F4 | Put on / take off the ghosts' headband |
| F5 | Put on / take off the ghosts' hat |
| F6 | "Lamp on" mode (on/off) during the game |
| F7 | Ghost camouflage (on/off) |
| F8 | First-person view (on/off), when only one person plays on the computer |
| P or Pause | Pause / resume the level (P: for Mac keyboards) |
| ESC | End the level or leave the game |
| Enter | Switch the game to "debug" mode (outside the menu) |

I leave you the pleasure of guessing which XboxOne gamepad buttons go with these actions.

Tip: if you use an XboxOne gamepad, plug it in with USB. You can plug in several gamepads, one per player.

# A few words about the project itself

## The GitHub branches
The Ladybug repository has one permanent branch, **develop**. It holds the next version: the work in progress, and possibly also a few new bugs still to be fixed. Published versions are marked by tags (`vX.Y.Z`).

**develop** is protected: changes only arrive through pull requests, and mutation tests (PIT) run on it every night.

## Build and run Ladybug
Ladybug is built by Maven with the command "mvn clean package" (or "mvn clean verify" to run the tests as well).

In short, the build produces a Spring Boot fat jar: a jar containing all the dependencies. Since step 8.5, the project is split into Maven modules, stored in `modules/`; the root `pom.xml` is the parent, and the `mvn` commands are always run from the root. Those of the desktop game:

```
modules/ladybug-core      the heart of the game, in pure Java: rules, maze, ghosts, score, texts
        ▲                 (no Spring, no Swing, no sound: the compiler enforces it)
modules/ladybug-spring    the Spring assembly: who creates what, settings, application-context.xml
        ▲                 (shared with the web server)
modules/ladybug-desktop   the base of the PC user interfaces: launch, gamepad, sounds, view computations
        ▲                 (no Swing, no libGDX)
modules/ladybug-swing     the Swing user interface of the game: screens, views, loop, keyboard
```

Each module depends on the one above it. The game jar is in `modules/ladybug-swing/target/`.

A second interface, written with libGDX and meant for Android, can already be played on PC and Mac with the arrow keys (`Enter` starts a new game once the previous one is over, `Escape` leaves). Its jar is in `modules/ladybug-libgdx-desktop/target/`: after the build, run `lancer-libgdx.ps1` (Windows) or `lancer-libgdx.sh` (Mac). It uses the modules `ladybug-libgdx` and `ladybug-libgdx-desktop`, needs no Spring, and saves in `~/.choari-ladybug`.

The Android application is in `android/`. With the Android SDK, a JDK 21 (`JAVA21_HOME`) and a phone plugged in with USB debugging, `installer-android.ps1` (Windows) or `installer-android.sh` (Mac) builds, installs and starts it. Swipe anywhere to steer, or switch to the on-screen cross with the button under the maze. Leaving the application pauses the game; tap to resume.

As of today (December 29, 2026), the project uses **Java 21**, **Spring Boot 3.5** and Maven 3.9 (dependencies come from Maven Central, set up in `.mvn/`).

The command to start the game is (`X.Y.Z`: the version written in `pom.xml`):

**java -jar modules/ladybug-swing/target/ladybug-X.Y.Z.jar**

The game opens on the screen where the mouse is.

### The web server
After the build, the command to start the server is:

```
java -jar modules/ladybug-server/target/ladybug-server-X.Y.Z.jar
```

The page is then at http://localhost:8080, from the same machine only. It shows the game with line walls, its animations and its sounds; the tile renderings only exist in the desktop game. The menu offers a Solo game, or a game with friends: you create a session and send its code or its link ([details, and playing on the same Wi-Fi](doc/serveur-web.md), in French). The `Enter` key shows the debug mode (hidden areas only if the server is started with `-Dladybug.debug=true`, not to be done online). `Ctrl+C` stops the server.

The web version uses three more modules: `ladybug-protocol` (the messages exchanged with the browser), `ladybug-web` (the page, in TypeScript) and `ladybug-server`. Maven downloads Node on the first build: nothing else to install. A last module, `ladybug-client`, lets the desktop game talk to the server.

### Playing online from the desktop game
The "Multiplayer" menu entry needs the address of a Ladybug server, given before starting the game:

```
java -Dladybug.online.url=http://localhost:8080 -jar ladybug-X.Y.Z.jar
```

The `LADYBUG_ONLINE_URL` environment variable works too. If the server asks for an access code, give it with `-Dladybug.online.access.code=…`, in the `LADYBUG_ACCESS_CODE` environment variable, or in a `ladybug-access-code.txt` file next to the game, in this order of priority. The code never goes into the repository; on the command line it stays visible in the shell history and in the process list. The `-D` options go before `-jar` (`lancer-bureau.sh` and `lancer-bureau.ps1` put them there); in PowerShell, quote them: `'-Dladybug.online.access.code=…'`. When an address is set, starting the game wakes a sleeping server, and the menu says so if it is slow to answer. Without an address, the menu says that no server is set. The game and the server must be of the same version.

## Customise the game

Everything can be set **without recompiling**, by putting files next to the game. Ladybug follows the Spring Boot convention: a file placed in the **folder you start the game from**, or in its `config/` subfolder, replaces the one in the jar (`config/` wins). At startup, the logs tell which files are really used:

```
Launch mode: LOCAL
Spring XML configuration: file:/Users/moi/ladybug/application-context.xml
Game properties: /Users/moi/ladybug/ladybug.properties (external, overrides the jar)
```

### The ghosts: `application-context.xml`

This Spring file describes the ghosts: their class, colour, behaviour (`CALM`, `AGGRESSIVE`, `SMART`), speed and the list of the group (`GroupGhost`). To change it, take the one in the jar, then start the game from the same folder:

```
unzip -p modules/ladybug-spring/target/ladybug-spring-X.Y.Z.jar application-context.xml > application-context.xml
java -jar modules/ladybug-swing/target/ladybug-X.Y.Z.jar
```

Example: remove `<ref bean="Zorg" />` from the `GroupGhost` list to play against three ghosts. To use a file stored elsewhere: `--ladybug.config=file:/path/to/my-context.xml`.

If the file contains a mistake (misspelt class, badly wired ghost), the game explains it in a window and in the logs, then stops: it does not silently fall back to the jar's configuration.

### The look: `ladybug.properties`

| Property | Values | Effect |
|---|---|---|
| `ghosts.hat` | `1` / `0` | ghosts' hat |
| `ghosts.headband` | `1` / `0` | ghosts' headband |
| `ladybug.skin` | `1` / `0` | Ladybug's skin |
| `maze.theme.wall`, `maze.theme.new-life-gold`, `maze.theme.ghost-reviver`, `maze.theme.teleportation` | `#RRGGBB` | maze colours (walls, gold of a won life, regeneration point, teleport point); the theme is set here since 8.5d-3, no longer in the XML |
| `maze.theme.stroke-width`, `maze.theme.lamp-softness`, `maze.theme.tube-walls` | pixels, `0` to `1`, `true` / `false` | wall thickness, lamp softness, tube walls |

Only the properties to change are needed, for instance a file containing just `ghosts.hat=0`.

### The rest: `application.properties` and launch options

An `application.properties` file placed next to the game accepts all Spring Boot settings (for instance the log format: `logging.pattern.console`).

| Option | Role |
|---|---|
| `--ladybug.config=file:…` | forces an `application-context.xml` file |
| `--ladybug.mode=LOCAL` | launch mode (the only one for now; to join a server, see [Playing online](#playing-online-from-the-desktop-game)) |
| `-Dladybug.seed=123` (before `-jar`) | replays the same randomness: the seed is written in the logs for each game |
| `-Dladybug.rendering=LINES_RENDERING` (before `-jar`) | forces the wall style instead of picking it at random |

A `levels/` folder placed next to the game replaces or adds levels (`level-N.txt`). The level generator, all the options and the test commands are described in [doc/outils-et-options.md](doc/outils-et-options.md). All the project commands (build, tests, marathon, Git, moving from one computer to another), for PC and Mac: [doc/commandes.md](doc/commandes.md).

To learn more: [doc/patterns/configuration-externalisee.md](doc/patterns/configuration-externalisee.md). These documents are in French.

## Publish a version
A version is published from GitHub, without installing anything: **Actions** tab, **Maven Release** workflow, **Run workflow** button.

1. Run the workflow **on `develop`**, with the version to publish (e.g. `0.8.0`) and the next one (e.g. `0.9.0-SNAPSHOT`).
2. Keep **"Dry run"** (« Essai à blanc ») ticked for a first pass: everything is simulated, nothing is pushed. Untick it afterwards to publish for real.
3. The workflow pushes a `release-X.Y.Z` branch: open a pull request from it to `develop`, and merge it. The pom moves to the next version there.

The workflow runs the tests, puts the `v0.8.0` tag, then creates the version page in **Releases**, with two jars to download: the desktop game (`ladybug-X.Y.Z.jar`) and the web server (`ladybug-server-X.Y.Z.jar`). Players only need Java 21.

## Developing Ladybug
I developed it with Eclipse; I currently use version 2022-03. I do not think the version matters much.

To limit the amount of code due to getters and setters, I chose to use Lombok. I have not had very positive feedback about Lombok in a professional context; for my small application, it does the job and causes me no major trouble, quite the opposite: my code gets clearer.

Installing "Lombok Eclipse": see http://www.jouvinio.net/wiki/index.php/Lombok_Eclipse I followed the instructions of that site.

I also changed the "pom.xml" so that Maven can build on its own, taking the Lombok dependencies into account.

/!\ do not forget to clean in Eclipse => "Project -> Clean" menu, then "rebuild".

See also https://www.baeldung.com/intro-to-project-lombok

### Switching to "debug" mode

To check the data during the game, I added a "debug" mode. It gives you visual information in the map and real-time data about the characters.

![Debug mode](/readme/mode_debug.png)

### A few words about the architecture of the project

To get into Ladybug's code, here is my point of view. The details (the packages, the path of a game tick, the safeguards) are in [ARCHITECTURE.md](ARCHITECTURE.md) (in French); here is the essential.

The MVC model I tried to apply gathers the following classes:

1. The model: com.kycox.game.engine.model.GameModel

  It is the heart of the game. Its tick (25 per second) is given by the game loop, com.kycox.game.engine.loop.SwingGameLoop. At each tick, it publishes a "picture" of the game (com.kycox.game.snapshot.GameSnapshot).

2. The controllers: com.kycox.game.engine.controller.KeyboardController and com.kycox.game.engine.controller.XboxOneController

  These are the keyboard and gamepad controls of the players.

3. The views:
  * com.kycox.game.engine.sound.GameSounds (the game sounds)
  * com.kycox.game.engine.view.CentralView (the display of the game level)
  * com.kycox.game.engine.view.down.PageEndView (the display of the game status)

What links the model to the views, the sounds and the gamepad is a Spring event (com.kycox.game.engine.event.EventGameModel, in the `ladybug-spring` module), following the Observer design pattern: the model publishes the picture of the game, and the views and sounds read it. They never touch the model itself; an ArchUnit rule (ArchitectureTest) checks it at each build.

Since step 8.5, this separation is also a separation into Maven modules: the model, the maze, the ghosts and the score live in `ladybug-core`, which knows neither Spring nor Swing. The `ladybug-spring` module assembles these objects (it is the one publishing the picture event), `ladybug-desktop` keeps what the PC interfaces share (sound, gamepad, launch) and `ladybug-swing` what touches the screen. The idea: that another client, a server for instance, can reuse the core and the assembly without borrowing anything from Swing.

See my application of the [mvc](/readme/architecture/mvc.jpg) design pattern to this project (the original diagram, from before the modernisation).

> I find that setting up the Spring framework does not highlight the MVC architecture as such. It rather diluted it. It seems to me there is work to do in that direction.

### Game ideas to dig into
* add the acknowledgements to the right-hand JPanel (outside the game)

### Technical ideas
* change the Observer pattern with Java 9+ (maybe with listeners): **done** (step 4), it is now Spring events (`EventGameModel`) and the picture of the game, see [ARCHITECTURE.md](ARCHITECTURE.md)
* review how the game is launched. It is not a very academic way for a Spring project. **Done** (step 2): startup by Spring Boot (`Application`, `MainLadybug`), externalised settings.
* write unit tests with JUnit: **done**, more than 2,300 Java tests and 300 TypeScript tests, plus a golden master and a nightly robot (see [ARCHITECTURE.md](ARCHITECTURE.md))
* prepare a core without Spring or Swing, as Maven modules: **done** (step 8.5), `ladybug-core`, `ladybug-spring`, `ladybug-desktop` and `ladybug-swing`; the web server is now plugged into it
* check the project automatically: **done**, on each pull request the build runs on Windows, Linux and macOS, with Sonar (quality and coverage); at night, mutation tests (PIT) and a robot playing 20 complete games; CodeQL watches security (see [ARCHITECTURE.md](ARCHITECTURE.md))

### Improvements / bugs found
* I listed the technical and functional improvements of the project in [backlog.txt](/doc/backlog.txt). I use this file as a base to manage changes. (it is the poor man's Jira ;) )

## External resources used
* sounds and music: from [Freesound](https://freesound.org), CC0 licence (public domain), listed in [doc/sons.md](doc/sons.md)
* images: the fruits are original drawings, I made Ladybug and the ghosts with Gimp (their sources are kept outside the repository); the origin and the licence of every image, including the points still to be settled, are listed in [doc/images.md](doc/images.md)
* the font used by the desktop game comes from https://www.dafont.com/pacfont.font (licence to be settled, see [doc/images.md](doc/images.md))
* XboxOne gamepad handling: the dependency used to connect XboxOne gamepads comes from the GitHub repository https://github.com/williamahartman/Jamepad

# Acknowledgements
First I thank Alex for trusting me in getting back up to speed in Java, Jean-Michel for his help connecting the main classes of the project, and Cyril for helping me make it easier to create new levels.

I want to thank [Jim](https://github.com/jimetevenard) and [Christophe](https://github.com/cmarchand) for their current precious help: Jim for the CI/CD with GitHub Actions, Christophe for his relevant remarks.

One last thank you, and not the least, to Kylian for the time he spends playing many games to test and validate the new versions of the game. He also brings ideas, more or less relevant but always very interesting, to add new features.

**His help is very precious to me.**

Take care!
