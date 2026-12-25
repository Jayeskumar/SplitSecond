# Split Second

[Watch the demo](https://jayeskumar.github.io/SplitSecond/) · [Download the Java 21 game](https://github.com/Jayeskumar/SplitSecond/raw/refs/heads/main/SplitSecond.jar)

A scripted relay round using the Java game’s drawing and scoring code. Created with Codex.

A local, two-player timing game for a crowded booth. Each round lasts twenty seconds. No account, network, game assets or external libraries are needed.

Use JDK 21. Open this directory as an IntelliJ IDEA project and select JDK 21. Run SplitSecond.main, or compile with `javac -encoding UTF-8 SplitSecond.java` and start with `java SplitSecond`. The packaged desktop build can be launched with `java -jar SplitSecond.jar`.

Press **M** on the idle screen for relay or solo. **W** toggles the wider target. **Space** or **Enter** starts a round; clicks, F and J never start one. In solo press Space or click when the white line hits the target. In relay use **F** and **J** as indicated on the dial, or the left and right halves of the window. A hit passes control to the other player. A miss resets the chain. When time runs out, the final score stays on screen and every key except Esc is ignored for 1.5 seconds, so a late press cannot skip it; then Space or Enter starts the next round. **Esc** resets play at any time. Best run shows a dash until a round finishes and lasts until the game closes or the mode changes.

Run **Relay regression checks** from the shared IntelliJ run configuration, or `java -ea "-Djava.awt.headless=true" SplitSecond test` after compilation. Tests cover the handoff, cooldown, wrong player, timing, missed hit, best score, reset, wider mode and angular wrap, plus the score screen hold, the Space and Enter start keys, the round report wording and the best run dash. The test mode stops with an error if assertions are off. The scripted replay uses the game's drawing and scoring methods with timed inputs. No live user testing is claimed.

Codex generated the prototype and tests. IntelliJ IDEA Community Edition's command-line formatter was used on the Java source. Its offline inspection found that the random generator reference could be final, so the reference is now immutable while the replay can still seed it. The game contains no third-party images, characters or music.

![Demonstration of Split Second](preview.png)
