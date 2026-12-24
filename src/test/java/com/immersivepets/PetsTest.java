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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * WHAT: Tests for Pets, the rules that turn game moments into reactions.
 * FUNCTION: Each test feeds real chat lines, drop values, levels or HP to one rule and checks the answer, including
 * the lines that must not match.
 * WHY: These rules decide when your pet reacts. A wrong match means a party for nothing, or silence at a 99.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class PetsTest
{
	/** Full hitpoints at the highest level, 99. */
	private static final int FULL_HP = 99;
	/** The default Worried at setting, in percent. */
	private static final int WORRIED = ImmersivePetsConfig.DEFAULT_WORRIED_PERCENT;

	/**
	 * WHAT: Quest and miniquest lines give the quest's name; other lines give null.
	 * FUNCTION: Checks a quest, a miniquest, an ordinary line, and that a missing line throws.
	 * WHY: The quest celebration only plays on the game's quest-complete line.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void readsQuestLines()
	{
		assertEquals("Cook's Assistant", Pets.questName("Congratulations, you've completed a quest: Cook's Assistant"));
		assertEquals("Alfred Grimhand's Barcrawl",
			Pets.questName("Congratulations, you've completed a miniquest: Alfred Grimhand's Barcrawl."));
		assertNull(Pets.questName("You need to complete a quest first."));
		assertThrows(NullPointerException.class, () -> Pets.questName(null));
	}

	/**
	 * WHAT: Collection log, clue, kill count, personal best and new pet lines are read correctly.
	 * FUNCTION: Checks each with a real game line, and with a line that only looks close.
	 * WHY: These are the chat lines that trigger celebrations and cheers.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void readsMomentLines()
	{
		assertEquals("Dragon pickaxe", Pets.collectionLogItem("New item added to your collection log: Dragon pickaxe"));
		assertNull(Pets.collectionLogItem("Your collection log has been updated."));
		assertEquals(1234, Pets.clueCount("You have completed 1,234 hard Treasure Trails."));
		assertEquals(1, Pets.clueCount("You have completed 1 master Treasure Trail."));
		assertEquals(-1, Pets.clueCount("You have a clue scroll."));
		assertEquals(23245, Pets.clueCasket("You have completed 1 beginner Treasure Trail."));
		assertEquals(20546, Pets.clueCasket("You have completed 2 easy Treasure Trails."));
		assertEquals(20545, Pets.clueCasket("You have completed 3 medium Treasure Trails."));
		assertEquals(20544, Pets.clueCasket("You have completed 1,234 hard Treasure Trails."));
		assertEquals(20543, Pets.clueCasket("You have completed 5 elite Treasure Trails."));
		assertEquals(19836, Pets.clueCasket("You have completed 6 master Treasure Trails."));
		assertEquals("A tier it doesn't know has no casket", 0,
			Pets.clueCasket("You have completed 7 golden Treasure Trails."));
		assertEquals(0, Pets.clueCasket("You have a clue scroll."));
		assertEquals(120, Pets.killCount("Your Zulrah kill count is: 120."));
		assertEquals(5, Pets.killCount("Your completion count for Fight Caves is: 5."));
		assertEquals(31, Pets.killCount("Your subdued Wintertodt count is: 31."));
		assertEquals(1042, Pets.killCount("Your completed Chambers of Xeric count is: 1,042."));
		assertEquals("Not a count", -1, Pets.killCount("Your reward is: 500 coins"));
		assertEquals(57, Pets.killCount("Your completed Chambers of Xeric count is: 57."));
		assertEquals(-1, Pets.killCount("You have killed 12 goblins."));
		assertEquals("A count that's only a comma isn't a count", -1, Pets.killCount("Your Zulrah kill count is: ,"));
		assertEquals(-1, Pets.clueCount("You have completed , hard Treasure Trails."));
		assertEquals("Huge counts stop at the largest int", Integer.MAX_VALUE,
			Pets.killCount("Your Zulrah kill count is: 99,999,999,999."));
		assertTrue(Pets.isPersonalBest("Fight duration: 1:02.40 (new personal best)"));
		assertFalse(Pets.isPersonalBest("Fight duration: 1:10.00. Personal best: 1:02.40"));
		assertTrue(Pets.isNewPet("You have a funny feeling like you're being followed."));
		assertTrue(Pets.isNewPet("You feel something weird sneaking into your backpack."));
		assertFalse(Pets.isNewPet("You have a funny feeling like you would have been followed..."));
	}

	/**
	 * WHAT: Drop values fall in the right tier, and a 0 threshold turns that tier off.
	 * FUNCTION: Checks just under GOOD, exactly at GOOD and GREAT, over HUGE, GOOD turned off, a negative
	 * threshold being refused, and that bigger tiers are stronger.
	 * WHY: The gasp's size must match the drop.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void sortsDropsIntoTiers()
	{
		long good = ImmersivePetsConfig.DEFAULT_GOOD_VALUE;
		long great = ImmersivePetsConfig.DEFAULT_GREAT_VALUE;
		long huge = ImmersivePetsConfig.DEFAULT_HUGE_VALUE;
		assertEquals(Pets.Tier.NONE, Pets.lootTier(good - 1, good, great, huge));
		assertEquals(Pets.Tier.GOOD, Pets.lootTier(good, good, great, huge));
		assertEquals(Pets.Tier.GREAT, Pets.lootTier(great, good, great, huge));
		assertEquals(Pets.Tier.HUGE, Pets.lootTier(huge + 1, good, great, huge));
		assertEquals("A 0 turns GOOD off", Pets.Tier.NONE, Pets.lootTier(good, 0, great, huge));
		assertThrows(IllegalArgumentException.class, () -> Pets.lootTier(good, -1, great, huge));
		assertTrue("Bigger tiers are stronger", Pets.Tier.HUGE.strength > Pets.Tier.GREAT.strength
			&& Pets.Tier.GREAT.strength > Pets.Tier.GOOD.strength);
	}

	/**
	 * WHAT: Only a real level gain counts, the first reading never does, and 99 is MAX.
	 * FUNCTION: Checks an unknown old level, no change, a gain, a gain to 99, and bad input.
	 * WHY: Logging in sends every level at once, which must not look like 23 level ups.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void spotsLevelUps()
	{
		assertEquals(Pets.LevelUp.NONE, Pets.levelUp(0, 72));
		assertEquals(Pets.LevelUp.NONE, Pets.levelUp(72, 72));
		assertEquals(Pets.LevelUp.LEVEL, Pets.levelUp(71, 72));
		assertEquals(Pets.LevelUp.MAX, Pets.levelUp(98, Pets.MAX_LEVEL));
		assertThrows(IllegalArgumentException.class, () -> Pets.levelUp(-1, 1));
	}

	/**
	 * WHAT: Bosses are at or above the Boss level setting, and 0 turns the cheer off.
	 * FUNCTION: Checks just under and exactly at the default, the setting at 0, and that a negative setting throws.
	 * WHY: Cheering at every goblin would be noise.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void spotsBosses()
	{
		int boss = ImmersivePetsConfig.DEFAULT_BOSS_LEVEL;
		assertFalse(Pets.isBoss(boss - 1, boss));
		assertTrue(Pets.isBoss(boss, boss));
		assertFalse("0 turns it off", Pets.isBoss(boss, 0));
		assertThrows(IllegalArgumentException.class, () -> Pets.isBoss(boss, -1));
	}

	/**
	 * WHAT: Your pet worries once as HP drops low, stays quiet, and calms only after you heal past the margin.
	 * FUNCTION: Walks HP down through the line, holds it there, heals to just inside the margin, then past it,
	 * and drops again.
	 * WHY: One worry per scare is caring; one per tick would be nagging.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void worriesOncePerScare()
	{
		Pets.Worry worry = new Pets.Worry();
		int line = FULL_HP * WORRIED / Pets.PERCENT;
		assertFalse(worry.update(line + 1, FULL_HP, WORRIED));
		assertTrue("Starts at the line", worry.update(line, FULL_HP, WORRIED));
		assertFalse("Quiet while still low", worry.update(line - 1, FULL_HP, WORRIED));
		assertTrue(worry.isWorried());
		assertFalse("Still worried just inside the margin", worry.update(line + 1, FULL_HP,
			WORRIED));
		assertTrue(worry.isWorried());
		worry.update(FULL_HP, FULL_HP, WORRIED);
		assertFalse("Calm after healing up", worry.isWorried());
		assertTrue("Worries again on the next scare", worry.update(line, FULL_HP, WORRIED));
	}

	/**
	 * WHAT: Dying, a 0 setting and reset() all calm your pet, and bad HP is refused.
	 * FUNCTION: Checks each way of calming down, and the argument checks.
	 * WHY: Death shows sadness, not worry; and the setting must be able to turn worry off.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void worryCalmsAndChecks()
	{
		Pets.Worry worry = new Pets.Worry();
		worry.update(1, FULL_HP, WORRIED);
		assertFalse("0 HP is sadness, not worry", worry.update(0, FULL_HP, WORRIED));
		assertFalse(worry.isWorried());
		assertFalse("A 0 setting never worries", worry.update(1, FULL_HP, 0));
		worry.update(1, FULL_HP, WORRIED);
		worry.reset();
		assertFalse(worry.isWorried());
		assertThrows(IllegalArgumentException.class, () -> worry.update(-1, FULL_HP, WORRIED));
		assertThrows(IllegalArgumentException.class, () -> worry.update(1, 0, WORRIED));
		assertThrows(IllegalArgumentException.class, () -> worry.update(1, FULL_HP, Pets.PERCENT + 1));
	}
}
