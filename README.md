# ARKMC

ARKMC is a dragon-focused survival plugin for Paper servers. The project is being built in eight species phases, with shared systems reused across all dragons.

## Target platform
- Paper API: 26.2
- Java: 25
- Gradle build
- SQLite persistence
- GitHub Actions CI

## Eight dragon phases
1. Fire Dragon
2. Ice Dragon
3. Poison Dragon
4. Lightning Dragon
5. Earth Dragon
6. Shadow Dragon
7. Light Dragon
8. Ancient Dragon

## Development structure
Each phase follows 12 checkpoints: design, entity/AI, stats/combat, abilities, eggs/hatching, nests/spawning, taming/ownership, loot/crafting, player interaction, performance/anti-exploit, persistence/recovery, and testing/phase audit. That is 8 x 12 = 96 phase-level checkpoints. It is a roadmap, not a count of completed tasks. Shared systems are built once and reused.

## Shared engine foundation
- [x] Stable IDs and registry for all eight dragon species.
- [x] Shared dragon behavior and tame-state definitions.
- [x] Validated dragon identity and common stat model.
- [x] SQLite identity persistence and atomic exactly-once death/loot claims.
- [x] Protection against old snapshots resurrecting dead dragons.
- [x] /arkmc info and admin-only /arkmc reload.
- [x] Automated tests for registry, identity, persistence and death-claim idempotency.

## Phase 1: Fire Dragon (in progress)
- [x] Level 1-50 stat scaling and configurable baseline values.
- [x] Automated stat tests.
- [x] Temporary native Ender Dragon entity adapter and admin test spawn command.
- [x] Deterministic spawn eligibility policy and tests.
- [x] Scheduled loaded-chunk-only spawn scanner and safety checks.
- [x] Scanner lifecycle integration and three independent natural-spawn safety gates.
- [x] Fire Dragon nest data model and SQLite persistence repository.
- [x] Nest ID, world, coordinates, protection radius and optional egg ID persistence.
- [x] Transactional minimum-spacing check during nest insertion.
- [x] Nest lookup, list, nearest-distance, per-world count and delete operations.
- [x] Nest persistence, spacing, world-isolation, deletion and validation tests.
- [ ] Physical nest structure generation and safe placement.
- [ ] Unique egg creation, storage, pickup and anti-duplication.
- [ ] Connect real nest-distance lookup to the natural spawn scanner.
- [ ] Final Fire Dragon entity/model and vanilla-client validation.
- [ ] Fire Dragon AI, abilities, taming, loot, crafting, riding and inspection.
- [ ] Full phase-end audit and Paper 26.2 gameplay validation.

The Ender Dragon remains a temporary test placeholder. Natural spawning is disabled. Nest records can be stored, but physical nest blocks, eggs and active nest protection are not implemented yet.

## Latest development step: Fire Dragon nest persistence foundation
- Added a validated FireDragonNest record with stable nest UUID, world UUID, coordinates, protection radius and optional egg UUID.
- Added SQLite schema version 2 and a fire_dragon_nests table with a world index.
- Added FireDragonNestRepository with transactional create-if-spaced, find, list, nearest-distance, per-world count and delete operations.
- Added tests for persistence, egg identity, spacing, world isolation, deletion and invalid input.
- Added disabled-by-default nest settings: maximum 8 per world, 256-block minimum spacing and 24-block protection radius.
- Initialized the repository during plugin startup and exposed it through the plugin.

This is a persistence foundation only. It does not place blocks, generate eggs, protect physical nest structures, or connect the scanner to actual nest distances. Keep natural spawning disabled.

## Build and test
With Gradle 9.2.1 and Java 25:
    gradle clean test build

Paper API is compileOnly for plugin runtime and separately testImplementation for Bukkit classes used by unit tests.

## Documentation
- Eight-phase roadmap: docs/DRAGON_PHASES.md
- Mandatory phase-end audit: docs/PHASE_END_AUDIT.md
- Fire Dragon specification: docs/dragons/PHASE-01-FIRE.md
- Resource-pack asset registry: docs/resource-pack/ASSET_REGISTRY.md

A passing automated build proves compilation and automated tests only. Each phase also requires live Paper-server validation and regression testing.
