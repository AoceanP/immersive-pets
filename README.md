# Immersive Pets

Your pet follows you everywhere, but it never seems to notice anything. Immersive Pets changes that. Hit a level and your pet bursts with sparkles. Get a 99 and it throws a confetti party. A big drop makes it gasp, low HP makes it sweat, and when you go AFK it curls up for a nap with little "Zz"s drifting up. Everything is drawn on your client only: nobody else sees it, and nothing changes how the game plays.

Part of the Immersive series, with Immersive Skilling, Immersive Questing, Immersive Diaries, Immersive Drops and Immersive Hitsplats.

## Which pets?

Your real in-game pet: the follower you got as a drop, from a minigame or a skilling pet. Once it follows you, it starts reacting straight away. Pets drawn by other plugins (like Companion Pets) aren't real followers, so the game doesn't tell RuneLite about them and they won't react.

With no pet out, nothing plays. The panel's preview buttons still work: they play over your own head instead, so you can try everything first.

## What your pet does

- **Celebrate:** a real level up (not boosts) gives sparkles, gold stars and "Mining 72!". A **99** gives a confetti fountain, glints and a big "99 Mining!".
- **Quests, collection log and clues:** a confetti burst with "Quest complete!", "New log slot!" or "Clue #12!".
- **New pet:** the biggest party of all, with hearts and "New friend!".
- **Gasp at drops:** "Ooh!", "Wow!" or "WOW!!" with glints and sparks, bigger for bigger drops (100k, 1m and 10m by default).
- **Worry at low HP:** pale sweat drops and "!?" when your HP falls to 25% or less. Once per scare: it won't worry again until you've healed back up.
- **Sad and glad:** teardrops and "..." when you die, then hearts and "Welcome back!" once you're on your feet.
- **Boss cheer:** a little sparkle cheer every few seconds while you fight a boss (combat level 100 or more by default). Kill counts get confetti and "KC 250!", and a new personal best gets a big "New PB!".
- **Sleep when AFK:** after a minute with no mouse, no keyboard and no movement, "Zz" drifts up slowly. Come back and your pet wakes with a "!".
- **Snack time:** when you eat or drink, a few crumbs and a little heart, with "Nom!".

## HD look

The HD look is on by default. Every reaction is its own little show, made with the game's own models and a playful twist:

- **Level up:** toy stars hop around your pet, leap over its head and burst, then a small firework goes off.
- **99:** the real skill cape turns above your pet, trimmed if you have more than one 99, while its own emote effect plays beside it. Balloons and party poppers join in.
- **Quests and log slots:** balloons float up and pop, or your collection log appears in a ring of stars.
- **Clues:** the casket you really earned bursts open with coins.
- **Drops:** a thought bubble shows what dropped, bigger for bigger drops.
- **Low HP and dying:** your pet thinks of a shark, and a little rain cloud follows it when you die.
- **Kill counts and personal bests:** the count ticks up to your new number, and a watch winds round for a new best.
- **Sleep:** a bubble grows and shrinks at its nose with every breath, and pops with a light bulb when you're back.
- **Snack time:** your pet gets a bite of what you just ate, three bites and it's gone.

They only show for you and can't be clicked. Prefer how it was before? Press **Use original look** at the top of the panel, and **Use HD look** to go back. It only changes how things look and move: the same moments set it off, and every setting works in both. In the HD look, Effect size sets how many pieces fly about, and the game's own models stay the same size.

## How it works

- **Your pet:** RuneLite tells plugins which NPC is your follower. Effects play around it, from the middle of its body, and words rise over its head, whatever its size.
- **Levels:** your real levels are read as they change. The first readings after logging in are skipped, so logging in never looks like 24 level ups.
- **Moments:** quests, collection log slots, clues, kill counts, personal bests and new pets come from the game's own chat lines.
- **Drops:** each drop is priced with RuneLite's item prices, added up, and compared with your three drop values.
- **AFK:** RuneLite's own idle timers for the mouse and keyboard, plus whether you've moved or are doing anything.

