# Phase 1 Specification: Fire Dragon

Status: **In progress.** Stat scaling, deterministic spawn policy, scheduled scanner, SQLite nest persistence and a conservative manual physical nest generator are implemented with automated tests. Natural spawning remains disabled pending egg lifecycle, real nest-distance integration and replacement of the vanilla placeholder.

## Phase checkpoint count

There are 12 checkpoints in this phase. Checkpoint 1 (design lock) is complete. The other 11 remain open because their complete acceptance criteria are not yet met; several have working foundations and tests.

## Implementation progress
- [x] Level 1-50 stat calculation and configurable baseline stats.
- [x] Stat tests for levels, bounds and config overrides.
- [x] Temporary Ender Dragon entity adapter and admin spawn command; this is not the final Fire Dragon.
- [x] Deterministic spawn policy and tests for biome, safety, population, distance, nest spacing and day/night chance.
- [x] Scheduled scanner checks only already-loaded chunks and uses safe-space/population checks.
- [x] Scanner is gated by global natural-spawn, Fire Dragon spawn and nest-system-ready switches. All are disabled/not-ready by default.
- [x] FireDragonNest record validates IDs, finite coordinates and positive protection radius.
- [x] SQLite schema version 2 stores nest ID, world UUID, coordinates, protection radius, optional egg UUID and creation time.
- [x] FireDragonNestRepository supports transactional create-if-spaced, lookup, list, nearest-distance, per-world count and deletion.
- [x] Automated tests cover persistence, egg identity, spacing, world isolation, deletion and invalid input.
- [x] Disabled-by-default nest configuration added.
- [x] Deterministic 13-block nest blueprint within a 5x5 footprint.
- [x] Manual nest generator validates loaded chunks, world border, natural surface blocks, terrain slope, nest spacing and per-world cap.
- [x] Generator saves the nest record after block placement and restores original block states if placement or persistence fails.
- [x] Blueprint and natural-surface policy unit tests.
- [x] FireDragonEgg identity and lifecycle state model.
- [x] SQLite schema v4 with one egg per nest, unique egg UUID, state and incubation progress; schema v4 adds durable hatchling spawn requests.
- [x] Transactional egg creation linked to nest and compare-and-set lifecycle transitions.
- [x] Repository tests for duplicate creation/pickup, state transitions, progress monotonicity and one-time hatch claim.
- [x] PDC-tagged Fire Dragon Egg item with stable UUID identity.
- [x] Admin test issuance command `/arkmc egg give <nest-uuid>` with one-egg-per-nest state claim.
- [x] Right-click placement and tracked block pickup with SQLite compare-and-set transitions.
- [x] Exact world/block location lookup and vanilla egg teleport suppression.
- [x] Explosion events atomically claim tracked egg destruction; on storage failure the egg is removed from the explosion block list and preserved.
- [x] Startup reconciliation checks only already-loaded chunks and marks missing placed eggs DESTROYED without force-loading chunks.
- [x] Repository test covers recovery listing and one-time destruction claims.
- [ ] Full crash-safe inventory/world reconciliation, pending-operation recovery and live Paper event tests.
- [x] Scheduled real-time incubation advances only while warm.
- [x] Nether environment is naturally warm; other worlds require a nearby magma, lava, fire or campfire heat source.
- [x] Cold conditions pause progress without resetting it; progress is persisted in SQLite.
- [x] Configurable duration (default 20 minutes of warm time) and heat radius.
- [x] Transactional hatch claim consumes a fully incubated egg once and inserts a PENDING hatchling outbox record in SQLite.
- [x] Small ArmorStand + Dragon Head visual hatchling prototype with stable PDC hatchling UUID.
- [x] Loaded-chunk-only retry and tagged-entity scan to avoid duplicate spawning after a crash between spawn and database completion.
- [x] Repository tests for exactly-once egg consumption, rejection of incomplete eggs and one-time SPAWNED transition.
- [ ] Final living hatchling model, movement/AI, ownership and live Paper restart validation.
- [x] Connect real nest-distance query to spawn scanner.
- [x] Add a scheduled runtime controller for tagged Fire Dragon prototypes; synchronize live position, health and maximum health to SQLite every 5 seconds, scanning only entities in loaded worlds. It does not enable vanilla boss AI or execute combat.
- [ ] Replace Ender Dragon placeholder with final Fire Dragon entity/model.
- [ ] Live Paper 26.2 spawn/nest validation.
- [x] Add active nest-radius protection for block break/place, explosions and piston movement, with admin bypass and fail-closed database errors.
- [x] Add pure nest-defense decision policy and boundary tests: IGNORE outside 24 blocks, WARN within 24, DEFEND within 12, and EGG_CRITICAL within 5 blocks.
- [x] Add pure threat assessment decisions for world, tame state, owner/trusted status, line of sight, low-health retreat and critical egg defense. This does not perform movement or damage.
- [x] Connect the policy to a scheduled monitor that checks wild Fire Dragon prototypes near persisted nests and sends escalating, cooldown-limited messages to players inside the warning radius.

