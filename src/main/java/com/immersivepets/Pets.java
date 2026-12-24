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

import com.immersivepets.kit.core.Checks;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.gameval.ItemID;

/**
 * WHAT: The plugin's decisions, with no game client involved: which chat lines mean something happened, how big a
 * drop is, what counts as a level up or a boss, and when your pet should start or stop worrying.
 * FUNCTION: Every method takes plain values (a chat line with its colour tags already removed, a coin value, HP
 * numbers) and returns an answer:
 * - questName(), collectionLogItem(), clueCount(), clueCasket(), killCount(), isPersonalBest() and isNewPet() read
 *   chat lines;
 * - lootTier() turns a drop's value into NONE, GOOD, GREAT or HUGE;
 * - levelUp() says whether a skill change is a level up, and whether it's a 99;
 * - isBoss() says whether the NPC you're fighting counts as a boss;
 * - Tier and Reaction hold each drop size's words and each reaction's panel button name.
 * - Worry follows your HP and says when to worry and when to calm down.
 * WHY: Keeping the rules apart from the client means each one can be tested on its own, without logging in. The
 * plugin only has to fetch the values and play what comes back.
 * PRE: Not applicable. Holds no state, apart from each Worry object's own.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable; see each method.
 */
final class Pets
{
	/** The highest skill level, which gets the big celebration. */
	static final int MAX_LEVEL = 99;
	/** The eating and drinking animation (food, potions and the like all use it). */
	static final int EATING_ANIMATION = 829;
	/** One hundred percent: the whole of your HP, used to turn the Worried at setting into HP. */
	static final int PERCENT = 100;
	/** Your HP has to climb this many percentage points above the worried line before your pet calms down. */
	static final int CALM_MARGIN = 10;

	/** "Congratulations, you've completed a quest: Cook's Assistant" (and miniquests). */
	private static final Pattern QUEST = Pattern.compile("completed a (?:mini)?quest: (.+?)\\.?$");
	/** "New item added to your collection log: Abyssal whip". */
	private static final String COLLECTION_LOG = "new item added to your collection log:";
	/** "You have completed 12 hard Treasure Trails." */
	private static final Pattern CLUE_LINE =
		Pattern.compile("^You have completed ([0-9][0-9,]*) (.+?) Treasure Trails?\\.");
	/** Which part of CLUE_LINE is the tier. */
	private static final int CLUE_TIER_GROUP = 2;
	/**
	 * "Your Zulrah kill count is: 120." and the other count lines: completion, harvest, lap and subdued ones, and
	 * "Your completion count for ... is: 5".
	 */
	private static final Pattern KILL_COUNT = Pattern.compile(
		"^Your (?:completion count for .+?|.+? count) is: ([0-9][0-9,]*)");
	/** Counts are written in base 10. */
	private static final int DECIMAL = 10;
	/** Boss and raid times say this when you beat your best. */
	private static final String PERSONAL_BEST = "(new personal best)";
	/** The two lines the game shows when you get a pet: following you, or in your backpack when you can't. */
	private static final String NEW_PET_FOLLOWING = "you have a funny feeling like you're being followed";
	private static final String NEW_PET_BACKPACK = "you feel something weird sneaking into your backpack";

	/**
	 * WHAT: How big a drop is, from nothing special to huge.
	 * FUNCTION: Each tier carries how strong its reaction is (the burst size multiplier) and its pop text.
	 * WHY: A 150k drop and a 50m drop shouldn't get the same gasp.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Tier
	{
		NONE(0, ""), GOOD(0.7, "Ooh!"), GREAT(1.0, "Wow!"), HUGE(1.6, "WOW!!");

		/** How strong the gasp is: the burst size multiplier. */
		final double strength;
		/** The pop over your pet. */
		final String text;

