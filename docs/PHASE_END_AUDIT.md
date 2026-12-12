# Mandatory Phase-End Audit

This audit is required at the end of **each** of the eight dragon phases. A phase cannot be called complete just because its own dragon appears to work.

## Audit procedure

1. Freeze the phase candidate commit and record its SHA.
2. Run the complete automated test suite and inspect the full GitHub Actions logs.
3. Verify every acceptance item in that phase's dragon specification against the implementation.
4. Re-run the shared-engine checks: registry, identity, stats validation, SQLite persistence, restart recovery, death/loot idempotency, and configuration reload.
5. Re-test every previously completed dragon, not only the dragon added in the current phase.
6. Check interactions between species: targeting, friendly fire, spawn caps, nest spacing, eggs, taming inventories, mounts, abilities, loot and recipes.
7. Review the resource-pack asset registry for missing, mismatched, duplicate or unlicensed assets. Verify every plugin item/model identifier against the manifest.
8. Run a Paper 26.2 server test with a vanilla client. Confirm startup, commands, spawning, combat, taming, chunk unload/reload, server restart and shutdown.
9. Inspect server logs for exceptions, scheduler leaks, entity duplication, chunk tickets and performance spikes.
10. Record pass/fail evidence, known limitations and fixes before moving to the next dragon.

## Required audit matrix

| Area | Pass condition |
|---|---|
| Build | Java 25 + Paper 26.2 build and all automated tests pass |
| Registry | All eight species register once with stable IDs |
| Entity identity | No duplicate IDs or duplicate live entities after reload |
| Stats | Values are finite, valid and species-specific |
| Spawning | Biome rules, world/chunk caps and nest spacing hold across all species |
| AI | Behaviour, territory, target filters and friendly-fire rules remain correct |
| Abilities | Cooldowns, range, damage, stamina and passenger/owner safety hold |
| Eggs/nests | Pickup, incubation and hatching are exactly-once and persistent |
| Taming | Knockout, torpor, food, ownership and behaviour persist correctly |
| Loot/crafting | Each death produces at most one loot claim; recipes and equipment work |
| Persistence | State survives chunk unload/reload and full server restart |
| Assets | Manifest IDs match implementation; vanilla-client rendering limitations are documented |
| Performance | Entity caps, AI throttling and cleanup are verified under load |
| Regression | Every previously completed phase passes its smoke and acceptance tests |

## Status vocabulary

- **PASS**: verified by automated test and/or reproducible Paper-server test.
- **FAIL**: test failed or requirement is not implemented.
- **BLOCKED**: cannot be verified because a required environment or asset is unavailable.
- **NOT IMPLEMENTED**: planned only. Never report this as PASS.

## Sign-off record

At the end of each phase, append a dated record containing:
- Phase number and species
- Commit SHA and Actions run URL
- Automated test result
- Paper-server test result and client type
- Regression result for every earlier phase
- Asset registry result
- Known issues and their tracking location
- Final decision: PASS / FAIL / BLOCKED

A green CI result alone is not phase sign-off. It proves only the checks executed by CI.
