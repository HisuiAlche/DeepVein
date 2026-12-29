# Deep Vein / 鉱脈覚醒

[日本語](README.md) · [Contributing](CONTRIBUTING.md) · [Credits](THIRD_PARTY.md)

Join Mina and Pikke in a mining-themed pachinko game. Play a free practice round or set up a row of machines in a Minecraft world.

## Minecraft

Tested development environments include Minecraft 1.20.1 with Forge 47.4.20 (Java 17), 1.21.1 with NeoForge 21.1.269 (Java 21) and 26.1.2 with NeoForge 26.1.2.130 (Java 25). The two NeoForge ports are experimental. Client startup, server startup and GameTests have been checked. Two-player sessions remain unverified. Install the same matching DeepVein JAR in `mods` on the server and every client. Press **J** to practice. For world play, take a machine and tokens from the Deep Vein creative tab. Leave two blocks of vertical space and right-click with an empty hand.

Accept the seat notice. Toggle firing with the lower right button, adjust power with the slider, and click PUSH when prompted. Press Esc to review and confirm settlement. Unstarted spins are refunded. Unused ST rounds expire. Use `/deepveinclaim` after freeing inventory slots and leaving your seat. Check the last ten transactions with `/deepveinhistory`.

The owner can use a setting key at an empty machine. Place a counter above it to track results. The exchange handles prizes and first-time rewards. Edit `config/deepvein.ini` with the server stopped. Settle balances, clear pending claims and back up the world and configuration before changing currency.

## Desktop

Extract the entire Desktop ZIP and launch Play.cmd on Windows or run `java -jar <Desktop JAR>` with Java 17. Desktop uses a practice balance. F toggles zoom, L opens volume, C opens customization, D opens the guide and G opens the album.

## Development

All required assets are tracked. Each build verifies resource paths and SHA-256 hashes before and after packaging. See [full build instructions](docs/BUILD.md). For either NeoForge target, use its own wrapper from its directory with the corresponding JDK. Set JAVA21_HOME as well for the 26.1.2 asset download task.

Run `./gradlew -PhallTests runGameTestServer`, then `./gradlew clean build` and `python tools/build.py --test --zip` with JDK 17 and Python 3.10+.

Forks are welcome. PRs are generally limited to bug fixes. Discuss new features in an issue first. Acceptance and releases are at the maintainer's discretion. [MIT](LICENSE) © 2026 HisuiAlche, subject to the listed exceptions.

## Production credits

ChatGPT and Codex assisted with code. Artwork, CG, music and sound effects were generated with ChatGPT. Mina's voice was generated with [Irodori-TTS v5 Small](https://huggingface.co/Aratako/Irodori-TTS-v5-Small) without reference audio. To the extent of the author's rights, assets may also be reused and redistributed individually under MIT. Retain the copyright and license notice.