		/**
		 * WHAT: Makes one tier.
		 * FUNCTION: Stores its strength and pop text.
		 * WHY: Each constant above is one of these.
		 * PRE: strength is 0 or more.
		 * POST: Not applicable.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Tier(double strength, String text)
		{
			this.strength = strength;
			this.text = text;
		}
	}

	/**
	 * WHAT: What a skill change means for your pet.
	 * FUNCTION: NONE for no level gained, LEVEL for a normal level up, MAX for reaching MAX_LEVEL.
	 * WHY: A 99 deserves far more than a normal level.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum LevelUp
	{
		NONE, LEVEL, MAX
	}

	/**
	 * WHAT: Everything your pet can react to.
	 * FUNCTION: Each reaction carries the name shown on its panel preview button. The plugin plays each one with its
	 * own particles and words.
	 * WHY: One list keeps the plugin, the panel's preview buttons and the tests in step.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Reaction
	{
		LEVEL_UP("Level up"),
		MAX_LEVEL("99"),
		QUEST("Quest"),
		COLLECTION_LOG("Log slot"),
		CLUE("Clue"),
		NEW_PET("New pet"),
		GASP("Drop"),
		WORRIED("Worried"),
		SAD("Sad"),
		GLAD("Glad"),
		CHEER("Boss cheer"),
		KILL_COUNT("Kill count"),
		PERSONAL_BEST("PB"),
		SLEEP("Sleep"),
		WAKE("Wake"),
		SNACK("Snack");

		/** The name on the panel's preview button. */
		final String label;

		/**
		 * WHAT: Makes one reaction.
		 * FUNCTION: Stores its button name.
		 * WHY: Each constant above is one of these.
		 * PRE: label isn't null.
		 * POST: Not applicable.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Reaction(String label)
		{
			this.label = label;
		}
	}

	/**
	 * WHAT: A private constructor, so nobody makes a Pets object.
	 * FUNCTION: It's empty on purpose; the class only has static rules (and the Worry class inside it).
	 * WHY: There's nothing to create, only rules to call.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	private Pets()
	{
	}

	/**
	 * WHAT: The quest name from a quest-complete chat line, or null if the line isn't one.
	 * FUNCTION: It matches QUEST against the line, which covers quests and miniquests, and returns the name after the
	 * colon, without a full stop at the end.
	 * WHY: Finishing a quest is one of the big moments your pet celebrates. The plugin only checks for null today;
	 * the name is kept for the pet journal planned for a later release.
	 * PRE: message has its colour tags removed.
	 * POST: Nothing changes.
	 * RETURN: the quest name, or null
	 * THROWS: NullPointerException if message is null.
	 */
	static String questName(String message)
	{
		Matcher m = QUEST.matcher(Checks.notNull(message, "message"));
		return m.find() ? m.group(1).trim() : null;
	}

	/**
	 * WHAT: The item name from a new collection log slot chat line, or null if the line isn't one.
	 * FUNCTION: It compares the start of the line with COLLECTION_LOG, ignoring case, and returns what follows.
	 * WHY: A new collection log slot gets a celebration. The plugin only checks for null today; the name is kept for
	 * the pet journal planned for a later release.
	 * PRE: message has its colour tags removed.
	 * POST: Nothing changes.
	 * RETURN: the item name, or null
	 * THROWS: NullPointerException if message is null.
	 */
	static String collectionLogItem(String message)
	{
		String lower = Checks.notNull(message, "message").toLowerCase(Locale.ROOT);
		if (!lower.startsWith(COLLECTION_LOG))
		{
			return null;
		}
		return message.substring(COLLECTION_LOG.length()).trim();
	}

	/**
	 * WHAT: How many Treasure Trails of that tier you've finished, from the line the game shows after one, or -1.
	 * FUNCTION: It matches CLUE_LINE ("You have completed 12 hard Treasure Trails.") and reads the number.
	 * WHY: Finishing a clue gets a celebration, and the pop shows the count.
	 * PRE: message has its colour tags removed.
	 * POST: Nothing changes.
	 * RETURN: the count, or -1 if the line isn't a clue count
	 * THROWS: NullPointerException if message is null.
	 */
	static int clueCount(String message)
	{
		Matcher m = CLUE_LINE.matcher(Checks.notNull(message, "message"));
		return m.find() ? number(m.group(1)) : -1;
	}

	/**
	 * WHAT: The reward casket of the clue you just finished, from the same line as clueCount().
	 * FUNCTION: It matches CLUE_LINE, reads the tier ("hard") and gives that tier's casket.
	 * WHY: Your pet's celebration shows the casket you really got.
	 * PRE: message has its colour tags removed.
	 * POST: Nothing changes.
	 * RETURN: the casket's item id, or 0 if the line isn't a clue count or the tier is new
	 * THROWS: NullPointerException if message is null.
	 */
	static int clueCasket(String message)
	{
		Matcher m = CLUE_LINE.matcher(Checks.notNull(message, "message"));
		switch (m.find() ? m.group(CLUE_TIER_GROUP).toLowerCase(Locale.ROOT) : "")
		{
			case "beginner":
				return ItemID.TRAIL_REWARD_CASKET_BEGINNER;
			case "easy":
				return ItemID.TRAIL_REWARD_CASKET_EASY;
			case "medium":
				return ItemID.TRAIL_REWARD_CASKET_MEDIUM;
			case "hard":
				return ItemID.TRAIL_REWARD_CASKET_HARD;
			case "elite":
				return ItemID.TRAIL_REWARD_CASKET_ELITE;
			case "master":
				return ItemID.TRAIL_REWARD_CASKET_MASTER;
			default:
				return 0;
		}
	}

