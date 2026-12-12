# ARKMC

ARKMC is a dragon-focused survival plugin for Paper servers. The project is being built in eight species phases, with shared systems reused across all dragons.

## Target platform

- Paper API: 26.2
- Java: 25
- Build: Gradle
- Persistence: SQLite
- CI: GitHub Actions

## Dragon species

1. Fire Dragon
2. Ice Dragon
3. Poison Dragon
4. Lightning Dragon
5. Earth Dragon
6. Shadow Dragon
7. Light Dragon
8. Ancient Dragon

## Current development status

### Shared engine foundation

- Stable IDs and registry for all eight dragon species.
- Shared dragon behavior and tame-state definitions.
- Validated dragon identity and common stat model.
- SQLite identity persistence and atomic exactly-once death/loot claims.
- Protection against an old save snapshot resurrecting a dragon already marked dead.
- `/arkmc info` and admin-only `/arkmc reload`.
- Automated tests for registry IDs, identity validation, SQLite persistence and death-claim idempotency.

### Phase 1: Fire Dragon (in progress)

- [x] Level 1-50 stat scaling model for health, armor, bite, claw, tail, ground speed, flight speed, stamina and torpor.
- [x] Configurable level-1 baseline values in `config.yml`.
- [x] Unit tests for level 1, level 50, invalid levels, configuration overrides and continued level scaling after an override.
- [ ] Server-side dragon entity and spawn adapter.
- [ ] Natural spawning, biome rules, population caps and nests.
- [ ] Fire Dragon AI, territory defense and combat.
- [ ] Fire Breath, Fireball and Ember Roar.
- [ ] Egg, incubation and hatching.
- [ ] Knockout, torpor, food taming, naming and ownership.
- [ ] Exactly-once Fire Dragon loot, armor, weapon and recipes.
- [ ] Mounting, flight, inspection and persistence integration.
- [ ] Full phase-end audit and live Paper 26.2 server validation.

See [the Fire Dragon specification](docs/dragons/PHASE-01-FIRE.md) for design details and proposed balance values.

## Gameplay roadmap

The complete target experience includes biome-aware wild dragon spawning, guarded nests and eggs, incubation and hatching, knockout taming, owner behavior modes, riding and flight, species abilities, unique loot, equipment, crafting and inspection.

The vanilla-client visual pipeline is still being investigated. A normal resource pack does not automatically provide arbitrary animated 3D models for custom entities, so custom model support will not be claimed until tested on an unmodified vanilla client.

## Build and test

With Gradle 9.2.1 and Java 25 installed:

    gradle clean test build

The GitHub Actions workflow runs the Java 25 build and tests, then uploads the plugin JAR as an artifact.

Expected JAR: `build/libs/ARKMC-0.1.0-SNAPSHOT.jar`

## Documentation

- [Eight-phase roadmap](docs/DRAGON_PHASES.md)
- [Mandatory phase-end audit](docs/PHASE_END_AUDIT.md)
- [Resource-pack asset registry](docs/resource-pack/ASSET_REGISTRY.md)
- [Resource-pack project notes](resource-pack/README.md)

## Important status note

A passing automated build proves compilation and automated tests only. It does not prove live gameplay. Each dragon phase remains incomplete until its full acceptance checklist and Paper-server tests pass.