- [x] Add a close-range nest-combat prototype: wild tagged Fire Dragons with a saved nest nearby can strike visible intruders within configured range, with damage and per-dragon/player cooldown settings. It does not navigate or fly; the target must already be near the prototype.
- [ ] Connect DEFEND and EGG_CRITICAL responses to real dragon navigation, targeting and combat. The current Ender Dragon placeholder intentionally has AI disabled, so no attacks are performed.
- [ ] Implement living Fire Dragon AI, navigation, player targeting and combat; then implement abilities, taming, loot, crafting, riding and inspection.

## Egg identity and persistence implementation

`FireDragonEgg` and `FireDragonEggState` define a stable egg UUID and explicit lifecycle states: `IN_NEST`, `ITEM`, `PLACED`, `INCUBATING`, `HATCHED` and `DESTROYED`. SQLite schema v3 stores one unique egg row per nest. `createForNest` inserts the egg and updates the nest's `egg_id` in one transaction, so a nest cannot create a second egg. Lifecycle transitions use a state-checked update, preventing repeated pickup or hatch claims. Incubation progress is range-checked and monotonic.

A physical item is now represented by a vanilla Dragon Egg item carrying a unique UUID in its PersistentDataContainer. Admins can issue the nest's one egg with `/arkmc egg give <nest-uuid>`. Right-clicking a block places a Dragon Egg block after the database claims the ITEM -> PLACED transition; breaking a tracked block claims PLACED -> ITEM before dropping the UUID-tagged item. Duplicate item copies cannot independently claim the same transition, and tracked egg blocks do not use vanilla teleport behavior. Explosion destruction handling and loaded-chunk missing-block reconciliation are implemented. Full crash-safe inventory/world reconciliation remains incomplete: a hard process crash between a database transition and the corresponding Bukkit block/inventory mutation can still require manual recovery. Real-time incubation is implemented. The Nether is naturally warm; other environments require a nearby magma block, lava, fire, soul fire or campfire within the configured radius. Cold conditions pause progress without resetting it. The default duration is 20 minutes of accumulated warm time, and progress is persisted in SQLite. Incubating eggs remain collectible and retain progress when relocated. At 100%, the hatchling service atomically changes the egg from INCUBATING to HATCHED and inserts a PENDING hatchling record in the same SQLite transaction. It then creates a small ArmorStand wearing a Dragon Head, tagged with the stable hatchling UUID and named `Fire Dragon Hatchling (prototype)`. The service retries PENDING records only when their target chunk is already loaded. Before spawning, it scans that chunk for the UUID tag, so a crash after entity creation but before the database update does not create a duplicate when the chunk is loaded again. Once found or created, the egg block is removed and the record becomes SPAWNED. This is a visual placeholder, not a living dragon: movement, AI, ownership, final model and live Paper validation remain pending. Natural spawning remains disabled.

## Nest generation implementation

The admin test command is `/arkmc nest fire`. It is disabled unless `species.fire.nests.enabled: true`. The generator creates a 13-block scorched-stone pattern (blackstone/basalt ring and magma-block center) in a 5x5 footprint. It does not place fire or lava.

Before changing blocks, it checks:
1. The target world exists and the full footprint is already in loaded chunks.
2. Every target location is inside the world border.
3. The surface consists only of an allowlist of natural terrain materials, with no tile entities.
4. The footprint has no more than two blocks of surface-height variation.
5. The per-world nest cap and configured minimum spacing are respected.

Original block states are retained until SQLite confirms the nest record. If placement or persistence fails, those states are restored. This avoids intentionally replacing player-built blocks, but it is not a substitute for integration with third-party land-claim plugins. The stored protection radius is enforced by a listener for block breaking/placing, block and entity explosions, and piston extension/retraction. `arkmc.admin` bypasses protection. If the SQLite lookup fails, the event is blocked rather than allowing damage. The listener currently queries the nest repository for each event; consider a cache if nest counts grow substantially.

Natural spawning and automatic nest generation remain disabled. The scanner now reads the nearest saved nest distance in the candidate's world and applies the configured minimum spacing. If SQLite cannot provide that distance, the candidate is skipped. Nest protection is active for block edits, explosions and piston movement. It still needs live Paper event validation. Physical egg placement and pickup are implemented but still require live Paper validation and crash-recovery work.

## Remaining nest tasks
1. Complete pending-operation recovery for crash windows between SQLite and Bukkit inventory/block updates, then perform live Paper event validation for egg pickup/placement.
2. Add hatchling entity creation, ownership/AI, restart validation and live Paper incubation tests.
3. Live-test nearest-nest spacing against physical nests and confirm the scanner never loads chunks to perform the lookup.
4. Add live Paper 26.2 validation and restart/chunk-unload tests.

The remainder of this document retains the Fire Dragon design targets, stats, abilities, AI, taming, loot, equipment, riding and acceptance criteria. None of those are considered implemented unless explicitly checked above and supported by tests.


## Nest-defense warning monitor