	/**
	 * WHAT: The kill count from a boss count line ("Your Zulrah kill count is: 120."), or -1.
	 * FUNCTION: It matches KILL_COUNT, which also covers raid completion counts, and reads the number without commas.
	 * WHY: Every boss kill gets a big cheer, and the pop shows the new count.
	 * PRE: message has its colour tags removed.
	 * POST: Nothing changes.
	 * RETURN: the count, or -1 if the line isn't a count
	 * THROWS: NullPointerException if message is null.
	 */
	static int killCount(String message)
	{
		Matcher m = KILL_COUNT.matcher(Checks.notNull(message, "message"));
		return m.find() ? number(m.group(1)) : -1;
	}

	/**
	 * WHAT: Whether a chat line says you just set a new personal best time.
	 * FUNCTION: It looks for PERSONAL_BEST anywhere in the line.
	 * WHY: A new best gets the biggest cheer.
	 * PRE: message has its colour tags removed.
	 * POST: Nothing changes.
	 * RETURN: true for a new personal best
	 * THROWS: NullPointerException if message is null.
	 */
	static boolean isPersonalBest(String message)
	{
		return Checks.notNull(message, "message").contains(PERSONAL_BEST);
	}

	/**
	 * WHAT: Whether a chat line says you just got a new pet.
	 * FUNCTION: It looks for either of the two pet lines, ignoring case: NEW_PET_FOLLOWING or NEW_PET_BACKPACK.
	 * WHY: Getting a pet is the best moment of all. If one is already following you, it welcomes the new friend.
	 * PRE: message has its colour tags removed.
	 * POST: Nothing changes.
	 * RETURN: true when a new pet arrived
	 * THROWS: NullPointerException if message is null.
	 */
	static boolean isNewPet(String message)
	{
		String lower = Checks.notNull(message, "message").toLowerCase(Locale.ROOT);
		return lower.contains(NEW_PET_FOLLOWING) || lower.contains(NEW_PET_BACKPACK);
	}

	/**
	 * WHAT: Which tier a drop's value falls in.
	 * FUNCTION: It checks from the top down: at least huge is HUGE, at least great is GREAT, at least good is GOOD,
	 * anything less is NONE. A threshold of 0 turns that tier off, so it's skipped.
	 * WHY: The three thresholds are your settings, so what counts as a big drop is up to you.
	 * PRE: value is the drop's total value in coins.
	 * POST: Nothing changes.
	 * RETURN: the tier
	 * THROWS: IllegalArgumentException if any threshold is negative.
	 */
	static Tier lootTier(long value, long good, long great, long huge)
	{
		Checks.atLeast(good, 0, "good");
		Checks.atLeast(great, 0, "great");
		Checks.atLeast(huge, 0, "huge");
		if (huge > 0 && value >= huge)
		{
			return Tier.HUGE;
		}
		if (great > 0 && value >= great)
		{
			return Tier.GREAT;
		}
		if (good > 0 && value >= good)
		{
			return Tier.GOOD;
		}
		return Tier.NONE;
	}

	/**
	 * WHAT: Whether a skill change is a level up, and whether it reached 99.
	 * FUNCTION: It returns NONE unless the new level is above a known old one. A known old level of 0 means "not read
	 * yet" (right after logging in), so it's never treated as gaining 98 levels at once. Reaching MAX_LEVEL is MAX.
	 * WHY: Your levels are all sent once at login. Without the 0 check, every login would throw a party.
	 * PRE: old and now are real (unboosted) levels; old is 0 when it hasn't been read yet.
	 * POST: Nothing changes.
	 * RETURN: NONE, LEVEL or MAX
	 * THROWS: IllegalArgumentException if either level is negative.
	 */
	static LevelUp levelUp(int old, int now)
	{
		Checks.atLeast(old, 0, "old");
		Checks.atLeast(now, 0, "now");
		if (old == 0 || now <= old)
		{
			return LevelUp.NONE;
		}
		return now >= MAX_LEVEL ? LevelUp.MAX : LevelUp.LEVEL;
	}

