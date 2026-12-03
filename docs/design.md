# Immersive Pets: design

Your real in-game pet (the follower you got as a drop) reacts to what you do. Visual only: the plugin draws
effects around the pet and never changes the pet, the game, menus or input.

## Scope of 1.0.0: core reactions

| Reaction (panel name) | Trigger (all things you can already see) | Effect around your pet |
|---|---|---|
| Level up | A real skill level goes up (not boosts) | Sparks, gold stars, a small gold glow, "Mining 72!" pop |
| 99 | A skill reaches 99 | Confetti fountain, stars, glints, a big gold glow, big "99 Mining!" pop |
| Quest, Log slot, Clue | Quest or miniquest complete, new collection log slot, Treasure Trail finished | Confetti and stars, with "Quest complete!", "New log slot!" or "Clue #12!" |
| New pet | You get a new pet | The biggest party: confetti, hearts, stars, a big pink glow, big "New friend!" pop |
| Drop | Loot worth at least the Good, Great or Huge value | Glints and sparks, bigger for bigger drops, with "Ooh!", "Wow!" or a big "WOW!!" |
| Worried | Your HP drops to or below the Worried at percentage | Pale sweat droplets and a "!?" pop, once until you heal back up |
| Sad | You die | Blue teardrop droplets and a grey "..." pop |
| Glad | You're back on your feet after dying | Hearts, motes and a "Welcome back!" pop |
| Boss cheer | You're fighting a boss (target at or above the Boss level) | A small sparkle cheer every few seconds, no words |
| Kill count, PB | A boss kill count line, or a new personal best | Confetti with "KC 250!", or confetti, glints, a big gold glow and a big "New PB!" |
| Sleep | You're AFK: no mouse or keyboard input, no movement and no animation for the sleep time | "Zz" drifts up slowly |
| Wake | You come back after it fell asleep | A few glints and a "!" pop |
| Snack | You eat or drink (the eating animation) | Crumbs, a small heart and a "Nom!" pop |

Later releases, one at a time: 1.1 emote mirroring, 1.2 bond level and pet journal, 1.3 pet personalities and
speech bubbles.

## Rules it follows

- Jagex third-party rules: only shows things you can already see (your own XP, HP, loot, chat messages and your
  own animation). Never input, menus, camera, or hidden information.
- Plugin Hub: no reflection, no network, log.debug only, Java 11, config keys never renamed after release.
- Works only with the real follower from `client.getFollower()`. Pets drawn by other plugins (Companion Pets)
  can't be seen by this plugin and won't react.
- Photosensitivity: no flashing; bursts fade smoothly.

## Files

| File | Job |
|---|---|
| `Pets.java` | Pure logic, no client: chat line readers, loot tiers, level ups, bosses, HP worry state, the reaction list. Fully unit tested. |
| `ImmersivePetsPlugin.java` | Events to reactions; finds the follower; AFK and sleep checks; `safely()` wrapper; previews. |
| `Effects.java` | The recipe for every reaction: particles, counts, colours, pop style. |
| `PetOverlay.java` | Draws particles and pops at the pet's position; `guardedDraw()`. |
| `PetPanel.java` | Sidebar: pet status, reaction switches, look, preview buttons. |
| `ImmersivePetsConfig.java` | Switches per reaction, drop values, Worried at, Fall asleep after, Boss level, Effect size, Words, Show panel. |
| `Particles.java`, `Motion.java`, `Checks.java` | Shared engine, copied from the other Immersive plugins; Particles gains HEART, CONFETTI and CRUMB kinds. |

## Checks before push

Build, tests, hub scan 0, number scan, stress test (a scratch harness, not part of the repo), dev client launch, read-only Sonnet 5.5 max review of comments
and style, then demo images.
