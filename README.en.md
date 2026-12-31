# Deep Vein / 鉱脈覚醒

[日本語](README.md) · **English** · [Videos](https://github.com/HisuiAlche/DeepVein/issues/1) · [Screenshots](docs/GALLERY.md) · [Releases](https://github.com/HisuiAlche/DeepVein/releases)

![Deep Vein and a row of cabinets framed by copper and ore](docs/images/cover.jpg)

**Watch the last ball land with a friend beside you.**

Follow Mina, a mine guide, and her companion Pikke into Star Vein RUSH in this pachinko mod for Minecraft Java Edition. Press **J** to try it for free, then place cabinets in your world to build your own hall.

For in-game entertainment only. No real-money wagering or cash redemption is intended.

## Download and install

[Download the first beta · 0.1.0-beta.1](https://github.com/HisuiAlche/DeepVein/releases/tag/v0.1.0-beta.1)

Under **Assets**, choose the JAR matching **both** your Minecraft version and loader. The source ZIP cannot be loaded as a mod. To try it without Minecraft, install Java 17, extract `DeepVein-Desktop-0.1.0-beta.1.zip` and run `Play.cmd` on Windows. Use `SHA256SUMS.txt` to verify your download.

| Minecraft | Loader version tested | Java |
| --- | --- | --- |
| 1.20.1 | Forge 47.4.20 | 17 |
| 1.21.1 | NeoForge 21.1.269 (experimental) | 21 |
| 26.1.2 | NeoForge 26.1.2.130 (experimental) | 25 |

1. Install the matching loader, launch it once and quit the game.
2. Put one matching JAR in that instance’s `mods` folder. Use the same build on the server and on every client. No extra currency mod is required.
3. Look for `deepvein` in the Mods list. Enter a world and press **J**. If another mod uses that key, rebind it under Deep Vein in Controls.

## Watch the game

<!-- online -->
**[Watch the trailer (77 seconds, 720p)](https://github.com/user-attachments/assets/1ffaedb2-bc19-4ce1-b1c3-dde2f8bca74f)** · **[Watch the short cut (30 seconds, 1080p)](https://github.com/user-attachments/assets/63eab600-de6e-4539-9421-a2a7ca9f4558)**

Both videos have Japanese and English captions, sound and flashing effects. You can also play them on the [video page](https://github.com/HisuiAlche/DeepVein/issues/1).

The silent GIF below shows the crest drop and jackpot from the practice guide.

![The crest drops and the last seven lands in a short jackpot replay](docs/images/jackpot.gif)

<!-- /online -->

### From the first ball to a jackpot

Toggle the launcher at the bottom right and adjust the power slider. When the outer reels match, you have a **reach**. The symbols may spin up again or Mina might call you into a challenge. Click **PUSH** when prompted. During a jackpot, the machine fires to the right automatically.

![The live playfield with firing power and balance on the right](docs/images/play.jpg)

A three-round bonus can grow into ten rounds. In the V bowl, click **PUSH** or wait for the countdown. Landing in V adds seven rounds. Follow the ball around the draw bowl to see where it lands. You can revisit individual sequences in the practice guide.

![The ball approaches a V pocket in the draw bowl during a practice replay](docs/images/bowl.jpg)

### Build a hall

Get a cabinet and Vein Tokens from the Deep Vein creative tab. Leave two blocks of vertical space, or three with a counter on top. Keep the tokens in your regular inventory, right-click the cabinet with an empty hand and accept the seat notice with **OK** when shown.

![Three cabinets with overhead counters in a hall built from copper and ore](docs/images/hall.jpg)

### Watch a friend play

Each cabinet seats one player. Play on adjacent machines or stand in front of a cabinet to watch. Spectators see a status display on one nearby machine and hear selected effects. The player’s balance, controls, Mina’s voice and music stay private.

![Simultaneous capture of a reach, with the player’s reels on the left and spectator’s view on the right](docs/images/sync.jpg)

### Cash out, trade tokens and collect rewards

Press **Esc** to review your return and confirm settlement. A spin costs 75 balls by default. Launching balls is free. A charge becomes final when the draw starts. Unstarted draws are refunded on settlement and unused ST spins expire.

- If your inventory fills up, leave the seat, free some space and use `/deepveinclaim`. Use `/deepveinhistory` to see your last ten transactions.
- Trade tokens for items at the prize exchange. Streaks of 3, 7 and 10 wins each unlock a one-time reward. Offers and available features depend on the server.

![Streak achievements above gold ingot, emerald and diamond offers at the exchange](docs/images/exchange.jpg)

## Controls and configuration

| Control | Action |
| --- | --- |
| J | Open free practice from the world |
| F | Toggle the enlarged display |
| L / C | Audio levels / customize effects |
| D / G | Practice replay guide / album |
| I / P | Practice counter example / prize demo |
| Esc | Close a menu or review settlement from the playfield |

**Cabinet owners** can right-click an empty machine with the setting key in their main hand to select setting 1–6 and adjust the stake. The default currency supports stakes of 1, 2, 5 or 10 tokens. Right-click the overhead counter for daily and lifetime records.

**Server operators** can shut down after the first launch, edit `config/deepvein.ini` in UTF-8 and restart. Quit the game first in single player. Before changing currencies, settle all cabinets, clear pending claims and back up the world and configuration together. [Example configuration](deepvein.example.ini) · [Operator guide](docs/SERVER.en.md)

**Desktop practice** runs separately on Java 17. Extract the entire ZIP and open `Play.cmd` on Windows or run `java -jar <included JAR name>` elsewhere. Practice leaves your Minecraft inventory untouched. Keep the Desktop JAR out of `mods`.

### Language and updates

Choose Japanese in Minecraft for Japanese text. Other languages use English. Each spectator sees cabinet status in their own language. Mina speaks Japanese with translated subtitles. Desktop starts in the system language when supported. The **日本語** and **English** buttons at the top save your choice.

Before updating a beta, cash out all players and collect pending items. Back up the world and configuration together. Stop the game and server and replace the old JAR with one new file for the same game and loader on both sides. Extract Desktop into a new folder. Moving worlds between Minecraft versions is untested.

## Test coverage and limitations

**[Known issue #2 · Forge 1.20.1](https://github.com/HisuiAlche/DeepVein/issues/2)** The first attempt to rejoin after a forced disconnect may time out. Try connecting to the same server again. The retry worked in our tests and we observed no balance discrepancies. The cause is still under investigation.

- Some logos and the recorded interface contain Japanese. Footage was captured on Forge 1.20.1. Replays do not represent the frequency of winning in normal play.
- Three clients connected locally on each target. Spectators see a status card and the counter. Individual rounds, controls and the player’s full screen are private. Large public servers are untested.
- During capture, two clients timed out when all three launched together on one PC. Staggering startup worked. [Playtest notes](docs/PLAYTEST.md)

## Issues and contributions

When [reporting a bug](https://github.com/HisuiAlche/DeepVein/issues), include the mod, Minecraft and loader versions, play environment, reproduction steps, expected and actual results. Remove private information from logs. Forks are welcome. As a rule, we accept pull requests for bug fixes only. Discuss features in an issue first.

[Contributing](CONTRIBUTING.md) · [Build and tests](docs/BUILD.md)

## License and credits

© 2026 HisuiAlche. Code, documentation and original assets are available under [MIT](LICENSE) to the extent of the author’s rights. Keep the copyright and full license notice when reusing or redistributing individual assets.

- Code was developed with ChatGPT / Codex. Illustrations, CG, music and sound effects were generated with ChatGPT. Mina’s voice was synthesized with [Irodori-TTS v5 Small](https://huggingface.co/Aratako/Irodori-TTS-v5-Small) without reference audio.
- Deep Vein JP Bold is a renamed subset of Noto Sans CJK JP Bold. The [SIL Open Font License 1.1 and copyright notices](common/src/main/resources/vein/font/OFL.txt) are also included in every JAR at `vein/font/OFL.txt`. Minecraft and other third-party content remain the property of their respective owners. [Third-party credits](THIRD_PARTY.md)
