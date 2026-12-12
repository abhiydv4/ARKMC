# ARKMC

ARKMC is a Paper server plugin project for a dragon-focused survival experience.

## Target platform

- Paper API: 26.2
- Java: 25
- Build: Gradle
- Persistence: SQLite
- CI: GitHub Actions

## Planned dragon species

Fire, Ice, Shadow, Poison, Lightning, Earth, Light and Ancient.

## Eight-phase development roadmap

Each dragon will be designed and implemented in its own phase, covering appearance, AI, stats, abilities, egg, nest, spawn limits, taming, drops, equipment, persistence and tests.

See [docs/DRAGON_PHASES.md](docs/DRAGON_PHASES.md) for the phase order and completion checklist.

## Gameplay roadmap

- Biome-aware wild dragon spawning and world nests
- Guarded dragon eggs and hatching
- Knockout and inventory-based food taming
- Dragon naming and owner-selected behaviour
- Follow, stay, guard, riding and flight
- Species abilities, loot, armor and weapons
- Nearby dragon inspection (30 blocks by default) and extended spyglass inspection
- Repository-maintained resource-pack assets

## Build

The GitHub Actions workflow builds with Java 25 and Gradle, then uploads the plugin JAR as a workflow artifact.

For a local build with Gradle 9.2.1 installed:

    gradle clean build

Output: build/libs/ARKMC-0.1.0-SNAPSHOT.jar

## Current status

The repository currently contains the initial plugin foundation, configuration, SQLite schema initialization, /arkmc command and CI workflow. Dragon gameplay systems and final 3D assets are not implemented yet.