## Sidebar panel

- **Use original look / Use HD look:** switches between the two looks.
- **Your pet card:** which pet is out and how it feels (Happy, Worried, Asleep or Sad), or "No pet out".
- **Session card:** how many times your pet celebrated, gasped, cheered and napped, with a Reset button.
- **Reactions switches:** turn each reaction on or off right from the panel.
- **Look:** an Effect size slider (25% to 300%) and a Words switch for the pops.
- **Preview card:** a button for every reaction. Each plays around your pet (or you), even if that reaction is turned off.
- **Report bug** and **Suggest:** open a new GitHub issue. Bug reports come with the plugin version filled in.

## Settings

- **Reactions:** Celebrate, Gasp at drops, Worry at low HP, Sad and glad, Boss cheer, Sleep when AFK, Snack time (all on)
- **Drops:** Good drop from (100,000), Great drop from (1,000,000), Huge drop from (10,000,000); 0 turns a size off
- **Timing:** Worried at (25%), Fall asleep after (60 seconds), Boss level (100, and 0 turns the cheer off)
- **Look:** Effect size (100%), Words (on), Show panel (on), HD look (on)

## Fair play

Immersive Pets only reacts to things the game already shows you: your own levels, HP, drops, chat lines and animation, and the combat level of what you're fighting. It never moves, animates or changes your pet, doesn't show anything the game doesn't already tell you, doesn't touch other players or NPCs, and doesn't automate anything. Effects fade in and out smoothly.

## More plugins

All free on the Plugin Hub. Click a name to see it, or search for it in RuneLite's Plugin Hub.

| Plugin | What it does |
|---|---|
| [Immersive Skilling](https://runelite.net/plugin-hub/show/immersive-skilling) | Logs pile up, catches fly into a basket, ore bounces out and metal comes out red-hot, across every skill. |
| [Immersive Drops](https://runelite.net/plugin-hub/show/immersive-drops) | A celebration around you for valuable drops, pets and new collection log slots. |
| [Immersive World](https://runelite.net/plugin-hub/show/immersive-world) | The ground reacts to you, rain changes by region, and the world comes alive. |
| [Immersive Diaries](https://runelite.net/plugin-hub/show/immersive-diaries) | A burst in each region's style when you finish an Achievement Diary task or tier. |
| [Immersive Questing](https://runelite.net/plugin-hub/show/immersive-questing) | A golden ceremony when you finish a quest, with your rewards floating down to you. |
| [Immersive Hitsplats](https://runelite.net/plugin-hub/show/immersive-hitsplats) | Poison bubbles, burn embers and max hit sparks around hitsplats, plus +HP and +Prayer pops. |
| [Combat & XP Tracker](https://runelite.net/plugin-hub/show/combat-xp-tracker) | Your whole combat session in one panel: kills, loot, profit, luck and Slayer. |
| [Grindset](https://runelite.net/plugin-hub/show/grindset) | XP/hr, profit per hour and time to level for every skilling method you grind. |

## Support

These plugins are free and always will be. If one has added something to your game and you'd like to say thanks, you can leave a tip on Ko-fi. Prefer crypto? Add me on Discord: `quantumcat9875`. Tips are never expected, and they don't unlock anything.

<a href="https://ko-fi.com/aoceanp"><img src="https://storage.ko-fi.com/cdn/brandasset/v2/support_me_on_kofi_dark.png" alt="Support me on Ko-fi" height="48"></a>

<a href="https://discord.com/users/138443480169971712"><img src="https://img.shields.io/badge/Discord-quantumcat9875-5865F2?style=for-the-badge&logo=discord&logoColor=white" alt="Add me on Discord: quantumcat9875" height="48"></a>

## Feedback

Use the **Report bug** or **Suggest** buttons in the panel, or open an issue on GitHub.
