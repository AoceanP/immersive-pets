/*
 * Copyright (c) 2026, AoceanP <https://github.com/AoceanP>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.immersivepets;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/**
 * WHAT: Immersive Pets' settings.
 * FUNCTION: Each method is one setting in RuneLite's settings panel, with its default value.
 * The sections (each a @ConfigSection) group them:
 * - Reactions: one switch for each thing your pet reacts to;
 * - Drops: how much a drop has to be worth for each size of gasp;
 * - Timing: when your pet worries, falls asleep, and what counts as a boss;
 * - Look: how big the effects are, whether words pop up, and which look they have.
 * WHY: Everyone likes a different amount of fuss, so every reaction can be turned off on its own.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@ConfigGroup(ImmersivePetsConfig.CONFIG_GROUP)
public interface ImmersivePetsConfig extends Config
{
	/** The settings group name. Never change it after release, or everyone's settings reset. */
	String CONFIG_GROUP = "immersivepets";
	/** The Effect size slider's ends and starting value, in percent. */
	int MIN_EFFECT_SIZE = 25;
	int MAX_EFFECT_SIZE = 300;
	int DEFAULT_EFFECT_SIZE = 100;
	/** Your pet worries at or below this much of your HP, in percent. */
	int DEFAULT_WORRIED_PERCENT = 25;
	/** How long you have to be idle before your pet falls asleep, in seconds: the default and the slider's ends. */
	int DEFAULT_SLEEP_SECONDS = 60;
	int MIN_SLEEP_SECONDS = 10;
	int MAX_SLEEP_SECONDS = 600;
	/** NPCs of at least this combat level count as bosses for the cheer: the default and the highest allowed. */
	int DEFAULT_BOSS_LEVEL = 100;
	int MAX_BOSS_LEVEL = 2000;
	/** The default drop values for each size of gasp, in coins. */
	int DEFAULT_GOOD_VALUE = 100_000;
	int DEFAULT_GREAT_VALUE = 1_000_000;
	int DEFAULT_HUGE_VALUE = 10_000_000;

	@ConfigSection(
		name = "Reactions",
		description = "What your pet reacts to",
		position = 0
	)
	String reactionSection = "reactions";

	@ConfigSection(
		name = "Drops",
		description = "How much a drop has to be worth for your pet to gasp",
		position = 1
	)
	String dropSection = "drops";

	@ConfigSection(
		name = "Timing",
		description = "When your pet worries, falls asleep, and what counts as a boss",
		position = 2
	)
	String timingSection = "timing";

	@ConfigSection(
		name = "Look",
		description = "How big the effects are, and the words over your pet",
		position = 3
	)
	String lookSection = "look";

	/**
	 * WHAT: The "Celebrate" setting.
	 * FUNCTION: On, your pet celebrates with you:
	 * - a burst of sparkles and stars when a skill levels up, and confetti with "99 Mining!" (or your skill) for a 99;
	 * - confetti when you finish a quest, fill a new collection log slot or finish a Treasure Trail;
	 * - the biggest party of all when you get a new pet.
	 * WHY: Big moments are better shared.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "celebrate",
		name = "Celebrate",
		description = "Sparkles for level ups, confetti for 99s, quests, new collection log slots, clues and new pets",
		section = reactionSection,
		position = 0
	)
	default boolean celebrate()
	{
		return true;
	}

	/**
	 * WHAT: The "Gasp at drops" setting.
	 * FUNCTION: On, your pet gasps with a pop and gold glints when you get a drop worth at least the Good value, more
	 * for Great and Huge.
	 * WHY: Your pet should be as excited as you are about a big drop.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "gasp",
		name = "Gasp at drops",
		description = "A gasp and gold glints for valuable drops; bigger for bigger drops",
		section = reactionSection,
		position = 1
	)
	default boolean gasp()
	{
		return true;
	}

	/**
	 * WHAT: The "Worry at low HP" setting.
	 * FUNCTION: On, your pet sweats and shows "!?" once when your HP drops to the Worried at value. It won't worry
	 * again until you've healed back up.
	 * WHY: A pet that notices when you're in trouble feels alive.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "worry",
		name = "Worry at low HP",
		description = "Sweat drops and \"!?\" when your HP gets low, once until you heal up",
		section = reactionSection,
		position = 2
	)
	default boolean worry()
	{
		return true;
	}

	/**
	 * WHAT: The "Sad and glad" setting.
	 * FUNCTION: On, your pet cries a few tears when you die, then shows hearts and "Welcome back!" once you're on
	 * your feet again.
	 * WHY: It misses you.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "sadGlad",
		name = "Sad and glad",
		description = "Tears when you die, hearts when you're back on your feet",
		section = reactionSection,
		position = 3
	)
	default boolean sadGlad()
	{
		return true;
	}

	/**
	 * WHAT: The "Boss cheer" setting.
	 * FUNCTION: On, your pet:
	 * - gives a small sparkly cheer every few seconds while you fight a boss;
	 * - throws confetti with your new kill count when the boss dies;
	 * - goes wild with "New PB!" when you beat your best time.
	 * WHY: Boss fights are where you'd most want a cheerleader.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "bossCheer",
		name = "Boss cheer",
		description = "Small cheers in boss fights, confetti with your kill count, and a party for a new personal best",
		section = reactionSection,
		position = 4
	)
	default boolean bossCheer()
	{
		return true;
	}

	/**
	 * WHAT: The "Sleep when AFK" setting.
	 * FUNCTION: On, "Zz" letters drift up from your pet while you're AFK, and it wakes with a "!" when you're back.
	 * WHY: A pet that naps while you're away is the cosiest thing in the game.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "sleep",
		name = "Sleep when AFK",
		description = "\"Zz\" drifts up while you're away, and a \"!\" when you're back",
		section = reactionSection,
		position = 5
	)
	default boolean sleep()
	{
		return true;
	}

	/**
	 * WHAT: The "Snack time" setting.
	 * FUNCTION: On, a few crumbs and a little heart pop out of your pet when you eat or drink.
	 * WHY: It wants some too.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "snack",
		name = "Snack time",
		description = "Crumbs and a little heart when you eat or drink",
		section = reactionSection,
		position = 6
	)
	default boolean snack()
	{
		return true;
	}

	/**
	 * WHAT: The "Good drop from" value.
	 * FUNCTION: A drop worth at least this many coins gets a small gasp. 0 turns small gasps off.
	 * WHY: What counts as a good drop depends on how rich you are.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the value in coins
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "goodValue",
		name = "Good drop from",
		description = "A drop worth at least this many coins gets a small gasp. 0 turns it off.",
		section = dropSection,
		position = 0
	)
	default int goodValue()
	{
		return DEFAULT_GOOD_VALUE;
	}

	/**
	 * WHAT: The "Great drop from" value.
	 * FUNCTION: A drop worth at least this many coins gets a bigger gasp. 0 turns it off.
	 * WHY: See goodValue().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the value in coins
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "greatValue",
		name = "Great drop from",
		description = "A drop worth at least this many coins gets a bigger gasp. 0 turns it off.",
		section = dropSection,
		position = 1
	)
	default int greatValue()
	{
		return DEFAULT_GREAT_VALUE;
	}

	/**
	 * WHAT: The "Huge drop from" value.
	 * FUNCTION: A drop worth at least this many coins gets the biggest gasp. 0 turns it off.
	 * WHY: See goodValue().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the value in coins
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "hugeValue",
		name = "Huge drop from",
		description = "A drop worth at least this many coins gets the biggest gasp. 0 turns it off.",
		section = dropSection,
		position = 2
	)
	default int hugeValue()
	{
		return DEFAULT_HUGE_VALUE;
	}

	/**
	 * WHAT: The "Worried at" value.
	 * FUNCTION: Your pet worries when your HP drops to or below this percentage of your full HP. 0 turns it off.
	 * WHY: Some players like to live dangerously.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the percentage, 0 to 100
	 * THROWS: Nothing.
	 */
	@Range(
		max = Pets.PERCENT
	)
	@ConfigItem(
		keyName = "worriedPercent",
		name = "Worried at",
		description = "Your pet worries when your HP is at or below this much of your full HP",
		section = timingSection,
		position = 0
	)
	@Units(Units.PERCENT)
	default int worriedPercent()
	{
		return DEFAULT_WORRIED_PERCENT;
	}

	/**
	 * WHAT: The "Fall asleep after" value.
	 * FUNCTION: Your pet falls asleep once you haven't moved, clicked or typed for this many seconds.
	 * WHY: Short enough to notice, long enough that a pause to think doesn't count.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the time in seconds
	 * THROWS: Nothing.
	 */
	@Range(
		min = MIN_SLEEP_SECONDS,
		max = MAX_SLEEP_SECONDS
	)
	@ConfigItem(
		keyName = "sleepSeconds",
		name = "Fall asleep after",
		description = "Your pet falls asleep after you haven't moved, clicked or typed for this long",
		section = timingSection,
		position = 1
	)
	@Units(Units.SECONDS)
	default int sleepSeconds()
	{
		return DEFAULT_SLEEP_SECONDS;
	}

	/**
	 * WHAT: The "Boss level" value.
	 * FUNCTION: While you fight an NPC of at least this combat level, your pet cheers. 0 turns the fight cheers off
	 * (kill counts and personal bests still get theirs).
	 * WHY: Combat level is a simple, visible way to tell a boss from a cow.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the combat level
	 * THROWS: Nothing.
	 */
	@Range(
		max = MAX_BOSS_LEVEL
	)
	@ConfigItem(
		keyName = "bossLevel",
		name = "Boss level",
		description = "Your pet cheers while you fight anything of at least this combat level. 0 turns it off.",
		section = timingSection,
		position = 2
	)
	default int bossLevel()
	{
		return DEFAULT_BOSS_LEVEL;
	}

	/**
	 * WHAT: The "Effect size" slider.
	 * FUNCTION: Scales how many particles every reaction makes: 100% is normal, 25% is calm, 300% is a party.
	 * WHY: Some like a gentle sparkle, some like a show.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the size in percent
	 * THROWS: Nothing.
	 */
	@Range(
		min = MIN_EFFECT_SIZE,
		max = MAX_EFFECT_SIZE
	)
	@ConfigItem(
		keyName = "effectSize",
		name = "Effect size",
		description = "How many particles each reaction makes",
		section = lookSection,
		position = 0
	)
	@Units(Units.PERCENT)
	default int effectSize()
	{
		return DEFAULT_EFFECT_SIZE;
	}

	/**
	 * WHAT: The "Words" setting.
	 * FUNCTION: On, short words pop up over your pet with each reaction, like "Mining 72!", "Wow!" or "Zz". Off, only
	 * the particles show.
	 * WHY: Some like the words, some like it quiet.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "words",
		name = "Words",
		description = "Short words over your pet with each reaction, like \"Mining 72!\" or \"Zz\"",
		section = lookSection,
		position = 1
	)
	default boolean words()
	{
		return true;
	}

	/**
	 * WHAT: The "HD look" setting.
	 * FUNCTION: On, every reaction is its own little show made with the game's own models. Off brings back the
	 * original look. It's also the button at the top of the panel.
	 * WHY: Some people like it how it was.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "hdLook",
		name = "HD look",
		description = "A little show for every reaction, with the game's own models. Off brings back the original look",
		section = lookSection,
		position = 3
	)
	default boolean hdLook()
	{
		return true;
	}

	/**
	 * WHAT: The "Show panel" setting.
	 * FUNCTION: On, the plugin's sidebar panel (status, switches and previews) has a button on the sidebar.
	 * WHY: Some players keep their sidebar short.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when on
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "showPanel",
		name = "Show panel",
		description = "Puts the Immersive Pets panel on the sidebar",
		section = lookSection,
		position = 2
	)
	default boolean showPanel()
	{
		return true;
	}
}