A one-second scheduled monitor now reads active dragon identities and saved nests from SQLite. It considers only wild Fire Dragons in the same world as a nest and only when the dragon's saved position is within 24 blocks of that nest. Players are evaluated by 3D distance from the nest using the tested response policy. The monitor sends a warning within 24 blocks, a stronger retreat message within 12 blocks, and an egg-threat message within 5 blocks. Messages are rate-limited to once per player per nest every 10 seconds. The task is started on plugin enable, restarted on the ARKMC reload command, and stopped on disable.

Important limitation: this is a player-warning connection, not living dragon AI. The native Ender Dragon placeholder still has AI disabled, and this monitor does not make it move, acquire targets, or attack. Owner/trusted-player lists are not yet implemented; current wild prototypes have no owner. Real AI must include explicit owner and trusted-player exclusions before any attack behavior is enabled.


## Threat assessment foundation

`FireDragonThreatAssessment` is a Bukkit-independent decision policy for a future Fire Dragon controller. It ignores candidates in another world, non-wild/unconscious dragons, the owner, trusted players, players without line of sight, and invalid health values. It selects an intruder for nest defense inside the 12-block defense zone, marks the 24-block outer zone as warning-only, retreats at or below 15% health except when an egg is in the 5-block critical zone, and prioritizes egg defense in that critical zone.

This class only returns a decision. It does not navigate, set a target, attack, or implement trusted-player storage. Those remain blocked on a real living dragon entity/controller and live Paper validation.


## Runtime identity synchronization

`FireDragonRuntimeController` runs every 100 ticks (5 seconds). It reads active Fire Dragon identities, scans entities in already-loaded worlds, and matches temporary Ender Dragon prototypes by their `dragon_id` and `dragon_species` persistent-data tags. When the live position or health changes, it writes an updated identity to SQLite while preserving owner, name, level, tame state and behavior. It does not force-load chunks, enable vanilla Ender Dragon AI, move entities, select targets or apply damage. The controller is registered with plugin enable/disable and the ARKMC reload lifecycle. Automated compilation and tests pass; live Paper restart and gameplay validation remain pending.


## Damage, immunity and death claims

The current tagged Fire Dragon entity adapter is immune to FIRE, FIRE_TICK, LAVA and HOT_FLOOR damage. The death listener clears vanilla drops and experience, loads the persisted dragon identity and atomically claims the death in SQLite before generating any drops. A repeated or unclaimable death produces no drops. Wild loot is configurable: 4–8 Fire Scales, 1–3 Fire Claws, 0–2 Burning Fangs and a Fire Heart at a default 8% chance. Tamed dragons drop nothing by default. On a database error, drops are suppressed to avoid duplication. Items currently use vanilla materials and display names; custom models and live Paper validation remain pending.


## Close-range Fire Dragon nest combat prototype

A scheduled controller checks wild, tagged Fire Dragon prototype entities near persisted nests. It considers players inside the nest's warning/defense zones, excludes the saved owner, requires line of sight, applies the existing threat-assessment policy and strikes only when the player is also within the configured distance of the dragon. Defaults are 5 blocks, 6 damage and a 60-tick cooldown per dragon/player pair. The controller runs on the main thread and stops/restarts with plugin lifecycle and reload. It does not pathfind, fly, pursue targets or provide full dragon AI; players must approach the stationary prototype. Trusted-player persistence and live Paper gameplay validation remain pending.


## Fire Dragon ability prototype

A scheduled controller now connects three configured abilities to wild tagged Fire Dragon prototypes guarding persisted nests. Fire Breath checks a forward cone and range, renders flame/smoke particles, deals direct damage and briefly ignites the target. Fireball launches a non-explosive SmallFireball projectile toward a visible target. Ember Roar damages and knocks back visible players in its radius with flame/smoke effects. Each ability has an independent per-dragon cooldown; ranges, damage and cooldowns are configurable. The controller only scans already-loaded world entities and runs on the main thread. It does not provide dragon navigation, pursuit or flight. The current Ender Dragon placeholder must already be facing/near the player for abilities to trigger. Fireball projectile damage follows Paper's projectile behavior and requires live server balancing. Natural spawning remains disabled.


## Fire Dragon taming prototype

SQLite schema v5 stores torpor and taming progress per dragon. Wild Fire Dragon prototypes can be knocked unconscious when a non-lethal hit would take health to or below the configured knockout percentage (default 20%). The knockout event is cancelled, health is set to the threshold, AI is disabled, and the dragon identity is persisted as UNCONSCIOUS. Torpor starts from the configured Fire Dragon torpor stat and decays once per second by the configured rate. At zero torpor the dragon wakes and returns to WILD. Right-clicking an unconscious prototype while holding the configured food item (default COOKED_BEEF) consumes one item and adds configured taming progress. At 100%, the player becomes owner, the identity changes to TAMED/FOLLOW, and the dragon receives a tamed prototype label. Rules and repository persistence have automated tests. Limitations: this is a prototype feeding interaction, not a custom Ember Meat item; there is no naming prompt, owner command UI, trusted-player system, actual following AI, offline torpor simulation, or live Paper validation yet.


Latest verification: Java 25 Gradle build and automated tests pass for the current Fire Dragon taming implementation. This does not replace a live Paper 26.2 server test; the Ender Dragon remains a temporary placeholder.