	/**
	 * WHAT: Whether an NPC counts as a boss for the cheer.
	 * FUNCTION: Its combat level is compared with your Boss level setting. A setting of 0 turns the cheer off.
	 * WHY: Fighting a boss gets cheers, but training on cows shouldn't.
	 * PRE: combatLevel is the NPC's combat level.
	 * POST: Nothing changes.
	 * RETURN: true when it counts as a boss
	 * THROWS: IllegalArgumentException if bossLevel is negative.
	 */
	static boolean isBoss(int combatLevel, int bossLevel)
	{
		Checks.atLeast(bossLevel, 0, "bossLevel");
		return bossLevel > 0 && combatLevel >= bossLevel;
	}

	/**
	 * WHAT: The number in a chat count, like "1,234", as an int.
	 * FUNCTION: It removes the commas, then reads the digits one at a time. A number too big for an int stops at
	 * Integer.MAX_VALUE instead of throwing.
	 * WHY: The game writes big counts with commas, and a chat line should never be able to break a reaction, however
	 * odd it is.
	 * PRE: digits starts with a digit and holds only digits and commas (the patterns above make sure of it).
	 * POST: Nothing changes.
	 * RETURN: the number, at most Integer.MAX_VALUE
	 * THROWS: Nothing.
	 */
	private static int number(String digits)
	{
		long value = 0;
		for (char c : digits.replace(",", "").toCharArray())
		{
			value = Math.min(Integer.MAX_VALUE, value * DECIMAL + Character.digit(c, DECIMAL));
		}
		return (int) value;
	}

	/**
	 * WHAT: Follows your HP and decides when your pet starts and stops worrying.
	 * FUNCTION: update() is given your current and maximum HP each tick:
	 * 1. It starts worrying when your HP drops to or below the worried percentage, and update() returns true once.
	 * 2. While worried, it stays quiet, so the reaction doesn't repeat every tick.
	 * 3. It calms down once your HP is more than CALM_MARGIN points above the worried line.
	 * WHY: Without the margin, HP bouncing around the line (a hit, a heal, a hit) would make your pet react over and
	 * over. Dying calms it down too, since 0 HP is handled by the sad reaction instead.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Not applicable; see update().
	 */
	static final class Worry
	{
		// True from the moment your pet starts worrying until your HP has climbed back up.
		private boolean worried;

		/**
		 * WHAT: Takes this tick's HP and says whether your pet should start worrying now.
		 * FUNCTION: It checks its arguments, then:
		 * 1. at 0 HP, or with a percent of 0, it calms down and returns false (dying shows sadness, not worry);
		 * 2. if it isn't worried and your HP is at or below percent of max, it starts worrying and returns true;
		 * 3. if it is worried and your HP is more than CALM_MARGIN points above the line, it calms down.
		 * Whole-number maths is used throughout, so the line is exact.
		 * WHY: Saying yes only once per scare is what keeps the worry reaction caring instead of nagging.
		 * PRE: hp is your current HP, max your full HP.
		 * POST: The worried state may change.
		 * RETURN: true only on the tick your pet starts worrying
		 * THROWS: IllegalArgumentException if hp is negative, max is below 1, or percent isn't 0 to 100.
		 */
		boolean update(int hp, int max, int percent)
		{
			Checks.atLeast(hp, 0, "hp");
			Checks.atLeast(max, 1, "max");
			Checks.inRange(percent, 0, PERCENT, "percent");
			if (hp == 0 || percent == 0)
			{
				worried = false;
				return false;
			}
			// Multiplying instead of dividing keeps this exact with whole numbers.
			int scaled = hp * PERCENT;
			if (!worried && scaled <= max * percent)
			{
				worried = true;
				return true;
			}
			if (worried && scaled > max * (percent + CALM_MARGIN))
			{
				worried = false;
			}
			return false;
		}

		/**
		 * WHAT: Whether your pet is worried right now.
		 * FUNCTION: Returns the flag.
		 * WHY: The panel's status line and the tests read it.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true while worried
		 * THROWS: Nothing.
		 */
		boolean isWorried()
		{
			return worried;
		}

		/**
		 * WHAT: Forgets any worry.
		 * FUNCTION: Clears the flag.
		 * WHY: Logging out or hopping starts fresh.
		 * PRE: None.
		 * POST: Not worried.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void reset()
		{
			worried = false;
		}
	}
}
