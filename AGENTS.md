# Development

- Keep simulation, accounting and wire data independent of Minecraft and client-only classes. Compare fixed-seed results before and after behavior-preserving changes.
- Use JDK 17 for Desktop and Forge 1.20.1. Run the regression suite and the matching loader tests for affected targets. Use disposable worlds.
- Build production JARs without test sources. Check the packaged metadata, license, font notice and assets.
- Keep private settings, logs, worlds, generated packages and credentials outside Git. Review provenance before adding assets.
- Use main for integration. Document exact tested versions and distinguish automated checks from manual play tests. Maintainers review and publish releases.
